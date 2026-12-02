package com.example.model

enum class AppLanguage(val code: String, val displayLabel: String) {
    EN("en", "English"),
    BN("bn", "বাংলা")
}

enum class BdCity(val enName: String, val bnName: String) {
    ALL("All Bangladesh", "সারা বাংলাদেশ"),
    DHAKA("Dhaka", "ঢাকা"),
    NARAYANGANJ("Narayanganj", "নারায়ণগঞ্জ"),
    CHATTOGRAM("Chattogram", "চট্টগ্রাম"),
    SYLHET("Sylhet", "সিলেট"),
    COXS_BAZAR("Cox's Bazar", "কক্সবাজার");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BN) bnName else enName
}

enum class BookingCategory(
    val id: String,
    val enTitle: String,
    val bnTitle: String,
    val enShort: String,
    val bnShort: String
) {
    RESTAURANT_HOTEL("restaurant_hotel", "Restaurant & Hotel", "রেস্তোরাঁ ও হোটেল", "Dining & Stay", "খাবার ও থাকা"),
    FOOD("food", "Food Booking", "ফুড অর্ডার", "Food", "ফুড"),
    OFFERS("offers", "Discounts & Offers", "ডিসকাউন্ট ও অফার", "Offers", "অফার"),
    PRIVATE_CAR("private_car", "Private Car", "প্রাইভেট কার", "Cars", "গাড়ি"),
    TRAVEL_TOUR("travel_tour", "Travel & Tour", "ভ্রমণ ও ট্যুর", "Tours", "ট্যুর"),
    TURF("turf", "Turf Booking", "টার্ফ বুকিং", "Turf", "টার্ফ"),
    MOVIES("movies", "Movie Tickets", "মুভি টিকিট", "Movies", "মুভি"),
    SPORTS("sports", "Sports Tickets", "খেলাধুলার টিকিট", "Sports", "খেলা"),
    EVENTS("events", "Event Booking", "ইভেন্ট বুকিং", "Events", "ইভেন্ট");

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.BN) bnTitle else enTitle
    fun shortTitle(lang: AppLanguage): String = if (lang == AppLanguage.BN) bnShort else enShort
}

enum class SubType {
    RESTAURANT,
    HOTEL,
    FOOD_PROVIDER,
    CAR,
    TOUR_PACKAGE,
    TURF,
    MOVIE,
    SPORTS_MATCH,
    EVENT
}

enum class BannerVisual {
    DINING_HOTEL,
    TRAVEL_COXS,
    SPORTS_TURF,
    CINEMA_EVENTS
}

data class ReviewItem(
    val id: String,
    val author: String,
    val rating: Double,
    val comment: String,
    val date: String,
    val partnerReply: String? = null
)

data class RoomCategory(
    val id: String,
    val name: String,
    val nameBn: String,
    val pricePerNightBdt: Int,
    val maxGuests: Int,
    val bedInfo: String,
    val availableRooms: Int
)

data class MenuItem(
    val id: String,
    val name: String,
    val nameBn: String,
    val category: String,
    val description: String,
    val priceBdt: Int,
    val isPopular: Boolean = false
)

data class CarSpecs(
    val model: String,
    val seats: Int,
    val acAvailable: Boolean,
    val withDriverAvailable: Boolean,
    val selfDriveAvailable: Boolean,
    val hourlyRateBdt: Int,
    val dailyRateBdt: Int,
    val intercityBaseBdt: Int
)

data class TourDetails(
    val agencyName: String,
    val destination: String,
    val duration: String,
    val tourType: String, // Group, Family, Adventure
    val nextDeparture: String,
    val highlights: List<String>
)

data class TurfDetails(
    val sportType: String, // Football Turf, Cricket Turf, Practice Nets
    val surface: String,
    val maxPlayers: Int,
    val availableSlots: List<String>
)

data class TicketTier(
    val id: String,
    val name: String,
    val priceBdt: Int,
    val perks: String
)

data class MovieDetails(
    val isUpcoming: Boolean,
    val genre: String,
    val duration: String,
    val language: String,
    val cinemaHalls: List<String>,
    val showtimes: List<String>,
    val ticketTiers: List<TicketTier>
)

data class SportsDetails(
    val sport: String, // Cricket, Football, Other
    val tournament: String,
    val matchTitle: String,
    val stadium: String,
    val matchDateTime: String,
    val supportsSeatMap: Boolean,
    val ticketTiers: List<TicketTier>
)

data class EventDetails(
    val eventType: String, // Concert, Exhibition, Seminar, Conference, Cultural
    val venue: String,
    val dateTime: String,
    val organizer: String,
    val ticketTiers: List<TicketTier>
)

data class ServiceListing(
    val id: String,
    val category: BookingCategory,
    val subType: SubType,
    val title: String,
    val titleBn: String,
    val providerName: String,
    val city: BdCity,
    val area: String,
    val priceBdt: Int,
    val originalPriceBdt: Int? = null,
    val priceUnit: String,
    val rating: Double,
    val reviewCount: Int,
    val visual: BannerVisual,
    val tag: String,
    val description: String,
    val descriptionBn: String,
    val amenities: List<String>,
    val availabilityText: String,
    val terms: String,
    val isFeatured: Boolean = false,
    val isRecommended: Boolean = false,
    val roomCategories: List<RoomCategory> = emptyList(),
    val menuItems: List<MenuItem> = emptyList(),
    val carSpecs: CarSpecs? = null,
    val tourDetails: TourDetails? = null,
    val turfDetails: TurfDetails? = null,
    val movieDetails: MovieDetails? = null,
    val sportsDetails: SportsDetails? = null,
    val eventDetails: EventDetails? = null,
    val reviews: List<ReviewItem> = emptyList(),
    val isAvailable: Boolean = true
) {
    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.BN) titleBn else title
    fun localizedDescription(lang: AppLanguage): String = if (lang == AppLanguage.BN) descriptionBn else description
}

data class OfferDeal(
    val id: String,
    val title: String,
    val titleBn: String,
    val category: BookingCategory,
    val providerName: String,
    val code: String,
    val discountPercent: Int? = null,
    val fixedDiscountBdt: Int? = null,
    val minSpendBdt: Int,
    val originalPriceBdt: Int,
    val discountedPriceBdt: Int,
    val expiryDate: String,
    val terms: String,
    val visual: BannerVisual,
    val linkedServiceId: String? = null
)

data class CartItem(
    val menuItem: MenuItem,
    val providerId: String,
    val providerName: String,
    val quantity: Int
)

enum class BookingStatus(val enLabel: String, val bnLabel: String) {
    UPCOMING("Upcoming", "আসন্ন"),
    COMPLETED("Completed", "সম্পন্ন"),
    CANCELLED("Cancelled", "বাতিল"),
    PENDING_PARTNER("Pending Partner", "পার্টনার অপেক্ষমান");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BN) bnLabel else enLabel
}

enum class PaymentMethod(val id: String, val enName: String, val bnName: String, val subtitle: String) {
    BKASH("bkash", "bKash", "বিকাশ", "Mobile Wallet • Merchant Checkout UI"),
    NAGAD("nagad", "Nagad", "নগদ", "Mobile Wallet • Merchant Checkout UI"),
    ROCKET("rocket", "Rocket", "রকেট", "DBBL Mobile Banking • Checkout UI"),
    CARD("card", "Debit / Credit Card", "ডেবিট / ক্রেডিট কার্ড", "Visa, Mastercard, NexusPay"),
    COD("cod", "Cash on Delivery / Pay at Venue", "ক্যাশ অন ডেলিভারি / ভেন্যুতে পেমেন্ট", "Available for food & select bookings")
}

data class BookingRecord(
    val id: String,
    val bookingCode: String,
    val serviceId: String,
    val serviceTitle: String,
    val category: BookingCategory,
    val providerName: String,
    val city: BdCity,
    val dateLabel: String,
    val slotOrCheckOut: String,
    val summary: String,
    val amountBdt: Int,
    val discountBdt: Int = 0,
    val couponUsed: String? = null,
    val paymentMethod: PaymentMethod,
    val status: BookingStatus,
    val canCancel: Boolean = true,
    val hasQrTicket: Boolean = false,
    val seatLabels: List<String> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class PartnerStatus(val enLabel: String, val bnLabel: String) {
    PENDING("Pending", "অপেক্ষমান"),
    APPROVED("Approved", "অনুমোদিত"),
    REJECTED("Rejected", "প্রত্যাখ্যাত");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BN) bnLabel else enLabel
}

data class PartnerBusiness(
    val id: String,
    val businessName: String,
    val ownerName: String,
    val phone: String,
    val email: String,
    val city: BdCity,
    val category: BookingCategory,
    val description: String,
    val status: PartnerStatus,
    val earningsBdt: Int,
    val totalBookings: Int,
    val commissionPercent: Int = 10
)

data class SupportTicket(
    val id: String,
    val userName: String,
    val category: String,
    val subject: String,
    val message: String,
    val isResolved: Boolean
)

data class UserProfile(
    val name: String,
    val phone: String,
    val email: String,
    val currentCity: BdCity,
    val savedAddresses: List<String>,
    val favoriteServiceIds: List<String>,
    val preferredPayment: PaymentMethod,
    val notificationsEnabled: Boolean,
    val promoAlertsEnabled: Boolean,
    val isSignedIn: Boolean = true
)

data class PromoBanner(
    val id: String,
    val badge: String,
    val title: String,
    val titleBn: String,
    val subtitle: String,
    val subtitleBn: String,
    val ctaLabel: String,
    val ctaLabelBn: String,
    val visual: BannerVisual,
    val targetCategory: BookingCategory,
    val linkedOfferCode: String? = null
)
