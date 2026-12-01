package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NigeriaLocale
import com.example.data.model.PricingCalculator
import com.example.data.model.ProtectionPlan
import com.example.data.model.UserReview
import com.example.data.model.VehicleListing
import com.example.data.model.computeReviewSummary
import com.example.ui.components.CarIllustration
import com.example.ui.components.UserReviewCard
import com.example.ui.components.UserReviewsSheet
import com.example.ui.theme.LocalVeloTrustColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun VehicleDetailScreen(
  vehicle: VehicleListing,
  vehicleReviews: List<UserReview>,
  hostReviews: List<UserReview>,
  isVerified: Boolean,
  isWishlisted: Boolean,
  onToggleWishlist: () -> Unit,
  onBack: () -> Unit,
  onRequireVerification: (String) -> Unit,
  onMessageHost: () -> Unit,
  onProceedToCheckout: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val trust = LocalVeloTrustColors.current
  val photos = vehicle.photoRefs.ifEmpty { listOf("car_range_rover") }
  val pagerState = rememberPagerState(pageCount = { photos.size })
  val vehicleSummary = remember(vehicleReviews) { computeReviewSummary(vehicleReviews) }
  val hostSummary = remember(hostReviews) { computeReviewSummary(hostReviews) }
  var showHostReviewsSheet by remember { mutableStateOf(false) }
  var showAllVehicleReviewsSheet by remember { mutableStateOf(false) }

  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        ) {
          // HTML _1: 16:10 Pager with Back, Share, Save circular overlay buttons
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(16f / 10f),
          ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
              CarIllustration(
                photoRef = photos[page],
                category = vehicle.category,
                contentDescription = "${vehicle.fullTitle} photo ${page + 1}",
                modifier = Modifier.fillMaxSize(),
              )
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OverlayCircleIconButton(
                onClick = onBack,
                contentDescription = "Back",
                testTag = "detail_back_button",
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
              }

              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OverlayCircleIconButton(
                  onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(
                        Intent.EXTRA_TEXT,
                        "Check out this ${vehicle.fullTitle} in ${vehicle.city}, Nigeria for ${NigeriaLocale.formatNaira(vehicle.dailyPriceNgn)}/day on VeloDrive Nigeria.",
                      )
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share vehicle"))
                  },
                  contentDescription = "Share listing",
                  testTag = "detail_share_button",
                ) {
                  Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }

                OverlayCircleIconButton(
                  onClick = onToggleWishlist,
                  contentDescription = if (isWishlisted) "Remove from saved" else "Save vehicle",
                  testTag = "detail_wishlist_button",
                ) {
                  Icon(
                    imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    tint = if (isWishlisted) trust.alert else Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }

            Row(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              repeat(photos.size) { index ->
                Box(
                  modifier = Modifier
                    .size(if (pagerState.currentPage == index) 10.dp else 7.dp)
                    .clip(CircleShape)
                    .background(
                      if (pagerState.currentPage == index) Color.White
                      else Color.White.copy(alpha = 0.45f)
                    )
                )
              }
            }
          }

          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
          ) {
            // Category + Instant pills & Title
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  border = BorderStroke(1.dp, trust.line),
                ) {
                  Text(
                    text = vehicle.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = trust.fg2,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
                if (vehicle.instantBook) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(12.dp))
                      Text("Instant Book", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                    }
                  }
                }
              }

              Text(vehicle.fullTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Star, contentDescription = null, tint = trust.escrow, modifier = Modifier.size(15.dp))
                val vehicleRatingText = if (vehicleSummary.reviewCount > 0) {
                  "${vehicleSummary.averageRating} (${vehicleSummary.reviewCount} ${if (vehicleSummary.reviewCount == 1) "review" else "reviews"})"
                } else {
                  "New"
                }
                Text("$vehicleRatingText · ${vehicle.tripCount} trips · ${vehicle.city}, Nigeria", style = MaterialTheme.typography.bodySmall, color = trust.fg2)
              }
            }

            // HTML _1: 3-column spec tiles (Capacity, Gearbox, Power)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              DetailSpecTile(Icons.Default.Person, "Capacity", "${vehicle.seats} seats", Modifier.weight(1f))
              DetailSpecTile(Icons.Default.Settings, "Gearbox", vehicle.transmission, Modifier.weight(1f))
              DetailSpecTile(Icons.Default.LocalGasStation, "Power", vehicle.fuelType, Modifier.weight(1f))
            }

            // Host Card with Verified badge & Chat button
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, trust.line),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier = Modifier
                      .size(42.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = vehicle.ownerName.firstOrNull()?.uppercase() ?: "H",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                  }
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                      Text(vehicle.ownerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      if (vehicle.ownerVerified) {
                        Icon(Icons.Default.Verified, contentDescription = "Verified Host", tint = trust.verified, modifier = Modifier.size(15.dp))
                      }
                    }
                    Text(
                      text = if (hostSummary.reviewCount > 0) {
                        "${hostSummary.averageRating}★ Host (${hostSummary.reviewCount}) · Tap for reviews"
                      } else {
                        "Verified Host · FRSC & KYC Checked"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = trust.fg3,
                      modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showHostReviewsSheet = true }
                        .testTag("detail_view_host_reviews_button"),
                    )
                  }
                }
                OutlinedButton(
                  onClick = {
                    if (!isVerified) {
                      onRequireVerification("messaging hosts")
                    } else {
                      onMessageHost()
                    }
                  },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.testTag("detail_chat_host_button"),
                ) {
                  Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Chat")
                }
              }
            }

            // Overview
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
              Text(
                text = vehicle.description,
                style = MaterialTheme.typography.bodyMedium,
                color = trust.fg2,
              )
            }

            // 2-column Amenities Grid
            if (vehicle.features.isNotEmpty()) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Amenities & Compliance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val pairs = vehicle.features.chunked(2)
                pairs.forEach { rowItems ->
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEach { feat ->
                      Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, trust.line),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                          Icon(Icons.Default.CheckCircle, contentDescription = null, tint = trust.verified, modifier = Modifier.size(15.dp))
                          Text(feat, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                      }
                    }
                    if (rowItems.size == 1) {
                      Spacer(Modifier.weight(1f))
                    }
                  }
                }
              }
            }

            // Verified Reviews Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (vehicleReviews.isEmpty()) "Verified Reviews" else "Verified Reviews (${vehicleReviews.size})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                if (vehicleReviews.size > 3) {
                  OutlinedButton(
                    onClick = { showAllVehicleReviewsSheet = true },
                    shape = RoundedCornerShape(50),
                  ) {
                    Text("View all (${vehicleReviews.size})")
                  }
                }
              }
              if (vehicleReviews.isEmpty()) {
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, trust.line),
                ) {
                  Text(
                    text = "No verified reviews yet — reviews unlock after completed trips.",
                    style = MaterialTheme.typography.bodySmall,
                    color = trust.fg3,
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                  )
                }
              } else {
                vehicleReviews.take(3).forEach { review ->
                  UserReviewCard(review = review)
                }
              }
            }

            // Platform Verified Fleet Asset Card
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = trust.verifiedContainer,
              border = BorderStroke(1.dp, trust.verified.copy(alpha = 0.35f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Icon(Icons.Default.Security, contentDescription = null, tint = trust.verified, modifier = Modifier.size(22.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text("Platform Verified Fleet Asset", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  Text(
                    "Backed by ₦50,000,000 Nigerian liability cover, FRSC & VIO roadworthiness verification, and VeloDrive Escrow protection. Exact pickup address and lockbox unlock after booking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = trust.fg2,
                  )
                }
              }
            }
          }
        }

        // Sticky Bottom Bar matching HTML _1
        Surface(
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${NigeriaLocale.formatNaira(vehicle.dailyPriceNgn)}/day",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Free cancellation up to 24h",
                style = MaterialTheme.typography.bodySmall,
                color = trust.fg3,
              )
            }
            Button(
              onClick = {
                if (!isVerified) {
                  onRequireVerification("booking a vehicle and messaging hosts")
                } else {
                  onProceedToCheckout()
                }
              },
              modifier = Modifier.height(50.dp).testTag("detail_book_now_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              if (!isVerified) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Verify & Book")
              } else {
                Text(if (vehicle.instantBook) "Book Drive" else "Request Drive")
              }
            }
          }
        }
      }
    }
  }

  if (showHostReviewsSheet) {
    UserReviewsSheet(
      title = "${vehicle.ownerName}'s Verified Reviews",
      reviews = hostReviews,
      onDismiss = { showHostReviewsSheet = false },
    )
  }

  if (showAllVehicleReviewsSheet) {
    UserReviewsSheet(
      title = "${vehicle.fullTitle} Reviews",
      reviews = vehicleReviews,
      onDismiss = { showAllVehicleReviewsSheet = false },
    )
  }
}

@Composable
private fun OverlayCircleIconButton(
  onClick: () -> Unit,
  contentDescription: String,
  testTag: String,
  content: @Composable () -> Unit,
) {
  IconButton(
    onClick = onClick,
    modifier = Modifier
      .size(48.dp)
      .testTag(testTag),
  ) {
    Box(
      modifier = Modifier
        .size(38.dp)
        .clip(CircleShape)
        .background(Color.Black.copy(alpha = 0.58f)),
      contentAlignment = Alignment.Center,
    ) {
      content()
    }
  }
}

@Composable
private fun DetailSpecTile(
  icon: ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  val trust = LocalVeloTrustColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, trust.line),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(icon, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(16.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = trust.fg3)
      Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
fun CheckoutScreen(
  vehicle: VehicleListing,
  isBusy: Boolean,
  onBack: () -> Unit,
  onConfirmBooking: (startIso: String, endIso: String, days: Int, plan: ProtectionPlan, last4: String) -> Unit,
) {
  BackHandler(onBack = onBack)

  val trust = LocalVeloTrustColors.current
  var days by remember { mutableIntStateOf(3) }
  var selectedPlan by remember { mutableStateOf(ProtectionPlan.STANDARD) }
  var selectedLast4 by remember { mutableStateOf("4242") }
  var pickupTime by remember { mutableStateOf("10:00 AM") }
  var returnTime by remember { mutableStateOf("10:00 AM") }

  val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
  val startCal = remember { Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) } }
  val startIso = fmt.format(startCal.time)
  val endIso = remember(days) {
    val endCal = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, days) }
    fmt.format(endCal.time)
  }

  val breakdown = PricingCalculator.calculate(vehicle.dailyPriceNgn, days, selectedPlan)
  val timeSlots = listOf("08:00 AM", "10:00 AM", "12:00 PM", "03:00 PM", "06:00 PM")

  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("checkout_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          Column {
            Text("Review & Escrow Hold", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text("${vehicle.fullTitle} · ${vehicle.city}, Nigeria", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
          }
        }

        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          // Vehicle Summary Card matching HTML T1
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, trust.line),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CarIllustration(
                photoRef = vehicle.photoRefs.firstOrNull() ?: "car_range_rover",
                category = vehicle.category,
                contentDescription = vehicle.fullTitle,
                modifier = Modifier.size(68.dp).clip(RoundedCornerShape(14.dp)),
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(vehicle.fullTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${vehicle.city}, Nigeria · ${vehicle.transmission}", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
                Text("${NigeriaLocale.formatNaira(vehicle.dailyPriceNgn)}/day", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
              }
            }
          }

          // Trip Dates & Pickup / Return Times
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, trust.line),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text("Trip Dates", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  Text("$startIso → $endIso ($days ${if (days == 1) "day" else "days"})", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = { if (days > 1) days-- },
                    modifier = Modifier.size(44.dp),
                    contentPadding = PaddingValues(0.dp),
                  ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease days", modifier = Modifier.size(18.dp))
                  }
                  Text("$days d", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  OutlinedButton(
                    onClick = { if (days < 30) days++ },
                    modifier = Modifier.size(44.dp),
                    contentPadding = PaddingValues(0.dp),
                  ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase days", modifier = Modifier.size(18.dp))
                  }
                }
              }

              HorizontalDivider(color = trust.line)

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(14.dp))
                    Text("Pickup", style = MaterialTheme.typography.labelSmall, color = trust.fg3)
                  }
                  Surface(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .clickable {
                        val nextIdx = (timeSlots.indexOf(pickupTime) + 1) % timeSlots.size
                        pickupTime = timeSlots[nextIdx]
                      },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                  ) {
                    Text(pickupTime, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                  }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(14.dp))
                    Text("Return", style = MaterialTheme.typography.labelSmall, color = trust.fg3)
                  }
                  Surface(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .clickable {
                        val nextIdx = (timeSlots.indexOf(returnTime) + 1) % timeSlots.size
                        returnTime = timeSlots[nextIdx]
                      },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                  ) {
                    Text(returnTime, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                  }
                }
              }
            }
          }

          // Protection Plans
          Text("Protection Plan (NGN)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          ProtectionPlan.entries.forEach { plan ->
            val active = selectedPlan == plan
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { selectedPlan = plan }
                .testTag("protection_plan_${plan.wire}"),
              shape = RoundedCornerShape(18.dp),
              color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
              border = BorderStroke(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) MaterialTheme.colorScheme.primary else trust.line,
              ),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text("${plan.title} · ${plan.deductibleText}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  Text(plan.summary, style = MaterialTheme.typography.bodySmall, color = trust.fg3)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                  text = if (plan.dailyNgn == 0.0) "Included" else "+${NigeriaLocale.formatNaira(plan.dailyNgn)}/d",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }

          // Escrow Payment Method matching HTML T1
          Text("Escrow Payment Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
              "GPAY" to "G Pay · Instant Escrow",
              "4242" to "Visa •••• 4242",
              "8819" to "Verve / Bank Card •••• 8819",
            ).forEach { (last4, label) ->
              val selected = selectedLast4 == last4
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { selectedLast4 = last4 },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                  width = if (selected) 1.5.dp else 1.dp,
                  color = if (selected) MaterialTheme.colorScheme.primary else trust.line,
                ),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(label, style = MaterialTheme.typography.labelLarge)
                  if (selected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Selected", modifier = Modifier.size(18.dp), tint = trust.verified)
                  }
                }
              }
            }
          }

          // Escrow Vault Handover Callout
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = trust.escrowContainer,
            border = BorderStroke(1.dp, trust.escrow.copy(alpha = 0.45f)),
          ) {
            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Lock, contentDescription = null, tint = trust.escrow, modifier = Modifier.size(18.dp))
              Text(
                "Escrow Vault Handover: Your Naira funds stay locked until both you and the host verify vehicle condition with your 6-digit PIN.",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }

          // Itemized Naira Breakdown
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, trust.line),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Escrow Breakdown (NGN)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
              PriceRow(
                "Trip ($days ${if (days == 1) "day" else "days"} × ${NigeriaLocale.formatNaira(vehicle.dailyPriceNgn)})",
                NigeriaLocale.formatNaira(breakdown.rentalSubtotalNgn),
              )
              PriceRow("Protection (${selectedPlan.title})", NigeriaLocale.formatNaira(breakdown.protectionFeeNgn))
              PriceRow("Platform Security Fee (12%)", NigeriaLocale.formatNaira(breakdown.platformFeeNgn))
              PriceRow("Nigeria VAT (7.5%)", NigeriaLocale.formatNaira(breakdown.taxesNgn))
              PriceRow("Refundable Security Deposit", NigeriaLocale.formatNaira(breakdown.securityDepositNgn))
              HorizontalDivider(color = trust.line)
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total Held in Escrow", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(NigeriaLocale.formatNaira(breakdown.totalAmountNgn), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
          Button(
            onClick = { onConfirmBooking(startIso, endIso, days, selectedPlan, selectedLast4) },
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("confirm_escrow_booking_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            if (isBusy) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
              Spacer(Modifier.width(10.dp))
              Text("Securing Escrow...")
            } else {
              Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Hold ${NigeriaLocale.formatNaira(breakdown.totalAmountNgn)} in Escrow")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PriceRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = LocalVeloTrustColors.current.fg3)
    Text(value, style = MaterialTheme.typography.bodyMedium)
  }
}
