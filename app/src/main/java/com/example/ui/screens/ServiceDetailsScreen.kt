package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ServiceDetailsScreen(
    service: ServiceListing?,
    cart: List<CartItem>,
    isFavorite: Boolean,
    activeCouponCode: String?,
    preferredPayment: PaymentMethod,
    language: AppLanguage,
    strings: AppStrings,
    isTurfSlotBooked: (String, String, String) -> Boolean,
    calculateDiscount: (String?, Int) -> Pair<Boolean, Int>,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (String, String, MenuItem) -> Unit,
    onUpdateCartQty: (String, Int) -> Unit,
    onOpenCart: () -> Unit,
    onConfirmBooking: (
        serviceId: String,
        serviceTitle: String,
        category: BookingCategory,
        providerName: String,
        city: BdCity,
        dateLabel: String,
        slotOrCheckOut: String,
        summary: String,
        subtotalBdt: Int,
        couponCode: String?,
        paymentMethod: PaymentMethod,
        hasQrTicket: Boolean,
        seatLabels: List<String>,
        initialStatus: BookingStatus
    ) -> BookingRecord,
    onOpenBookingDetails: (String) -> Unit,
    onBack: () -> Unit
) {
    if (service == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Service Details") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("Service not found.")
            }
        }
        return
    }

    var selectedPayment by remember { mutableStateOf(preferredPayment) }
    var couponInput by remember(activeCouponCode) { mutableStateOf(activeCouponCode.orEmpty()) }
    var appliedDiscount by remember { mutableIntStateOf(0) }
    var couponMsg by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var confirmedBooking by remember { mutableStateOf<BookingRecord?>(null) }

    // Category-specific form states
    val dateOptions = listOf("05 Dec 2026", "06 Dec 2026", "07 Dec 2026", "08 Dec 2026")
    var selectedDate by remember { mutableStateOf(dateOptions.first()) }
    var guestsOrQty by remember { mutableIntStateOf(2) }
    var specialNote by remember { mutableStateOf("") }

    // Restaurant
    val restaurantSlots = listOf("06:30 PM", "07:30 PM", "08:30 PM", "09:30 PM")
    var selectedRestSlot by remember { mutableStateOf(restaurantSlots[1]) }

    // Hotel
    var selectedRoom by remember(service.id) { mutableStateOf(service.roomCategories.firstOrNull()) }
    var nights by remember { mutableIntStateOf(2) }

    // Food menu category filter
    val menuCategories = remember(service.menuItems) {
        listOf("All") + service.menuItems.map { it.category }.distinct()
    }
    var selectedMenuCat by remember { mutableStateOf("All") }

    // Private Car
    var carRentalMode by remember { mutableStateOf("Daily") } // Hourly, Daily, Intercity
    var carAc by remember { mutableStateOf(true) }
    var carWithDriver by remember { mutableStateOf(true) }
    var carPickup by remember { mutableStateOf("${service.area}, ${service.city.enName}") }
    var carDestination by remember { mutableStateOf("Hazrat Shahjalal Airport") }
    var carHours by remember { mutableIntStateOf(4) }
    var carPickupTime by remember { mutableStateOf("09:00 AM") }

    // Turf
    var selectedTurfSlot by remember(service.id) {
        mutableStateOf(service.turfDetails?.availableSlots?.firstOrNull() ?: "06:00 PM - 07:00 PM")
    }

    // Movie
    var selectedHall by remember(service.id) {
        mutableStateOf(service.movieDetails?.cinemaHalls?.firstOrNull() ?: service.providerName)
    }
    var selectedShowtime by remember(service.id) {
        mutableStateOf(service.movieDetails?.showtimes?.firstOrNull() ?: "06:15 PM")
    }
    var selectedSeats by remember(service.id) { mutableStateOf(setOf("D4", "D5")) }

    // Sports & Events
    val tiers = service.sportsDetails?.ticketTiers ?: service.eventDetails?.ticketTiers ?: emptyList()
    var selectedTier by remember(service.id) { mutableStateOf(tiers.firstOrNull()) }
    var selectedSportSeats by remember(service.id) { mutableStateOf(setOf("S-101")) }

    // Calculate live subtotal per module
    val subtotalBdt = remember(
        service,
        selectedRoom,
        nights,
        guestsOrQty,
        carRentalMode,
        carAc,
        carWithDriver,
        carHours,
        selectedSeats,
        selectedTier,
        selectedSportSeats
    ) {
        when (service.subType) {
            SubType.RESTAURANT -> 0 // Table reservation has no mandatory cover fee
            SubType.HOTEL -> (selectedRoom?.pricePerNightBdt ?: service.priceBdt) * nights
            SubType.FOOD_PROVIDER -> cart.filter { it.providerId == service.id }.sumOf { it.menuItem.priceBdt * it.quantity }
            SubType.CAR -> {
                val specs = service.carSpecs
                val base = when (carRentalMode) {
                    "Hourly" -> (specs?.hourlyRateBdt ?: 550) * carHours
                    "Intercity" -> specs?.intercityBaseBdt ?: (service.priceBdt * 2)
                    else -> specs?.dailyRateBdt ?: service.priceBdt
                }
                val acAdj = if (!carAc) -300 else 0
                val driverAdj = if (carWithDriver) 0 else -400
                (base + acAdj + driverAdj).coerceAtLeast(500)
            }
            SubType.TOUR_PACKAGE -> service.priceBdt * guestsOrQty
            SubType.TURF -> service.priceBdt
            SubType.MOVIE -> {
                val movieTiers = service.movieDetails?.ticketTiers.orEmpty()
                selectedSeats.sumOf { seat ->
                    val row = seat.firstOrNull()
                    when (row) {
                        'F' -> movieTiers.getOrNull(2)?.priceBdt ?: 950
                        'D', 'E' -> movieTiers.getOrNull(1)?.priceBdt ?: 650
                        else -> movieTiers.getOrNull(0)?.priceBdt ?: 450
                    }
                }
            }
            SubType.SPORTS_MATCH -> {
                val tierPrice = selectedTier?.priceBdt ?: service.priceBdt
                if (service.sportsDetails?.supportsSeatMap == true) {
                    tierPrice * selectedSportSeats.size.coerceAtLeast(1)
                } else {
                    tierPrice * guestsOrQty
                }
            }
            SubType.EVENT -> (selectedTier?.priceBdt ?: service.priceBdt) * guestsOrQty
        }
    }

    LaunchedEffect(couponInput, subtotalBdt) {
        if (couponInput.isNotBlank() && subtotalBdt > 0) {
            val (ok, disc) = calculateDiscount(couponInput, subtotalBdt)
            appliedDiscount = if (ok) disc else 0
        } else {
            appliedDiscount = 0
        }
    }

    val gallerySlides = remember(service.visual) {
        listOf(
            bannerDrawableRes(service.visual),
            bannerDrawableRes(BannerVisual.DINING_HOTEL),
            bannerDrawableRes(BannerVisual.TRAVEL_COXS)
        ).distinct()
    }

    val cartForProvider = cart.filter { it.providerId == service.id }
    val totalCartItems = cart.sumOf { it.quantity }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        service.category.shortTitle(language),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("details_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (totalCartItems > 0) {
                        BadgedBox(badge = { Badge { Text("$totalCartItems") } }) {
                            IconButton(onClick = onOpenCart, modifier = Modifier.testTag("details_cart_btn")) {
                                Icon(Icons.Filled.ShoppingBag, contentDescription = strings.viewCart)
                            }
                        }
                    }
                    IconButton(
                        onClick = { onToggleFavorite(service.id) },
                        modifier = Modifier.testTag("details_fav_btn")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) BookError else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (service.subType == SubType.FOOD_PROVIDER) {
                if (totalCartItems > 0) {
                    Surface(
                        shadowElevation = 8.dp,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("$totalCartItems items in cart", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    formatBdt(cart.sumOf { it.menuItem.priceBdt * it.quantity }),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Button(
                                onClick = onOpenCart,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("proceed_food_cart_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(strings.viewCart)
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (subtotalBdt == 0) "Free Reservation" else strings.payableAmount,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (subtotalBdt == 0) "৳0 Cover" else formatBdt((subtotalBdt - appliedDiscount).coerceAtLeast(0)),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            enabled = service.isAvailable,
                            onClick = {
                                validationError = null
                                // Form validation per module
                                when (service.subType) {
                                    SubType.CAR -> {
                                        if (carPickup.isBlank() || carDestination.isBlank()) {
                                            validationError = "Please enter both pickup location and destination."
                                            return@Button
                                        }
                                    }
                                    SubType.TURF -> {
                                        if (isTurfSlotBooked(service.id, selectedDate, selectedTurfSlot)) {
                                            validationError = strings.slotConflictError
                                            return@Button
                                        }
                                    }
                                    SubType.MOVIE -> {
                                        if (selectedSeats.isEmpty()) {
                                            validationError = "Please select at least 1 seat on the seat map."
                                            return@Button
                                        }
                                    }
                                    SubType.SPORTS_MATCH -> {
                                        if (service.sportsDetails?.supportsSeatMap == true && selectedSportSeats.isEmpty()) {
                                            validationError = "Please pick at least 1 seat."
                                            return@Button
                                        }
                                    }
                                    else -> {}
                                }

                                val (slotInfo, summary, hasQr, seats) = when (service.subType) {
                                    SubType.RESTAURANT -> Quad(
                                        selectedRestSlot,
                                        "Table for $guestsOrQty guests${if (specialNote.isNotBlank()) " • $specialNote" else ""}",
                                        false,
                                        emptyList()
                                    )
                                    SubType.HOTEL -> Quad(
                                        "$nights Nights • Check-in $selectedDate",
                                        "${selectedRoom?.name ?: "Standard Room"} • $guestsOrQty guests",
                                        false,
                                        emptyList()
                                    )
                                    SubType.CAR -> Quad(
                                        "$carPickupTime • $carRentalMode",
                                        "${if (carAc) "AC" else "Non-AC"} • ${if (carWithDriver) "With Driver" else "Self-Drive"} • $carPickup to $carDestination",
                                        false,
                                        emptyList()
                                    )
                                    SubType.TOUR_PACKAGE -> Quad(
                                        service.tourDetails?.duration ?: "Package",
                                        "$guestsOrQty travelers • ${service.tourDetails?.tourType ?: "Tour"}",
                                        false,
                                        emptyList()
                                    )
                                    SubType.TURF -> Quad(
                                        selectedTurfSlot,
                                        "${service.turfDetails?.sportType ?: "Turf"} • $guestsOrQty players",
                                        true,
                                        emptyList()
                                    )
                                    SubType.MOVIE -> Quad(
                                        selectedShowtime,
                                        "$selectedHall • ${selectedSeats.size} seats",
                                        true,
                                        selectedSeats.sorted()
                                    )
                                    SubType.SPORTS_MATCH -> Quad(
                                        service.sportsDetails?.matchDateTime ?: selectedDate,
                                        "${selectedTier?.name ?: "Standard"} • ${if (service.sportsDetails?.supportsSeatMap == true) "${selectedSportSeats.size} seats" else "$guestsOrQty tickets"}",
                                        true,
                                        if (service.sportsDetails?.supportsSeatMap == true) selectedSportSeats.sorted() else emptyList()
                                    )
                                    SubType.EVENT -> Quad(
                                        service.eventDetails?.dateTime ?: selectedDate,
                                        "${selectedTier?.name ?: "General Pass"} • $guestsOrQty passes",
                                        true,
                                        emptyList()
                                    )
                                    SubType.FOOD_PROVIDER -> Quad("", "", false, emptyList())
                                }

                                val initialStatus = if (service.subType == SubType.TOUR_PACKAGE) {
                                    BookingStatus.PENDING_PARTNER
                                } else BookingStatus.UPCOMING

                                val created = onConfirmBooking(
                                    service.id,
                                    service.title,
                                    service.category,
                                    service.providerName,
                                    service.city,
                                    if (service.subType == SubType.SPORTS_MATCH) (service.sportsDetails?.matchDateTime?.substringBefore("•")?.trim() ?: selectedDate)
                                    else if (service.subType == SubType.EVENT) (service.eventDetails?.dateTime?.substringBefore("•")?.trim() ?: selectedDate)
                                    else selectedDate,
                                    slotInfo,
                                    summary,
                                    subtotalBdt,
                                    couponInput.takeIf { appliedDiscount > 0 },
                                    selectedPayment,
                                    hasQr,
                                    seats,
                                    initialStatus
                                )
                                confirmedBooking = created
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("confirm_booking_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (service.isAvailable) strings.confirmBooking else "Currently Paused")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Large Image Gallery
            val pagerState = rememberPagerState(pageCount = { gallerySlides.size })
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    Image(
                        painter = painterResource(id = gallerySlides[page]),
                        contentDescription = service.localizedTitle(language),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${gallerySlides.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 2. Service Name, Rating, Location, Price
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = service.category.title(language),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = BookAccentGold, modifier = Modifier.size(18.dp))
                            Text("${service.rating} (${service.reviewCount})", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Text(service.localizedTitle(language), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${service.area}, ${service.city.label(language)} • ${service.providerName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${formatBdt(service.priceBdt)} ${service.priceUnit}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Description
                Text(service.localizedDescription(language), style = MaterialTheme.typography.bodyLarge)

                // Facilities & Features
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.facilitiesAndFeatures, style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        service.amenities.forEach { amenity ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = amenity,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Availability & Provider Info
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${strings.availability}: ${service.availabilityText}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.primary)
                        Text("${strings.providerInfo}: ${service.providerName} (${service.city.label(language)})", style = MaterialTheme.typography.bodySmall)
                        Text("${strings.termsAndConditions}: ${service.terms}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // 3. CATEGORY-SPECIFIC INTERACTIVE BOOKING MODULE
                when (service.subType) {
                    SubType.RESTAURANT -> {
                        Text("Table Reservation", style = MaterialTheme.typography.titleLarge)
                        ChipSelectorRow("Select Date", dateOptions, selectedDate) { selectedDate = it }
                        ChipSelectorRow("Select Time Slot", restaurantSlots, selectedRestSlot) { selectedRestSlot = it }
                        StepperRow("Number of Guests", guestsOrQty, 1, 16) { guestsOrQty = it }
                        OutlinedTextField(
                            value = specialNote,
                            onValueChange = { specialNote = it },
                            label = { Text("Dietary or seating preference (optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    SubType.HOTEL -> {
                        Text("Select Room Category", style = MaterialTheme.typography.titleLarge)
                        service.roomCategories.forEach { room ->
                            val isSelected = selectedRoom?.id == room.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedRoom = room },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(if (language == AppLanguage.BN) room.nameBn else room.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${room.bedInfo} • Max ${room.maxGuests} guests • ${room.availableRooms} left", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${formatBdt(room.pricePerNightBdt)}/nt", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        ChipSelectorRow("Check-in Date", dateOptions, selectedDate) { selectedDate = it }
                        StepperRow("Nights (Check-out calculated)", nights, 1, 14) { nights = it }
                        StepperRow("Number of Guests", guestsOrQty, 1, selectedRoom?.maxGuests ?: 4) { guestsOrQty = it }
                    }

                    SubType.FOOD_PROVIDER -> {
                        Text("Menu & Order Builder", style = MaterialTheme.typography.titleLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            menuCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedMenuCat == cat,
                                    onClick = { selectedMenuCat = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        val itemsToShow = if (selectedMenuCat == "All") service.menuItems else service.menuItems.filter { it.category == selectedMenuCat }
                        itemsToShow.forEach { item ->
                            val inCart = cartForProvider.firstOrNull { it.menuItem.id == item.id }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(if (language == AppLanguage.BN) item.nameBn else item.name, style = MaterialTheme.typography.titleSmall)
                                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(formatBdt(item.priceBdt), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (inCart == null) {
                                        Button(
                                            onClick = { onAddToCart(service.id, service.title, item) },
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .testTag("add_menu_${item.id}"),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(strings.addToCart)
                                        }
                                    } else {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onUpdateCartQty(item.id, -1) }) {
                                                Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Decrease")
                                            }
                                            Text("${inCart.quantity}", style = MaterialTheme.typography.titleSmall)
                                            IconButton(onClick = { onUpdateCartQty(item.id, 1) }) {
                                                Icon(Icons.Filled.AddCircleOutline, contentDescription = "Increase", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SubType.CAR -> {
                        val specs = service.carSpecs
                        Text("Private Car Rental Configuration", style = MaterialTheme.typography.titleLarge)
                        if (specs != null) {
                            Text("Model: ${specs.model} • Capacity: ${specs.seats} passengers", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ChipSelectorRow("Rental Type", listOf("Hourly", "Daily", "Intercity"), carRentalMode) { carRentalMode = it }
                        if (carRentalMode == "Hourly") {
                            StepperRow("Duration (Hours)", carHours, 2, 12) { carHours = it }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = carAc, onClick = { carAc = true }, label = { Text("AC") })
                            FilterChip(selected = !carAc, onClick = { carAc = false }, label = { Text("Non-AC (-৳300)") })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = carWithDriver, onClick = { carWithDriver = true }, label = { Text("With Driver") })
                            if (specs?.selfDriveAvailable == true) {
                                FilterChip(selected = !carWithDriver, onClick = { carWithDriver = false }, label = { Text("Without Driver") })
                            }
                        }
                        OutlinedTextField(
                            value = carPickup,
                            onValueChange = { carPickup = it },
                            label = { Text("Pickup Location") },
                            modifier = Modifier.fillMaxWidth().testTag("car_pickup_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = carDestination,
                            onValueChange = { carDestination = it },
                            label = { Text("Destination") },
                            modifier = Modifier.fillMaxWidth().testTag("car_destination_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        ChipSelectorRow("Travel Date", dateOptions, selectedDate) { selectedDate = it }
                        ChipSelectorRow("Pickup Time", listOf("07:00 AM", "09:00 AM", "12:00 PM", "04:00 PM"), carPickupTime) { carPickupTime = it }
                    }

                    SubType.TOUR_PACKAGE -> {
                        val tour = service.tourDetails
                        Text("Tour Package Booking Request", style = MaterialTheme.typography.titleLarge)
                        if (tour != null) {
                            Text("${tour.tourType} • ${tour.duration} • Next departure: ${tour.nextDeparture}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            tour.highlights.forEach { hl ->
                                Text("• $hl", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        ChipSelectorRow("Preferred Travel Date", dateOptions, selectedDate) { selectedDate = it }
                        StepperRow("Number of Travelers", guestsOrQty, 1, 20) { guestsOrQty = it }
                    }

                    SubType.TURF -> {
                        val turf = service.turfDetails
                        Text("Turf Slot Booking", style = MaterialTheme.typography.titleLarge)
                        if (turf != null) {
                            Text("${turf.sportType} • ${turf.surface} • Max ${turf.maxPlayers} players", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ChipSelectorRow("Select Date", dateOptions, selectedDate) { selectedDate = it }
                        Text("Select Time Slot", style = MaterialTheme.typography.titleSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            (turf?.availableSlots ?: emptyList()).forEach { slot ->
                                val booked = isTurfSlotBooked(service.id, selectedDate, slot)
                                val selected = selectedTurfSlot == slot && !booked
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !booked) { selectedTurfSlot = slot }
                                        .testTag("turf_slot_${slot.hashCode()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        booked -> BookErrorSoft.copy(alpha = 0.65f)
                                        selected -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (booked) BookError.copy(alpha = 0.4f) else if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(slot, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                        Text(
                                            text = if (booked) "Already Booked" else formatBdt(service.priceBdt),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (booked) BookError else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                        StepperRow("Number of Players", guestsOrQty, 4, turf?.maxPlayers ?: 16) { guestsOrQty = it }
                    }

                    SubType.MOVIE -> {
                        val movie = service.movieDetails
                        Text("Select Hall, Showtime & Seats", style = MaterialTheme.typography.titleLarge)
                        if (movie != null) {
                            ChipSelectorRow("Cinema Hall", movie.cinemaHalls, selectedHall) { selectedHall = it }
                            ChipSelectorRow("Date", dateOptions, selectedDate) { selectedDate = it }
                            ChipSelectorRow("Showtime", movie.showtimes, selectedShowtime) { selectedShowtime = it }
                            Text("Interactive Seat Map (Tap to select/unselect)", style = MaterialTheme.typography.titleSmall)
                            Text("Screen This Way", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            val rows = listOf('A', 'B', 'C', 'D', 'E', 'F')
                            val occupied = setOf("A2", "B3", "D2", "E4", "F1")
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                rows.forEach { r ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = when (r) {
                                                'F' -> "VIP $r"
                                                'D', 'E' -> "Prem $r"
                                                else -> "Reg $r"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.width(52.dp)
                                        )
                                        (1..6).forEach { col ->
                                            val code = "$r$col"
                                            val isOcc = occupied.contains(code)
                                            val isSel = selectedSeats.contains(code)
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        when {
                                                            isOcc -> MaterialTheme.colorScheme.outline
                                                            isSel -> MaterialTheme.colorScheme.primary
                                                            else -> MaterialTheme.colorScheme.surface
                                                        }
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable(enabled = !isOcc) {
                                                        selectedSeats = if (isSel) selectedSeats - code else selectedSeats + code
                                                    }
                                                    .testTag("movie_seat_$code"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = code,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when {
                                                        isOcc -> MaterialTheme.colorScheme.onSurfaceVariant
                                                        isSel -> Color.White
                                                        else -> MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Text("Selected Seats: ${selectedSeats.sorted().joinToString(", ").ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    SubType.SPORTS_MATCH -> {
                        val sport = service.sportsDetails
                        Text("Match Ticket Selection", style = MaterialTheme.typography.titleLarge)
                        if (sport != null) {
                            Text("${sport.tournament} • ${sport.stadium}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            tiers.forEach { tier ->
                                val isSel = selectedTier?.id == tier.id
                                TierCard(tier, isSel) { selectedTier = tier }
                            }
                            if (sport.supportsSeatMap) {
                                Text("Stand Seat Selection", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    listOf("S-101", "S-102", "S-103", "S-104", "S-105").forEach { s ->
                                        val sel = selectedSportSeats.contains(s)
                                        FilterChip(
                                            selected = sel,
                                            onClick = {
                                                selectedSportSeats = if (sel) selectedSportSeats - s else selectedSportSeats + s
                                            },
                                            label = { Text(s) }
                                        )
                                    }
                                }
                            } else {
                                StepperRow("Ticket Quantity", guestsOrQty, 1, 10) { guestsOrQty = it }
                            }
                        }
                    }

                    SubType.EVENT -> {
                        val event = service.eventDetails
                        Text("Event Pass Selection", style = MaterialTheme.typography.titleLarge)
                        if (event != null) {
                            Text("${event.eventType} • ${event.venue} • ${event.dateTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            tiers.forEach { tier ->
                                val isSel = selectedTier?.id == tier.id
                                TierCard(tier, isSel) { selectedTier = tier }
                            }
                            StepperRow("Number of Passes", guestsOrQty, 1, 10) { guestsOrQty = it }
                        }
                    }
                }

                if (validationError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BookErrorSoft,
                        border = BorderStroke(1.dp, BookError.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = BookError,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Bangladesh Payment UI (for non-food services directly on details; food uses Cart Checkout)
                if (service.subType != SubType.FOOD_PROVIDER) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    BangladeshPaymentSelector(
                        selectedMethod = selectedPayment,
                        onSelectMethod = { selectedPayment = it },
                        allowCod = service.subType == SubType.RESTAURANT || service.subType == SubType.TURF,
                        couponInput = couponInput,
                        onCouponInputChange = { couponInput = it },
                        onApplyCoupon = {
                            val (ok, disc) = calculateDiscount(couponInput, subtotalBdt)
                            appliedDiscount = if (ok) disc else 0
                            couponMsg = if (ok) "${strings.couponApplied}: -${formatBdt(disc)}" else strings.invalidCoupon
                        },
                        couponMessage = couponMsg,
                        subtotalBdt = subtotalBdt,
                        discountBdt = appliedDiscount,
                        language = language,
                        strings = strings
                    )
                }

                // Reviews Section
                if (service.reviews.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Text(strings.reviewsTitle, style = MaterialTheme.typography.titleMedium)
                    service.reviews.forEach { review ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(review.author, style = MaterialTheme.typography.titleSmall)
                                    Text("★ ${review.rating} • ${review.date}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(review.comment, style = MaterialTheme.typography.bodySmall)
                                if (!review.partnerReply.isNullOrBlank()) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                                        Text(
                                            text = "Partner Reply: ${review.partnerReply}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Confirmation Dialog
    confirmedBooking?.let { bk ->
        AlertDialog(
            onDismissRequest = { confirmedBooking = null },
            icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp)) },
            title = { Text("Booking Confirmed (Demo)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Code: ${bk.bookingCode}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("${bk.serviceTitle} • ${bk.dateLabel}")
                    Text(bk.summary, style = MaterialTheme.typography.bodySmall)
                    Text("Amount: ${formatBdt(bk.amountBdt)} (${bk.paymentMethod.enName})")
                    if (bk.hasQrTicket) {
                        Text("Digital Ticket QR Placeholder generated in My Bookings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = bk.id
                    confirmedBooking = null
                    onOpenBookingDetails(id)
                }) { Text(strings.viewDetails) }
            },
            dismissButton = {
                TextButton(onClick = { confirmedBooking = null }) { Text("Done") }
            }
        )
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun ChipSelectorRow(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { opt ->
                FilterChip(
                    selected = selected == opt,
                    onClick = { onSelect(opt) },
                    label = { Text(opt) }
                )
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (value > min) onValueChange(value - 1) }) {
                    Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Decrease")
                }
                Text("$value", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                IconButton(onClick = { if (value < max) onValueChange(value + 1) }) {
                    Icon(Icons.Filled.AddCircleOutline, contentDescription = "Increase", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun TierCard(
    tier: TicketTier,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tier.name, style = MaterialTheme.typography.titleSmall)
                Text(tier.perks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(formatBdt(tier.priceBdt), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
        }
    }
}
