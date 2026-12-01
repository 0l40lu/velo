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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppThemeMode
import com.example.data.model.KycStatus
import com.example.data.model.NigeriaLocale
import com.example.data.model.NotificationItem
import com.example.data.model.PrivateProfile
import com.example.data.model.PublicProfile
import com.example.data.model.UserReview
import com.example.data.model.UserRole
import com.example.data.model.computeReviewSummary
import com.example.ui.components.UserReviewCard
import com.example.ui.theme.LocalVeloTrustColors

@Composable
fun ProfileScreen(
  publicProfile: PublicProfile?,
  privateProfile: PrivateProfile?,
  receivedReviews: List<UserReview>,
  activeRole: UserRole,
  detectedCity: String,
  themeMode: AppThemeMode,
  unreadNotifications: Int,
  isEmailVerified: Boolean,
  onResendVerificationEmail: () -> Unit,
  onRefreshVerificationStatus: () -> Unit,
  onStartKyc: () -> Unit,
  onSwitchRole: (UserRole) -> Unit,
  onSelectTheme: (AppThemeMode) -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenGuide: () -> Unit,
  onSignOut: () -> Unit,
) {
  val trust = LocalVeloTrustColors.current
  val kycStatus = publicProfile?.kycStatusEnum ?: KycStatus.UNVERIFIED
  val rejectionReason = publicProfile?.kycRejectionReason
  val isVerified = publicProfile?.verified == true
  val displayName = publicProfile?.displayName?.ifBlank { "VeloDrive Member" } ?: "VeloDrive Member"
  val email = privateProfile?.email.orEmpty()
  val reviewSummary = remember(receivedReviews) { computeReviewSummary(receivedReviews) }
  val totalTrips = publicProfile?.totalTrips ?: 0L

  var biometricLock by remember { mutableStateOf(true) }
  var tripAlerts by remember { mutableStateOf(true) }
  var showRoadsideDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // HTML qf Profile Header Card with Avatar + Verified dot + Stats + Renter/Owner segmented toggle
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, trust.line),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(modifier = Modifier.size(58.dp)) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
              ) {
                val avatar = publicProfile?.avatarUrl
                if (!avatar.isNullOrBlank()) {
                  AsyncImage(
                    model = avatar,
                    contentDescription = displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  Text(
                    text = displayName.firstOrNull()?.uppercase() ?: "V",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                }
              }
              Box(
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .size(16.dp)
                  .clip(CircleShape)
                  .background(if (isVerified) trust.verified else trust.escrow),
              )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              if (email.isNotBlank()) {
                Text(email, style = MaterialTheme.typography.bodySmall, color = trust.fg3)
              }
              val ratingText = if (reviewSummary.reviewCount > 0) {
                "${reviewSummary.averageRating}★ (${reviewSummary.reviewCount})"
              } else {
                "No reviews yet"
              }
              Text(
                text = "$ratingText · $totalTrips trips · $detectedCity, Nigeria",
                style = MaterialTheme.typography.labelMedium,
                color = trust.fg2,
              )
            }
          }

          // Renter / Owner Segmented Toggle
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, trust.line),
          ) {
            Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              UserRole.entries.forEach { role ->
                val active = activeRole == role
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSwitchRole(role) }
                    .testTag("profile_role_${role.wire}"),
                  shape = RoundedCornerShape(10.dp),
                  color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = "${role.label} Mode",
                      style = MaterialTheme.typography.labelLarge,
                      color = if (active) MaterialTheme.colorScheme.onPrimary else trust.fg2,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // HTML C1 KYC Status Card + 4 Nigerian Perks
    item {
      val cardBg = when {
        isVerified -> trust.verifiedContainer
        kycStatus == KycStatus.REJECTED -> trust.alertContainer
        else -> trust.escrowContainer
      }
      val cardAccent = when {
        isVerified -> trust.verified
        kycStatus == KycStatus.REJECTED -> trust.alert
        else -> trust.escrow
      }
      val cardIcon = when {
        isVerified -> Icons.Default.VerifiedUser
        kycStatus == KycStatus.PENDING -> Icons.Default.Schedule
        kycStatus == KycStatus.REJECTED -> Icons.Default.ReportProblem
        else -> Icons.Default.Lock
      }
      val cardTitle = when {
        isVerified -> "FRSC Identity Verified · NG"
        kycStatus == KycStatus.PENDING -> "KYC Pending Admin Review"
        kycStatus == KycStatus.REJECTED -> "KYC Verification Rejected"
        else -> "Unverified Account (Restricted)"
      }
      val cardSubtitle = when {
        isVerified -> "Messaging, bookings, escrow handover & Nigerian hosting are unlocked."
        kycStatus == KycStatus.PENDING -> "Your FRSC driver's license & live selfie are queued for manual safety review. Features unlock upon admin approval."
        kycStatus == KycStatus.REJECTED -> rejectionReason?.takeIf { it.isNotBlank() } ?: "Documents did not pass manual review. Please fix & resubmit clear FRSC photos."
        else -> "Verify your Nigerian driver's license & selfie to message users, book, or list cars."
      }

      Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardAccent.copy(alpha = 0.45f)),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
              imageVector = cardIcon,
              contentDescription = null,
              tint = cardAccent,
              modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = cardTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = cardSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = trust.fg2,
              )
            }
          }

          val perks = listOf(
            "₦50M liability cover on every trip",
            "Instant digital key & lockbox unlock",
            "Escrow scam protection in NGN (₦)",
            "Verified Nigerian host & renter perks",
          )
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            perks.forEach { perk ->
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                  Icons.Default.CheckCircle,
                  contentDescription = null,
                  tint = if (isVerified) trust.verified else trust.fg3,
                  modifier = Modifier.size(15.dp),
                )
                Text(perk, style = MaterialTheme.typography.bodySmall)
              }
            }
          }

          if (!isEmailVerified) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, trust.escrow.copy(alpha = 0.5f)),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(Icons.Default.Email, contentDescription = null, tint = trust.escrow, modifier = Modifier.size(18.dp))
                  Text(
                    "Email Verification Pending",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                Text(
                  "Click the verification link sent to your email address before completing KYC.",
                  style = MaterialTheme.typography.bodySmall,
                  color = trust.fg2,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = onResendVerificationEmail,
                    modifier = Modifier.weight(1f).testTag("profile_resend_email_button"),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("Resend Email")
                  }
                  Button(
                    onClick = onRefreshVerificationStatus,
                    modifier = Modifier.weight(1f).testTag("profile_refresh_email_button"),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("I've Verified")
                  }
                }
              }
            }
          }

          if (!isVerified && kycStatus != KycStatus.PENDING) {
            Button(
              onClick = onStartKyc,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_verify_kyc_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text(if (kycStatus == KycStatus.REJECTED) "Fix & Resubmit KYC" else "Complete 3-Step KYC Verification")
            }
          }
        }
      }
    }

    // Settings Card including Locked Country & Currency Row
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, trust.line),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Account Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

          // Locked non-editable Country & Currency Row
          Row(
            modifier = Modifier.fillMaxWidth().testTag("profile_country_locked_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Country & currency", style = MaterialTheme.typography.titleSmall)
              Text(
                "${NigeriaLocale.FLAG_EMOJI} Nigeria · NGN (₦) · fixed to your account",
                style = MaterialTheme.typography.bodySmall,
                color = trust.fg3,
              )
            }
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainer) {
              Text("Locked", style = MaterialTheme.typography.labelSmall, color = trust.fg2, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
            }
          }

          HorizontalDivider(color = trust.line)

          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Biometric Handover Guard", style = MaterialTheme.typography.titleSmall)
              Text("Require device verification before PIN signoff", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
            }
            Switch(checked = biometricLock, onCheckedChange = { biometricLock = it })
          }

          HorizontalDivider(color = trust.line)

          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Default.Notifications, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Trip & Escrow Alerts", style = MaterialTheme.typography.titleSmall)
              Text(if (unreadNotifications > 0) "$unreadNotifications unread notifications" else "Instant booking & handover updates", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
            }
            Switch(checked = tripAlerts, onCheckedChange = { tripAlerts = it })
          }

          HorizontalDivider(color = trust.line)

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable(onClick = onOpenNotifications)
              .testTag("profile_notifications_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(Icons.Default.CreditCard, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Escrow Methods & Activity", style = MaterialTheme.typography.titleSmall)
              Text("G Pay · Visa •••• 4242 · Verve •••• 8819", style = MaterialTheme.typography.bodySmall, color = trust.fg3)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = trust.fg3)
          }
        }
      }
    }

    // Theme Appearance Card
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, trust.line),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Default.DarkMode, contentDescription = null, tint = trust.fg2)
            Text("Theme Appearance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = themeMode == mode,
                onClick = { onSelectTheme(mode) },
                label = { Text(mode.label) },
                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}"),
              )
            }
          }
        }
      }
    }

    // Support Card
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, trust.line),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Support & Safety", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

          SupportRow(
            icon = Icons.Default.SupportAgent,
            title = "Roadside assistance & claims",
            subtitle = "24/7 Nigerian FRSC emergency & recovery support",
            onClick = { showRoadsideDialog = true },
            testTag = "profile_roadside_row",
          )

          HorizontalDivider(color = trust.line)

          SupportRow(
            icon = Icons.AutoMirrored.Filled.HelpOutline,
            title = "How VeloDrive works",
            subtitle = "Escrow Vault, Dual Handover PIN & Anti-Scam rules",
            onClick = onOpenGuide,
            testTag = "profile_guide_row",
          )
        }
      }
    }

    // Verified Reviews Received Card
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, trust.line),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Verified Reviews Received", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (reviewSummary.reviewCount > 0) {
              Text(
                text = "${reviewSummary.averageRating}★ (${reviewSummary.reviewCount})",
                style = MaterialTheme.typography.labelLarge,
                color = trust.escrow,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
          if (receivedReviews.isEmpty()) {
            Text(
              text = "No completed trip reviews yet. Feedback from verified renters and hosts will appear here after escrow release.",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
            )
          } else {
            receivedReviews.take(5).forEach { review ->
              UserReviewCard(review = review)
            }
          }
        }
      }
    }

    // Sign Out + Footer
    item {
      OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("profile_sign_out_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Sign Out")
      }
      Spacer(Modifier.height(10.dp))
      Text(
        text = "VeloDrive Nigeria • Vault Guarded",
        style = MaterialTheme.typography.labelSmall,
        color = trust.fg3,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(Modifier.height(12.dp))
    }
  }

  if (showRoadsideDialog) {
    AlertDialog(
      onDismissRequest = { showRoadsideDialog = false },
      icon = { Icon(Icons.Default.SupportAgent, contentDescription = null, tint = trust.verified) },
      title = { Text("Nigeria Roadside & Claims") },
      text = {
        Text(
          "24/7 emergency tow, mechanical assistance, and FRSC incident dispatch is included with Standard and Premier protection plans across Lagos, Abuja, Port Harcourt, Ibadan, Kano, and Enugu. Keep all claim evidence inside your Trips screen.",
          style = MaterialTheme.typography.bodySmall,
        )
      },
      confirmButton = {
        TextButton(onClick = { showRoadsideDialog = false }) { Text("Close") }
      },
    )
  }
}

@Composable
private fun SupportRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  val trust = LocalVeloTrustColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(icon, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(20.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = trust.fg3)
    }
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = trust.fg3)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
  notifications: List<NotificationItem>,
  onMarkRead: () -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Notifications", style = MaterialTheme.typography.headlineSmall)
        OutlinedButton(onClick = onMarkRead) { Text("Mark All Read") }
      }
      if (notifications.isEmpty()) {
        Text("No activity alerts yet.", style = MaterialTheme.typography.bodyMedium, color = LocalVeloTrustColors.current.fg3)
      } else {
        LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items(notifications, key = { it.id }) { item ->
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (item.unread) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
              ),
              border = BorderStroke(1.dp, LocalVeloTrustColors.current.line),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(item.body, style = MaterialTheme.typography.bodySmall, color = LocalVeloTrustColors.current.fg3)
              }
            }
          }
        }
      }
    }
  }
}
