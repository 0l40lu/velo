package com.example.data.repository

import android.content.Context
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.AccountStatus
import com.example.data.model.AntiScamFilter
import com.example.data.model.KycStatus
import com.example.data.model.NigeriaLocale
import com.example.data.model.NotificationItem
import com.example.data.model.PrivateProfile
import com.example.data.model.PublicProfile
import com.example.data.model.UserRole
import com.example.util.MediaStorageHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class KycSubmission(
  val legalName: String,
  val dobIso: String,
  val phone: String,
  val licenseNumber: String,
  val licenseExpiryIso: String,
  val frontIdUri: String,
  val backIdUri: String,
  val selfieUri: String,
)

class ProfileKycRepository(
  private val db: FirebaseFirestore,
  private val appContext: Context? = null,
) {
  private val auth = Firebase.auth

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun observePublicProfile(uid: String): Flow<PublicProfile?> = flow {
    val path = "public_profiles/$uid"
    emitAll(
      db.collection("public_profiles").document(uid)
        .snapshots()
        .map { snap -> snap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val root = unwrapFirestoreError(error)
          if (auth.currentUser?.uid == uid) {
            handleFirestoreError(root, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observePrivateProfile(uid: String): Flow<PrivateProfile?> = flow {
    val path = "users/$uid/private/profile"
    emitAll(
      db.collection("users").document(uid).collection("private").document("profile")
        .snapshots()
        .map { snap -> snap.toObject(PrivateProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val root = unwrapFirestoreError(error)
          if (auth.currentUser?.uid == uid) {
            handleFirestoreError(root, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeNotifications(uid: String): Flow<List<NotificationItem>> = flow {
    val path = "users/$uid/notifications"
    emitAll(
      db.collection("users").document(uid).collection("notifications")
        .snapshots()
        .map { snap ->
          snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }
        .catch { error ->
          val root = unwrapFirestoreError(error)
          if (auth.currentUser?.uid == uid) {
            handleFirestoreError(root, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun ensureUserBootstrapped(): Result<Unit> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not authenticated"))
    val uid = user.uid
    val email = (user.email?.trim()?.ifBlank { null } ?: "$uid@velodrive.ng").take(160)
    val emailPrefix = email.substringBefore("@").trim().ifBlank { null }
    val displayName = (user.displayName?.trim()?.ifBlank { null }
      ?: emailPrefix
      ?: "VeloDrive Driver").take(80)
    val avatar = user.photoUrl?.toString()?.take(500)

    return try {
      val publicRef = db.collection("public_profiles").document(uid)
      val privateRef = db.collection("users").document(uid).collection("private").document("profile")

      val existingPublic = publicRef.get().await()
      if (!existingPublic.exists()) {
        val publicPayload = mutableMapOf<String, Any>(
          "userId" to uid,
          "displayName" to displayName,
          "kycStatus" to KycStatus.UNVERIFIED.wire,
          "accountStatus" to AccountStatus.ACTIVE.wire,
          "hostRating" to 5.0,
          "totalTrips" to 0L,
          "superhost" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!avatar.isNullOrBlank()) {
          publicPayload["avatarUrl"] = avatar
        }
        publicRef.set(publicPayload).await()
      }

      val existingPrivate = privateRef.get().await()
      if (!existingPrivate.exists()) {
        val privatePayload = mutableMapOf<String, Any>(
          "userId" to uid,
          "email" to email,
          "countryCode" to NigeriaLocale.COUNTRY_CODE,
          "currencyCode" to NigeriaLocale.CURRENCY_CODE,
          "preferredRole" to UserRole.RENTER.wire,
          "kycCompleted" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        privateRef.set(privatePayload).await()

        db.collection("users").document(uid).collection("notifications").document().set(
          mapOf(
            "title" to "Identity Verification Required",
            "body" to "Verify your Nigerian driver's license & biometric selfie to unlock trip messaging, bookings, and hosting.",
            "type" to "kyc",
            "unread" to true,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "public_profiles/$uid")
      Result.failure(e)
    }
  }

  suspend fun updatePreferredRole(role: UserRole): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val path = "users/$uid/private/profile"
    return try {
      requireUserId()
      db.document(path).update(
        mapOf(
          "preferredRole" to role.wire,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun markAllNotificationsRead(notifications: List<NotificationItem>): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    return try {
      requireUserId()
      val unread = notifications.filter { it.unread && it.id.isNotBlank() }
      if (unread.isEmpty()) return Result.success(Unit)
      val batch = db.batch()
      unread.forEach { item ->
        val ref = db.collection("users").document(uid).collection("notifications").document(item.id)
        batch.update(ref, "unread", false)
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications")
      Result.failure(e)
    }
  }

  suspend fun submitKycVerification(submission: KycSubmission): Result<Unit> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("Google Sign-In required"))
    val uid = user.uid
    val path = "public_profiles/$uid"
    return try {
      require(submission.legalName.trim().length in 2..100) { "Enter your full legal name." }
      require(AntiScamFilter.isAdultDob(submission.dobIso)) { "You must be at least 18 years old (YYYY-MM-DD)." }
      require(submission.phone.trim().length in 7..30) { "Enter a valid Nigerian phone number." }
      val cleanLicense = submission.licenseNumber.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
      require(cleanLicense.length >= 5) { "Driver's license number must be at least 5 characters." }
      require(AntiScamFilter.isFutureDateIso(submission.licenseExpiryIso)) { "Driver's license must not be expired (YYYY-MM-DD)." }
      require(submission.frontIdUri.isNotBlank() && submission.backIdUri.isNotBlank()) { "Capture both front and back of your Nigerian driver's license." }
      require(submission.selfieUri.isNotBlank()) { "Capture a live biometric selfie." }

      val licenseHash = AntiScamFilter.hashLicense(cleanLicense)
      val last4 = cleanLicense.takeLast(4).padStart(4, '0')

      val hashRef = db.collection("identity_hashes").document(licenseHash)
      val existingHash = runCatching { hashRef.get().await() }.getOrNull()
      if (existingHash != null && existingHash.exists()) {
        if (existingHash.getString("ownerUid") != uid) {
          throw IllegalStateException("This Nigerian driver's license is already linked to another account.")
        }
        if (existingHash.getString("status") == AccountStatus.BANNED.wire) {
          throw IllegalStateException("This Nigerian driver's license has been permanently blocked by VeloDrive Safety.")
        }
      }

      val frontDataUrl = appContext?.let { MediaStorageHelper.encodeCompressedDataUrl(it, submission.frontIdUri) }
      val backDataUrl = appContext?.let { MediaStorageHelper.encodeCompressedDataUrl(it, submission.backIdUri) }
      val selfieDataUrl = appContext?.let { MediaStorageHelper.encodeCompressedDataUrl(it, submission.selfieUri) }

      val privateRef = db.collection("users").document(uid).collection("private").document("profile")
      val publicRef = db.collection("public_profiles").document(uid)
      val notifRef = db.collection("users").document(uid).collection("notifications").document()

      val privateUpdates = mutableMapOf<String, Any>(
        "legalName" to submission.legalName.trim().take(100),
        "dobIso" to submission.dobIso.trim(),
        "phone" to submission.phone.trim().take(30),
        "countryCode" to NigeriaLocale.COUNTRY_CODE,
        "currencyCode" to NigeriaLocale.CURRENCY_CODE,
        "licenseLast4" to last4,
        "licenseExpiryIso" to submission.licenseExpiryIso.trim(),
        "licenseHash" to licenseHash,
        "frontIdUri" to submission.frontIdUri.take(500),
        "backIdUri" to submission.backIdUri.take(500),
        "selfieUri" to submission.selfieUri.take(500),
        "kycCompleted" to false,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (!frontDataUrl.isNullOrBlank()) privateUpdates["frontIdDataUrl"] = frontDataUrl
      if (!backDataUrl.isNullOrBlank()) privateUpdates["backIdDataUrl"] = backDataUrl
      if (!selfieDataUrl.isNullOrBlank()) privateUpdates["selfieDataUrl"] = selfieDataUrl

      val batch = db.batch()
      if (existingHash == null || !existingHash.exists()) {
        batch.set(
          hashRef,
          mapOf(
            "ownerUid" to uid,
            "status" to AccountStatus.ACTIVE.wire,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.update(privateRef, privateUpdates)
      batch.update(
        publicRef,
        mapOf(
          "kycStatus" to KycStatus.PENDING.wire,
          "licenseHash" to licenseHash,
          "kycRejectionReason" to FieldValue.delete(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        notifRef,
        mapOf(
          "title" to "KYC Submitted for Admin Review",
          "body" to "Our safety team is manually reviewing your FRSC license & selfie. Messaging, bookings, and hosting unlock once approved.",
          "type" to "kyc",
          "unread" to true,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      val root = unwrapFirestoreError(e)
      val message = if (root is FirebaseFirestoreException && root.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        "Submission blocked: confirm your email address is verified and this Nigerian driver's license is not linked to another account."
      } else {
        root.localizedMessage ?: "KYC submission failed."
      }
      Result.failure(IllegalStateException(message, e))
    }
  }
}
