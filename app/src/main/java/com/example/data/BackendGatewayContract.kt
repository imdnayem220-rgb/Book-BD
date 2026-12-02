package com.example.data

import com.example.model.*

/**
 * Clean frontend/backend boundary for BookBD.
 * Currently backed by [LocalPersistenceStore] for offline demo persistence.
 * Replace or extend with Firebase / REST implementation when backend APIs are provisioned.
 */
interface BookBDGateway {
    suspend fun loadPersistedState(): PersistedAppSnapshot
    suspend fun saveSnapshot(snapshot: PersistedAppSnapshot)
}

data class PersistedAppSnapshot(
    val language: AppLanguage = AppLanguage.EN,
    val recentSearches: List<String> = listOf("Kacchi Bhai", "Cox's Bazar", "Football Turf", "Star Cineplex"),
    val services: List<ServiceListing> = SampleData.services,
    val offers: List<OfferDeal> = SampleData.offers,
    val bookings: List<BookingRecord> = SampleData.initialBookings,
    val cart: List<CartItem> = emptyList(),
    val partners: List<PartnerBusiness> = SampleData.initialPartners,
    val supportTickets: List<SupportTicket> = SampleData.initialSupportTickets,
    val profile: UserProfile = SampleData.defaultProfile,
    val enabledCategories: Set<BookingCategory> = BookingCategory.entries.toSet(),
    val maintenanceBannerEnabled: Boolean = false
)
