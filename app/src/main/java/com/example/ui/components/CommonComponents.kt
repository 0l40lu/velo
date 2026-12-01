package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.KycStatus
import com.example.data.model.NigeriaLocale
import com.example.data.model.PublicProfile
import com.example.data.model.ReviewSummary
import com.example.data.model.UserReview
import com.example.data.model.VehicleListing
import com.example.data.model.computeReviewSummary
import com.example.ui.theme.LocalVeloTrustColors

@Composable
fun VeloEmblem(size: Dp = 32.dp, modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(10.dp))
      .background(MaterialTheme.colorScheme.primary),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = "VD",
      color = MaterialTheme.colorScheme.onPrimary,
      fontWeight = FontWeight.ExtraBold,
      fontSize = (size.value * 0.42f).sp,
      letterSpacing = (-0.5).sp,
    )
  }
}

@Composable
fun VeloTopHeader(
  publicProfile: PublicProfile?,
  isVerified: Boolean,
  kycStatus: KycStatus = if (isVerified) KycStatus.VERIFIED else KycStatus.UNVERIFIED,
  unreadNotificationsCount: Int,
  isDarkTheme: Boolean,
  onOpenKyc: () -> Unit,
  onOpenGuide: () -> Unit,
  onToggleTheme: () -> Unit,
  onOpenNotifications: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val trust = LocalVeloTrustColors.current
  val displayName = publicProfile?.displayName?.ifBlank { "Driver" } ?: "Driver"
  val avatarUrl = publicProfile?.avatarUrl

  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.weight(1f),
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
      ) {
        if (!avatarUrl.isNullOrBlank()) {
          AsyncImage(
            model = avatarUrl,
            contentDescription = displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Text(
            text = displayName.firstOrNull()?.uppercase() ?: "V",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = displayName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onOpenKyc)
            .padding(vertical = 2.dp)
            .testTag("header_kyc_status_pill"),
        ) {
          val pillIcon = when {
            isVerified -> Icons.Default.VerifiedUser
            kycStatus == KycStatus.PENDING -> Icons.Default.Schedule
            kycStatus == KycStatus.REJECTED -> Icons.Default.ReportProblem
            else -> Icons.Outlined.Shield
          }
          val pillColor = when {
            isVerified -> trust.verified
            kycStatus == KycStatus.REJECTED -> trust.alert
            else -> trust.escrow
          }
          val pillLabel = when {
            isVerified -> "Verified driver · NG"
            kycStatus == KycStatus.PENDING -> "Pending Review"
            kycStatus == KycStatus.REJECTED -> "KYC Rejected"
            else -> "Verify ID"
          }
          Icon(
            imageVector = pillIcon,
            contentDescription = pillLabel,
            tint = pillColor,
            modifier = Modifier.size(13.dp),
          )
          Text(
            text = pillLabel,
            style = MaterialTheme.typography.labelSmall,
            color = pillColor,
            maxLines = 1,
          )
        }
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      HeaderCircleButton(
        onClick = onOpenGuide,
        contentDescription = "How VeloDrive Works",
        testTag = "header_guide_button",
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.MenuBook,
          contentDescription = null,
          tint = trust.fg2,
          modifier = Modifier.size(18.dp),
        )
      }
      HeaderCircleButton(
        onClick = onToggleTheme,
        contentDescription = if (isDarkTheme) "Switch to Crisp Light" else "Switch to Obsidian Dark",
        testTag = "header_theme_toggle_button",
      ) {
        Icon(
          imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
          contentDescription = null,
          tint = trust.fg2,
          modifier = Modifier.size(18.dp),
        )
      }
      HeaderCircleButton(
        onClick = onOpenNotifications,
        contentDescription = "Notifications",
        testTag = "header_notifications_button",
      ) {
        Box {
          Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = null,
            tint = trust.fg2,
            modifier = Modifier.size(18.dp),
          )
          if (unreadNotificationsCount > 0) {
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .size(8.dp)
                .clip(CircleShape)
                .background(trust.alert),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HeaderCircleButton(
  onClick: () -> Unit,
  contentDescription: String,
  testTag: String,
  content: @Composable () -> Unit,
) {
  IconButton(
    onClick = onClick,
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .testTag(testTag),
  ) {
    Box(
      modifier = Modifier
        .size(36.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surface)
        .border(1.dp, LocalVeloTrustColors.current.line, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      content()
    }
  }
}

@Composable
fun VehicleMarketplaceCard(
  vehicle: VehicleListing,
  isWishlisted: Boolean,
  onToggleWishlist: () -> Unit,
  onClick: () -> Unit,
  ratingSummary: ReviewSummary? = null,
) {
  val trust = LocalVeloTrustColors.current
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .clickable(onClick = onClick)
      .testTag("vehicle_card_${vehicle.id}"),
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, trust.line),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(4f / 3f),
      ) {
        CarIllustration(
          photoRef = vehicle.photoRefs.firstOrNull() ?: "car_range_rover",
          category = vehicle.category,
          contentDescription = vehicle.fullTitle,
          modifier = Modifier.fillMaxSize(),
        )

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .align(Alignment.TopCenter)
            .background(
              Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)
              )
            ),
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (vehicle.instantBook) {
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(12.dp),
                  )
                  Text(
                    text = "Instant",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                }
              }
            }
            if (vehicle.superhost) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.65f),
              ) {
                Text(
                  text = "Superhost",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
              }
            }
          }

          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .clickable(onClick = onToggleWishlist)
              .testTag("wishlist_button_${vehicle.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isWishlisted) "Remove from saved" else "Save vehicle",
                tint = if (isWishlisted) trust.alert else Color.White,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "${vehicle.make} ${vehicle.model}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${vehicle.category} · ${vehicle.year} · ${vehicle.city}",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(Modifier.width(12.dp))
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = "${NigeriaLocale.formatNaira(vehicle.dailyPriceNgn)}/day",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = trust.escrow,
                modifier = Modifier.size(13.dp),
              )
              val ratingLabel = when {
                ratingSummary != null && ratingSummary.reviewCount == 0 -> "New"
                ratingSummary != null -> "${ratingSummary.averageRating} (${ratingSummary.reviewCount})"
                else -> "${vehicle.rating}"
              }
              Text(
                text = ratingLabel,
                style = MaterialTheme.typography.labelSmall,
                color = trust.fg2,
              )
            }
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          SpecPill("${vehicle.seats} seats")
          SpecPill(vehicle.fuelType)
          SpecPill(vehicle.transmission)
        }
      }
    }
  }
}

@Composable
private fun SpecPill(text: String) {
  val trust = LocalVeloTrustColors.current
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surfaceContainer,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = trust.fg2,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun VerificationRequiredBanner(
  onVerifyNow: () -> Unit,
  kycStatus: KycStatus = KycStatus.UNVERIFIED,
  rejectionReason: String? = null,
  modifier: Modifier = Modifier,
) {
  val trust = LocalVeloTrustColors.current
  val isPending = kycStatus == KycStatus.PENDING
  val isRejected = kycStatus == KycStatus.REJECTED
  val iconBg = when {
    isPending -> trust.escrowContainer
    isRejected -> trust.alertContainer
    else -> trust.verifiedContainer
  }
  val iconTint = when {
    isPending -> trust.escrow
    isRejected -> trust.alert
    else -> trust.verified
  }
  val icon = when {
    isPending -> Icons.Default.Schedule
    isRejected -> Icons.Default.ReportProblem
    else -> Icons.Default.VerifiedUser
  }
  val title = when {
    isPending -> "KYC Pending Manual Review"
    isRejected -> "KYC Verification Rejected"
    else -> "Unlock instant booking"
  }
  val subtitle = when {
    isPending -> "Our safety team is reviewing your documents. Messaging, booking, and hosting unlock upon approval."
    isRejected -> "${rejectionReason?.takeIf { it.isNotBlank() } ?: "Please review your ID photos and details."} Tap to fix & resubmit KYC."
    else -> "Verify your Nigerian driver ID in 1 minute to book, message & host cars."
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .then(if (!isPending) Modifier.clickable(onClick = onVerifyNow) else Modifier)
      .testTag("banner_verify_now_button"),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, if (isRejected) trust.alert.copy(alpha = 0.55f) else trust.lineStrong),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = trust.fg3,
        )
      }
      if (!isPending) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = if (isRejected) "Fix & resubmit KYC" else "Start KYC verification",
          tint = trust.fg2,
        )
      }
    }
  }
}

@Composable
fun VerificationRequiredDialog(
  attemptedAction: String,
  kycStatus: KycStatus = KycStatus.UNVERIFIED,
  rejectionReason: String? = null,
  onStartKyc: () -> Unit,
  onDismiss: () -> Unit,
) {
  val trust = LocalVeloTrustColors.current
  val isPending = kycStatus == KycStatus.PENDING
  val isRejected = kycStatus == KycStatus.REJECTED

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = when {
          isPending -> Icons.Default.Schedule
          isRejected -> Icons.Default.ReportProblem
          else -> Icons.Default.VerifiedUser
        },
        contentDescription = null,
        tint = if (isRejected) trust.alert else trust.escrow,
        modifier = Modifier.size(36.dp),
      )
    },
    title = {
      Text(
        when {
          isPending -> "Pending Admin Review"
          isRejected -> "KYC Resubmission Needed"
          else -> "Verification Required"
        },
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Text(
        text = when {
          isPending -> "Your FRSC driver's license and live selfie are under manual safety review. $attemptedAction unlocks automatically once an admin approves your account."
          isRejected -> "Your previous KYC submission was rejected${rejectionReason?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""}. Fix and resubmit your Nigerian KYC to unlock $attemptedAction."
          else -> "To prevent scams on VeloDrive Nigeria, $attemptedAction is locked until you verify your Nigerian driver's license and live selfie."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      if (isPending) {
        Button(
          onClick = onDismiss,
          modifier = Modifier.testTag("dialog_pending_done_button"),
        ) {
          Text("Done")
        }
      } else {
        Button(
          onClick = onStartKyc,
          modifier = Modifier.testTag("dialog_start_kyc_button"),
        ) {
          Text(if (isRejected) "Fix & Resubmit KYC" else "Verify Identity Now")
        }
      }
    },
    dismissButton = {
      if (!isPending) {
        TextButton(onClick = onDismiss) {
          Text("Later")
        }
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowVeloDriveWorksSheet(onDismiss: () -> Unit) {
  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf("Renters", "Owners", "Escrow", "Anti-Scam")

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("How VeloDrive Nigeria Works", style = MaterialTheme.typography.headlineSmall)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Close guide")
        }
      }

      TabRow(selectedTabIndex = selectedTab) {
        tabs.forEachIndexed { idx, label ->
          Tab(
            selected = selectedTab == idx,
            onClick = { selectedTab = idx },
            text = { Text(label, maxLines = 1) },
          )
        }
      }

      val bullets = when (selectedTab) {
        0 -> listOf(
          "1. Complete 3-step Nigerian KYC" to "Verify your FRSC driver's license & biometric selfie once to unlock bookings and chat.",
          "2. Reserve & Lock NGN Escrow" to "Choose your protection tier (Minimum, Standard, Premier). Funds stay in VeloDrive Escrow.",
          "3. Contactless Key Handover" to "Unlock keys with your pickup code and confirm handover with your 6-digit PIN.",
        )
        1 -> listOf(
          "1. Verified Nigerian Host Onboarding" to "Only KYC-verified members with FRSC/VIO compliant vehicles can publish listings.",
          "2. Full Control & Naira Pricing" to "Set daily rates in NGN (₦) and toggle Instant Book or availability anytime.",
          "3. Direct 88% Host Payouts" to "Payouts release automatically once both renter and owner sign off the handover checklist.",
        )
        2 -> listOf(
          "1. Escrow Hold on Booking" to "Rental + 12% platform fee + 7.5% Nigeria VAT + ₦150,000 refundable deposit are held safely.",
          "2. Mutual Inspection" to "Both parties verify exterior, interior, and fuel level before entering the 6-digit PIN.",
          "3. Instant Release" to "Once dual-verified, escrow releases host payout and marks the trip complete.",
        )
        else -> listOf(
          "Strict Verification Lock" to "Unverified accounts cannot message users, book vehicles, or publish listings.",
          "One-Person = One-Account" to "Nigerian driver's licenses are SHA-256 hashed so duplicate scam accounts cannot reopen.",
          "Off-Platform Scam Blocking" to "Chat masks phone numbers, emails, links, and OPay/PalmPay/Kuda/WhatsApp bank transfer requests.",
        )
      }

      bullets.forEach { (title, desc) ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportIncidentSheet(
  targetName: String,
  onSubmit: (category: String, description: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val categories = listOf("Off-platform Payment Attempt", "Fake Listing / Bait", "Safety Concern", "Vehicle Damage")
  var selectedCategory by remember { mutableStateOf(categories.first()) }
  var details by remember { mutableStateOf("") }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Security, contentDescription = null, tint = LocalVeloTrustColors.current.alert)
        Text("Report Member or Incident", style = MaterialTheme.typography.headlineSmall)
      }
      Text(
        "Reporting interaction with $targetName. Keep all Naira payments inside VeloDrive Escrow.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      HorizontalDivider()
      categories.forEach { cat ->
        FilterChip(
          selected = selectedCategory == cat,
          onClick = { selectedCategory = cat },
          label = { Text(cat) },
        )
      }
      OutlinedTextField(
        value = details,
        onValueChange = { details = it },
        label = { Text("Describe what happened (min 10 chars)") },
        minLines = 3,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth().testTag("report_details_input"),
      )
      Button(
        onClick = { onSubmit(selectedCategory, details) },
        enabled = details.trim().length >= 10,
        colors = ButtonDefaults.buttonColors(containerColor = LocalVeloTrustColors.current.alert),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_report_button"),
      ) {
        Text("Submit Safety Report")
      }
    }
  }
}

@Composable
fun RatingReviewDialog(
  targetName: String,
  vehicleTitle: String,
  counterpartRoleLabel: String,
  isBusy: Boolean,
  onSubmit: (rating: Int, comment: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val trust = LocalVeloTrustColors.current
  var rating by remember { mutableIntStateOf(5) }
  var comment by remember { mutableStateOf("") }
  val trimmedLen = comment.trim().length

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Default.VerifiedUser,
        contentDescription = null,
        tint = trust.verified,
        modifier = Modifier.size(32.dp),
      )
    },
    title = {
      Text("Rate & Review $targetName", style = MaterialTheme.typography.titleLarge)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Verified feedback for $counterpartRoleLabel on $vehicleTitle. Only KYC-verified members from completed escrow trips can post one immutable review.",
          style = MaterialTheme.typography.bodySmall,
          color = trust.fg3,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          (1..5).forEach { star ->
            IconButton(
              onClick = { rating = star },
              modifier = Modifier
                .size(48.dp)
                .testTag("review_star_$star"),
            ) {
              Icon(
                imageVector = if (star <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                contentDescription = "Rate $star stars",
                tint = if (star <= rating) trust.escrow else trust.fg3,
                modifier = Modifier.size(30.dp),
              )
            }
          }
        }
        OutlinedTextField(
          value = comment,
          onValueChange = { if (it.length <= 600) comment = it },
          label = { Text("Share trip experience (5–600 chars)") },
          minLines = 3,
          maxLines = 5,
          supportingText = {
            Text(
              "No phone numbers, links, or off-platform payment handles · $trimmedLen/600",
              style = MaterialTheme.typography.labelSmall,
            )
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("review_comment_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(rating, comment) },
        enabled = !isBusy && trimmedLen in 5..600,
        modifier = Modifier.testTag("submit_review_button"),
      ) {
        Text(if (isBusy) "Publishing..." else "Submit Review")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) {
        Text("Cancel")
      }
    },
  )
}

@Composable
fun UserReviewCard(
  review: UserReview,
  modifier: Modifier = Modifier,
) {
  val trust = LocalVeloTrustColors.current
  val roleBadge = if (review.reviewerRole == "owner") "Owner" else "Renter"
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, trust.line),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = review.reviewerName.firstOrNull()?.uppercase() ?: "V",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = review.reviewerName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainer,
              ) {
                Text(
                  text = roleBadge,
                  style = MaterialTheme.typography.labelSmall,
                  color = trust.fg2,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
            Text(
              text = "${review.vehicleTitle} · Verified Trip",
              style = MaterialTheme.typography.labelSmall,
              color = trust.fg3,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = trust.escrowContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Star,
              contentDescription = null,
              tint = trust.escrow,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = "${review.rating}.0",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = trust.escrow,
            )
          }
        }
      }
      Text(
        text = review.comment,
        style = MaterialTheme.typography.bodySmall,
        color = trust.fg2,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserReviewsSheet(
  title: String,
  reviews: List<UserReview>,
  onDismiss: () -> Unit,
) {
  val trust = LocalVeloTrustColors.current
  val summary = remember(reviews) { computeReviewSummary(reviews) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(title, style = MaterialTheme.typography.headlineSmall)
          Text(
            text = if (summary.reviewCount == 0) {
              "No completed trip reviews yet"
            } else {
              "${summary.averageRating}★ average across ${summary.reviewCount} verified ${if (summary.reviewCount == 1) "review" else "reviews"}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = trust.fg3,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Close reviews")
        }
      }
      HorizontalDivider(color = trust.line)
      if (reviews.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
          Text(
            text = "Reviews only appear after verified members complete an escrow-protected rental.",
            style = MaterialTheme.typography.bodySmall,
            color = trust.fg3,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.height(340.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(reviews, key = { it.id }) { review ->
            UserReviewCard(review = review)
          }
        }
      }
    }
  }
}

