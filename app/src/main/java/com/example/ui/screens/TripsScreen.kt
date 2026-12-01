package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BookingRecord
import com.example.data.model.KycStatus
import com.example.data.model.NigeriaLocale
import com.example.data.model.ReviewSummary
import com.example.data.model.UserReview
import com.example.data.model.computeReviewSummary
import com.example.ui.components.CarIllustration
import com.example.ui.components.RatingReviewDialog
import com.example.ui.components.ReportIncidentSheet
import com.example.ui.components.UserReviewsSheet
import com.example.ui.components.VerificationRequiredBanner
import com.example.ui.theme.LocalVeloTrustColors

@Composable
fun TripsScreen(
  bookings: List<BookingRecord>,
  reviews: List<UserReview>,
  currentUserId: String,
  isVerified: Boolean,
  kycStatus: KycStatus = if (isVerified) KycStatus.VERIFIED else KycStatus.UNVERIFIED,
  kycRejectionReason: String? = null,
  isBusy: Boolean,
  onVerifyNow: () -> Unit,
  onRequireVerification: (String) -> Unit,
  onOpenChat: (BookingRecord) -> Unit,
  onConfirmHandover: (BookingRecord, String, (Boolean) -> Unit) -> Unit,
  onCancelBooking: (BookingRecord) -> Unit,
  onSubmitReport: (targetUserId: String, bookingId: String?, category: String, description: String) -> Unit,
  onSubmitReview: (BookingRecord, Int, String, () -> Unit) -> Unit,
) {
  val trust = LocalVeloTrustColors.current
  var selectedTab by remember { mutableIntStateOf(0) }
  var handoverTarget by remember { mutableStateOf<BookingRecord?>(null) }
  var receiptTarget by remember { mutableStateOf<BookingRecord?>(null) }
  var reportTarget by remember { mutableStateOf<BookingRecord?>(null) }
  var reviewTarget by remember { mutableStateOf<BookingRecord?>(null) }
  var reviewsSheetTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

  val myTrips = remember(bookings, currentUserId) {
    bookings.filter { it.renterId == currentUserId || it.ownerId == currentUserId }
  }
  val activeTrips = remember(myTrips) {
    myTrips.filter { it.status in listOf("pending", "confirmed", "active") }
  }
  val historyTrips = remember(myTrips) {
    myTrips.filter { it.status in listOf("completed", "cancelled") }
  }
  val visibleTrips = if (selectedTab == 0) activeTrips else historyTrips

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Your Trips", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Text(
          "Contactless lockboxes, Nigerian Naira escrow protection & handover verification.",
          style = MaterialTheme.typography.bodySmall,
          color = trust.fg3,
        )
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

    // HTML z1 Segmented Pill Toggle
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, trust.line),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          listOf(
            0 to "Active & Upcoming (${activeTrips.size})",
            1 to "Trip History (${historyTrips.size})",
          ).forEach { (idx, label) ->
            val active = selectedTab == idx
            Surface(
              modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { selectedTab = idx }
                .testTag(if (idx == 0) "trips_tab_active" else "trips_tab_past"),
              shape = RoundedCornerShape(12.dp),
              color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                  color = if (active) MaterialTheme.colorScheme.onPrimary else trust.fg2,
                )
              }
            }
          }
        }
      }
    }

    if (visibleTrips.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(38.dp))
            Text("No trips here yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
              if (isVerified) "Reserve a verified vehicle in Explore or Search to view your escrow trip pass."
              else "Verify your Nigerian driver's license first to reserve vehicles and unlock contactless keys.",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
            )
          }
        }
      }
    } else {
      items(visibleTrips, key = { it.id }) { booking ->
        val isRenter = booking.renterId == currentUserId
        val counterpartId = if (isRenter) booking.ownerId else booking.renterId
        val counterpartName = if (isRenter) booking.ownerName else booking.renterName
        val myReview = reviews.firstOrNull { it.bookingId == booking.id && it.reviewerId == currentUserId }
        val counterpartSummary = remember(reviews, counterpartId) {
          computeReviewSummary(reviews.filter { it.targetUserId == counterpartId })
        }
        TripBookingCard(
          booking = booking,
          currentUserId = currentUserId,
          isVerified = isVerified,
          myReview = myReview,
          counterpartSummary = counterpartSummary,
          onOpenChat = {
            if (!isVerified) onRequireVerification("messaging other users")
            else onOpenChat(booking)
          },
          onVerifyHandover = { handoverTarget = booking },
          onShowReceipt = { receiptTarget = booking },
          onCancel = { onCancelBooking(booking) },
          onReport = {
            if (!isVerified) onRequireVerification("reporting an incident")
            else reportTarget = booking
          },
          onLeaveReview = {
            if (!isVerified) onRequireVerification("rating completed trips")
            else reviewTarget = booking
          },
          onViewCounterpartReviews = {
            reviewsSheetTarget = counterpartId to counterpartName
          },
        )
      }
    }
  }

  handoverTarget?.let { target ->
    EscrowHandoverModal(
      booking = target,
      isVerified = isVerified,
      onDismiss = { handoverTarget = null },
      onConfirm = { pin ->
        onConfirmHandover(target, pin) {
          handoverTarget = null
        }
      },
    )
  }

  receiptTarget?.let { receipt ->
    EscrowReceiptDialog(
      booking = receipt,
      onDismiss = { receiptTarget = null },
    )
  }

  reportTarget?.let { target ->
    val counterpartyName = if (target.renterId == currentUserId) target.ownerName else target.renterName
    val counterpartyId = if (target.renterId == currentUserId) target.ownerId else target.renterId
    ReportIncidentSheet(
      targetName = counterpartyName,
      onSubmit = { cat, desc ->
        onSubmitReport(counterpartyId, target.id, cat, desc)
        reportTarget = null
      },
      onDismiss = { reportTarget = null },
    )
  }

  reviewTarget?.let { target ->
    val isRenter = target.renterId == currentUserId
    val counterpartName = if (isRenter) target.ownerName else target.renterName
    val roleLabel = if (isRenter) "Host" else "Renter"
    RatingReviewDialog(
      targetName = counterpartName,
      vehicleTitle = target.vehicleTitle,
      counterpartRoleLabel = roleLabel,
      isBusy = isBusy,
      onSubmit = { rating, comment ->
        onSubmitReview(target, rating, comment) {
          reviewTarget = null
        }
      },
      onDismiss = { reviewTarget = null },
    )
  }

  reviewsSheetTarget?.let { (uid, name) ->
    val received = remember(reviews, uid) { reviews.filter { it.targetUserId == uid } }
    UserReviewsSheet(
      title = "$name's Verified Reviews",
      reviews = received,
      onDismiss = { reviewsSheetTarget = null },
    )
  }
}

@Composable
private fun TripBookingCard(
  booking: BookingRecord,
  currentUserId: String,
  isVerified: Boolean,
  myReview: UserReview?,
  counterpartSummary: ReviewSummary,
  onOpenChat: () -> Unit,
  onVerifyHandover: () -> Unit,
  onShowReceipt: () -> Unit,
  onCancel: () -> Unit,
  onReport: () -> Unit,
  onLeaveReview: () -> Unit,
  onViewCounterpartReviews: () -> Unit,
) {
  val trust = LocalVeloTrustColors.current
  val isRenter = booking.renterId == currentUserId
  val counterpartName = if (isRenter) booking.ownerName else booking.renterName
  val alreadyConfirmed = if (isRenter) booking.renterVerified else booking.ownerVerified
  val signedCount = listOf(booking.renterVerified, booking.ownerVerified).count { it }
  val shortId = booking.id.take(6).uppercase().ifBlank { "TRIP" }

  val (statusBg, statusFg, statusLabel) = when (booking.paymentStatus) {
    "released" -> Triple(trust.verifiedContainer, trust.verified, "Escrow Released")
    "refunded" -> Triple(trust.alertContainer, trust.alert, "Refunded")
    else -> Triple(trust.escrowContainer, trust.escrow, booking.status.replaceFirstChar { it.uppercase() })
  }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, trust.line),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      // Card Header: #shortId monospace + status pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "#$shortId",
          style = MaterialTheme.typography.labelMedium,
          fontFamily = FontFamily.Monospace,
          color = trust.fg3,
        )
        Surface(shape = RoundedCornerShape(50), color = statusBg) {
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall,
            color = statusFg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      // 64.dp Thumbnail + Vehicle + City + Dates + Naira Total
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        CarIllustration(
          photoRef = booking.vehiclePhotoRef,
          category = booking.vehicleCategory,
          contentDescription = booking.vehicleTitle,
          modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(booking.vehicleTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "${booking.vehicleCity}, Nigeria · ${booking.totalDays}d",
            style = MaterialTheme.typography.bodySmall,
            color = trust.fg3,
          )
          Text(
            "${booking.startDateIso} → ${booking.endDateIso}",
            style = MaterialTheme.typography.labelSmall,
            color = trust.fg2,
          )
        }
        Text(
          text = NigeriaLocale.formatNaira(booking.totalAmountNgn),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      // Contactless Lockbox & Handover PIN when verified
      if (isVerified && booking.status in listOf("confirmed", "active")) {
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Default.Key, contentDescription = null, tint = trust.escrow, modifier = Modifier.size(18.dp))
              Column {
                Text("Lockbox Unlock: ${booking.unlockCode}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("6-Digit Release PIN: ${booking.releasePin}", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
              }
            }
            if (alreadyConfirmed) {
              Icon(Icons.Default.CheckCircle, contentDescription = "Handover confirmed", tint = trust.verified)
            }
          }
        }
      }

      // Escrow Handover Card (0/2 or 1/2 Signed, or Handover Verified & Payment Released)
      if (booking.paymentStatus == "released") {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = trust.verifiedContainer,
          border = BorderStroke(1.dp, trust.verified.copy(alpha = 0.4f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, tint = trust.verified, modifier = Modifier.size(18.dp))
              Text("Handover Verified & Payment Released", style = MaterialTheme.typography.labelLarge, color = trust.verified)
            }
            TextButton(onClick = onShowReceipt) {
              Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(4.dp))
              Text("Receipt")
            }
          }
        }
      } else if (booking.status in listOf("confirmed", "active")) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Escrow Handover", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Surface(shape = RoundedCornerShape(50), color = trust.escrowContainer) {
                Text(
                  text = "$signedCount/2 Signed",
                  style = MaterialTheme.typography.labelSmall,
                  color = trust.escrow,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
              }
            }
            if (!alreadyConfirmed) {
              Button(
                onClick = onVerifyHandover,
                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("trip_verify_handover_button_${booking.id}"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isRenter) "Verify Car Received & Release Payment" else "Confirm Host Handover & Sign Off")
              }
            } else {
              Text(
                "You signed off. Waiting for counterparty PIN confirmation to release escrow.",
                style = MaterialTheme.typography.bodySmall,
                color = trust.fg3,
              )
            }
          }
        }
      }

      HorizontalDivider(color = trust.line)

      // Host / Renter row + Actions
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onViewCounterpartReviews)
            .padding(vertical = 4.dp),
        ) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center,
          ) {
            Text(counterpartName.firstOrNull()?.uppercase() ?: "M", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          }
          Column {
            Text(
              text = if (isRenter) "Host: $counterpartName" else "Renter: $counterpartName",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg2,
            )
            Text(
              text = if (counterpartSummary.reviewCount > 0) {
                "${counterpartSummary.averageRating}★ (${counterpartSummary.reviewCount} reviews) · Tap to view"
              } else {
                "Tap to view verified reviews"
              },
              style = MaterialTheme.typography.labelSmall,
              color = trust.fg3,
            )
          }
        }
        TextButton(onClick = onShowReceipt) {
          Text("Breakdown", style = MaterialTheme.typography.labelMedium)
        }
      }

      if (booking.status == "completed" && booking.paymentStatus == "released") {
        if (myReview != null) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = trust.escrowContainer,
            border = BorderStroke(1.dp, trust.escrow.copy(alpha = 0.35f)),
            modifier = Modifier.testTag("trip_reviewed_badge_${booking.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Star, contentDescription = null, tint = trust.escrow, modifier = Modifier.size(16.dp))
                Text(
                  text = "You rated ${myReview.rating}★",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = trust.escrow,
                )
              }
              Text("Verified feedback posted", style = MaterialTheme.typography.labelSmall, color = trust.fg3)
            }
          }
        } else if (booking.renterVerified && booking.ownerVerified) {
          Button(
            onClick = onLeaveReview,
            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("trip_review_button_${booking.id}"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Rate & Review $counterpartName")
          }
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onOpenChat,
          modifier = Modifier.weight(1f).height(46.dp).testTag("trip_chat_button_${booking.id}"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Trip Chat")
        }

        if (booking.status == "pending" && isRenter) {
          OutlinedButton(
            onClick = onCancel,
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text("Cancel")
          }
        } else {
          OutlinedButton(
            onClick = onReport,
            modifier = Modifier.weight(1f).height(46.dp).testTag("trip_report_button_${booking.id}"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Default.ReportProblem, contentDescription = null, tint = trust.alert, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Report Issue")
          }
        }
      }
    }
  }
}

@Composable
private fun EscrowHandoverModal(
  booking: BookingRecord,
  isVerified: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var exteriorOk by remember { mutableStateOf(false) }
  var fuelOk by remember { mutableStateOf(false) }
  var interiorOk by remember { mutableStateOf(false) }
  var enteredPin by remember { mutableStateOf("") }

  val checklistComplete = exteriorOk && fuelOk && interiorOk && enteredPin.trim().length == 6 && isVerified

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = LocalVeloTrustColors.current.escrow) },
    title = { Text("Escrow Handover Verification") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Confirm inspection and enter your 6-digit release PIN (${booking.releasePin}) to verify handover.",
          style = MaterialTheme.typography.bodySmall,
          color = LocalVeloTrustColors.current.fg3,
        )
        CheckLine("Exterior body & tires inspected", exteriorOk) { exteriorOk = it }
        CheckLine("Fuel level & roadworthiness checked", fuelOk) { fuelOk = it }
        CheckLine("Interior & odometer verified", interiorOk) { interiorOk = it }
        OutlinedTextField(
          value = enteredPin,
          onValueChange = { enteredPin = it.filter { ch -> ch.isDigit() }.take(6) },
          label = { Text("Enter 6-Digit Release PIN") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("handover_pin_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(enteredPin) },
        enabled = checklistComplete,
        modifier = Modifier.testTag("confirm_handover_pin_button"),
      ) {
        Text("Confirm & Sign Off")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun EscrowReceiptDialog(
  booking: BookingRecord,
  onDismiss: () -> Unit,
) {
  val rentalSubtotal = booking.dailyPriceNgn * booking.totalDays
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = LocalVeloTrustColors.current.verified) },
    title = { Text("Escrow Receipt (NGN)") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(booking.vehicleTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text("${booking.startDateIso} → ${booking.endDateIso} (${booking.totalDays} days)", style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
        ReceiptLine("Rental Subtotal", NigeriaLocale.formatNaira(rentalSubtotal))
        ReceiptLine("Protection (${booking.protectionPlan})", NigeriaLocale.formatNaira(booking.protectionFeeNgn))
        ReceiptLine("Platform Security Fee (12%)", NigeriaLocale.formatNaira(booking.platformFeeNgn))
        ReceiptLine("Nigeria VAT (7.5%)", NigeriaLocale.formatNaira(booking.taxesNgn))
        ReceiptLine("Refundable Deposit", NigeriaLocale.formatNaira(booking.securityDepositNgn))
        HorizontalDivider()
        ReceiptLine("Total (${booking.paymentStatus})", NigeriaLocale.formatNaira(booking.totalAmountNgn))
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Done") }
    },
  )
}

@Composable
private fun ReceiptLine(label: String, amount: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = LocalVeloTrustColors.current.fg3)
    Text(amount, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun CheckLine(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Checkbox(checked = checked, onCheckedChange = onChange)
    Text(label, style = MaterialTheme.typography.bodySmall)
  }
}
