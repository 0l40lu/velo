package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.AntiScamFilter
import com.example.data.model.BookingRecord
import com.example.data.model.UserReview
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

class ReviewRepository(private val db: FirebaseFirestore) {
  private val auth = Firebase.auth

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google.")

  fun observeAllReviews(uid: String): Flow<List<UserReview>> = flow {
    val path = "reviews"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(UserReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  suspend fun submitReview(
    booking: BookingRecord,
    reviewerName: String,
    rating: Int,
    rawComment: String,
    isVerified: Boolean,
  ): Result<AntiScamFilter.SanitizationResult> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required."))
    val reviewId = "${booking.id}_$uid"
    val reviewRef = db.collection("reviews").document(reviewId)
    return try {
      requireUserId()
      require(isVerified) { "Verify your Nigerian driver's license before leaving feedback." }
      require(booking.status == "completed" && booking.paymentStatus == "released") {
        "Reviews are unlocked only after trip handover is verified and completed."
      }
      require(booking.renterVerified && booking.ownerVerified) {
        "Both renter and owner must verify handover before leaving feedback."
      }

      val isRenter = uid == booking.renterId
      val isOwner = uid == booking.ownerId
      require(isRenter || isOwner) { "Only confirmed booking participants can review this trip." }

      val reviewerRole = if (isRenter) "renter" else "owner"
      val targetUserId = if (isRenter) booking.ownerId else booking.renterId
      val targetUserName = if (isRenter) booking.ownerName else booking.renterName
      require(targetUserId.isNotBlank() && targetUserId != uid) { "Invalid review target." }

      val boundedRating = rating.coerceIn(1, 5)
      val trimmed = rawComment.trim()
      require(trimmed.length in 5..600) { "Review feedback must be between 5 and 600 characters." }

      val sanitized = AntiScamFilter.sanitizeMessage(trimmed)
      val cleanComment = sanitized.sanitizedText.trim()
      require(cleanComment.length >= 5) { "Please include descriptive feedback (at least 5 characters)." }

      val payload = mapOf(
        "bookingId" to booking.id,
        "vehicleId" to booking.vehicleId,
        "vehicleTitle" to booking.vehicleTitle.trim().ifBlank { "Vehicle" }.take(120),
        "reviewerId" to uid,
        "reviewerName" to reviewerName.trim().ifBlank { "Verified Member" }.take(80),
        "reviewerRole" to reviewerRole,
        "targetUserId" to targetUserId.take(128),
        "targetUserName" to targetUserName.trim().ifBlank { "Verified Member" }.take(80),
        "rating" to boundedRating,
        "comment" to cleanComment.take(600),
        "createdAt" to FieldValue.serverTimestamp(),
      )

      val batch = db.batch()
      batch.set(reviewRef, payload)
      batch.set(
        db.collection("users").document(uid).collection("notifications").document(),
        mapOf(
          "title" to "Review Published",
          "body" to "Your $boundedRating★ verified review for $targetUserName on ${booking.vehicleTitle} is live.",
          "type" to "system",
          "unread" to true,
          "actionRef" to booking.id,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(sanitized)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, reviewRef.path)
      val root = unwrapFirestoreError(e)
      val message = if (root is FirebaseFirestoreException && root.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        "Only verified participants of a completed booking can submit one review per trip."
      } else {
        root.localizedMessage ?: "Failed to submit review."
      }
      Result.failure(IllegalStateException(message, e))
    }
  }
}
