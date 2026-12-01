package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.NigeriaLocale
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

data class NewVehicleDraft(
  val make: String,
  val model: String,
  val year: Int,
  val category: String,
  val transmission: String,
  val seats: Int,
  val fuelType: String,
  val dailyPriceNgn: Double,
  val city: String,
  val latitude: Double,
  val longitude: Double,
  val description: String,
  val features: List<String>,
  val photoRefs: List<String>,
  val instantBook: Boolean,
)

class MarketplaceRepository(private val db: FirebaseFirestore) {
  private val auth = Firebase.auth

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google.")

  fun observeApprovedVehicles(uid: String): Flow<List<VehicleListing>> = flow {
    val path = "vehicles"
    emitAll(
      db.collection(path)
        .whereEqualTo("listingStatus", "approved")
        .snapshots()
        .map { snap ->
          snap.toObjects(VehicleListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.country == NigeriaLocale.COUNTRY_NAME }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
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

  fun observeHostVehicles(uid: String): Flow<List<VehicleListing>> = flow {
    val path = "vehicles"
    emitAll(
      db.collection(path)
        .whereEqualTo("ownerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(VehicleListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  suspend fun publishVehicle(
    ownerName: String,
    draft: NewVehicleDraft,
    isVerified: Boolean,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
    val docRef = db.collection("vehicles").document()
    return try {
      requireUserId()
      require(isVerified) { "Complete KYC identity verification before listing a vehicle." }
      require(draft.make.trim().length in 1..40) { "Enter vehicle make." }
      require(draft.model.trim().length in 1..60) { "Enter vehicle model." }
      require(draft.year in 1995..2030) { "Model year must be between 1995 and 2030." }
      require(draft.dailyPriceNgn in 5000.0..5000000.0) { "Daily rate must be between ₦5,000 and ₦5,000,000 NGN." }
      require(draft.city.trim().length in 1..80) { "Select a Nigerian pickup city." }
      require(draft.description.trim().length >= 10) { "Description must be at least 10 characters." }

      val photos = draft.photoRefs.ifEmpty { listOf("car_range_rover") }.take(8)
      val features = draft.features.ifEmpty { listOf("FRSC & VIO Inspected", "Bluetooth Audio") }.take(12)

      val payload = mapOf(
        "ownerId" to uid,
        "ownerName" to ownerName.trim().ifBlank { "Verified Host" }.take(80),
        "ownerRating" to 5.0,
        "superhost" to false,
        "ownerVerified" to true,
        "make" to draft.make.trim().take(40),
        "model" to draft.model.trim().take(60),
        "year" to draft.year,
        "category" to draft.category,
        "transmission" to draft.transmission,
        "seats" to draft.seats.coerceIn(2, 9),
        "fuelType" to draft.fuelType.take(30),
        "dailyPriceNgn" to draft.dailyPriceNgn,
        "city" to draft.city.trim().take(80),
        "country" to NigeriaLocale.COUNTRY_NAME,
        "latitude" to draft.latitude.coerceIn(-90.0, 90.0),
        "longitude" to draft.longitude.coerceIn(-180.0, 180.0),
        "description" to draft.description.trim().take(1200),
        "features" to features,
        "photoRefs" to photos,
        "instantBook" to draft.instantBook,
        "listingStatus" to "approved",
        "rating" to 5.0,
        "tripCount" to 0,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()

      db.collection("users").document(uid).collection("notifications").document().set(
        mapOf(
          "title" to "Vehicle Published",
          "body" to "${draft.year} ${draft.make.trim()} ${draft.model.trim()} is live in ${draft.city.trim()} for verified Nigerian renters.",
          "type" to "system",
          "unread" to true,
          "actionRef" to docRef.id,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun toggleListingStatus(vehicle: VehicleListing): Result<Unit> {
    val path = "vehicles/${vehicle.id}"
    return try {
      requireUserId()
      val nextStatus = if (vehicle.listingStatus == "approved") "paused" else "approved"
      db.document(path).update(
        mapOf(
          "listingStatus" to nextStatus,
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

  suspend fun toggleInstantBook(vehicle: VehicleListing): Result<Unit> {
    val path = "vehicles/${vehicle.id}"
    return try {
      requireUserId()
      db.document(path).update(
        mapOf(
          "instantBook" to !vehicle.instantBook,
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
}
