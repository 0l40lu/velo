package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.model.AntiScamFilter
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth ->
    trySend(auth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

class AuthRepository {
  suspend fun attemptSilentSignIn(context: Context): Boolean {
    if (Firebase.auth.currentUser != null) return true
    val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
      ?: return false
    val credentialManager = CredentialManager.create(context)
    val googleIdOption = GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(clientId)
      .setAutoSelectEnabled(true)
      .build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(googleIdOption)
      .build()
    return try {
      val cred = credentialManager.getCredential(context, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        true
      } else {
        false
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      false
    }
  }

  suspend fun signInWithGoogle(context: Context): AuthResult {
    val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
      ?: return AuthResult.Error("Google Sign-In configuration is missing.")
    val activity = context.findActivity()
      ?: return AuthResult.Error("Unable to launch Google Sign-In from this context.")
    val credentialManager = CredentialManager.create(context)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(signInOption)
      .build()
    return try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        AuthResult.Success
      } else {
        AuthResult.Error("Unexpected credential returned by Google Sign-In.")
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
      AuthResult.Cancelled
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e("Auth", "Google Sign-In failed", e)
      AuthResult.Error(e.localizedMessage ?: "Google Sign-In failed.")
    }
  }

  suspend fun signUpWithEmail(
    fullName: String,
    email: String,
    password: String,
  ): AuthResult {
    val cleanName = fullName.trim()
    val cleanEmail = email.trim()
    if (cleanName.length !in 2..80) {
      return AuthResult.Error("Enter your full name (at least 2 characters).")
    }
    if (!AntiScamFilter.isValidEmail(cleanEmail)) {
      return AuthResult.Error("Enter a valid email address.")
    }
    if (password.length !in 8..128) {
      return AuthResult.Error("Password must be between 8 and 128 characters.")
    }
    return try {
      val result = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
      val user = result.user
      if (user != null) {
        runCatching {
          user.updateProfile(userProfileChangeRequest { displayName = cleanName }).await()
        }
        runCatching {
          user.sendEmailVerification().await()
        }
      }
      AuthResult.Success
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e("Auth", "Email sign-up failed", e)
      AuthResult.Error(e.localizedMessage ?: "Unable to create account with this email.")
    }
  }

  suspend fun signInWithEmail(
    email: String,
    password: String,
  ): AuthResult {
    val cleanEmail = email.trim()
    if (!AntiScamFilter.isValidEmail(cleanEmail)) {
      return AuthResult.Error("Enter a valid email address.")
    }
    if (password.isBlank() || password.length > 128) {
      return AuthResult.Error("Enter your account password.")
    }
    return try {
      val credential = EmailAuthProvider.getCredential(cleanEmail, password)
      Firebase.auth.signInWithCredential(credential).await()
      AuthResult.Success
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e("Auth", "Email sign-in failed", e)
      AuthResult.Error(e.localizedMessage ?: "Invalid email or password.")
    }
  }

  suspend fun sendPasswordReset(email: String): Result<Unit> {
    val cleanEmail = email.trim()
    if (!AntiScamFilter.isValidEmail(cleanEmail)) {
      return Result.failure(IllegalArgumentException("Enter your account email address first."))
    }
    return try {
      Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun resendVerificationEmail(): Result<Unit> {
    val user = Firebase.auth.currentUser
      ?: return Result.failure(IllegalStateException("Sign in first to resend verification email."))
    return try {
      user.sendEmailVerification().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun refreshEmailVerification(): Result<Boolean> {
    val user = Firebase.auth.currentUser
      ?: return Result.failure(IllegalStateException("Not signed in."))
    return try {
      user.reload().await()
      user.getIdToken(true).await()
      Result.success(Firebase.auth.currentUser?.isEmailVerified == true)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      val credentialManager = CredentialManager.create(context.applicationContext)
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        Firebase.auth.signOut()
      }
    }
  }

  sealed interface AuthResult {
    data object Success : AuthResult
    data object Cancelled : AuthResult
    data class Error(val message: String) : AuthResult
  }
}
