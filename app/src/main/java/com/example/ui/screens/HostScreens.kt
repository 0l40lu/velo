package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.BookingRecord
import com.example.data.model.KycStatus
import com.example.data.model.NigeriaLocale
import com.example.data.model.UserReview
import com.example.data.model.VehicleListing
import com.example.data.model.computeReviewSummary
import com.example.data.repository.NewVehicleDraft
import com.example.ui.components.CameraXCaptureModal
import com.example.ui.components.CarIllustration
import com.example.ui.components.RatingReviewDialog
import com.example.ui.components.VerificationRequiredBanner
import com.example.ui.theme.LocalVeloTrustColors
import com.example.util.LocationLocaleHelper
import com.example.util.MediaStorageHelper
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun HostDashboardScreen(
  hostBookings: List<BookingRecord>,
  hostVehicles: List<VehicleListing>,
  allReviews: List<UserReview>,
  currentUserId: String,
  isVerified: Boolean,
  kycStatus: KycStatus = if (isVerified) KycStatus.VERIFIED else KycStatus.UNVERIFIED,
  kycRejectionReason: String? = null,
  isBusy: Boolean,
  onVerifyNow: () -> Unit,
  onRequireVerification: (String) -> Unit,
  onSwitchToRenter: () -> Unit,
  onDecideBooking: (BookingRecord, Boolean) -> Unit,
  onConfirmHandover: (BookingRecord, String, (Boolean) -> Unit) -> Unit,
  onSubmitReview: (BookingRecord, Int, String, () -> Unit) -> Unit,
  onAddCar: () -> Unit,
) {
  val trust = LocalVeloTrustColors.current
  val myHostBookings = remember(hostBookings, currentUserId) {
    hostBookings.filter { it.ownerId == currentUserId }
  }
  val releasedNetNgn = remember(myHostBookings) {
    myHostBookings.filter { it.paymentStatus == "released" }.sumOf { it.dailyPriceNgn * it.totalDays * 0.88 }
  }
  val escrowHoldNetNgn = remember(myHostBookings) {
    myHostBookings.filter { it.paymentStatus == "escrow_hold" && it.status != "cancelled" }.sumOf { it.dailyPriceNgn * it.totalDays * 0.88 }
  }
  val activeTripsCount = remember(myHostBookings) {
    myHostBookings.count { it.status in listOf("confirmed", "active") }
  }
  val pendingRequests = remember(myHostBookings) {
    myHostBookings.filter { it.status == "pending" }
  }
  val handoverRequired = remember(myHostBookings) {
    myHostBookings.filter { it.status in listOf("confirmed", "active") && !it.ownerVerified }
  }
  val completedTripsForReview = remember(myHostBookings) {
    myHostBookings.filter {
      it.status == "completed" && it.paymentStatus == "released" && it.renterVerified && it.ownerVerified
    }
  }

  val utilizationBars = remember(myHostBookings, hostVehicles) {
    if (hostVehicles.isEmpty() || myHostBookings.isEmpty()) {
      List(7) { 0f }
    } else {
      val fleetCapacity = hostVehicles.size.coerceAtLeast(1).toFloat()
      val today = Calendar.getInstance()
      (6 downTo 0).map { daysAgo ->
        val dayCal = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
        val dayStr = String.format(
          java.util.Locale.US,
          "%04d-%02d-%02d",
          dayCal.get(Calendar.YEAR),
          dayCal.get(Calendar.MONTH) + 1,
          dayCal.get(Calendar.DAY_OF_MONTH),
        )
        val activeOnDay = myHostBookings.count { b ->
          b.status != "cancelled" && b.startDateIso <= dayStr && b.endDateIso >= dayStr
        }
        (activeOnDay / fleetCapacity).coerceIn(0f, 1f)
      }
    }
  }
  val avgUtilizationPct = remember(utilizationBars) {
    if (utilizationBars.all { it == 0f }) 0 else ((utilizationBars.average()) * 100).toInt()
  }

  var handoverModalTarget by remember { mutableStateOf<BookingRecord?>(null) }
  var reviewModalTarget by remember { mutableStateOf<BookingRecord?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // HTML Bf Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Owner Dashboard", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
          Text("Fleet & Earnings · ${hostVehicles.size} vehicles", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedButton(onClick = onSwitchToRenter, shape = RoundedCornerShape(50)) {
            Text("Renter")
          }
          Button(
            onClick = { if (isVerified) onAddCar() else onRequireVerification("listing a vehicle") },
            shape = RoundedCornerShape(50),
            modifier = Modifier.testTag("host_add_car_cta"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Car")
          }
        }
      }
    }

    if (!isVerified) {
      item {
        VerificationRequiredBanner(
          onVerifyNow = onVerifyNow,
          kycStatus = kycStatus,
          rejectionReason = kycRejectionReason,
        )
      }
    }

    // HTML Bf Bold Inverted Owner Earnings Card (100% real data, ₦0 when empty)
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.onBackground,
        contentColor = MaterialTheme.colorScheme.background,
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              "Owner Earnings (88% Net)",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.background.copy(alpha = 0.14f),
            ) {
              Text(
                "${NigeriaLocale.FLAG_EMOJI} NGN",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }

          Text(
            text = NigeriaLocale.formatNaira(releasedNetNgn),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.background,
          )

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.background.copy(alpha = 0.10f),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("In Escrow Hold", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f))
                Text(NigeriaLocale.formatNaira(escrowHoldNetNgn), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.background)
              }
            }
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.background.copy(alpha = 0.10f),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Active Trips", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f))
                Text("$activeTripsCount", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.background)
              }
            }
          }
        }
      }
    }

    // 7-Day Fleet Utilization computed strictly from real bookings/fleet
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, trust.line),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("7-Day Fleet Utilization", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("$avgUtilizationPct%", style = MaterialTheme.typography.labelLarge, color = trust.fg2)
          }

          val barColor = MaterialTheme.colorScheme.primary
          val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
          Canvas(modifier = Modifier.fillMaxWidth().height(88.dp)) {
            val slotW = size.width / utilizationBars.size
            val barW = slotW * 0.52f
            utilizationBars.forEachIndexed { idx, ratio ->
              val x = idx * slotW + (slotW - barW) / 2f
              drawRoundRect(
                color = trackColor,
                topLeft = Offset(x, 0f),
                size = Size(barW, size.height),
                cornerRadius = CornerRadius(12f, 12f),
              )
              if (ratio > 0f) {
                val h = size.height * ratio
                drawRoundRect(
                  color = barColor,
                  topLeft = Offset(x, size.height - h),
                  size = Size(barW, h),
                  cornerRadius = CornerRadius(12f, 12f),
                )
              }
            }
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("D-6", "D-5", "D-4", "D-3", "D-2", "Yest", "Today").forEach { day ->
              Text(day, style = MaterialTheme.typography.labelSmall, color = trust.fg3)
            }
          }
          if (myHostBookings.isEmpty()) {
            Text(
              "No trips recorded yet. Publish a vehicle in Nigeria to track real utilization.",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
            )
          }
        }
      }
    }

    // Dual Handover & Escrow Release Cards for Host
    if (handoverRequired.isNotEmpty()) {
      item {
        Text("Dual Handover & Escrow Release", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      }
      items(handoverRequired, key = { "handover_${it.id}" }) { booking ->
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.escrow.copy(alpha = 0.5f)),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text(booking.vehicleTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Surface(shape = RoundedCornerShape(50), color = trust.escrowContainer) {
                Text(
                  text = if (booking.renterVerified) "1/2 Signed · Ready" else "0/2 Signed",
                  style = MaterialTheme.typography.labelSmall,
                  color = trust.escrow,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
            Text(
              "Renter: ${booking.renterName} · Release PIN: ${booking.releasePin} · Payout: ${NigeriaLocale.formatNaira(booking.dailyPriceNgn * booking.totalDays * 0.88)}",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
            )
            Button(
              onClick = { handoverModalTarget = booking },
              modifier = Modifier.fillMaxWidth().height(44.dp),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Confirm Host Handover & Release Escrow")
            }
          }
        }
      }
    }

    // Pending Booking Requests
    if (pendingRequests.isNotEmpty()) {
      item {
        Text("Pending Booking Requests (${pendingRequests.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      }
      items(pendingRequests, key = { it.id }) { req ->
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${req.renterName} requested ${req.vehicleTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
              "${req.startDateIso} → ${req.endDateIso} · Net Payout ${NigeriaLocale.formatNaira(req.dailyPriceNgn * req.totalDays * 0.88)}",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(onClick = { onDecideBooking(req, false) }, modifier = Modifier.weight(1f)) {
                Text("Decline")
              }
              Button(onClick = { onDecideBooking(req, true) }, modifier = Modifier.weight(1f)) {
                Text("Approve")
              }
            }
          }
        }
      }
    }

    // Completed Trips — Rate Renters
    if (completedTripsForReview.isNotEmpty()) {
      item {
        Text("Completed Trips — Rate Renters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      }
      items(completedTripsForReview, key = { "host_review_${it.id}" }) { booking ->
        val myReview = allReviews.firstOrNull { it.bookingId == booking.id && it.reviewerId == currentUserId }
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text(booking.vehicleTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Renter: ${booking.renterName} · ${booking.startDateIso} → ${booking.endDateIso}", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
              }
              if (myReview != null) {
                Surface(shape = RoundedCornerShape(50), color = trust.escrowContainer) {
                  Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = trust.escrow, modifier = Modifier.size(13.dp))
                    Text("You rated ${myReview.rating}★", style = MaterialTheme.typography.labelSmall, color = trust.escrow)
                  }
                }
              }
            }
            if (myReview == null) {
              Button(
                onClick = {
                  if (!isVerified) onRequireVerification("rating completed trips")
                  else reviewModalTarget = booking
                },
                modifier = Modifier.fillMaxWidth().height(44.dp).testTag("host_review_button_${booking.id}"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Rate ${booking.renterName}")
              }
            } else {
              Text(myReview.comment, style = MaterialTheme.typography.bodySmall, color = trust.fg2)
            }
          }
        }
      }
    }
  }

  handoverModalTarget?.let { target ->
    HostHandoverPinModal(
      booking = target,
      isVerified = isVerified,
      onDismiss = { handoverModalTarget = null },
      onConfirm = { pin ->
        onConfirmHandover(target, pin) {
          handoverModalTarget = null
        }
      },
    )
  }

  reviewModalTarget?.let { target ->
    RatingReviewDialog(
      targetName = target.renterName,
      vehicleTitle = target.vehicleTitle,
      counterpartRoleLabel = "Renter",
      isBusy = isBusy,
      onSubmit = { rating, comment ->
        onSubmitReview(target, rating, comment) {
          reviewModalTarget = null
        }
      },
      onDismiss = { reviewModalTarget = null },
    )
  }
}

@Composable
private fun HostHandoverPinModal(
  booking: BookingRecord,
  isVerified: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var keysHandedOver by remember { mutableStateOf(false) }
  var conditionChecked by remember { mutableStateOf(false) }
  var pin by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = LocalVeloTrustColors.current.escrow) },
    title = { Text("Host Handover Confirmation") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Confirm handover with ${booking.renterName} and enter the 6-digit PIN (${booking.releasePin}).",
          style = MaterialTheme.typography.bodySmall,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = keysHandedOver, onCheckedChange = { keysHandedOver = it })
          Text("Keys / lockbox access handed to verified renter", style = MaterialTheme.typography.bodySmall)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = conditionChecked, onCheckedChange = { conditionChecked = it })
          Text("Vehicle walkaround & FRSC docs verified", style = MaterialTheme.typography.bodySmall)
        }
        OutlinedTextField(
          value = pin,
          onValueChange = { pin = it.filter(Char::isDigit).take(6) },
          label = { Text("6-Digit Release PIN") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(pin) },
        enabled = isVerified && keysHandedOver && conditionChecked && pin.length == 6,
      ) {
        Text("Sign Off")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun HostGarageScreen(
  vehicles: List<VehicleListing>,
  allReviews: List<UserReview> = emptyList(),
  isVerified: Boolean,
  kycStatus: KycStatus = if (isVerified) KycStatus.VERIFIED else KycStatus.UNVERIFIED,
  kycRejectionReason: String? = null,
  onVerifyNow: () -> Unit,
  onAddCar: () -> Unit,
  onToggleStatus: (VehicleListing) -> Unit,
  onToggleInstantBook: (VehicleListing) -> Unit,
) {
  val trust = LocalVeloTrustColors.current

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Your Garage", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
          Text("${vehicles.size} listed vehicles in Nigeria", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
        }
        Button(
          onClick = { if (isVerified) onAddCar() else onVerifyNow() },
          shape = RoundedCornerShape(50),
          modifier = Modifier.testTag("garage_add_car_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Add Car")
        }
      }
    }

    if (!isVerified) {
      item {
        VerificationRequiredBanner(
          onVerifyNow = onVerifyNow,
          kycStatus = kycStatus,
          rejectionReason = kycRejectionReason,
        )
      }
    }

    if (vehicles.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(28.dp))
            }
            Text("No vehicles in your garage", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
              "Verified Nigerian hosts earn ₦250,000 – ₦900,000/mo listing FRSC & VIO compliant cars with Photo Picker or CameraX.",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
            )
            Spacer(Modifier.height(2.dp))
            Button(
              onClick = { if (isVerified) onAddCar() else onVerifyNow() },
              enabled = isVerified || kycStatus != KycStatus.PENDING,
              shape = RoundedCornerShape(14.dp),
            ) {
              Text(
                when {
                  isVerified -> "List Your First Car"
                  kycStatus == KycStatus.PENDING -> "KYC Under Admin Review"
                  kycStatus == KycStatus.REJECTED -> "Fix & Resubmit KYC"
                  else -> "Verify ID to List a Car"
                }
              )
            }
          }
        }
      }
    } else {
      items(vehicles, key = { it.id }) { vehicle ->
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Column {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            ) {
              CarIllustration(
                photoRef = vehicle.photoRefs.firstOrNull() ?: "car_range_rover",
                category = vehicle.category,
                contentDescription = vehicle.fullTitle,
                modifier = Modifier.fillMaxSize(),
              )
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
              ) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = if (vehicle.listingStatus == "approved") trust.verifiedContainer else trust.escrowContainer,
                ) {
                  Text(
                    text = if (vehicle.listingStatus == "approved") "Live in Nigeria" else "Paused",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (vehicle.listingStatus == "approved") trust.verified else trust.escrow,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
                if (vehicle.instantBook) {
                  Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary) {
                    Row(
                      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                      Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(12.dp))
                      Text("Instant", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                    }
                  }
                }
              }
            }

            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(vehicle.fullTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text("${vehicle.city}, Nigeria · ${vehicle.category}", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
                }
                Text(
                  text = "${NigeriaLocale.formatNaira(vehicle.dailyPriceNgn)}/d",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }

              // 3-column stats row
              val vehicleSummary = remember(allReviews, vehicle.id) {
                computeReviewSummary(allReviews.filter { it.vehicleId == vehicle.id })
              }
              val ratingValue = if (vehicleSummary.reviewCount > 0) {
                "${vehicleSummary.averageRating}★ (${vehicleSummary.reviewCount})"
              } else {
                "New"
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GarageStatTile("Trips", "${vehicle.tripCount}", Modifier.weight(1f))
                GarageStatTile("Rating", ratingValue, Modifier.weight(1f))
                GarageStatTile("Gearbox", vehicle.transmission, Modifier.weight(1f))
              }

              HorizontalDivider(color = trust.line)

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Listing Live", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = vehicle.listingStatus == "approved", onCheckedChange = { onToggleStatus(vehicle) })
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Instant Book", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = vehicle.instantBook, onCheckedChange = { onToggleInstantBook(vehicle) })
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun GarageStatTile(label: String, value: String, modifier: Modifier = Modifier) {
  val trust = LocalVeloTrustColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = trust.fg3)
      Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
  }
}

@Composable
fun AddVehicleWizardScreen(
  defaultCity: String,
  defaultCoordinates: Pair<Double, Double>,
  isBusy: Boolean,
  onPublish: (NewVehicleDraft) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val trust = LocalVeloTrustColors.current

  var step by remember { mutableIntStateOf(1) }
  var make by remember { mutableStateOf("") }
  var model by remember { mutableStateOf("") }
  var yearText by remember { mutableStateOf("2024") }
  var category by remember { mutableStateOf("SUV") }
  var transmission by remember { mutableStateOf("Automatic") }
  var seatsText by remember { mutableStateOf("5") }
  var fuelType by remember { mutableStateOf("Petrol") }

  var city by remember {
    mutableStateOf(NigeriaLocale.nearestCityFor(defaultCity).name)
  }
  var lat by remember { mutableStateOf(defaultCoordinates.first) }
  var lng by remember { mutableStateOf(defaultCoordinates.second) }
  var description by remember { mutableStateOf("") }
  var frscCompliant by remember { mutableStateOf(true) }

  var photoRefs by remember { mutableStateOf<List<String>>(emptyList()) }
  var dailyPriceText by remember { mutableStateOf("120000") }
  var instantBook by remember { mutableStateOf(true) }
  var showCamera by remember { mutableStateOf(false) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(4),
  ) { uris ->
    if (uris.isNotEmpty()) {
      scope.launch {
        val persisted = uris.mapNotNull { MediaStorageHelper.persistUriLocally(context, it, "car") }
        photoRefs = (photoRefs + persisted).take(6)
      }
    }
  }

  val locationPermLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      scope.launch {
        LocationLocaleHelper.detectNigerianCity(context)?.let { loc ->
          city = loc.city
          lat = loc.latitude
          lng = loc.longitude
        }
      }
    }
  }

  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      Column(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(20.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = { if (step > 1) step-- else onBack() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("List Vehicle in Nigeria", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text("Step $step of 4 · NGN (₦) Peer Fleet", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
          }
        }

        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
          progress = { step / 4f },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
        )
        Spacer(Modifier.height(16.dp))

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          when (step) {
            1 -> {
              OutlinedTextField(value = make, onValueChange = { make = it }, label = { Text("Make (e.g. Toyota, Mercedes-Benz, Lexus)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("add_car_make_input"))
              OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model (e.g. Prado TXL, GLE 450)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("add_car_model_input"))
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = yearText, onValueChange = { yearText = it.filter(Char::isDigit).take(4) }, label = { Text("Year") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = seatsText, onValueChange = { seatsText = it.filter(Char::isDigit).take(1) }, label = { Text("Seats") }, singleLine = true, modifier = Modifier.weight(1f))
              }
              Text("Category", style = MaterialTheme.typography.titleSmall)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("SUV", "Luxury", "Sedan", "Sports", "Electric")) { cat ->
                  FilterChip(
                    selected = category == cat,
                    onClick = {
                      category = cat
                      if (cat == "Electric") fuelType = "Electric"
                    },
                    label = { Text(cat) },
                  )
                }
              }
              Text("Transmission & Fuel", style = MaterialTheme.typography.titleSmall)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Automatic", "Manual").forEach { tr ->
                  FilterChip(selected = transmission == tr, onClick = { transmission = tr }, label = { Text(tr) })
                }
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Petrol", "Hybrid", "Diesel", "Electric").forEach { fl ->
                  FilterChip(selected = fuelType == fl, onClick = { fuelType = fl }, label = { Text(fl) })
                }
              }
            }
            2 -> {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, trust.line),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("${NigeriaLocale.FLAG_EMOJI} Country", style = MaterialTheme.typography.bodyMedium)
                  Text("Nigeria (FRSC & VIO Roadworthiness)", style = MaterialTheme.typography.labelLarge, color = trust.verified)
                }
              }

              OutlinedButton(
                onClick = {
                  val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                  if (granted) {
                    scope.launch {
                      LocationLocaleHelper.detectNigerianCity(context)?.let { loc ->
                        city = loc.city
                        lat = loc.latitude
                        lng = loc.longitude
                      }
                    }
                  } else {
                    locationPermLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                  }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_car_gps_button"),
              ) {
                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Auto-Detect Nigerian City via GPS")
              }

              Text("Select Nigerian Hub City", style = MaterialTheme.typography.titleSmall)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(NigeriaLocale.HUB_CITIES) { hub ->
                  FilterChip(
                    selected = city == hub.name,
                    onClick = {
                      city = hub.name
                      lat = hub.latitude
                      lng = hub.longitude
                    },
                    label = { Text(hub.name) },
                  )
                }
              }

              OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Listing Description & Pickup Area (min 10 chars)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("add_car_description_input"),
              )
            }
            3 -> {
              Text("Add Vehicle Photos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
              Text("Upload clear exterior and interior shots using CameraX or Photo Picker.", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = { showCamera = true },
                  modifier = Modifier.weight(1f).height(48.dp),
                ) {
                  Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("CameraX")
                }
                OutlinedButton(
                  onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                  },
                  modifier = Modifier.weight(1f).height(48.dp),
                ) {
                  Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Photo Picker")
                }
              }
              if (photoRefs.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  items(photoRefs) { uri ->
                    CarIllustration(
                      photoRef = uri,
                      category = category,
                      contentDescription = "Uploaded vehicle photo",
                      modifier = Modifier.size(120.dp).clip(RoundedCornerShape(14.dp)),
                    )
                  }
                }
              }
            }
            4 -> {
              val ngnPrice = dailyPriceText.toDoubleOrNull() ?: 0.0
              OutlinedTextField(
                value = dailyPriceText,
                onValueChange = { dailyPriceText = it.filter(Char::isDigit).take(7) },
                label = { Text("Daily Price (NGN ₦ · 5,000 – 5,000,000)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("add_car_price_input"),
              )
              if (ngnPrice in 5000.0..5000000.0) {
                Text(
                  text = "Renter sees ${NigeriaLocale.formatNaira(ngnPrice)}/day · Your net payout (88%): ${NigeriaLocale.formatNaira(ngnPrice * 0.88)}/day",
                  style = MaterialTheme.typography.bodySmall,
                  color = trust.verified,
                )
              } else {
                Text(
                  text = "Enter a daily rate between ₦5,000 and ₦5,000,000.",
                  style = MaterialTheme.typography.bodySmall,
                  color = trust.alert,
                )
              }

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Instant Book", style = MaterialTheme.typography.titleSmall)
                  Text("Allow KYC-verified Nigerians to book immediately", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
                }
                Switch(checked = instantBook, onCheckedChange = { instantBook = it })
              }

              Surface(
                shape = RoundedCornerShape(16.dp),
                color = trust.verifiedContainer,
                border = BorderStroke(1.dp, trust.verified.copy(alpha = 0.4f)),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Checkbox(checked = frscCompliant, onCheckedChange = { frscCompliant = it })
                  Column(modifier = Modifier.weight(1f)) {
                    Text("FRSC & VIO Roadworthiness Pledge", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                      "I confirm valid Nigerian insurance, FRSC/VIO roadworthiness papers, and NGN escrow handover compliance.",
                      style = MaterialTheme.typography.bodySmall,
                      color = trust.fg2,
                    )
                  }
                }
              }
            }
          }
        }

        val priceVal = dailyPriceText.toDoubleOrNull() ?: 0.0
        Button(
          onClick = {
            if (step < 4) {
              step++
            } else {
              onPublish(
                NewVehicleDraft(
                  make = make,
                  model = model,
                  year = yearText.toIntOrNull() ?: 2024,
                  category = category,
                  transmission = transmission,
                  seats = seatsText.toIntOrNull() ?: 5,
                  fuelType = fuelType,
                  dailyPriceNgn = priceVal,
                  city = city,
                  latitude = lat,
                  longitude = lng,
                  description = description,
                  features = listOf("FRSC & VIO Checked", "Escrow Protected", transmission, "AC Cooling"),
                  photoRefs = photoRefs.ifEmpty { listOf("car_range_rover") },
                  instantBook = instantBook,
                )
              )
            }
          },
          enabled = when (step) {
            1 -> make.isNotBlank() && model.isNotBlank()
            2 -> city.isNotBlank() && description.trim().length >= 10
            3 -> true
            else -> priceVal in 5000.0..5000000.0 && frscCompliant && !isBusy
          },
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("add_car_next_publish_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Text(if (step < 4) "Next Step" else "Publish Verified Listing")
        }
      }
    }
  }

  if (showCamera) {
    CameraXCaptureModal(
      title = "Capture Vehicle Photo",
      instruction = "Frame exterior or interior clearly",
      useFrontCamera = false,
      filePrefix = "car_photo",
      onCaptured = { uri ->
        photoRefs = (photoRefs + uri).take(6)
        showCamera = false
      },
      onDismiss = { showCamera = false },
    )
  }
}
