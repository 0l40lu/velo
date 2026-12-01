package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.NigeriaLocale
import com.example.data.model.UserRole
import com.example.data.repository.AuthRepository
import com.example.ui.components.HowVeloDriveWorksSheet
import com.example.ui.components.VeloEmblem
import com.example.ui.theme.LocalVeloTrustColors
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
  authRepository: AuthRepository,
  selectedRoleIntent: UserRole,
  onSelectRoleIntent: (UserRole) -> Unit,
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val trust = LocalVeloTrustColors.current

  var isCreateAccount by remember { mutableStateOf(true) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var infoMessage by remember { mutableStateOf<String?>(null) }
  var showGuide by remember { mutableStateOf(false) }

  var showEmailAuth by remember { mutableStateOf(false) }
  var fullNameInput by remember { mutableStateOf("") }
  var emailInput by remember { mutableStateOf("") }
  var passwordInput by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 520.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
          // HTML I1 Top Bar: VD mark + VeloDrive | BookOpen + Nigeria NGN pill
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              VeloEmblem(size = 34.dp)
              Text(
                text = "VeloDrive",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              IconButton(
                onClick = { showGuide = true },
                modifier = Modifier.testTag("auth_how_it_works_button"),
              ) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = "How VeloDrive Works",
                    tint = trust.fg2,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, trust.line),
              ) {
                Text(
                  text = "${NigeriaLocale.FLAG_EMOJI} ${NigeriaLocale.CURRENCY_CODE}",
                  style = MaterialTheme.typography.labelMedium,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
              }
            }
          }

          // Hero Headline matching HTML I1
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Unlock the Nigerian peer car fleet",
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Browse cars across Lagos, Abuja, Port Harcourt, and nationwide. Complete KYC in 1 minute to book & message.",
              style = MaterialTheme.typography.bodyMedium,
              color = trust.fg2,
            )
          }

          // 3 Feature Pills matching HTML I1
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AuthFeatureRow(
              icon = Icons.Default.Lock,
              title = "Escrow protected",
              subtitle = "Naira funds release only after dual handover signoff.",
            )
            AuthFeatureRow(
              icon = Icons.Default.VerifiedUser,
              title = "Verified KYC",
              subtitle = "Unverified accounts cannot message users, book, or list.",
            )
            AuthFeatureRow(
              icon = Icons.Default.DirectionsCar,
              title = "Nigerian peer cars",
              subtitle = "FRSC & VIO compliant fleet priced transparently in NGN (₦).",
            )
          }

          // Create account / Log in segmented pill
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, trust.line),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf(true to "Create account", false to "Log in").forEach { (createMode, label) ->
                val active = isCreateAccount == createMode
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { isCreateAccount = createMode },
                  shape = RoundedCornerShape(12.dp),
                  color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelLarge,
                      color = if (active) MaterialTheme.colorScheme.onPrimary else trust.fg2,
                    )
                  }
                }
              }
            }
          }

          // Role intent cards: Rent cars vs Host & earn
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            RoleIntentCard(
              title = "Rent cars",
              subtitle = "Book verified rides",
              icon = Icons.Default.DirectionsCar,
              selected = selectedRoleIntent == UserRole.RENTER,
              onClick = { onSelectRoleIntent(UserRole.RENTER) },
              modifier = Modifier.weight(1f).testTag("auth_role_renter_card"),
            )
            RoleIntentCard(
              title = "Host & earn",
              subtitle = "List your vehicle",
              icon = Icons.Default.TrendingUp,
              selected = selectedRoleIntent == UserRole.OWNER,
              onClick = { onSelectRoleIntent(UserRole.OWNER) },
              modifier = Modifier.weight(1f).testTag("auth_role_owner_card"),
            )
          }
        }

        Column(
          modifier = Modifier.padding(top = 18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (!errorMessage.isNullOrBlank()) {
            Card(
              colors = CardDefaults.cardColors(containerColor = trust.alertContainer),
              border = BorderStroke(1.dp, trust.alert.copy(alpha = 0.45f)),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text(
                text = errorMessage ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = trust.alert,
                modifier = Modifier.padding(14.dp),
              )
            }
          }

          if (!infoMessage.isNullOrBlank()) {
            Card(
              colors = CardDefaults.cardColors(containerColor = trust.verifiedContainer),
              border = BorderStroke(1.dp, trust.verified.copy(alpha = 0.45f)),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text(
                text = infoMessage ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = trust.verified,
                modifier = Modifier.padding(14.dp),
              )
            }
          }

          Button(
            onClick = {
              isLoading = true
              errorMessage = null
              scope.launch {
                when (val result = authRepository.signInWithGoogle(context)) {
                  AuthRepository.AuthResult.Success -> {
                    isLoading = false
                    onAuthSuccess()
                  }
                  AuthRepository.AuthResult.Cancelled -> {
                    isLoading = false
                  }
                  is AuthRepository.AuthResult.Error -> {
                    isLoading = false
                    errorMessage = result.message
                  }
                }
              }
            },
            enabled = !isLoading,
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("google_sign_in_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(Modifier.width(10.dp))
              Text("Connecting Google...")
            } else {
              Text(
                text = if (isCreateAccount) "Continue with Google" else "Log in with Google",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          OutlinedButton(
            onClick = {
              showEmailAuth = !showEmailAuth
              errorMessage = null
              infoMessage = null
            },
            enabled = !isLoading,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("email_sign_in_toggle_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isCreateAccount) "Sign up with Email" else "Log in with Email",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }

          if (showEmailAuth) {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, trust.line),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = if (isCreateAccount) "Create Verified Email Account" else "Log in with Email & Password",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )

                if (isCreateAccount) {
                  OutlinedTextField(
                    value = fullNameInput,
                    onValueChange = { fullNameInput = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("email_name_input"),
                  )
                }

                OutlinedTextField(
                  value = emailInput,
                  onValueChange = { emailInput = it },
                  label = { Text("Email Address") },
                  placeholder = { Text("you@example.com") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("email_address_input"),
                )

                OutlinedTextField(
                  value = passwordInput,
                  onValueChange = { passwordInput = it },
                  label = { Text(if (isCreateAccount) "Password (min. 8 characters)" else "Password") },
                  singleLine = true,
                  visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                  trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                      Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                      )
                    }
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("email_password_input"),
                )

                Button(
                  onClick = {
                    isLoading = true
                    errorMessage = null
                    infoMessage = null
                    scope.launch {
                      val result = if (isCreateAccount) {
                        authRepository.signUpWithEmail(fullNameInput, emailInput, passwordInput)
                      } else {
                        authRepository.signInWithEmail(emailInput, passwordInput)
                      }
                      when (result) {
                        AuthRepository.AuthResult.Success -> {
                          isLoading = false
                          onAuthSuccess()
                        }
                        AuthRepository.AuthResult.Cancelled -> isLoading = false
                        is AuthRepository.AuthResult.Error -> {
                          isLoading = false
                          errorMessage = result.message
                        }
                      }
                    }
                  },
                  enabled = !isLoading &&
                    emailInput.isNotBlank() &&
                    passwordInput.isNotBlank() &&
                    (!isCreateAccount || fullNameInput.isNotBlank()),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("email_submit_button"),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Text(
                    when {
                      isLoading -> "Please wait..."
                      isCreateAccount -> "Create Account & Send Verification"
                      else -> "Log in with Email"
                    }
                  )
                }

                if (!isCreateAccount) {
                  TextButton(
                    onClick = {
                      isLoading = true
                      errorMessage = null
                      infoMessage = null
                      scope.launch {
                        authRepository.sendPasswordReset(emailInput)
                          .onSuccess {
                            isLoading = false
                            infoMessage = "Password reset email sent to ${emailInput.trim()}."
                          }
                          .onFailure { err ->
                            isLoading = false
                            errorMessage = err.localizedMessage ?: "Unable to send password reset email."
                          }
                      }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                      .align(Alignment.End)
                      .testTag("email_forgot_password_button"),
                  ) {
                    Text("Forgot password?")
                  }
                }
              }
            }
          }

          Row(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = trust.verified, modifier = Modifier.size(14.dp))
            Text(
              text = "Secured with Google Identity, Verified Email & VeloDrive Escrow",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
            )
          }
        }
      }
    }
  }

  if (showGuide) {
    HowVeloDriveWorksSheet(onDismiss = { showGuide = false })
  }
}

@Composable
private fun AuthFeatureRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  val trust = LocalVeloTrustColors.current
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, trust.line),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
      }
      Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = trust.fg3)
      }
    }
  }
}

@Composable
private fun RoleIntentCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val trust = LocalVeloTrustColors.current
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    color = if (selected) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) MaterialTheme.colorScheme.primary else trust.line,
    ),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.primary else trust.fg2,
        modifier = Modifier.size(20.dp),
      )
      Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = trust.fg3)
    }
  }
}
