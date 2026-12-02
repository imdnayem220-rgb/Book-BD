package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.OfferDealCard
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.BookInfo
import com.example.ui.theme.BookInfoSoft
import com.example.ui.theme.BookTextPrimary

@Composable
fun ExploreScreen(
    services: List<ServiceListing>,
    offers: List<OfferDeal>,
    enabledCategories: Set<BookingCategory>,
    selectedCategory: BookingCategory?,
    selectedCity: BdCity,
    searchQuery: String,
    favoriteIds: List<String>,
    language: AppLanguage,
    strings: AppStrings,
    onSelectCategory: (BookingCategory?) -> Unit,
    onSelectCity: (BdCity) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenService: (String) -> Unit,
    onRedeemOffer: (OfferDeal) -> Unit
) {
    var subFilter by remember(selectedCategory) { mutableStateOf("All") }
    var transportTab by remember { mutableStateOf("Packages") }

    val subFilterOptions = remember(selectedCategory) {
        when (selectedCategory) {
            BookingCategory.RESTAURANT_HOTEL -> listOf("All", "Restaurants", "Hotels")
            BookingCategory.TURF -> listOf("All", "Football Turf", "Cricket Turf")
            BookingCategory.MOVIES -> listOf("All", "Now Showing", "Upcoming")
            BookingCategory.SPORTS -> listOf("All", "Cricket", "Football")
            BookingCategory.TRAVEL_TOUR -> listOf("All", "Group Tour", "Family Tour", "Adventure Tour")
            BookingCategory.EVENTS -> listOf("All", "Concert", "Conference", "Cultural")
            else -> emptyList()
        }
    }

    val filteredServices = remember(services, enabledCategories, selectedCategory, selectedCity, searchQuery, subFilter) {
        services.filter { svc ->
            enabledCategories.contains(svc.category) &&
                (selectedCategory == null || svc.category == selectedCategory) &&
                (selectedCity == BdCity.ALL || svc.city == selectedCity) &&
                (searchQuery.isBlank() ||
                    svc.title.contains(searchQuery, ignoreCase = true) ||
                    svc.titleBn.contains(searchQuery, ignoreCase = true) ||
                    svc.providerName.contains(searchQuery, ignoreCase = true) ||
                    svc.area.contains(searchQuery, ignoreCase = true) ||
                    svc.tag.contains(searchQuery, ignoreCase = true)) &&
                when (subFilter) {
                    "Restaurants" -> svc.subType == SubType.RESTAURANT
                    "Hotels" -> svc.subType == SubType.HOTEL
                    "Football Turf" -> svc.turfDetails?.sportType?.contains("Football", true) == true
                    "Cricket Turf" -> svc.turfDetails?.sportType?.contains("Cricket", true) == true
                    "Now Showing" -> svc.movieDetails?.isUpcoming == false
                    "Upcoming" -> svc.movieDetails?.isUpcoming == true
                    "Cricket" -> svc.sportsDetails?.sport == "Cricket"
                    "Football" -> svc.sportsDetails?.sport == "Football"
                    "Group Tour" -> svc.tourDetails?.tourType?.contains("Group", true) == true
                    "Family Tour" -> svc.tourDetails?.tourType?.contains("Family", true) == true
                    "Adventure Tour" -> svc.tourDetails?.tourType?.contains("Adventure", true) == true
                    "Concert" -> svc.eventDetails?.eventType == "Concert"
                    "Conference" -> svc.eventDetails?.eventType == "Conference"
                    "Cultural" -> svc.eventDetails?.eventType == "Cultural"
                    else -> true
                }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search + Category + City Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchPlaceholder, maxLines = 1) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input")
            )

            // Category Filter Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text(strings.allTab) },
                    modifier = Modifier.testTag("filter_cat_all")
                )
                BookingCategory.entries.filter { enabledCategories.contains(it) }.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        leadingIcon = {
                            Icon(categoryIcon(cat), contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(cat.shortTitle(language)) },
                        modifier = Modifier.testTag("filter_cat_${cat.id}")
                    )
                }
            }

            // City Filter Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BdCity.entries.forEach { city ->
                    FilterChip(
                        selected = selectedCity == city,
                        onClick = { onSelectCity(city) },
                        label = { Text(city.label(language)) },
                        modifier = Modifier.testTag("filter_city_${city.name}")
                    )
                }
            }

            if (subFilterOptions.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subFilterOptions.forEach { option ->
                        FilterChip(
                            selected = subFilter == option,
                            onClick = { subFilter = option },
                            label = { Text(option) }
                        )
                    }
                }
            }
        }

        // Module 3: If Discounts & Offers selected directly, display offers list
        if (selectedCategory == BookingCategory.OFFERS) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 300.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(offers, key = { it.id }) { offer ->
                    OfferDealCard(
                        offer = offer,
                        language = language,
                        strings = strings,
                        onViewDeal = {
                            if (offer.linkedServiceId != null) onOpenService(offer.linkedServiceId)
                        },
                        onRedeem = { onRedeemOffer(offer) }
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 300.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Module 5: Travel & Tour Bus / Train / Flight section with honest live-integration guard
                if (selectedCategory == BookingCategory.TRAVEL_TOUR) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Intercity Transport Hub (Bus • Train • Flight)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Packages", "Bus Tickets", "Train Tickets", "Flight Tickets").forEach { tab ->
                                        FilterChip(
                                            selected = transportTab == tab,
                                            onClick = { transportTab = tab },
                                            label = { Text(tab) }
                                        )
                                    }
                                }
                                if (transportTab != "Packages") {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = BookInfoSoft,
                                        border = BorderStroke(1.dp, BookInfo.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(Icons.Outlined.Info, contentDescription = null, tint = BookInfo)
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = "$transportTab — Provider Integration Required",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = BookTextPrimary
                                                )
                                                Text(
                                                    text = strings.transportIntegrationNotice,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = BookTextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredServices.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "No services match your current filters",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                OutlinedButton(onClick = {
                                    onSelectCategory(null)
                                    onSelectCity(BdCity.ALL)
                                    onSearchChange("")
                                }) {
                                    Text("Reset Filters")
                                }
                            }
                        }
                    }
                } else {
                    items(filteredServices, key = { it.id }) { svc ->
                        ServiceListingCard(
                            service = svc,
                            language = language,
                            isFavorite = favoriteIds.contains(svc.id),
                            onToggleFavorite = { onToggleFavorite(svc.id) },
                            onClick = { onOpenService(svc.id) }
                        )
                    }
                }
            }
        }
    }
}
