package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.AntiScamFilter
import com.example.data.model.BookingRecord
import com.example.data.model.NigeriaLocale
import com.example.data.model.PricingCalculator
import com.example.data.model.ProtectionPlan
import com.example.data.model.TripMessage
import com.example.data.model.VehicleListing
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class BookingRepository(private val db: FirebaseFirestore) {
  private val auth = Firebase.auth

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google.")

  fun observeUserBookings(uid: String): Flow<List<BookingRecord>> = flow {
    val path = "bookings"
    emitAll(
      db.collection(path)
        .whereArrayContains("participantUids", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(BookingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  fun observeMessages(bookingId: String, uid: String): Flow<List<TripMessage>> = flow {
    val path = "bookings/$bookingId/messages"
    emitAll(
      db.collection("bookings").document(bookingId).collection("messages")
        .whereArrayContains("participantUids", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(TripMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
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

  suspend fun createBooking(
    vehicle: VehicleListing,
    renterName: String,
    startDateIso: String,
    endDateIso: String,
    days: Int,
    plan: ProtectionPlan,
    paymentLast4: String,
    isVerified: Boolean,
  ): Result<String> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
    val bookingRef = db.collection("bookings").document()
    return try {
      requireUserId()
      require(isVerified) { "Complete KYC identity verification before booking a vehicle." }
      require(vehicle.ownerId != uid) { "You cannot book your own listing." }

      val pricing = PricingCalculator.calculate(vehicle.dailyPriceNgn, days, plan)
      val prefix = vehicle.make.take(2).uppercase().ifBlank { "VD" }
      val unlockCode = "${Random.nextInt(1000, 9999)}-$prefix"
      val releasePin = Random.nextInt(100000, 999999).toString()
      val initialStatus = if (vehicle.instantBook) "confirmed" else "pending"
      val participants = listOf(uid, vehicle.ownerId)

      val payload = mapOf(
        "renterId" to uid,
        "renterName" to renterName.trim().ifBlank { "Verified Renter" }.take(80),
        "ownerId" to vehicle.ownerId,
        "ownerName" to vehicle.ownerName.take(80),
        "participantUids" to participants,
        "vehicleId" to vehicle.id,
        "vehicleTitle" to vehicle.fullTitle.take(120),
        "vehicleCategory" to vehicle.category.take(40),
        "vehicleCity" to vehicle.city.take(80),
        "vehiclePhotoRef" to (vehicle.photoRefs.firstOrNull() ?: "car_range_rover").take(500),
        "startDateIso" to startDateIso,
        "endDateIso" to endDateIso,
        "totalDays" to pricing.days,
        "dailyPriceNgn" to vehicle.dailyPriceNgn,
        "protectionPlan" to plan.wire,
        "protectionFeeNgn" to pricing.protectionFeeNgn,
        "platformFeeNgn" to pricing.platformFeeNgn,
        "taxesNgn" to pricing.taxesNgn,
        "securityDepositNgn" to pricing.securityDepositNgn,
        "totalAmountNgn" to pricing.totalAmountNgn,
        "displayCurrency" to NigeriaLocale.CURRENCY_CODE,
        "paymentLast4" to paymentLast4.take(4).padStart(4, '4'),
        "paymentStatus" to "escrow_hold",
        "status" to initialStatus,
        "unlockCode" to unlockCode,
        "releasePin" to releasePin,
        "renterVerified" to false,
        "ownerVerified" to false,
        "renterChecklistDone" to false,
        "ownerChecklistDone" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )

      val batch = db.batch()
      batch.set(bookingRef, payload)
      batch.set(
        bookingRef.collection("messages").document(),
        mapOf(
          "bookingId" to bookingRef.id,
          "participantUids" to participants,
          "senderId" to uid,
          "senderName" to renterName.trim().ifBlank { "Verified Renter" }.take(80),
          "body" to "Booked ${vehicle.fullTitle} ($startDateIso to $endDateIso). Funds secured in VeloDrive Escrow.",
          "redactedPii" to false,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        db.collection("users").document(uid).collection("notifications").document(),
        mapOf(
          "title" to if (vehicle.instantBook) "Trip Confirmed · Escrow Active" else "Booking Request Sent",
          "body" to "${vehicle.fullTitle} ($startDateIso – $endDateIso). Lockbox & 6-digit release PIN ready in Trips.",
          "type" to "escrow",
          "unread" to true,
          "actionRef" to bookingRef.id,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(bookingRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, bookingRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateBookingDecision(booking: BookingRecord, approve: Boolean): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
    val path = "bookings/${booking.id}"
    return try {
      requireUserId()
      require(uid == booking.ownerId) { "Only the vehicle owner can approve or decline." }
      val updates = if (approve) {
        mapOf(
          "status" to "confirmed",
          "paymentStatus" to "escrow_hold",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      } else {
        mapOf(
          "status" to "cancelled",
          "paymentStatus" to "refunded",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      }
      db.document(path).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun cancelPendingBooking(booking: BookingRecord): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
    val path = "bookings/${booking.id}"
    return try {
      requireUserId()
      require(uid == booking.renterId) { "Only the renter can cancel this request." }
      db.document(path).update(
        mapOf(
          "status" to "cancelled",
          "paymentStatus" to "refunded",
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

  suspend fun submitHandoverVerification(
    booking: BookingRecord,
    enteredPin: String,
    isVerified: Boolean,
  ): Result<Boolean> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
    val path = "bookings/${booking.id}"
    return try {
      requireUserId()
      require(isVerified) { "Verify your account before releasing escrow." }
      require(enteredPin.trim() == booking.releasePin) { "Incorrect 6-digit handover release PIN." }

      val isRenter = uid == booking.renterId
      val isOwner = uid == booking.ownerId
      require(isRenter || isOwner) { "Only trip participants may confirm handover." }

      val nextRenterVerified = if (isRenter) true else booking.renterVerified
      val nextOwnerVerified = if (isOwner) true else booking.ownerVerified
      val bothConfirmed = nextRenterVerified && nextOwnerVerified

      val updates = mutableMapOf<String, Any>(
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (isRenter) {
        updates["renterVerified"] = true
        updates["renterChecklistDone"] = true
      } else {
        updates["ownerVerified"] = true
        updates["ownerChecklistDone"] = true
      }
      if (bothConfirmed) {
        updates["status"] = "completed"
        updates["paymentStatus"] = "released"
      } else {
        updates["status"] = "active"
      }

      db.document(path).update(updates).await()
      Result.success(bothConfirmed)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun sendMessage(
    booking: BookingRecord,
    senderName: String,
    rawBody: String,
    isVerified: Boolean,
  ): Result<AntiScamFilter.SanitizationResult> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
    val msgRef = db.collection("bookings").document(booking.id).collection("messages").document()
    return try {
      requireUserId()
      require(isVerified) { "Complete KYC identity verification to send messages." }
      val trimmed = rawBody.trim()
      require(trimmed.isNotEmpty() && trimmed.length <= 1000) { "Message must be between 1 and 1000 characters." }

      val sanitized = AntiScamFilter.sanitizeMessage(trimmed)
      val payload = mapOf(
        "bookingId" to booking.id,
        "participantUids" to booking.participantUids,
        "senderId" to uid,
        "senderName" to senderName.trim().ifBlank { "Verified Member" }.take(80),
        "body" to sanitized.sanitizedText.take(1000),
        "redactedPii" to sanitized.redacted,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      msgRef.set(payload).await()
      Result.success(sanitized)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, msgRef.path)
      Result.failure(e)
    }
  }

  suspend fun submitIncidentReport(
    targetUserId: String,
    bookingId: String?,
    category: String,
    description: String,
    isVerified: Boolean,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
    val reportRef = db.collection("reports").document()
    return try {
      requireUserId()
      require(isVerified) { "Verify your account before submitting an incident report." }
      require(description.trim().length in 10..1000) { "Please provide at least 10 characters describing the incident." }

      val payload = mutableMapOf<String, Any>(
        "reporterId" to uid,
        "targetUserId" to targetUserId.trim().take(128),
        "category" to category.trim().take(60),
        "description" to description.trim().take(1000),
        "status" to "open",
        "createdAt" to FieldValue.serverTimestamp(),
      )
      if (!bookingId.isNullOrBlank()) {
        payload["bookingId"] = bookingId.trim().take(128)
      }
      reportRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, reportRef.path)
      Result.failure(e)
    }
  }
}
