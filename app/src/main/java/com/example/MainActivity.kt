package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.UiState
import com.example.data.model.AccountStatus
import com.example.data.model.AppThemeMode
import com.example.data.model.KycStatus
import com.example.data.model.UserRole
import com.example.data.model.VehicleListing
import com.example.data.repository.AuthRepository
import com.example.data.repository.BookingRepository
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.ProfileKycRepository
import com.example.data.repository.ReviewRepository
import com.example.data.repository.authStateFlow
import com.example.ui.components.HowVeloDriveWorksSheet
import com.example.ui.components.VeloTopHeader
import com.example.ui.components.VerificationRequiredDialog
import com.example.ui.screens.AddVehicleWizardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HostDashboardScreen
import com.example.ui.screens.HostGarageScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.KycVerificationScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.TripsScreen
import com.example.ui.screens.VehicleDetailScreen
import com.example.ui.theme.LocalVeloTrustColors
import com.example.ui.theme.VeloDriveTheme
import com.example.ui.viewmodel.VeloDriveViewModel
import com.example.util.LocationLocaleHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val authRepository = remember { AuthRepository() }
      val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser
      )
      var selectedRoleIntent by remember { mutableStateOf(UserRole.RENTER) }

      LaunchedEffect(Unit) {
        authRepository.attemptSilentSignIn(applicationContext)
      }

      val user = currentUser
      if (user == null) {
        VeloDriveTheme(themeMode = AppThemeMode.DARK) {
          AuthScreen(
            authRepository = authRepository,
            selectedRoleIntent = selectedRoleIntent,
            onSelectRoleIntent = { selectedRoleIntent = it },
            onAuthSuccess = {},
          )
        }
      } else {
        key(user.uid) {
          val viewModel: VeloDriveViewModel = viewModel(
            key = user.uid,
            factory = viewModelFactory {
              initializer {
                val db = FirebaseFirestore.getInstance(
                  applicationContext.getString(R.string.firestore_database_id)
                )
                VeloDriveViewModel(
                  currentUserId = user.uid,
                  profileKycRepository = ProfileKycRepository(db, applicationContext),
                  marketplaceRepository = MarketplaceRepository(db),
                  bookingRepository = BookingRepository(db),
                  reviewRepository = ReviewRepository(db),
                  initialPreferredRole = selectedRoleIntent,
                )
              }
            },
          )
          VeloDriveRoot(
            userId = user.uid,
            initialEmailVerified = user.isEmailVerified,
            authRepository = authRepository,
            viewModel = viewModel,
          )
        }
      }
    }
  }
}

private data class NavDestination(
  val index: Int,
  val label: String,
  val icon: ImageVector,
  val testTag: String,
  val badgeCount: Int = 0,
)

@Composable
private fun VeloDriveRoot(
  userId: String,
  initialEmailVerified: Boolean,
  authRepository: AuthRepository,
  viewModel: VeloDriveViewModel,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  var isEmailVerified by remember(userId) { mutableStateOf(initialEmailVerified) }

  val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
  val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
  val publicProfileState by viewModel.publicProfile.collectAsStateWithLifecycle()
  val privateProfileState by viewModel.privateProfile.collectAsStateWithLifecycle()
  val notifications by viewModel.notifications.collectAsStateWithLifecycle()
  val filteredVehicles by viewModel.filteredVehicles.collectAsStateWithLifecycle()
  val hostVehicles by viewModel.hostVehicles.collectAsStateWithLifecycle()
  val bookingsState by viewModel.bookings.collectAsStateWithLifecycle()
  val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
  val activeChatBookingId by viewModel.activeChatBookingId.collectAsStateWithLifecycle()
  val detectedCity by viewModel.detectedCity.collectAsStateWithLifecycle()
  val detectedCoordinates by viewModel.detectedCoordinates.collectAsStateWithLifecycle()
  val filterState by viewModel.filterState.collectAsStateWithLifecycle()
  val wishlistIds by viewModel.wishlistIds.collectAsStateWithLifecycle()
  val allReviews by viewModel.allReviews.collectAsStateWithLifecycle()
  val isVerified by viewModel.isVerified.collectAsStateWithLifecycle()
  val kycStatus by viewModel.kycStatus.collectAsStateWithLifecycle()
  val accountStatus by viewModel.accountStatus.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val myReceivedReviews = remember(allReviews, userId) {
    allReviews.filter { it.targetUserId == userId }
  }

  val publicProfile = (publicProfileState as? UiState.Success)?.data
  val privateProfile = (privateProfileState as? UiState.Success)?.data
  val kycRejectionReason = publicProfile?.kycRejectionReason
  val bookings = (bookingsState as? UiState.Success)?.data ?: emptyList()
  val unreadNotifications = notifications.count { it.unread }
  val activeTripsCount = remember(bookings, userId) {
    bookings.count {
      (it.renterId == userId || it.ownerId == userId) &&
        it.status in listOf("pending", "confirmed", "active")
    }
  }
  val pendingHostRequestsCount = remember(bookings, userId) {
    bookings.count { it.ownerId == userId && it.status == "pending" }
  }
  val selectedChatBooking = remember(bookings, activeChatBookingId) {
    bookings.firstOrNull { it.id == activeChatBookingId }
  }

  var selectedTab by remember { mutableIntStateOf(0) }
  var detailVehicle by remember { mutableStateOf<VehicleListing?>(null) }
  var checkoutVehicle by remember { mutableStateOf<VehicleListing?>(null) }
  var showKycScreen by remember { mutableStateOf(false) }
  var showAddCarWizard by remember { mutableStateOf(false) }

  var verificationPromptAction by remember { mutableStateOf<String?>(null) }
  var showNotificationsSheet by remember { mutableStateOf(false) }
  var showGuideSheet by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    viewModel.toastMessage.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  LaunchedEffect(userId) {
    if (!isEmailVerified) {
      authRepository.refreshEmailVerification().onSuccess { verified ->
        isEmailVerified = verified
      }
    }
  }

  LaunchedEffect(Unit) {
    val granted = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    if (granted) {
      LocationLocaleHelper.detectNigerianCity(context)?.let { detected ->
        viewModel.applyDetectedCity(detected.city, detected.latitude, detected.longitude)
      }
    }
  }

  val resendVerificationEmail: () -> Unit = {
    scope.launch {
      authRepository.resendVerificationEmail()
        .onSuccess { snackbarHostState.showSnackbar("Verification link sent to your email.") }
        .onFailure { err -> snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to send verification email.") }
    }
  }

  val refreshVerificationStatus: () -> Unit = {
    scope.launch {
      authRepository.refreshEmailVerification()
        .onSuccess { verified ->
          isEmailVerified = verified
          snackbarHostState.showSnackbar(
            if (verified) "Email verified! You can now complete KYC."
            else "Email still unverified. Open the link in your inbox first."
          )
        }
        .onFailure { err ->
          snackbarHostState.showSnackbar(err.localizedMessage ?: "Unable to refresh verification status.")
        }
    }
  }

  val navItems = remember(activeRole, activeTripsCount, pendingHostRequestsCount) {
    if (activeRole == UserRole.RENTER) {
      listOf(
        NavDestination(0, "Explore", Icons.Default.Explore, "nav_explore"),
        NavDestination(1, "Search", Icons.Default.Search, "nav_search"),
        NavDestination(2, "Trips", Icons.Default.DirectionsCar, "nav_trips", badgeCount = activeTripsCount),
        NavDestination(3, "Inbox", Icons.AutoMirrored.Filled.Chat, "nav_inbox"),
        NavDestination(4, "Profile", Icons.Default.Person, "nav_profile"),
      )
    } else {
      listOf(
        NavDestination(0, "Earnings", Icons.Default.Analytics, "nav_host_dashboard"),
        NavDestination(1, "Garage", Icons.Default.Garage, "nav_host_garage"),
        NavDestination(2, "Inbox", Icons.AutoMirrored.Filled.Chat, "nav_inbox", badgeCount = pendingHostRequestsCount),
        NavDestination(3, "Profile", Icons.Default.Person, "nav_profile"),
      )
    }
  }

  val openKycOrNotify: () -> Unit = {
    when (kycStatus) {
      KycStatus.PENDING -> scope.launch {
        snackbarHostState.showSnackbar("Your KYC is currently pending manual admin review.")
      }
      KycStatus.VERIFIED -> scope.launch {
        snackbarHostState.showSnackbar("Your FRSC identity is already verified.")
      }
      else -> showKycScreen = true
    }
  }

  val inboxTabIndex = if (activeRole == UserRole.RENTER) 3 else 2

  VeloDriveTheme(themeMode = themeMode) {
    val trust = LocalVeloTrustColors.current
    if (publicProfile?.isBannedOrSuspended == true) {
      AccountLockedScreen(
        accountStatus = accountStatus,
        reason = publicProfile.banReason,
        onSignOut = { scope.launch { authRepository.signOut(context) } },
      )
      return@VeloDriveTheme
    }

    Box(modifier = Modifier.fillMaxSize()) {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets.statusBars,
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          bottomBar = {
            if (!isExpanded) {
              NavigationBar(
                windowInsets = WindowInsets.navigationBars,
                containerColor = MaterialTheme.colorScheme.surface,
              ) {
                navItems.forEach { item ->
                  NavigationBarItem(
                    selected = selectedTab == item.index,
                    onClick = {
                      if (item.index != inboxTabIndex) viewModel.selectChatBooking(null)
                      selectedTab = item.index
                    },
                    icon = {
                      if (item.badgeCount > 0) {
                        BadgedBox(badge = { Badge { Text("${item.badgeCount}") } }) {
                          Icon(item.icon, contentDescription = item.label)
                        }
                      } else {
                        Icon(item.icon, contentDescription = item.label)
                      }
                    },
                    label = { Text(item.label, maxLines = 1) },
                    modifier = Modifier.testTag(item.testTag),
                  )
                }
              }
            }
          },
        ) { innerPadding ->
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
          ) {
            if (isExpanded) {
              NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                navItems.forEach { item ->
                  NavigationRailItem(
                    selected = selectedTab == item.index,
                    onClick = {
                      if (item.index != inboxTabIndex) viewModel.selectChatBooking(null)
                      selectedTab = item.index
                    },
                    icon = {
                      if (item.badgeCount > 0) {
                        BadgedBox(badge = { Badge { Text("${item.badgeCount}") } }) {
                          Icon(item.icon, contentDescription = item.label)
                        }
                      } else {
                        Icon(item.icon, contentDescription = item.label)
                      }
                    },
                    label = { Text(item.label, maxLines = 1) },
                    modifier = Modifier.testTag(item.testTag),
                  )
                }
              }
            }

            Box(
              modifier = Modifier.weight(1f).fillMaxSize(),
              contentAlignment = Alignment.TopCenter,
            ) {
              Column(modifier = Modifier.widthIn(max = 880.dp).fillMaxSize()) {
                VeloTopHeader(
                  publicProfile = publicProfile,
                  isVerified = isVerified,
                  kycStatus = kycStatus,
                  unreadNotificationsCount = unreadNotifications,
                  isDarkTheme = trust.isDark,
                  onOpenKyc = openKycOrNotify,
                  onOpenGuide = { showGuideSheet = true },
                  onToggleTheme = viewModel::toggleTheme,
                  onOpenNotifications = { showNotificationsSheet = true },
                )

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                  if (activeRole == UserRole.RENTER) {
                    when (selectedTab) {
                      0 -> ExploreScreen(
                        vehicles = filteredVehicles,
                        allReviews = allReviews,
                        filterState = filterState,
                        detectedCity = detectedCity,
                        isVerified = isVerified,
                        kycStatus = kycStatus,
                        kycRejectionReason = kycRejectionReason,
                        wishlistIds = wishlistIds,
                        onUpdateFilter = viewModel::updateFilter,
                        onNavigateToSearch = { selectedTab = 1 },
                        onVerifyNow = openKycOrNotify,
                        onSwitchToOwnerToList = {
                          viewModel.switchRole(UserRole.OWNER)
                          selectedTab = 1
                        },
                        onToggleWishlist = viewModel::toggleWishlist,
                        onSelectVehicle = { detailVehicle = it },
                      )

                      1 -> SearchScreen(
                        vehicles = filteredVehicles,
                        allReviews = allReviews,
                        filterState = filterState,
                        wishlistIds = wishlistIds,
                        onUpdateFilter = viewModel::updateFilter,
                        onResetFilters = viewModel::resetFilters,
                        onToggleWishlist = viewModel::toggleWishlist,
                        onSelectVehicle = { detailVehicle = it },
                      )

                      2 -> TripsScreen(
                        bookings = bookings,
                        reviews = allReviews,
                        currentUserId = userId,
                        isVerified = isVerified,
                        kycStatus = kycStatus,
                        kycRejectionReason = kycRejectionReason,
                        isBusy = isBusy,
                        onVerifyNow = openKycOrNotify,
                        onRequireVerification = { action -> verificationPromptAction = action },
                        onOpenChat = { booking ->
                          if (!isVerified) {
                            verificationPromptAction = "messaging hosts and renters"
                          } else {
                            viewModel.selectChatBooking(booking.id)
                            selectedTab = 3
                          }
                        },
                        onConfirmHandover = viewModel::confirmHandover,
                        onCancelBooking = viewModel::cancelBooking,
                        onSubmitReport = { targetId, bookingId, category, description ->
                          viewModel.submitReport(targetId, bookingId, category, description) {}
                        },
                        onSubmitReview = viewModel::submitReview,
                      )

                      3 -> InboxScreen(
                        bookings = bookings,
                        selectedBooking = selectedChatBooking,
                        messages = activeMessages,
                        currentUserId = userId,
                        isVerified = isVerified,
                        kycStatus = kycStatus,
                        kycRejectionReason = kycRejectionReason,
                        onVerifyNow = openKycOrNotify,
                        onSelectBooking = { booking -> viewModel.selectChatBooking(booking?.id) },
                        onSendMessage = viewModel::sendMessage,
                        onSubmitReport = { targetId, bookingId, category, description ->
                          viewModel.submitReport(targetId, bookingId, category, description) {}
                        },
                      )

                      else -> ProfileScreen(
                        publicProfile = publicProfile,
                        privateProfile = privateProfile,
                        receivedReviews = myReceivedReviews,
                        activeRole = activeRole,
                        detectedCity = detectedCity,
                        themeMode = themeMode,
                        unreadNotifications = unreadNotifications,
                        isEmailVerified = isEmailVerified,
                        onResendVerificationEmail = resendVerificationEmail,
                        onRefreshVerificationStatus = refreshVerificationStatus,
                        onStartKyc = openKycOrNotify,
                        onSwitchRole = { role ->
                          viewModel.switchRole(role)
                          selectedTab = 0
                        },
                        onSelectTheme = viewModel::setThemeMode,
                        onOpenNotifications = { showNotificationsSheet = true },
                        onOpenGuide = { showGuideSheet = true },
                        onSignOut = { scope.launch { authRepository.signOut(context) } },
                      )
                    }
                  } else {
                    when (selectedTab) {
                      0 -> HostDashboardScreen(
                        hostBookings = bookings,
                        hostVehicles = hostVehicles,
                        allReviews = allReviews,
                        currentUserId = userId,
                        isVerified = isVerified,
                        kycStatus = kycStatus,
                        kycRejectionReason = kycRejectionReason,
                        isBusy = isBusy,
                        onVerifyNow = openKycOrNotify,
                        onRequireVerification = { action -> verificationPromptAction = action },
                        onSwitchToRenter = {
                          viewModel.switchRole(UserRole.RENTER)
                          selectedTab = 0
                        },
                        onDecideBooking = viewModel::decideBooking,
                        onConfirmHandover = viewModel::confirmHandover,
                        onSubmitReview = viewModel::submitReview,
                        onAddCar = {
                          if (!isVerified) {
                            verificationPromptAction = "listing a vehicle"
                          } else {
                            showAddCarWizard = true
                          }
                        },
                      )

                      1 -> HostGarageScreen(
                        vehicles = hostVehicles,
                        allReviews = allReviews,
                        isVerified = isVerified,
                        kycStatus = kycStatus,
                        kycRejectionReason = kycRejectionReason,
                        onVerifyNow = openKycOrNotify,
                        onAddCar = {
                          if (!isVerified) {
                            verificationPromptAction = "listing a vehicle"
                          } else {
                            showAddCarWizard = true
                          }
                        },
                        onToggleStatus = viewModel::toggleVehicleStatus,
                        onToggleInstantBook = viewModel::toggleVehicleInstantBook,
                      )

                      2 -> InboxScreen(
                        bookings = bookings,
                        selectedBooking = selectedChatBooking,
                        messages = activeMessages,
                        currentUserId = userId,
                        isVerified = isVerified,
                        kycStatus = kycStatus,
                        kycRejectionReason = kycRejectionReason,
                        onVerifyNow = openKycOrNotify,
                        onSelectBooking = { booking -> viewModel.selectChatBooking(booking?.id) },
                        onSendMessage = viewModel::sendMessage,
                        onSubmitReport = { targetId, bookingId, category, description ->
                          viewModel.submitReport(targetId, bookingId, category, description) {}
                        },
                      )

                      else -> ProfileScreen(
                        publicProfile = publicProfile,
                        privateProfile = privateProfile,
                        receivedReviews = myReceivedReviews,
                        activeRole = activeRole,
                        detectedCity = detectedCity,
                        themeMode = themeMode,
                        unreadNotifications = unreadNotifications,
                        isEmailVerified = isEmailVerified,
                        onResendVerificationEmail = resendVerificationEmail,
                        onRefreshVerificationStatus = refreshVerificationStatus,
                        onStartKyc = openKycOrNotify,
                        onSwitchRole = { role ->
                          viewModel.switchRole(role)
                          selectedTab = 0
                        },
                        onSelectTheme = viewModel::setThemeMode,
                        onOpenNotifications = { showNotificationsSheet = true },
                        onOpenGuide = { showGuideSheet = true },
                        onSignOut = { scope.launch { authRepository.signOut(context) } },
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      detailVehicle?.let { vehicle ->
        val vehicleReviews = remember(allReviews, vehicle.id) {
          allReviews.filter { it.vehicleId == vehicle.id }
        }
        val hostReviews = remember(allReviews, vehicle.ownerId) {
          allReviews.filter { it.targetUserId == vehicle.ownerId }
        }
        VehicleDetailScreen(
          vehicle = vehicle,
          vehicleReviews = vehicleReviews,
          hostReviews = hostReviews,
          isVerified = isVerified,
          isWishlisted = vehicle.id in wishlistIds,
          onToggleWishlist = { viewModel.toggleWishlist(vehicle.id) },
          onBack = { detailVehicle = null },
          onRequireVerification = { reason -> verificationPromptAction = reason },
          onMessageHost = {
            val existingBooking = bookings.firstOrNull {
              it.vehicleId == vehicle.id && (it.renterId == userId || it.ownerId == userId)
            }
            if (existingBooking != null) {
              detailVehicle = null
              viewModel.switchRole(UserRole.RENTER)
              viewModel.selectChatBooking(existingBooking.id)
              selectedTab = 3
            } else {
              scope.launch {
                snackbarHostState.showSnackbar("Reserve this vehicle first to open verified escrow chat with ${vehicle.ownerName}.")
              }
            }
          },
          onProceedToCheckout = {
            checkoutVehicle = vehicle
            detailVehicle = null
          },
        )
      }

      checkoutVehicle?.let { vehicle ->
        CheckoutScreen(
          vehicle = vehicle,
          isBusy = isBusy,
          onBack = { checkoutVehicle = null },
          onConfirmBooking = { startIso, endIso, days, plan, last4 ->
            viewModel.createBooking(vehicle, startIso, endIso, days, plan, last4) {
              checkoutVehicle = null
              viewModel.switchRole(UserRole.RENTER)
              selectedTab = 2
            }
          },
        )
      }

      if (showAddCarWizard) {
        AddVehicleWizardScreen(
          defaultCity = detectedCity,
          defaultCoordinates = detectedCoordinates,
          isBusy = isBusy,
          onPublish = { draft ->
            viewModel.publishVehicle(draft) {
              showAddCarWizard = false
              viewModel.switchRole(UserRole.OWNER)
              selectedTab = 1
            }
          },
          onBack = { showAddCarWizard = false },
        )
      }

      if (showKycScreen) {
        KycVerificationScreen(
          initialName = publicProfile?.displayName.orEmpty(),
          rejectionReason = kycRejectionReason,
          isEmailVerified = isEmailVerified,
          isSubmitting = isBusy,
          onResendVerificationEmail = resendVerificationEmail,
          onRefreshVerificationStatus = refreshVerificationStatus,
          onSubmitKyc = { submission ->
            viewModel.submitKyc(submission) {
              showKycScreen = false
            }
          },
          onBack = { showKycScreen = false },
        )
      }

      verificationPromptAction?.let { actionName ->
        VerificationRequiredDialog(
          attemptedAction = actionName,
          kycStatus = kycStatus,
          rejectionReason = kycRejectionReason,
          onStartKyc = {
            verificationPromptAction = null
            openKycOrNotify()
          },
          onDismiss = { verificationPromptAction = null },
        )
      }

      if (showNotificationsSheet) {
        NotificationsSheet(
          notifications = notifications,
          onMarkRead = viewModel::markNotificationsRead,
          onDismiss = { showNotificationsSheet = false },
        )
      }

      if (showGuideSheet) {
        HowVeloDriveWorksSheet(onDismiss = { showGuideSheet = false })
      }
    }
  }
}

@Composable
private fun AccountLockedScreen(
  accountStatus: AccountStatus,
  reason: String?,
  onSignOut: () -> Unit,
) {
  val trust = LocalVeloTrustColors.current
  val isBanned = accountStatus == AccountStatus.BANNED
  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, trust.alert.copy(alpha = 0.55f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(trust.alertContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.Block,
              contentDescription = null,
              tint = trust.alert,
              modifier = Modifier.size(32.dp),
            )
          }
          Text(
            text = if (isBanned) "Account Permanently Banned" else "Account Temporarily Suspended",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          Text(
            text = reason?.takeIf { it.isNotBlank() }
              ?: "Access to VeloDrive Nigeria has been restricted by the Trust & Safety team due to a marketplace policy violation.",
            style = MaterialTheme.typography.bodyMedium,
            color = trust.fg2,
            textAlign = TextAlign.Center,
          )
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
          ) {
            Text(
              text = "All bookings, messaging, and new listings are blocked for restricted accounts and linked FRSC license hashes.",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
          }
          OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("banned_sign_out_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign Out")
          }
        }
      }
    }
  }
}
