package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.UiState
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.AccountStatus
import com.example.data.model.AppThemeMode
import com.example.data.model.BookingRecord
import com.example.data.model.KycStatus
import com.example.data.model.NigeriaLocale
import com.example.data.model.NotificationItem
import com.example.data.model.PrivateProfile
import com.example.data.model.ProtectionPlan
import com.example.data.model.PublicProfile
import com.example.data.model.TripMessage
import com.example.data.model.UserReview
import com.example.data.model.UserRole
import com.example.data.model.VehicleListing
import com.example.data.repository.BookingRepository
import com.example.data.repository.KycSubmission
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.NewVehicleDraft
import com.example.data.repository.ProfileKycRepository
import com.example.data.repository.ReviewRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class VehicleSortOption(val label: String) {
  FEATURED("Recommended"),
  PRICE_LOW("Price: Low to High"),
  PRICE_HIGH("Price: High to Low"),
  RATING("Top Rated"),
  NEWEST("Newest Model"),
}

data class ExploreFilterState(
  val query: String = "",
  val category: String = "All",
  val city: String = "All",
  val make: String = "All",
  val transmission: String = "Any",
  val minSeats: Int = 0,
  val maxPriceNgn: Float = 1_000_000f,
  val instantBookOnly: Boolean = false,
  val superhostOnly: Boolean = false,
  val sortOption: VehicleSortOption = VehicleSortOption.FEATURED,
)

class VeloDriveViewModel(
  private val currentUserId: String,
  private val profileKycRepository: ProfileKycRepository,
  private val marketplaceRepository: MarketplaceRepository,
  private val bookingRepository: BookingRepository,
  private val reviewRepository: ReviewRepository,
  initialPreferredRole: UserRole? = null,
) : ViewModel() {

  private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val toastMessage = _toastMessage.asSharedFlow()

  private val _themeMode = MutableStateFlow(AppThemeMode.DARK)
  val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

  private val _activeRole = MutableStateFlow(initialPreferredRole ?: UserRole.RENTER)
  val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

  private val _detectedCity = MutableStateFlow(NigeriaLocale.HUB_CITIES.first().name)
  val detectedCity: StateFlow<String> = _detectedCity.asStateFlow()

  private val _detectedCoordinates = MutableStateFlow(
    NigeriaLocale.HUB_CITIES.first().latitude to NigeriaLocale.HUB_CITIES.first().longitude
  )
  val detectedCoordinates: StateFlow<Pair<Double, Double>> = _detectedCoordinates.asStateFlow()

  private val _filterState = MutableStateFlow(ExploreFilterState())
  val filterState: StateFlow<ExploreFilterState> = _filterState.asStateFlow()

  private val _wishlistIds = MutableStateFlow<Set<String>>(emptySet())
  val wishlistIds: StateFlow<Set<String>> = _wishlistIds.asStateFlow()

  private val _activeChatBookingId = MutableStateFlow<String?>(null)
  val activeChatBookingId: StateFlow<String?> = _activeChatBookingId.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  val publicProfile: StateFlow<UiState<PublicProfile?>> =
    profileKycRepository.observePublicProfile(currentUserId)
      .map<PublicProfile?, UiState<PublicProfile?>> { UiState.Success(it) }
      .catch { e ->
        val root = unwrapFirestoreError(e)
        emit(UiState.Error(root.localizedMessage ?: "Failed to load profile"))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val privateProfile: StateFlow<UiState<PrivateProfile?>> =
    profileKycRepository.observePrivateProfile(currentUserId)
      .map<PrivateProfile?, UiState<PrivateProfile?>> { profile ->
        if (profile != null && initialPreferredRole == null) {
          _activeRole.value = UserRole.fromWire(profile.preferredRole)
        }
        UiState.Success(profile)
      }
      .catch { e ->
        val root = unwrapFirestoreError(e)
        emit(UiState.Error(root.localizedMessage ?: "Failed to load account settings"))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val notifications: StateFlow<List<NotificationItem>> =
    profileKycRepository.observeNotifications(currentUserId)
      .catch { e ->
        unwrapFirestoreError(e)
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val allApprovedVehicles: StateFlow<UiState<List<VehicleListing>>> =
    marketplaceRepository.observeApprovedVehicles(currentUserId)
      .map<List<VehicleListing>, UiState<List<VehicleListing>>> { UiState.Success(it) }
      .catch { e ->
        val root = unwrapFirestoreError(e)
        emit(UiState.Error(root.localizedMessage ?: "Failed to load vehicles"))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val filteredVehicles: StateFlow<List<VehicleListing>> =
    combine(allApprovedVehicles, _filterState) { state, filter ->
      val list = (state as? UiState.Success)?.data ?: emptyList()
      val queryLower = filter.query.trim().lowercase()
      val matched = list.filter { v ->
        val matchesQuery = queryLower.isEmpty() ||
          v.fullTitle.lowercase().contains(queryLower) ||
          v.city.lowercase().contains(queryLower) ||
          v.category.lowercase().contains(queryLower) ||
          v.make.lowercase().contains(queryLower)
        val matchesCategory = filter.category == "All" || v.category.equals(filter.category, ignoreCase = true)
        val matchesCity = filter.city == "All" || v.city.equals(filter.city, ignoreCase = true)
        val matchesMake = filter.make == "All" || v.make.equals(filter.make, ignoreCase = true)
        val matchesTransmission = filter.transmission == "Any" || v.transmission.equals(filter.transmission, ignoreCase = true)
        val matchesSeats = filter.minSeats == 0 || v.seats >= filter.minSeats
        val matchesPrice = v.dailyPriceNgn <= filter.maxPriceNgn.toDouble()
        val matchesInstant = !filter.instantBookOnly || v.instantBook
        val matchesSuperhost = !filter.superhostOnly || v.superhost
        matchesQuery && matchesCategory && matchesCity && matchesMake &&
          matchesTransmission && matchesSeats && matchesPrice && matchesInstant && matchesSuperhost
      }
      when (filter.sortOption) {
        VehicleSortOption.FEATURED -> matched
        VehicleSortOption.PRICE_LOW -> matched.sortedBy { it.dailyPriceNgn }
        VehicleSortOption.PRICE_HIGH -> matched.sortedByDescending { it.dailyPriceNgn }
        VehicleSortOption.RATING -> matched.sortedByDescending { it.rating }
        VehicleSortOption.NEWEST -> matched.sortedByDescending { it.year }
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val hostVehicles: StateFlow<List<VehicleListing>> =
    marketplaceRepository.observeHostVehicles(currentUserId)
      .catch { e ->
        unwrapFirestoreError(e)
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val bookings: StateFlow<UiState<List<BookingRecord>>> =
    bookingRepository.observeUserBookings(currentUserId)
      .map<List<BookingRecord>, UiState<List<BookingRecord>>> { UiState.Success(it) }
      .catch { e ->
        val root = unwrapFirestoreError(e)
        emit(UiState.Error(root.localizedMessage ?: "Failed to load trips"))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  @OptIn(ExperimentalCoroutinesApi::class)
  val activeMessages: StateFlow<List<TripMessage>> =
    _activeChatBookingId.flatMapLatest { bookingId ->
      if (bookingId.isNullOrBlank()) {
        flowOf(emptyList())
      } else {
        bookingRepository.observeMessages(bookingId, currentUserId)
          .catch { e ->
            unwrapFirestoreError(e)
            emit(emptyList())
          }
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val allReviews: StateFlow<List<UserReview>> =
    reviewRepository.observeAllReviews(currentUserId)
      .catch { e ->
        unwrapFirestoreError(e)
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val isVerified: StateFlow<Boolean> =
    publicProfile.map { state ->
      (state as? UiState.Success)?.data?.verified == true
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

  val kycStatus: StateFlow<KycStatus> =
    publicProfile.map { state ->
      (state as? UiState.Success)?.data?.kycStatusEnum ?: KycStatus.UNVERIFIED
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), KycStatus.UNVERIFIED)

  val accountStatus: StateFlow<AccountStatus> =
    publicProfile.map { state ->
      (state as? UiState.Success)?.data?.accountStatusEnum ?: AccountStatus.ACTIVE
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AccountStatus.ACTIVE)

  init {
    viewModelScope.launch {
      profileKycRepository.ensureUserBootstrapped()
        .onSuccess {
          if (initialPreferredRole != null) {
            profileKycRepository.updatePreferredRole(initialPreferredRole)
          }
        }
        .onFailure { _toastMessage.tryEmit("Unable to sync user profile: ${it.localizedMessage}") }
    }
  }

  fun setThemeMode(mode: AppThemeMode) {
    _themeMode.value = mode
  }

  fun toggleTheme() {
    _themeMode.value = if (_themeMode.value == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK
  }

  fun switchRole(role: UserRole) {
    _activeRole.value = role
    viewModelScope.launch {
      profileKycRepository.updatePreferredRole(role)
    }
  }

  fun updateFilter(transform: (ExploreFilterState) -> ExploreFilterState) {
    _filterState.value = transform(_filterState.value)
  }

  fun resetFilters() {
    _filterState.value = ExploreFilterState()
  }

  fun toggleWishlist(vehicleId: String) {
    _wishlistIds.value = if (vehicleId in _wishlistIds.value) {
      _wishlistIds.value - vehicleId
    } else {
      _wishlistIds.value + vehicleId
    }
  }

  fun selectChatBooking(bookingId: String?) {
    _activeChatBookingId.value = bookingId
  }

  fun applyDetectedCity(city: String, lat: Double, lng: Double) {
    _detectedCity.value = city
    _detectedCoordinates.value = lat to lng
    _toastMessage.tryEmit("Location updated to $city, Nigeria")
  }

  fun markNotificationsRead() {
    viewModelScope.launch {
      profileKycRepository.markAllNotificationsRead(notifications.value)
    }
  }

  fun submitKyc(submission: KycSubmission, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      profileKycRepository.submitKycVerification(submission)
        .onSuccess {
          _toastMessage.tryEmit("KYC submitted! Pending manual review by VeloDrive Safety.")
          onSuccess()
        }
        .onFailure {
          _toastMessage.tryEmit(it.localizedMessage ?: "KYC submission failed.")
        }
      _isBusy.value = false
    }
  }

  fun createBooking(
    vehicle: VehicleListing,
    startDateIso: String,
    endDateIso: String,
    days: Int,
    plan: ProtectionPlan,
    paymentLast4: String,
    onSuccess: (String) -> Unit,
  ) {
    val profile = (publicProfile.value as? UiState.Success)?.data
    if (profile?.verified != true) {
      _toastMessage.tryEmit("Verify your identity first to book vehicles.")
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      bookingRepository.createBooking(
        vehicle = vehicle,
        renterName = profile.displayName,
        startDateIso = startDateIso,
        endDateIso = endDateIso,
        days = days,
        plan = plan,
        paymentLast4 = paymentLast4,
        isVerified = true,
      ).onSuccess { bookingId ->
        _toastMessage.tryEmit("Reservation secured in VeloDrive Escrow!")
        onSuccess(bookingId)
      }.onFailure {
        _toastMessage.tryEmit(it.localizedMessage ?: "Booking failed.")
      }
      _isBusy.value = false
    }
  }

  fun decideBooking(booking: BookingRecord, approve: Boolean) {
    viewModelScope.launch {
      _isBusy.value = true
      bookingRepository.updateBookingDecision(booking, approve)
        .onSuccess {
          _toastMessage.tryEmit(if (approve) "Booking approved — escrow active." else "Booking declined and refunded.")
        }
        .onFailure {
          _toastMessage.tryEmit(it.localizedMessage ?: "Failed to update booking.")
        }
      _isBusy.value = false
    }
  }

  fun cancelBooking(booking: BookingRecord) {
    viewModelScope.launch {
      _isBusy.value = true
      bookingRepository.cancelPendingBooking(booking)
        .onSuccess { _toastMessage.tryEmit("Booking cancelled and escrow hold refunded.") }
        .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Unable to cancel booking.") }
      _isBusy.value = false
    }
  }

  fun confirmHandover(booking: BookingRecord, enteredPin: String, onCompleted: (Boolean) -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      bookingRepository.submitHandoverVerification(booking, enteredPin, isVerified.value)
        .onSuccess { released ->
          _toastMessage.tryEmit(
            if (released) "Both parties verified! Escrow funds released."
            else "Your handover confirmation is recorded. Waiting for counter-party signoff."
          )
          onCompleted(released)
        }
        .onFailure {
          _toastMessage.tryEmit(it.localizedMessage ?: "Handover verification failed.")
        }
      _isBusy.value = false
    }
  }

  fun sendMessage(booking: BookingRecord, text: String, onSent: () -> Unit) {
    val profile = (publicProfile.value as? UiState.Success)?.data
    if (profile?.verified != true) {
      _toastMessage.tryEmit("Verify your identity before messaging other users.")
      return
    }
    viewModelScope.launch {
      bookingRepository.sendMessage(booking, profile.displayName, text, isVerified = true)
        .onSuccess { result ->
          if (result.redacted && result.warningReason != null) {
            _toastMessage.tryEmit(result.warningReason)
          }
          onSent()
        }
        .onFailure {
          _toastMessage.tryEmit(it.localizedMessage ?: "Failed to send message.")
        }
    }
  }

  fun publishVehicle(draft: NewVehicleDraft, onSuccess: () -> Unit) {
    val profile = (publicProfile.value as? UiState.Success)?.data
    if (profile?.verified != true) {
      _toastMessage.tryEmit("Complete KYC verification before listing a car.")
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      marketplaceRepository.publishVehicle(profile.displayName, draft, isVerified = true)
        .onSuccess {
          _toastMessage.tryEmit("Vehicle published to VeloDrive Nigeria!")
          onSuccess()
        }
        .onFailure {
          _toastMessage.tryEmit(it.localizedMessage ?: "Failed to publish listing.")
        }
      _isBusy.value = false
    }
  }

  fun toggleVehicleStatus(vehicle: VehicleListing) {
    viewModelScope.launch {
      marketplaceRepository.toggleListingStatus(vehicle)
        .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Failed to update listing") }
    }
  }

  fun toggleVehicleInstantBook(vehicle: VehicleListing) {
    viewModelScope.launch {
      marketplaceRepository.toggleInstantBook(vehicle)
        .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Failed to update Instant Book") }
    }
  }

  fun submitReport(targetUserId: String, bookingId: String?, category: String, description: String, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      bookingRepository.submitIncidentReport(targetUserId, bookingId, category, description, isVerified.value)
        .onSuccess {
          _toastMessage.tryEmit("Safety & scam report submitted.")
          onSuccess()
        }
        .onFailure {
          _toastMessage.tryEmit(it.localizedMessage ?: "Failed to submit report.")
        }
      _isBusy.value = false
    }
  }

  fun submitReview(booking: BookingRecord, rating: Int, comment: String, onSuccess: () -> Unit) {
    val profile = (publicProfile.value as? UiState.Success)?.data
    if (profile?.verified != true) {
      _toastMessage.tryEmit("Verify your identity before rating other users.")
      return
    }
    viewModelScope.launch {
      _isBusy.value = true
      reviewRepository.submitReview(
        booking = booking,
        reviewerName = profile.displayName,
        rating = rating,
        rawComment = comment,
        isVerified = true,
      ).onSuccess { sanitized ->
        val msg = if (sanitized.redacted && sanitized.warningReason != null) {
          "Review posted (sensitive info masked): ${sanitized.warningReason}"
        } else {
          "Verified rating & review published!"
        }
        _toastMessage.tryEmit(msg)
        onSuccess()
      }.onFailure {
        _toastMessage.tryEmit(it.localizedMessage ?: "Unable to submit review.")
      }
      _isBusy.value = false
    }
  }
}
