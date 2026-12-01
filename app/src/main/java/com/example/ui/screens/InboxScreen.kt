package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BookingRecord
import com.example.data.model.KycStatus
import com.example.data.model.TripMessage
import com.example.ui.components.ReportIncidentSheet
import com.example.ui.theme.LocalVeloTrustColors

@Composable
fun InboxScreen(
  bookings: List<BookingRecord>,
  selectedBooking: BookingRecord?,
  messages: List<TripMessage>,
  currentUserId: String,
  isVerified: Boolean,
  kycStatus: KycStatus = if (isVerified) KycStatus.VERIFIED else KycStatus.UNVERIFIED,
  kycRejectionReason: String? = null,
  onVerifyNow: () -> Unit,
  onSelectBooking: (BookingRecord?) -> Unit,
  onSendMessage: (BookingRecord, String, () -> Unit) -> Unit,
  onSubmitReport: (targetUserId: String, bookingId: String?, category: String, description: String) -> Unit,
) {
  val trust = LocalVeloTrustColors.current

  if (!isVerified) {
    val isPending = kycStatus == KycStatus.PENDING
    val isRejected = kycStatus == KycStatus.REJECTED
    Box(
      modifier = Modifier.fillMaxSize().padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, (if (isRejected) trust.alert else trust.escrow).copy(alpha = 0.5f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(if (isRejected) trust.alertContainer else trust.escrowContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = when {
                isPending -> Icons.Default.Schedule
                isRejected -> Icons.Default.ReportProblem
                else -> Icons.Default.Lock
              },
              contentDescription = null,
              tint = if (isRejected) trust.alert else trust.escrow,
              modifier = Modifier.size(30.dp),
            )
          }
          Text(
            text = when {
              isPending -> "KYC Under Admin Review"
              isRejected -> "KYC Rejected — Action Needed"
              else -> "Messaging Locked Until Verified"
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = when {
              isPending -> "Your FRSC driver's license and live selfie are being reviewed by the VeloDrive safety team. Messaging unlocks automatically upon approval."
              isRejected -> kycRejectionReason?.takeIf { it.isNotBlank() }
                ?: "Your previous KYC submission was rejected. Please fix your FRSC details and resubmit."
              else -> "To prevent impersonation and off-platform scams in Nigeria, users cannot message anyone on VeloDrive until KYC verification is approved."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = trust.fg3,
          )
          if (!isPending) {
            Spacer(Modifier.height(4.dp))
            Button(
              onClick = onVerifyNow,
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("inbox_verify_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(if (isRejected) "Fix & Resubmit KYC" else "Complete Identity Verification")
            }
          }
        }
      }
    }
    return
  }

  if (selectedBooking != null) {
    TripChatRoom(
      booking = selectedBooking,
      messages = messages,
      currentUserId = currentUserId,
      onBack = { onSelectBooking(null) },
      onSend = { text, clear -> onSendMessage(selectedBooking, text, clear) },
      onSubmitReport = onSubmitReport,
    )
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Inbox", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Text(
          "Verified trip messaging · Phone numbers, emails & OPay/PalmPay/Kuda/WhatsApp links are masked automatically.",
          style = MaterialTheme.typography.bodySmall,
          color = trust.fg3,
        )
      }
    }

    if (bookings.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = trust.verified, modifier = Modifier.size(38.dp))
            Text("No trip conversations yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
              "Once you reserve a vehicle or receive a booking request, secure trip chat opens here.",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
            )
          }
        }
      }
    } else {
      items(bookings, key = { it.id }) { booking ->
        val counterparty = if (booking.renterId == currentUserId) booking.ownerName else booking.renterName
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onSelectBooking(booking) }
            .testTag("inbox_thread_${booking.id}"),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = counterparty.firstOrNull()?.uppercase() ?: "V",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(counterparty, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(
                text = "${booking.vehicleTitle} · ${booking.startDateIso}",
                style = MaterialTheme.typography.bodySmall,
                color = trust.fg3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Surface(shape = RoundedCornerShape(50), color = trust.verifiedContainer) {
              Text(
                booking.status.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.labelSmall,
                color = trust.verified,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TripChatRoom(
  booking: BookingRecord,
  messages: List<TripMessage>,
  currentUserId: String,
  onBack: () -> Unit,
  onSend: (String, () -> Unit) -> Unit,
  onSubmitReport: (targetUserId: String, bookingId: String?, category: String, description: String) -> Unit,
) {
  BackHandler(onBack = onBack)

  val trust = LocalVeloTrustColors.current
  val counterpartyName = if (booking.renterId == currentUserId) booking.ownerName else booking.renterName
  val counterpartyId = if (booking.renterId == currentUserId) booking.ownerId else booking.renterId
  var draft by remember { mutableStateOf("") }
  var showReportSheet by remember { mutableStateOf(false) }

  val quickReplies = listOf("On my way to pickup", "Arrived at meeting hub", "Inspection completed")

  Column(modifier = Modifier.fillMaxSize()) {
    Surface(color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, trust.line)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to inbox")
        }
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            counterpartyName.firstOrNull()?.uppercase() ?: "V",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(counterpartyName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          Text(booking.vehicleTitle, style = MaterialTheme.typography.bodySmall, color = trust.fg3, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(
          onClick = { showReportSheet = true },
          modifier = Modifier.testTag("chat_report_button"),
        ) {
          Icon(Icons.Default.ReportProblem, contentDescription = "Report member or incident", tint = trust.alert)
        }
      }
    }

    Surface(color = trust.escrowContainer, modifier = Modifier.fillMaxWidth()) {
      Text(
        "Anti-Scam Guard: Never send OPay/PalmPay/Kuda transfers or move to WhatsApp. Phone numbers, emails & links are masked automatically.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      )
    }

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(messages, key = { it.id }) { msg ->
        val mine = msg.senderId == currentUserId
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        ) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(0.78f),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                msg.body,
                style = MaterialTheme.typography.bodyMedium,
                color = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
              )
              if (msg.redactedPii) {
                Text(
                  "Sensitive / off-platform text redacted",
                  style = MaterialTheme.typography.labelSmall,
                  color = trust.escrow,
                )
              }
            }
          }
        }
      }
    }

    LazyRow(
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(quickReplies) { reply ->
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { draft = reply },
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Text(reply, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = draft,
        onValueChange = { draft = it },
        placeholder = { Text("Message $counterpartyName...") },
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.weight(1f).testTag("chat_message_input"),
      )
      IconButton(
        onClick = {
          val text = draft
          if (text.isNotBlank()) {
            onSend(text) { draft = "" }
          }
        },
        modifier = Modifier.size(48.dp).testTag("chat_send_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
      }
    }
  }

  if (showReportSheet) {
    ReportIncidentSheet(
      targetName = counterpartyName,
      onSubmit = { cat, desc ->
        onSubmitReport(counterpartyId, booking.id, cat, desc)
        showReportSheet = false
      },
      onDismiss = { showReportSheet = false },
    )
  }
}
