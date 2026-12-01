package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.KycStatus
import com.example.data.model.NigeriaLocale
import com.example.data.model.UserReview
import com.example.data.model.VehicleListing
import com.example.data.model.computeReviewSummary
import com.example.ui.components.VehicleMarketplaceCard
import com.example.ui.components.VerificationRequiredBanner
import com.example.ui.theme.LocalVeloTrustColors
import com.example.ui.viewmodel.ExploreFilterState

@Composable
fun ExploreScreen(
  vehicles: List<VehicleListing>,
  allReviews: List<UserReview> = emptyList(),
  filterState: ExploreFilterState,
  detectedCity: String,
  isVerified: Boolean,
  kycStatus: KycStatus = if (isVerified) KycStatus.VERIFIED else KycStatus.UNVERIFIED,
  kycRejectionReason: String? = null,
  wishlistIds: Set<String>,
  onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
  onNavigateToSearch: () -> Unit,
  onVerifyNow: () -> Unit,
  onSwitchToOwnerToList: () -> Unit,
  onToggleWishlist: (String) -> Unit,
  onSelectVehicle: (VehicleListing) -> Unit,
) {
  val trust = LocalVeloTrustColors.current
  val categories = listOf("All", "Electric", "Sports", "Luxury", "SUV")

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // HTML Vf: Title + Location Search Trigger Card
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "Find your next drive",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.SemiBold,
        )

        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onNavigateToSearch)
            .testTag("explore_location_search_trigger"),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = trust.fg2,
                modifier = Modifier.size(20.dp),
              )
              Column {
                Text(
                  text = "Location",
                  style = MaterialTheme.typography.labelSmall,
                  color = trust.fg3,
                )
                Text(
                  text = if (filterState.city != "All") "${filterState.city}, Nigeria" else "$detectedCity, Nigeria",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Medium,
                )
              }
            }

            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Open search filters",
                tint = trust.fg2,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }

    // KYC Banner when unverified / pending / rejected
    if (!isVerified) {
      item {
        VerificationRequiredBanner(
          onVerifyNow = onVerifyNow,
          kycStatus = kycStatus,
          rejectionReason = kycRejectionReason,
        )
      }
    }

    // Nigerian Hub City Chips
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(NigeriaLocale.CITY_NAMES) { cityName ->
          val active = filterState.city.equals(cityName, ignoreCase = true)
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable {
                onUpdateFilter { it.copy(city = cityName) }
                onNavigateToSearch()
              }
              .testTag("explore_city_chip_${cityName.lowercase().replace(" ", "_")}"),
            shape = RoundedCornerShape(50),
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, trust.line),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else trust.fg2,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = cityName,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }

    // Category Pills matching HTML Vf
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(categories) { category ->
          val active = filterState.category.equals(category, ignoreCase = true)
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable { onUpdateFilter { it.copy(category = category) } }
              .testTag("category_chip_${category.lowercase()}"),
            shape = RoundedCornerShape(50),
            color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.onBackground else trust.line),
          ) {
            Text(
              text = category,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
              color = if (active) MaterialTheme.colorScheme.background else trust.fg2,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
          }
        }
      }
    }

    // Section Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Popular in Nigeria",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "${vehicles.size} available",
          style = MaterialTheme.typography.labelMedium,
          color = trust.fg3,
        )
      }
    }

    if (vehicles.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = null,
                tint = trust.fg2,
                modifier = Modifier.size(26.dp),
              )
            }
            Text(
              text = "No cars listed in Nigeria yet",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "All demo listings have been removed. Verified Nigerian hosts can publish live vehicles in Owner mode.",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Button(
              onClick = if (isVerified) onSwitchToOwnerToList else onVerifyNow,
              enabled = isVerified || kycStatus != KycStatus.PENDING,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.testTag("explore_empty_cta_button"),
            ) {
              Text(
                when {
                  isVerified -> "List a Car in Owner Mode"
                  kycStatus == KycStatus.PENDING -> "KYC Under Admin Review"
                  kycStatus == KycStatus.REJECTED -> "Fix & Resubmit KYC"
                  else -> "Verify ID to List or Book"
                }
              )
            }
          }
        }
      }
    } else {
      items(vehicles, key = { it.id }) { vehicle ->
        val summary = remember(allReviews, vehicle.id) {
          computeReviewSummary(allReviews.filter { it.vehicleId == vehicle.id })
        }
        VehicleMarketplaceCard(
          vehicle = vehicle,
          isWishlisted = vehicle.id in wishlistIds,
          onToggleWishlist = { onToggleWishlist(vehicle.id) },
          onClick = { onSelectVehicle(vehicle) },
          ratingSummary = summary,
        )
      }
    }
  }
}
