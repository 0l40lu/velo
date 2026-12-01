package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AntiScamFilter
import com.example.data.model.NigeriaLocale
import com.example.data.repository.KycSubmission
import com.example.ui.components.CameraXCaptureModal
import com.example.ui.theme.LocalVeloTrustColors
import com.example.util.MediaStorageHelper
import kotlinx.coroutines.launch

private enum class KycCameraTarget {
  NONE,
  FRONT_ID,
  BACK_ID,
  SELFIE,
}

@Composable
fun KycVerificationScreen(
  initialName: String,
  rejectionReason: String? = null,
  isEmailVerified: Boolean,
  isSubmitting: Boolean,
  onResendVerificationEmail: () -> Unit,
  onRefreshVerificationStatus: () -> Unit,
  onSubmitKyc: (KycSubmission) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val trust = LocalVeloTrustColors.current

  var step by remember { mutableIntStateOf(1) }
  var legalName by remember { mutableStateOf(initialName) }
  var dobIso by remember { mutableStateOf("1994-06-15") }
  var phone by remember { mutableStateOf("") }

  var licenseNumber by remember { mutableStateOf("") }
  var licenseExpiryIso by remember { mutableStateOf("2029-12-31") }
  var frontIdUri by remember { mutableStateOf("") }
  var backIdUri by remember { mutableStateOf("") }
  var selfieUri by remember { mutableStateOf("") }
  var antiScamConfirmed by remember { mutableStateOf(false) }

  var cameraTarget by remember { mutableStateOf(KycCameraTarget.NONE) }
  var pickerTarget by remember { mutableStateOf(KycCameraTarget.NONE) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val persisted = MediaStorageHelper.persistUriLocally(context, uri, "kyc_${pickerTarget.name.lowercase()}")
        if (!persisted.isNullOrBlank()) {
          when (pickerTarget) {
            KycCameraTarget.FRONT_ID -> frontIdUri = persisted
            KycCameraTarget.BACK_ID -> backIdUri = persisted
            else -> {}
          }
        }
      }
    }
  }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 560.dp)
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconButton(
            onClick = { if (step > 1) step-- else onBack() },
            modifier = Modifier.testTag("kyc_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("Nigerian Identity Verification", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(
              "Step $step of 3 · Submitted for manual safety review",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
            )
          }
        }

        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
          progress = { step / 3f },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(4.dp)),
        )

        Spacer(Modifier.height(18.dp))

        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (!rejectionReason.isNullOrBlank()) {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = trust.alertContainer),
              border = BorderStroke(1.dp, trust.alert.copy(alpha = 0.5f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Icon(Icons.Default.ReportProblem, contentDescription = null, tint = trust.alert, modifier = Modifier.size(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("Previous Submission Rejected", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text(rejectionReason, style = MaterialTheme.typography.bodySmall, color = trust.fg2)
                }
              }
            }
          }

          if (!isEmailVerified) {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = trust.escrowContainer),
              border = BorderStroke(1.dp, trust.escrow.copy(alpha = 0.5f)),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(Icons.Default.Email, contentDescription = null, tint = trust.escrow, modifier = Modifier.size(18.dp))
                  Text("Verify your email first", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                  "Open the verification link sent to your inbox, then tap Refresh before submitting Step 3.",
                  style = MaterialTheme.typography.bodySmall,
                  color = trust.fg2,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = onResendVerificationEmail,
                    modifier = Modifier.weight(1f).testTag("kyc_resend_email_button"),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("Resend Email")
                  }
                  Button(
                    onClick = onRefreshVerificationStatus,
                    modifier = Modifier.weight(1f).testTag("kyc_refresh_email_button"),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("Refresh Status")
                  }
                }
              }
            }
          }

          when (step) {
            1 -> {
              Text("Step 1 · Legal Identity & Contact", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
              Text(
                "Your legal details are encrypted privately and never shared with other members.",
                style = MaterialTheme.typography.bodySmall,
                color = trust.fg3,
              )

              Surface(
                shape = RoundedCornerShape(14.dp),
                color = trust.verifiedContainer,
                border = BorderStroke(1.dp, trust.verified.copy(alpha = 0.4f)),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = trust.verified, modifier = Modifier.size(16.dp))
                    Text("${NigeriaLocale.FLAG_EMOJI} Nigeria (FRSC Verified)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  }
                  Text("NG · NGN", style = MaterialTheme.typography.labelMedium, color = trust.verified)
                }
              }

              OutlinedTextField(
                value = legalName,
                onValueChange = { legalName = it },
                label = { Text("Full Legal Name (matches FRSC license)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("kyc_legal_name_input"),
              )
              OutlinedTextField(
                value = dobIso,
                onValueChange = { dobIso = it },
                label = { Text("Date of Birth (YYYY-MM-DD, 18+)") },
                singleLine = true,
                supportingText = {
                  if (dobIso.isNotBlank() && !AntiScamFilter.isAdultDob(dobIso)) {
                    Text("Must be 18+ in YYYY-MM-DD format", color = trust.alert)
                  }
                },
                modifier = Modifier.fillMaxWidth().testTag("kyc_dob_input"),
              )
              OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Nigerian Mobile Number (+234)") },
                placeholder = { Text("+234 803 000 0000") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("kyc_phone_input"),
              )
            }

            2 -> {
              Text("Step 2 · FRSC Driver's License", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
              Text(
                "Your FRSC license number is SHA-256 hashed so one government ID can only verify one VeloDrive Nigeria account.",
                style = MaterialTheme.typography.bodySmall,
                color = trust.fg3,
              )
              OutlinedTextField(
                value = licenseNumber,
                onValueChange = { licenseNumber = it },
                label = { Text("FRSC Driver's License Number") },
                placeholder = { Text("e.g. LND12345AA99") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("kyc_license_number_input"),
              )
              OutlinedTextField(
                value = licenseExpiryIso,
                onValueChange = { licenseExpiryIso = it },
                label = { Text("Expiration Date (YYYY-MM-DD)") },
                singleLine = true,
                supportingText = {
                  if (licenseExpiryIso.isNotBlank() && !AntiScamFilter.isFutureDateIso(licenseExpiryIso)) {
                    Text("License must be valid and not expired", color = trust.alert)
                  }
                },
                modifier = Modifier.fillMaxWidth().testTag("kyc_license_expiry_input"),
              )

              IdPhotoCaptureCard(
                title = "FRSC License — Front",
                uri = frontIdUri,
                onCameraClick = { cameraTarget = KycCameraTarget.FRONT_ID },
                onGalleryClick = {
                  pickerTarget = KycCameraTarget.FRONT_ID
                  photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                cameraTag = "kyc_front_camera_button",
                galleryTag = "kyc_front_gallery_button",
              )

              IdPhotoCaptureCard(
                title = "FRSC License — Back",
                uri = backIdUri,
                onCameraClick = { cameraTarget = KycCameraTarget.BACK_ID },
                onGalleryClick = {
                  pickerTarget = KycCameraTarget.BACK_ID
                  photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                cameraTag = "kyc_back_camera_button",
                galleryTag = "kyc_back_gallery_button",
              )
            }

            3 -> {
              Text("Step 3 · Biometric Selfie & Pledge", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
              Text(
                "Take a live front-camera selfie to submit your Nigerian identity for manual safety team review and unlock messaging, bookings, and hosting.",
                style = MaterialTheme.typography.bodySmall,
                color = trust.fg3,
              )

              Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, trust.line),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  if (selfieUri.isNotBlank()) {
                    AsyncImage(
                      model = selfieUri,
                      contentDescription = "Captured biometric selfie",
                      contentScale = ContentScale.Crop,
                      modifier = Modifier
                        .size(160.dp)
                        .clip(RoundedCornerShape(80.dp)),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Icon(Icons.Default.CheckCircle, contentDescription = null, tint = trust.verified)
                      Text("Live Selfie Captured", style = MaterialTheme.typography.titleSmall, color = trust.verified)
                    }
                  } else {
                    Icon(
                      imageVector = Icons.Default.Face,
                      contentDescription = null,
                      modifier = Modifier.size(64.dp),
                      tint = trust.fg3,
                    )
                    Text("No live selfie captured yet", style = MaterialTheme.typography.bodyMedium)
                  }

                  Button(
                    onClick = { cameraTarget = KycCameraTarget.SELFIE },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("kyc_selfie_camera_button"),
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (selfieUri.isBlank()) "Capture Live Selfie (CameraX)" else "Retake Live Selfie")
                  }
                }
              }

              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = trust.verifiedContainer),
                border = BorderStroke(1.dp, trust.verified.copy(alpha = 0.4f)),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Checkbox(
                    checked = antiScamConfirmed,
                    onCheckedChange = { antiScamConfirmed = it },
                    modifier = Modifier.testTag("kyc_anti_scam_checkbox"),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Anti-Scam & Escrow Pledge", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                      "I confirm this is my real Nigerian identity (one account per person) and agree to keep all Naira payments and chats inside VeloDrive Escrow.",
                      style = MaterialTheme.typography.bodySmall,
                      color = trust.fg2,
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        val step1Valid = legalName.trim().length >= 2 &&
          AntiScamFilter.isAdultDob(dobIso) &&
          phone.trim().length >= 7

        val step2Valid = licenseNumber.trim().replace(Regex("[^A-Za-z0-9]"), "").length >= 5 &&
          AntiScamFilter.isFutureDateIso(licenseExpiryIso) &&
          frontIdUri.isNotBlank() &&
          backIdUri.isNotBlank()

        val step3Valid = isEmailVerified && selfieUri.isNotBlank() && antiScamConfirmed && !isSubmitting

        Button(
          onClick = {
            when (step) {
              1 -> step = 2
              2 -> step = 3
              3 -> onSubmitKyc(
                KycSubmission(
                  legalName = legalName,
                  dobIso = dobIso,
                  phone = phone,
                  licenseNumber = licenseNumber,
                  licenseExpiryIso = licenseExpiryIso,
                  frontIdUri = frontIdUri,
                  backIdUri = backIdUri,
                  selfieUri = selfieUri,
                )
              )
            }
          },
          enabled = when (step) {
            1 -> step1Valid
            2 -> step2Valid
            else -> step3Valid
          },
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("kyc_next_submit_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(10.dp))
            Text("Submitting for Review...")
          } else {
            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (step < 3) "Continue to Step ${step + 1}" else "Submit for Manual Review")
          }
        }
      }
    }
  }

  if (cameraTarget != KycCameraTarget.NONE) {
    val target = cameraTarget
    CameraXCaptureModal(
      title = when (target) {
        KycCameraTarget.FRONT_ID -> "Scan FRSC License Front"
        KycCameraTarget.BACK_ID -> "Scan FRSC License Back"
        KycCameraTarget.SELFIE -> "Biometric Selfie"
        KycCameraTarget.NONE -> ""
      },
      instruction = if (target == KycCameraTarget.SELFIE) {
        "Center your face inside the circle"
      } else {
        "Align Nigerian driver's license inside frame"
      },
      useFrontCamera = target == KycCameraTarget.SELFIE,
      filePrefix = "kyc_${target.name.lowercase()}",
      onCaptured = { uriStr ->
        when (target) {
          KycCameraTarget.FRONT_ID -> frontIdUri = uriStr
          KycCameraTarget.BACK_ID -> backIdUri = uriStr
          KycCameraTarget.SELFIE -> selfieUri = uriStr
          KycCameraTarget.NONE -> {}
        }
        cameraTarget = KycCameraTarget.NONE
      },
      onDismiss = { cameraTarget = KycCameraTarget.NONE },
    )
  }
}

@Composable
private fun IdPhotoCaptureCard(
  title: String,
  uri: String,
  onCameraClick: () -> Unit,
  onGalleryClick: () -> Unit,
  cameraTag: String,
  galleryTag: String,
) {
  val trust = LocalVeloTrustColors.current
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, trust.line),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        if (uri.isNotBlank()) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = trust.verified, modifier = Modifier.size(16.dp))
            Text("Attached", style = MaterialTheme.typography.labelSmall, color = trust.verified)
          }
        }
      }
      if (uri.isNotBlank()) {
        AsyncImage(
          model = uri,
          contentDescription = title,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(12.dp)),
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onCameraClick,
          modifier = Modifier.weight(1f).height(48.dp).testTag(cameraTag),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("CameraX")
        }
        OutlinedButton(
          onClick = onGalleryClick,
          modifier = Modifier.weight(1f).height(48.dp).testTag(galleryTag),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Photo Picker")
        }
      }
    }
  }
}
