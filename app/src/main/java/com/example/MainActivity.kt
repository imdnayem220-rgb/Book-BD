package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.localization.StringsProvider
import com.example.model.AppLanguage
import com.example.model.BookingCategory
import com.example.ui.screens.*
import com.example.ui.theme.BookBDTheme
import com.example.viewmodel.BookBDViewModel

object BookRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val BOOKINGS = "bookings"
    const val OFFERS = "offers"
    const val PROFILE = "profile"
    const val SERVICE_DETAILS = "service_details/{serviceId}"
    const val BOOKING_DETAILS = "booking_details/{bookingId}"
    const val FOOD_CART = "food_cart"
    const val PARTNER_DASHBOARD = "partner_dashboard"
    const val ADMIN_DASHBOARD = "admin_dashboard"

    fun serviceDetails(id: String) = "service_details/$id"
    fun bookingDetails(id: String) = "booking_details/$id"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BookBDViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val strings = remember(state.language) { StringsProvider.get(state.language) }

            BookBDTheme(isBangla = state.language == AppLanguage.BN) {
                BookBDAppShell(
                    viewModel = viewModel,
                    strings = strings
                )
            }
        }
    }
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun BookBDAppShell(
    viewModel: BookBDViewModel,
    strings: com.example.localization.AppStrings
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var exploreCategory by remember { mutableStateOf<BookingCategory?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val topLevelTabs = remember(strings) {
        listOf(
            NavTabItem(BookRoutes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
            NavTabItem(BookRoutes.EXPLORE, strings.navExplore, Icons.Filled.Explore, Icons.Outlined.Explore),
            NavTabItem(BookRoutes.BOOKINGS, strings.navBookings, Icons.Filled.ConfirmationNumber, Icons.Outlined.ConfirmationNumber),
            NavTabItem(BookRoutes.OFFERS, strings.navOffers, Icons.Filled.LocalOffer, Icons.Outlined.LocalOffer),
            NavTabItem(BookRoutes.PROFILE, strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    val showMainNav = currentRoute in setOf(
        BookRoutes.HOME,
        BookRoutes.EXPLORE,
        BookRoutes.BOOKINGS,
        BookRoutes.OFFERS,
        BookRoutes.PROFILE
    )

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(BookRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showMainNav && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showMainNav && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(Modifier.height(12.dp))
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = BookRoutes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(BookRoutes.HOME) {
                        HomeScreen(
                            uiState = BookBDUiStateCompat(
                                language = state.language,
                                selectedCity = state.selectedCity,
                                searchQuery = state.searchQuery,
                                recentSearches = state.recentSearches,
                                services = state.services,
                                offers = state.offers,
                                banners = state.banners,
                                profile = state.profile,
                                enabledCategories = state.enabledCategories,
                                maintenanceBannerEnabled = state.maintenanceBannerEnabled,
                                cartCount = state.cart.sumOf { it.quantity }
                            ),
                            strings = strings,
                            onSelectCity = viewModel::selectCity,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onCommitSearch = viewModel::commitSearch,
                            onOpenCategory = { cat ->
                                exploreCategory = cat
                                navigateTab(BookRoutes.EXPLORE)
                            },
                            onOpenService = { id -> navController.navigate(BookRoutes.serviceDetails(id)) },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onRedeemOffer = { deal ->
                                viewModel.redeemOfferCode(deal.code)
                                if (deal.linkedServiceId != null) {
                                    navController.navigate(BookRoutes.serviceDetails(deal.linkedServiceId))
                                } else {
                                    navigateTab(BookRoutes.EXPLORE)
                                }
                            },
                            onOpenProfile = { navigateTab(BookRoutes.PROFILE) },
                            onOpenOffers = { navigateTab(BookRoutes.OFFERS) },
                            onOpenCart = { navController.navigate(BookRoutes.FOOD_CART) }
                        )
                    }

                    composable(BookRoutes.EXPLORE) {
                        ExploreScreen(
                            services = state.services,
                            offers = state.offers,
                            enabledCategories = state.enabledCategories,
                            selectedCategory = exploreCategory,
                            selectedCity = state.selectedCity,
                            searchQuery = state.searchQuery,
                            favoriteIds = state.profile.favoriteServiceIds,
                            language = state.language,
                            strings = strings,
                            onSelectCategory = { exploreCategory = it },
                            onSelectCity = viewModel::selectCity,
                            onSearchChange = viewModel::updateSearchQuery,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onOpenService = { id -> navController.navigate(BookRoutes.serviceDetails(id)) },
                            onRedeemOffer = { deal ->
                                viewModel.redeemOfferCode(deal.code)
                                if (deal.linkedServiceId != null) {
                                    navController.navigate(BookRoutes.serviceDetails(deal.linkedServiceId))
                                }
                            }
                        )
                    }

                    composable(BookRoutes.BOOKINGS) {
                        MyBookingsScreen(
                            bookings = state.bookings,
                            language = state.language,
                            strings = strings,
                            onOpenDetails = { id -> navController.navigate(BookRoutes.bookingDetails(id)) },
                            onCancelBooking = viewModel::cancelBooking
                        )
                    }

                    composable(BookRoutes.OFFERS) {
                        OffersScreen(
                            offers = state.offers,
                            language = state.language,
                            strings = strings,
                            onViewDeal = { svcId -> navController.navigate(BookRoutes.serviceDetails(svcId)) },
                            onRedeemOffer = { deal ->
                                viewModel.redeemOfferCode(deal.code)
                                if (deal.linkedServiceId != null) {
                                    navController.navigate(BookRoutes.serviceDetails(deal.linkedServiceId))
                                }
                            }
                        )
                    }

                    composable(BookRoutes.PROFILE) {
                        ProfileScreen(
                            profile = state.profile,
                            services = state.services,
                            language = state.language,
                            strings = strings,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onUpdateProfile = viewModel::updateProfileDetails,
                            onAddAddress = viewModel::addAddress,
                            onSetPreferredPayment = viewModel::setPreferredPayment,
                            onUpdateNotifications = viewModel::updateNotificationPrefs,
                            onOpenService = { id -> navController.navigate(BookRoutes.serviceDetails(id)) },
                            onOpenPartnerDashboard = { navController.navigate(BookRoutes.PARTNER_DASHBOARD) },
                            onOpenAdminDashboard = { navController.navigate(BookRoutes.ADMIN_DASHBOARD) },
                            onSubmitComplaint = viewModel::addSupportComplaint,
                            onToggleSignedIn = viewModel::setSignedIn
                        )
                    }

                    composable(
                        route = BookRoutes.SERVICE_DETAILS,
                        arguments = listOf(navArgument("serviceId") { type = NavType.StringType })
                    ) { backStack ->
                        val serviceId = backStack.arguments?.getString("serviceId")
                        val service = state.services.firstOrNull { it.id == serviceId }
                        ServiceDetailsScreen(
                            service = service,
                            cart = state.cart,
                            isFavorite = service != null && state.profile.favoriteServiceIds.contains(service.id),
                            activeCouponCode = state.activeCouponCode,
                            preferredPayment = state.profile.preferredPayment,
                            language = state.language,
                            strings = strings,
                            isTurfSlotBooked = viewModel::isTurfSlotBooked,
                            calculateDiscount = viewModel::applyCoupon,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onAddToCart = viewModel::addToCart,
                            onUpdateCartQty = viewModel::updateCartQuantity,
                            onOpenCart = { navController.navigate(BookRoutes.FOOD_CART) },
                            onConfirmBooking = { sId, sTitle, cat, prov, city, date, slot, sum, sub, coup, pay, qr, seats, status ->
                                viewModel.createBooking(sId, sTitle, cat, prov, city, date, slot, sum, sub, coup, pay, qr, seats, status)
                            },
                            onOpenBookingDetails = { bkId -> navController.navigate(BookRoutes.bookingDetails(bkId)) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = BookRoutes.BOOKING_DETAILS,
                        arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
                    ) { backStack ->
                        val bookingId = backStack.arguments?.getString("bookingId")
                        val booking = state.bookings.firstOrNull { it.id == bookingId }
                        BookingDetailsScreen(
                            booking = booking,
                            language = state.language,
                            strings = strings,
                            onBack = { navController.popBackStack() },
                            onCancel = viewModel::cancelBooking
                        )
                    }

                    composable(BookRoutes.FOOD_CART) {
                        FoodCartScreen(
                            cart = state.cart,
                            savedAddresses = state.profile.savedAddresses,
                            activeCouponCode = state.activeCouponCode,
                            preferredPayment = state.profile.preferredPayment,
                            language = state.language,
                            strings = strings,
                            calculateDiscount = viewModel::applyCoupon,
                            onUpdateCartQty = viewModel::updateCartQuantity,
                            onPlaceOrder = viewModel::placeFoodOrder,
                            onOrderCreated = { bkId ->
                                navController.popBackStack()
                                navController.navigate(BookRoutes.bookingDetails(bkId))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(BookRoutes.PARTNER_DASHBOARD) {
                        PartnerDashboardScreen(
                            partners = state.partners,
                            services = state.services,
                            bookings = state.bookings,
                            language = state.language,
                            onRegisterPartner = viewModel::submitPartnerApplication,
                            onAddService = viewModel::addPartnerService,
                            onToggleServiceAvailability = viewModel::toggleServiceAvailability,
                            onUpdateServicePrice = viewModel::updateServicePrice,
                            onUpdateBookingStatus = viewModel::updateBookingStatusByPartner,
                            onCreateOffer = viewModel::createPartnerOffer,
                            onReplyReview = viewModel::replyToReview,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(BookRoutes.ADMIN_DASHBOARD) {
                        AdminDashboardScreen(
                            partners = state.partners,
                            bookings = state.bookings,
                            offers = state.offers,
                            services = state.services,
                            supportTickets = state.supportTickets,
                            enabledCategories = state.enabledCategories,
                            maintenanceBannerEnabled = state.maintenanceBannerEnabled,
                            language = state.language,
                            onSetPartnerStatus = viewModel::setPartnerStatus,
                            onUpdateCommission = viewModel::updatePartnerCommission,
                            onToggleCategory = viewModel::toggleCategoryEnabled,
                            onUpdateBookingStatus = viewModel::updateBookingStatusByPartner,
                            onDeleteOffer = viewModel::deleteOffer,
                            onResolveTicket = viewModel::resolveComplaint,
                            onToggleMaintenanceBanner = viewModel::toggleMaintenanceBanner,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
