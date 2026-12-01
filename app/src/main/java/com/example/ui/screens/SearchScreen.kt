package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NigeriaLocale
import com.example.data.model.UserReview
import com.example.data.model.VehicleListing
import com.example.data.model.computeReviewSummary
import com.example.ui.components.VehicleMarketplaceCard
import com.example.ui.theme.LocalVeloTrustColors
import com.example.ui.viewmodel.ExploreFilterState
import com.example.ui.viewmodel.VehicleSortOption
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun SearchScreen(
  vehicles: List<VehicleListing>,
  allReviews: List<UserReview> = emptyList(),
  filterState: ExploreFilterState,
  wishlistIds: Set<String>,
  onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
  onResetFilters: () -> Unit,
  onToggleWishlist: (String) -> Unit,
  onSelectVehicle: (VehicleListing) -> Unit,
) {
  val trust = LocalVeloTrustColors.current
  var showInlineFilters by remember { mutableStateOf(false) }
  var showCityMenu by remember { mutableStateOf(false) }
  var showSortMenu by remember { mutableStateOf(false) }
  var showDateMenu by remember { mutableStateOf(false) }

  val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
  val dateChoices = remember {
    (1..5).map { offset ->
      val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
      fmt.format(cal.time)
    }
  }
  var selectedStartDate by remember { mutableStateOf(dateChoices.first()) }

  val makes = listOf("All", "Toyota", "Mercedes-Benz", "Lexus", "BMW", "Porsche", "Land Rover", "Tesla")
  val transmissions = listOf("Any", "Automatic", "Manual")
  val seatChoices = listOf(0 to "Any", 2 to "2+", 4 to "4+", 5 to "5+")

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Keyword search field matching HTML k1
    item {
      OutlinedTextField(
        value = filterState.query,
        onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
        placeholder = { Text("Search make, model, Lagos, Abuja...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (filterState.query.isNotBlank()) {
            IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
              Icon(Icons.Default.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("search_keyword_input"),
      )
    }

    // 2-column Nigerian City + Start Date row matching HTML k1
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(modifier = Modifier.weight(1f)) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { showCityMenu = true }
              .testTag("search_city_selector"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, trust.line),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Default.LocationOn, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(16.dp))
              Text(
                text = if (filterState.city == "All") "All Nigeria" else filterState.city,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          DropdownMenu(expanded = showCityMenu, onDismissRequest = { showCityMenu = false }) {
            DropdownMenuItem(
              text = { Text("All Nigeria") },
              onClick = {
                onUpdateFilter { it.copy(city = "All") }
                showCityMenu = false
              },
            )
            NigeriaLocale.CITY_NAMES.forEach { cityName ->
              DropdownMenuItem(
                text = { Text(cityName) },
                onClick = {
                  onUpdateFilter { it.copy(city = cityName) }
                  showCityMenu = false
                },
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f)) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { showDateMenu = true }
              .testTag("search_date_selector"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, trust.line),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(16.dp))
              Text(
                text = selectedStartDate,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
              )
            }
          }
          DropdownMenu(expanded = showDateMenu, onDismissRequest = { showDateMenu = false }) {
            dateChoices.forEach { iso ->
              DropdownMenuItem(
                text = { Text(iso) },
                onClick = {
                  selectedStartDate = iso
                  showDateMenu = false
                },
              )
            }
          }
        }
      }
    }

    // Quick Action Bar: Filters toggle, Instant toggle, Sort dropdown
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { showInlineFilters = !showInlineFilters }
            .testTag("search_filters_toggle"),
          shape = RoundedCornerShape(50),
          color = if (showInlineFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              Icons.Default.Tune,
              contentDescription = null,
              tint = if (showInlineFilters) MaterialTheme.colorScheme.onPrimary else trust.fg2,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = "Filters",
              style = MaterialTheme.typography.labelMedium,
              color = if (showInlineFilters) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onUpdateFilter { it.copy(instantBookOnly = !it.instantBookOnly) } }
            .testTag("search_instant_toggle"),
          shape = RoundedCornerShape(50),
          color = if (filterState.instantBookOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              Icons.Default.Bolt,
              contentDescription = null,
              tint = if (filterState.instantBookOnly) MaterialTheme.colorScheme.onPrimary else trust.fg2,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = "Instant",
              style = MaterialTheme.typography.labelMedium,
              color = if (filterState.instantBookOnly) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Box {
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable { showSortMenu = true }
              .testTag("search_sort_button"),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, trust.line),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(Icons.Default.SwapVert, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(15.dp))
              Text(
                text = filterState.sortOption.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
              )
            }
          }
          DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
            VehicleSortOption.entries.forEach { option ->
              DropdownMenuItem(
                text = { Text(option.label) },
                onClick = {
                  onUpdateFilter { it.copy(sortOption = option) }
                  showSortMenu = false
                },
              )
            }
          }
        }
      }
    }

    // Expandable Inline Filters Card matching HTML k1
    item {
      AnimatedVisibility(visible = showInlineFilters) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Marketplace Filters", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              TextButton(onClick = onResetFilters) {
                Text("Reset")
              }
            }

            Column {
              Text(
                text = "Max Daily Rate: ${NigeriaLocale.formatNaira(filterState.maxPriceNgn.toDouble())} / day",
                style = MaterialTheme.typography.bodySmall,
                color = trust.fg2,
              )
              Slider(
                value = filterState.maxPriceNgn,
                onValueChange = { value -> onUpdateFilter { it.copy(maxPriceNgn = value) } },
                valueRange = 15_000f..1_000_000f,
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Make", style = MaterialTheme.typography.labelMedium, color = trust.fg2)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(makes) { make ->
                  val active = filterState.make.equals(make, ignoreCase = true)
                  FilterChipPill(
                    label = make,
                    active = active,
                    onClick = { onUpdateFilter { it.copy(make = make) } },
                  )
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Transmission", style = MaterialTheme.typography.labelMedium, color = trust.fg2)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                transmissions.forEach { tr ->
                  FilterChipPill(
                    label = tr,
                    active = filterState.transmission == tr,
                    onClick = { onUpdateFilter { it.copy(transmission = tr) } },
                  )
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Min Seats", style = MaterialTheme.typography.labelMedium, color = trust.fg2)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                seatChoices.forEach { (seats, label) ->
                  FilterChipPill(
                    label = label,
                    active = filterState.minSeats == seats,
                    onClick = { onUpdateFilter { it.copy(minSeats = seats) } },
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      Text(
        text = "Found ${vehicles.size} ${if (vehicles.size == 1) "vehicle" else "vehicles"}",
        style = MaterialTheme.typography.titleSmall,
        color = trust.fg2,
      )
    }

    if (vehicles.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, trust.line),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = trust.fg2, modifier = Modifier.size(34.dp))
            Text("No matching vehicles in Nigeria", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "Adjust your Naira price limit or city filter, or check back as verified hosts publish cars.",
              style = MaterialTheme.typography.bodySmall,
              color = trust.fg3,
            )
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onResetFilters) {
              Text("Reset Filters")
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

@Composable
private fun FilterChipPill(
  label: String,
  active: Boolean,
  onClick: () -> Unit,
) {
  val trust = LocalVeloTrustColors.current
  Surface(
    modifier = Modifier
      .clip(RoundedCornerShape(50))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(50),
    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else trust.line),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (active) MaterialTheme.colorScheme.onPrimary else trust.fg2,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
    )
  }
}
