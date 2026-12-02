package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BookBDGateway
import com.example.data.LocalPersistenceStore
import com.example.data.PersistedAppSnapshot
import com.example.data.SampleData
import com.example.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

data class BookBDUiState(
    val isLoaded: Boolean = false,
    val language: AppLanguage = AppLanguage.EN,
    val selectedCity: BdCity = BdCity.DHAKA,
    val searchQuery: String = "",
    val recentSearches: List<String> = emptyList(),
    val services: List<ServiceListing> = SampleData.services,
    val offers: List<OfferDeal> = SampleData.offers,
    val banners: List<PromoBanner> = SampleData.promoBanners,
    val bookings: List<BookingRecord> = SampleData.initialBookings,
    val cart: List<CartItem> = emptyList(),
    val partners: List<PartnerBusiness> = SampleData.initialPartners,
    val supportTickets: List<SupportTicket> = SampleData.initialSupportTickets,
    val profile: UserProfile = SampleData.defaultProfile,
    val enabledCategories: Set<BookingCategory> = BookingCategory.entries.toSet(),
    val maintenanceBannerEnabled: Boolean = false,
    val activeCouponCode: String? = null,
    val snackbarMessage: String? = null
)

class BookBDViewModel(application: Application) : AndroidViewModel(application) {

    private val gateway: BookBDGateway = LocalPersistenceStore(application.applicationContext)

    private val _uiState = MutableStateFlow(BookBDUiState())
    val uiState: StateFlow<BookBDUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val snapshot = gateway.loadPersistedState()
            _uiState.update {
                it.copy(
                    isLoaded = true,
                    language = snapshot.language,
                    selectedCity = snapshot.profile.currentCity,
                    recentSearches = snapshot.recentSearches,
                    services = snapshot.services,
                    offers = snapshot.offers,
                    bookings = snapshot.bookings,
                    cart = snapshot.cart,
                    partners = snapshot.partners,
                    supportTickets = snapshot.supportTickets,
                    profile = snapshot.profile,
                    enabledCategories = snapshot.enabledCategories,
                    maintenanceBannerEnabled = snapshot.maintenanceBannerEnabled
                )
            }
        }
    }

    private fun persistCurrent() {
        val s = _uiState.value
        viewModelScope.launch {
            gateway.saveSnapshot(
                PersistedAppSnapshot(
                    language = s.language,
                    recentSearches = s.recentSearches,
                    services = s.services,
                    offers = s.offers,
                    bookings = s.bookings,
                    cart = s.cart,
                    partners = s.partners,
                    supportTickets = s.supportTickets,
                    profile = s.profile,
                    enabledCategories = s.enabledCategories,
                    maintenanceBannerEnabled = s.maintenanceBannerEnabled
                )
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun toggleLanguage(lang: AppLanguage) {
        _uiState.update { it.copy(language = lang) }
        persistCurrent()
    }

    fun selectCity(city: BdCity) {
        _uiState.update {
            it.copy(
                selectedCity = city,
                profile = it.profile.copy(currentCity = city)
            )
        }
        persistCurrent()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun commitSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val updated = (listOf(trimmed) + state.recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(6)
            state.copy(searchQuery = trimmed, recentSearches = updated)
        }
        persistCurrent()
    }

    fun toggleFavorite(serviceId: String) {
        _uiState.update { state ->
            val current = state.profile.favoriteServiceIds
            val updated = if (current.contains(serviceId)) current - serviceId else current + serviceId
            state.copy(profile = state.profile.copy(favoriteServiceIds = updated))
        }
        persistCurrent()
    }

    fun applyCoupon(code: String?, subtotalBdt: Int): Pair<Boolean, Int> {
        val clean = code?.trim()?.uppercase().orEmpty()
        if (clean.isEmpty()) return false to 0
        val deal = _uiState.value.offers.firstOrNull { it.code.equals(clean, ignoreCase = true) }
            ?: return false to 0
        if (subtotalBdt < deal.minSpendBdt) return false to 0
        val discount = when {
            deal.fixedDiscountBdt != null -> deal.fixedDiscountBdt
            deal.discountPercent != null -> ((subtotalBdt * deal.discountPercent) / 100.0).roundToInt().coerceAtMost(2000)
            else -> 0
        }
        _uiState.update { it.copy(activeCouponCode = clean) }
        return true to discount.coerceAtMost(subtotalBdt)
    }

    fun redeemOfferCode(code: String) {
        _uiState.update {
            it.copy(
                activeCouponCode = code.uppercase(),
                snackbarMessage = "Offer code ${code.uppercase()} ready for your next booking"
            )
        }
    }

    fun isTurfSlotBooked(serviceId: String, dateLabel: String, slot: String): Boolean {
        return _uiState.value.bookings.any {
            it.serviceId == serviceId &&
                it.dateLabel.equals(dateLabel.trim(), ignoreCase = true) &&
                it.slotOrCheckOut.equals(slot.trim(), ignoreCase = true) &&
                it.status != BookingStatus.CANCELLED
        }
    }

    fun createBooking(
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
        seatLabels: List<String> = emptyList(),
        initialStatus: BookingStatus = BookingStatus.UPCOMING
    ): BookingRecord {
        val (validCoupon, discount) = applyCoupon(couponCode, subtotalBdt)
        val finalAmount = (subtotalBdt - discount).coerceAtLeast(0)
        val code = "BBD-${Random.nextInt(100000, 999999)}"
        val record = BookingRecord(
            id = "bk_${System.currentTimeMillis()}",
            bookingCode = code,
            serviceId = serviceId,
            serviceTitle = serviceTitle,
            category = category,
            providerName = providerName,
            city = city,
            dateLabel = dateLabel,
            slotOrCheckOut = slotOrCheckOut,
            summary = summary,
            amountBdt = finalAmount,
            discountBdt = if (validCoupon) discount else 0,
            couponUsed = if (validCoupon) couponCode?.uppercase() else null,
            paymentMethod = paymentMethod,
            status = initialStatus,
            canCancel = initialStatus == BookingStatus.UPCOMING || initialStatus == BookingStatus.PENDING_PARTNER,
            hasQrTicket = hasQrTicket,
            seatLabels = seatLabels
        )
        _uiState.update {
            it.copy(
                bookings = listOf(record) + it.bookings,
                activeCouponCode = null,
                snackbarMessage = "Booking request $code saved locally"
            )
        }
        persistCurrent()
        return record
    }

    fun cancelBooking(bookingId: String) {
        _uiState.update { state ->
            state.copy(
                bookings = state.bookings.map { bk ->
                    if (bk.id == bookingId && bk.canCancel) {
                        bk.copy(status = BookingStatus.CANCELLED, canCancel = false)
                    } else bk
                },
                snackbarMessage = "Booking cancelled"
            )
        }
        persistCurrent()
    }

    // Cart Actions (Module 2: Food Booking)
    fun addToCart(providerId: String, providerName: String, item: MenuItem) {
        _uiState.update { state ->
            val existingSameRestaurant = state.cart.isEmpty() || state.cart.first().providerId == providerId
            val baseCart = if (existingSameRestaurant) state.cart else emptyList()
            val match = baseCart.firstOrNull { it.menuItem.id == item.id }
            val updated = if (match != null) {
                baseCart.map { if (it.menuItem.id == item.id) it.copy(quantity = it.quantity + 1) else it }
            } else {
                baseCart + CartItem(item, providerId, providerName, 1)
            }
            val msg = if (!existingSameRestaurant) {
                "Started new cart with $providerName"
            } else {
                "Added ${item.name} to cart"
            }
            state.copy(cart = updated, snackbarMessage = msg)
        }
        persistCurrent()
    }

    fun updateCartQuantity(itemId: String, delta: Int) {
        _uiState.update { state ->
            val updated = state.cart.mapNotNull {
                if (it.menuItem.id == itemId) {
                    val q = it.quantity + delta
                    if (q <= 0) null else it.copy(quantity = q)
                } else it
            }
            state.copy(cart = updated)
        }
        persistCurrent()
    }

    fun placeFoodOrder(
        deliveryMode: String,
        address: String,
        couponCode: String?,
        paymentMethod: PaymentMethod
    ): BookingRecord? {
        val currentCart = _uiState.value.cart
        if (currentCart.isEmpty()) return null
        val providerId = currentCart.first().providerId
        val providerName = currentCart.first().providerName
        val providerService = _uiState.value.services.firstOrNull { it.id == providerId }
        val itemsSubtotal = currentCart.sumOf { it.menuItem.priceBdt * it.quantity }
        val deliveryFee = if (deliveryMode == "Delivery") 60 else 0
        val subtotal = itemsSubtotal + deliveryFee
        val summary = currentCart.joinToString(", ") { "${it.quantity}x ${it.menuItem.name}" }
        val record = createBooking(
            serviceId = providerId,
            serviceTitle = providerService?.title ?: providerName,
            category = BookingCategory.FOOD,
            providerName = providerName,
            city = providerService?.city ?: _uiState.value.selectedCity,
            dateLabel = "Today",
            slotOrCheckOut = "$deliveryMode • $address",
            summary = summary,
            subtotalBdt = subtotal,
            couponCode = couponCode,
            paymentMethod = paymentMethod,
            hasQrTicket = false,
            initialStatus = BookingStatus.UPCOMING
        )
        _uiState.update { it.copy(cart = emptyList()) }
        persistCurrent()
        return record
    }

    // Profile Actions
    fun updateProfileDetails(name: String, phone: String, email: String) {
        _uiState.update {
            it.copy(
                profile = it.profile.copy(name = name, phone = phone, email = email),
                snackbarMessage = "Profile updated"
            )
        }
        persistCurrent()
    }

    fun addAddress(address: String) {
        val clean = address.trim()
        if (clean.isEmpty()) return
        _uiState.update {
            it.copy(
                profile = it.profile.copy(savedAddresses = listOf(clean) + it.profile.savedAddresses),
                snackbarMessage = "Address saved"
            )
        }
        persistCurrent()
    }

    fun setPreferredPayment(method: PaymentMethod) {
        _uiState.update {
            it.copy(profile = it.profile.copy(preferredPayment = method))
        }
        persistCurrent()
    }

    fun updateNotificationPrefs(enabled: Boolean, promo: Boolean) {
        _uiState.update {
            it.copy(profile = it.profile.copy(notificationsEnabled = enabled, promoAlertsEnabled = promo))
        }
        persistCurrent()
    }

    fun setSignedIn(signedIn: Boolean) {
        _uiState.update {
            it.copy(
                profile = it.profile.copy(isSignedIn = signedIn),
                snackbarMessage = if (signedIn) "Signed in as ${it.profile.name}" else "Logged out"
            )
        }
        persistCurrent()
    }

    // Partner Dashboard Actions
    fun submitPartnerApplication(
        businessName: String,
        ownerName: String,
        phone: String,
        email: String,
        city: BdCity,
        category: BookingCategory,
        description: String
    ) {
        val newPartner = PartnerBusiness(
            id = "pt_${System.currentTimeMillis()}",
            businessName = businessName,
            ownerName = ownerName,
            phone = phone,
            email = email,
            city = city,
            category = category,
            description = description,
            status = PartnerStatus.PENDING,
            earningsBdt = 0,
            totalBookings = 0
        )
        _uiState.update {
            it.copy(
                partners = listOf(newPartner) + it.partners,
                snackbarMessage = "Partner application submitted (Status: Pending Admin Approval)"
            )
        }
        persistCurrent()
    }

    fun addPartnerService(
        title: String,
        providerName: String,
        category: BookingCategory,
        city: BdCity,
        area: String,
        priceBdt: Int,
        priceUnit: String,
        description: String,
        specSummary: String
    ) {
        val subType = when (category) {
            BookingCategory.RESTAURANT_HOTEL -> SubType.RESTAURANT
            BookingCategory.FOOD -> SubType.FOOD_PROVIDER
            BookingCategory.PRIVATE_CAR -> SubType.CAR
            BookingCategory.TRAVEL_TOUR -> SubType.TOUR_PACKAGE
            BookingCategory.TURF -> SubType.TURF
            BookingCategory.MOVIES -> SubType.MOVIE
            BookingCategory.SPORTS -> SubType.SPORTS_MATCH
            BookingCategory.EVENTS -> SubType.EVENT
            BookingCategory.OFFERS -> SubType.RESTAURANT
        }
        val visual = when (category) {
            BookingCategory.TURF, BookingCategory.SPORTS -> BannerVisual.SPORTS_TURF
            BookingCategory.MOVIES, BookingCategory.EVENTS -> BannerVisual.CINEMA_EVENTS
            BookingCategory.TRAVEL_TOUR, BookingCategory.PRIVATE_CAR -> BannerVisual.TRAVEL_COXS
            else -> BannerVisual.DINING_HOTEL
        }
        val listing = ServiceListing(
            id = "svc_${System.currentTimeMillis()}",
            category = category,
            subType = subType,
            title = title,
            titleBn = title,
            providerName = providerName,
            city = city,
            area = area,
            priceBdt = priceBdt,
            priceUnit = priceUnit,
            rating = 4.7,
            reviewCount = 1,
            visual = visual,
            tag = specSummary.ifBlank { category.enTitle },
            description = description,
            descriptionBn = description,
            amenities = listOf("Partner Verified", "Instant Request", specSummary.ifBlank { "Standard Amenities" }),
            availabilityText = "Open for bookings",
            terms = "Standard BookBD partner cancellation terms apply.",
            carSpecs = if (category == BookingCategory.PRIVATE_CAR) CarSpecs(specSummary.ifBlank { title }, 4, true, true, false, (priceBdt / 5).coerceAtLeast(400), priceBdt, priceBdt * 2) else null,
            turfDetails = if (category == BookingCategory.TURF) TurfDetails(specSummary.ifBlank { "Football Turf" }, "Artificial Turf", 14, listOf("05:00 PM - 06:00 PM", "07:00 PM - 08:00 PM", "09:00 PM - 10:00 PM")) else null,
            tourDetails = if (category == BookingCategory.TRAVEL_TOUR) TourDetails(providerName, area, "2 Days, 1 Night", specSummary.ifBlank { "Group Tour" }, "Next Weekend", listOf("Guided trip", "Meals included")) else null
        )
        _uiState.update {
            it.copy(
                services = listOf(listing) + it.services,
                snackbarMessage = "Service \"$title\" published to catalog"
            )
        }
        persistCurrent()
    }

    fun toggleServiceAvailability(serviceId: String) {
        _uiState.update { state ->
            state.copy(
                services = state.services.map {
                    if (it.id == serviceId) it.copy(isAvailable = !it.isAvailable) else it
                }
            )
        }
        persistCurrent()
    }

    fun updateServicePrice(serviceId: String, newPrice: Int) {
        if (newPrice <= 0) return
        _uiState.update { state ->
            state.copy(
                services = state.services.map {
                    if (it.id == serviceId) it.copy(priceBdt = newPrice) else it
                },
                snackbarMessage = "Price updated to ৳$newPrice"
            )
        }
        persistCurrent()
    }

    fun updateBookingStatusByPartner(bookingId: String, newStatus: BookingStatus) {
        _uiState.update { state ->
            state.copy(
                bookings = state.bookings.map {
                    if (it.id == bookingId) it.copy(status = newStatus, canCancel = newStatus == BookingStatus.UPCOMING) else it
                },
                snackbarMessage = "Booking updated to ${newStatus.enLabel}"
            )
        }
        persistCurrent()
    }

    fun replyToReview(serviceId: String, reviewId: String, reply: String) {
        if (reply.isBlank()) return
        _uiState.update { state ->
            state.copy(
                services = state.services.map { svc ->
                    if (svc.id == serviceId) {
                        svc.copy(reviews = svc.reviews.map { rev ->
                            if (rev.id == reviewId) rev.copy(partnerReply = reply.trim()) else rev
                        })
                    } else svc
                },
                snackbarMessage = "Reply posted"
            )
        }
        persistCurrent()
    }

    fun createPartnerOffer(
        title: String,
        code: String,
        discountPercent: Int,
        category: BookingCategory,
        providerName: String
    ) {
        val deal = OfferDeal(
            id = "off_${System.currentTimeMillis()}",
            title = title,
            titleBn = title,
            category = category,
            providerName = providerName,
            code = code.uppercase(),
            discountPercent = discountPercent.coerceIn(5, 70),
            minSpendBdt = 500,
            originalPriceBdt = 2000,
            discountedPriceBdt = (2000 * (100 - discountPercent.coerceIn(5, 70))) / 100,
            expiryDate = "31 Dec 2026",
            terms = "Created by partner $providerName.",
            visual = BannerVisual.DINING_HOTEL
        )
        _uiState.update {
            it.copy(
                offers = listOf(deal) + it.offers,
                snackbarMessage = "Offer ${deal.code} created"
            )
        }
        persistCurrent()
    }

    // Master Admin Dashboard Actions
    fun setPartnerStatus(partnerId: String, status: PartnerStatus) {
        _uiState.update { state ->
            state.copy(
                partners = state.partners.map {
                    if (it.id == partnerId) it.copy(status = status) else it
                },
                snackbarMessage = "Partner marked as ${status.enLabel}"
            )
        }
        persistCurrent()
    }

    fun toggleCategoryEnabled(category: BookingCategory) {
        _uiState.update { state ->
            val next = if (state.enabledCategories.contains(category)) {
                if (state.enabledCategories.size > 1) state.enabledCategories - category else state.enabledCategories
            } else {
                state.enabledCategories + category
            }
            state.copy(enabledCategories = next)
        }
        persistCurrent()
    }

    fun updatePartnerCommission(partnerId: String, commission: Int) {
        _uiState.update { state ->
            state.copy(
                partners = state.partners.map {
                    if (it.id == partnerId) it.copy(commissionPercent = commission.coerceIn(1, 35)) else it
                },
                snackbarMessage = "Commission updated to $commission%"
            )
        }
        persistCurrent()
    }

    fun deleteOffer(offerId: String) {
        _uiState.update { state ->
            state.copy(
                offers = state.offers.filterNot { it.id == offerId },
                snackbarMessage = "Offer removed"
            )
        }
        persistCurrent()
    }

    fun resolveComplaint(ticketId: String) {
        _uiState.update { state ->
            state.copy(
                supportTickets = state.supportTickets.map {
                    if (it.id == ticketId) it.copy(isResolved = true) else it
                },
                snackbarMessage = "Support ticket marked resolved"
            )
        }
        persistCurrent()
    }

    fun addSupportComplaint(subject: String, message: String) {
        val ticket = SupportTicket(
            id = "sup_${System.currentTimeMillis()}",
            userName = _uiState.value.profile.name,
            category = "General",
            subject = subject,
            message = message,
            isResolved = false
        )
        _uiState.update {
            it.copy(
                supportTickets = listOf(ticket) + it.supportTickets,
                snackbarMessage = "Support ticket submitted"
            )
        }
        persistCurrent()
    }

    fun toggleMaintenanceBanner(enabled: Boolean) {
        _uiState.update { it.copy(maintenanceBannerEnabled = enabled) }
        persistCurrent()
    }
}
