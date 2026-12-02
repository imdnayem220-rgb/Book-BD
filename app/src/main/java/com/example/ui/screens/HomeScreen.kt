package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun HomeScreen(
    uiState: BookBDUiStateCompat,
    strings: AppStrings,
    onSelectCity: (BdCity) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCommitSearch: (String) -> Unit,
    onOpenCategory: (BookingCategory) -> Unit,
    onOpenService: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRedeemOffer: (OfferDeal) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenOffers: () -> Unit,
    onOpenCart: () -> Unit
) {
    var showCityDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }

    val visibleServices = remember(uiState.services, uiState.enabledCategories) {
        uiState.services.filter { uiState.enabledCategories.contains(it.category) }
    }

    val popularNearYou = remember(visibleServices, uiState.selectedCity) {
        val cityFiltered = if (uiState.selectedCity == BdCity.ALL) {
            visibleServices
        } else {
            visibleServices.filter { it.city == uiState.selectedCity }
        }
        if (cityFiltered.size >= 3) cityFiltered else (cityFiltered + visibleServices).distinctBy { it.id }.take(6)
    }

    val recommended = remember(visibleServices) {
        visibleServices.filter { it.isRecommended }.ifEmpty { visibleServices.take(4) }
    }

    val searchSuggestions = remember(uiState.searchQuery, visibleServices) {
        val q = uiState.searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else visibleServices.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.titleBn.contains(q, ignoreCase = true) ||
                it.providerName.contains(q, ignoreCase = true) ||
                it.city.enName.contains(q, ignoreCase = true) ||
                it.category.enTitle.contains(q, ignoreCase = true)
        }.take(5)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Optional Admin Maintenance Banner
        if (uiState.maintenanceBannerEnabled) {
            item {
                Surface(
                    color = BookAccentSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Notice: Scheduled partner catalog sync tonight 2:00 AM BST.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = BookAccentDark,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // A. Header: Logo, Location selector, Cart badge, Notification icon, Profile avatar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BookBDLogoBadge()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showCityDialog = true }
                            .testTag("location_selector"),
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = strings.selectCity,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = uiState.selectedCity.label(uiState.language),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1
                            )
                            Icon(
                                Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (uiState.cartCount > 0) {
                        BadgedBox(
                            badge = { Badge { Text("${uiState.cartCount}") } }
                        ) {
                            IconButton(
                                onClick = onOpenCart,
                                modifier = Modifier.testTag("home_cart_btn")
                            ) {
                                Icon(Icons.Filled.ShoppingBag, contentDescription = strings.viewCart)
                            }
                        }
                    }

                    IconButton(
                        onClick = { showNotificationsDialog = true },
                        modifier = Modifier.testTag("notification_btn")
                    ) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                            .clickable(onClick = onOpenProfile)
                            .testTag("home_profile_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiState.profile.name.take(1).uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // B. Search Section: Search bar + Suggestions + Recent searches
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = {
                        searchFocused = true
                        onSearchQueryChange(it)
                    },
                    placeholder = {
                        Text(
                            strings.searchPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary)
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                onSearchQueryChange("")
                                searchFocused = false
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        onCommitSearch(uiState.searchQuery)
                        onOpenCategory(BookingCategory.RESTAURANT_HOTEL)
                    }),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )

                // Live Search Suggestions
                if (searchFocused && searchSuggestions.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column {
                            searchSuggestions.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            searchFocused = false
                                            onCommitSearch(item.title)
                                            onOpenService(item.id)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.localizedTitle(uiState.language),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                        )
                                        Text(
                                            text = "${item.category.title(uiState.language)} • ${item.city.label(uiState.language)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = formatBdt(item.priceBdt),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (idx < searchSuggestions.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                    }
                }

                // Recent Searches Chips
                if (uiState.recentSearches.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.recentSearches}:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        uiState.recentSearches.forEach { term ->
                            SuggestionChip(
                                onClick = {
                                    onSearchQueryChange(term)
                                    onCommitSearch(term)
                                    searchFocused = true
                                },
                                label = { Text(term, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(999.dp)
                            )
                        }
                    }
                }
            }
        }

        // C. Promotional Banner Carousel
        item {
            val pagerState = rememberPagerState(pageCount = { uiState.banners.size })
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 12.dp
                ) { page ->
                    val banner = uiState.banners[page]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .testTag("promo_banner_$page"),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = bannerDrawableRes(banner.visual)),
                                contentDescription = banner.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xE6052E16),
                                                Color(0xB3052E16),
                                                Color(0x40000000)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = BookAccentGold
                                ) {
                                    Text(
                                        text = banner.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = BookTextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (uiState.language == AppLanguage.BN) banner.titleBn else banner.title,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (uiState.language == AppLanguage.BN) banner.subtitleBn else banner.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = { onOpenCategory(banner.targetCategory) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 38.dp)
                                ) {
                                    Text(
                                        text = if (uiState.language == AppLanguage.BN) banner.ctaLabelBn else banner.ctaLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(uiState.banners.size) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                )
                        )
                    }
                }
            }
        }

        // D. Booking Categories (9 Categories Grid)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.bookingCategories,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val categories = BookingCategory.entries.filter { uiState.enabledCategories.contains(it) }
                val rows = categories.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { cat ->
                                CategoryTile(
                                    category = cat,
                                    language = uiState.language,
                                    onClick = {
                                        if (cat == BookingCategory.OFFERS) onOpenOffers()
                                        else onOpenCategory(cat)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // E. Popular Near You
        item {
            SectionHeader(
                title = "${strings.popularNearYou} (${uiState.selectedCity.label(uiState.language)})",
                actionLabel = strings.viewAll,
                onAction = { onOpenCategory(BookingCategory.RESTAURANT_HOTEL) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(popularNearYou, key = { it.id }) { svc ->
                    ServiceListingCard(
                        service = svc,
                        language = uiState.language,
                        isFavorite = uiState.profile.favoriteServiceIds.contains(svc.id),
                        onToggleFavorite = { onToggleFavorite(svc.id) },
                        onClick = { onOpenService(svc.id) },
                        modifier = Modifier.width(276.dp)
                    )
                }
            }
        }

        // F. Trending Offers
        item {
            SectionHeader(
                title = strings.trendingOffers,
                actionLabel = strings.viewAll,
                onAction = onOpenOffers
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.offers, key = { it.id }) { offer ->
                    OfferDealCard(
                        offer = offer,
                        language = uiState.language,
                        strings = strings,
                        onViewDeal = {
                            if (offer.linkedServiceId != null) onOpenService(offer.linkedServiceId)
                            else onOpenOffers()
                        },
                        onRedeem = { onRedeemOffer(offer) },
                        modifier = Modifier.width(292.dp)
                    )
                }
            }
        }

        // G. Recommended for You
        item {
            SectionHeader(
                title = strings.recommendedForYou,
                actionLabel = strings.viewAll,
                onAction = { onOpenCategory(BookingCategory.TRAVEL_TOUR) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                recommended.forEach { svc ->
                    ServiceListingCard(
                        service = svc,
                        language = uiState.language,
                        isFavorite = uiState.profile.favoriteServiceIds.contains(svc.id),
                        onToggleFavorite = { onToggleFavorite(svc.id) },
                        onClick = { onOpenService(svc.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showCityDialog) {
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text(strings.selectCity) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BdCity.entries.forEach { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectCity(city)
                                    showCityDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(city.label(uiState.language), style = MaterialTheme.typography.bodyLarge)
                            if (uiState.selectedCity == city) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityDialog = false }) { Text("Close") }
            }
        )
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = { Text("Notifications") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("• Turf slot reminder: Bashundhara Apex Turf tomorrow at 7:00 PM.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Winter Offer: Use code BOOKBD20 for 20% off resorts & dining.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Movie Pass ready: BBD-772310 for Padma Echoes (D4, D5).", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun CategoryTile(
    category: BookingCategory,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("category_tile_${category.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = category.title(language),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = category.title(language),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        TextButton(onClick = onAction) {
            Text(actionLabel, color = MaterialTheme.colorScheme.primary)
        }
    }
}

// Lightweight compatibility snapshot wrapper for HomeScreen readability
data class BookBDUiStateCompat(
    val language: AppLanguage,
    val selectedCity: BdCity,
    val searchQuery: String,
    val recentSearches: List<String>,
    val services: List<ServiceListing>,
    val offers: List<OfferDeal>,
    val banners: List<PromoBanner>,
    val profile: UserProfile,
    val enabledCategories: Set<BookingCategory>,
    val maintenanceBannerEnabled: Boolean,
    val cartCount: Int
)
