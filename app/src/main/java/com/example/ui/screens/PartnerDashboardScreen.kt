package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBdt
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnerDashboardScreen(
    partners: List<PartnerBusiness>,
    services: List<ServiceListing>,
    bookings: List<BookingRecord>,
    language: AppLanguage,
    onRegisterPartner: (String, String, String, String, BdCity, BookingCategory, String) -> Unit,
    onAddService: (String, String, BookingCategory, BdCity, String, Int, String, String, String) -> Unit,
    onToggleServiceAvailability: (String) -> Unit,
    onUpdateServicePrice: (String, Int) -> Unit,
    onUpdateBookingStatus: (String, BookingStatus) -> Unit,
    onCreateOffer: (String, String, Int, BookingCategory, String) -> Unit,
    onReplyReview: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Services", "Requests", "Offers & Reviews")

    var showRegisterDialog by remember { mutableStateOf(false) }
    var showAddServiceDialog by remember { mutableStateOf(false) }
    var showCreateOfferDialog by remember { mutableStateOf(false) }
    var priceEditTarget by remember { mutableStateOf<ServiceListing?>(null) }
    var replyTarget by remember { mutableStateOf<Pair<String, ReviewItem>?>(null) }

    val approvedEarnings = partners.filter { it.status == PartnerStatus.APPROVED }.sumOf { it.earningsBdt }
    val totalPartnerBookings = bookings.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Business Partner Dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("partner_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) },
                        modifier = Modifier.testTag("partner_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PartnerStatCard("Demo Earnings", formatBdt(approvedEarnings), Modifier.weight(1f))
                                PartnerStatCard("Bookings", "$totalPartnerBookings", Modifier.weight(1f))
                            }
                        }
                        item {
                            Button(
                                onClick = { showRegisterDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("register_business_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Register New Business Partner")
                            }
                        }
                        item {
                            Text("Registered Partner Profiles & Verification Status", style = MaterialTheme.typography.titleMedium)
                        }
                        items(partners, key = { it.id }) { partner ->
                            val (bg, fg) = when (partner.status) {
                                PartnerStatus.APPROVED -> BookPrimarySoft to BookDarkGreen
                                PartnerStatus.PENDING -> BookWarningSoft to BookWarning
                                PartnerStatus.REJECTED -> BookErrorSoft to BookError
                            }
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(partner.businessName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        StatusPill(partner.status.label(language), bg, fg)
                                    }
                                    Text("${partner.category.enTitle} • ${partner.city.enName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text("Owner: ${partner.ownerName} • ${partner.phone}", style = MaterialTheme.typography.bodySmall)
                                    Text(partner.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Earnings (Demo): ${formatBdt(partner.earningsBdt)} • Commission: ${partner.commissionPercent}%", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Button(
                                onClick = { showAddServiceDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("partner_add_service_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Publish New Service Listing")
                            }
                        }
                        items(services, key = { it.id }) { svc ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(svc.title, style = MaterialTheme.typography.titleSmall)
                                            Text("${svc.category.enTitle} • ${svc.city.enName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = svc.isAvailable,
                                            onCheckedChange = { onToggleServiceAvailability(svc.id) }
                                        )
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${formatBdt(svc.priceBdt)} ${svc.priceUnit}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                        OutlinedButton(onClick = { priceEditTarget = svc }, shape = RoundedCornerShape(10.dp)) {
                                            Text("Update Price")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(bookings, key = { it.id }) { bk ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(bk.bookingCode, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                        Text(bk.status.enLabel, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Text(bk.serviceTitle, style = MaterialTheme.typography.titleSmall)
                                    Text("${bk.dateLabel} • ${bk.slotOrCheckOut}", style = MaterialTheme.typography.bodySmall)
                                    Text("${bk.summary} • ${formatBdt(bk.amountBdt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (bk.status == BookingStatus.PENDING_PARTNER || bk.status == BookingStatus.UPCOMING) {
                                            Button(
                                                onClick = {
                                                    val next = if (bk.status == BookingStatus.PENDING_PARTNER) BookingStatus.UPCOMING else BookingStatus.COMPLETED
                                                    onUpdateBookingStatus(bk.id, next)
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (bk.status == BookingStatus.PENDING_PARTNER) "Accept" else "Complete")
                                            }
                                            OutlinedButton(
                                                onClick = { onUpdateBookingStatus(bk.id, BookingStatus.CANCELLED) },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BookError),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Reject")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    val reviews = services.flatMap { svc -> svc.reviews.map { svc to it } }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Button(
                                onClick = { showCreateOfferDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("partner_create_offer_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Create Partner Promotional Offer")
                            }
                        }
                        item {
                            Text("Customer Reviews (${reviews.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(reviews, key = { it.second.id }) { (svc, rev) ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(svc.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text("${rev.author} • ★ ${rev.rating}", style = MaterialTheme.typography.titleSmall)
                                    Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                                    if (!rev.partnerReply.isNullOrBlank()) {
                                        Text("Your reply: ${rev.partnerReply}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    } else {
                                        OutlinedButton(onClick = { replyTarget = svc.id to rev }) {
                                            Text("Respond to Review")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRegisterDialog) {
        var businessName by remember { mutableStateOf("") }
        var ownerName by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var city by remember { mutableStateOf(BdCity.DHAKA) }
        var category by remember { mutableStateOf(BookingCategory.RESTAURANT_HOTEL) }
        var description by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showRegisterDialog = false },
            title = { Text("Register Business Partner") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Business Name") }, singleLine = true)
                    OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("Owner Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (+880)") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                    Text("City", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BdCity.entries.filter { it != BdCity.ALL }.forEach { c ->
                            FilterChip(selected = city == c, onClick = { city = c }, label = { Text(c.enName) })
                        }
                    }
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BookingCategory.entries.filter { it != BookingCategory.OFFERS }.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.enShort) })
                        }
                    }
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Business Info") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (businessName.isNotBlank() && ownerName.isNotBlank()) {
                        onRegisterPartner(businessName.trim(), ownerName.trim(), phone.ifBlank { "+880 1700-000000" }, email.ifBlank { "partner@bookbd.example" }, city, category, description.ifBlank { "Verified marketplace partner." })
                        showRegisterDialog = false
                    }
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showRegisterDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddServiceDialog) {
        var category by remember { mutableStateOf(BookingCategory.TURF) }
        var title by remember { mutableStateOf("") }
        var providerName by remember { mutableStateOf("Emerald Hospitality Group") }
        var city by remember { mutableStateOf(BdCity.DHAKA) }
        var area by remember { mutableStateOf("Gulshan-2") }
        var priceText by remember { mutableStateOf("2000") }
        var specSummary by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var pickedUri by remember { mutableStateOf<Uri?>(null) }

        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            pickedUri = uri
        }

        val unitHint = when (category) {
            BookingCategory.RESTAURANT_HOTEL -> "/ night or guest"
            BookingCategory.FOOD -> "per meal"
            BookingCategory.PRIVATE_CAR -> "/ day"
            BookingCategory.TRAVEL_TOUR -> "/ traveler"
            BookingCategory.TURF -> "/ hour"
            BookingCategory.MOVIES -> "/ seat"
            BookingCategory.SPORTS, BookingCategory.EVENTS -> "/ ticket"
            BookingCategory.OFFERS -> "/ deal"
        }
        val specLabel = when (category) {
            BookingCategory.RESTAURANT_HOTEL -> "Cuisine / Room Type (e.g. Rooftop, Deluxe Suite)"
            BookingCategory.FOOD -> "Menu Highlights (e.g. Kacchi, Kebabs)"
            BookingCategory.PRIVATE_CAR -> "Car Model & Seats (e.g. Toyota Premio • 4 Seats)"
            BookingCategory.TRAVEL_TOUR -> "Tour Type (Group / Family / Adventure)"
            BookingCategory.TURF -> "Pitch Type (Football Turf / Cricket Turf)"
            BookingCategory.MOVIES -> "Cinema Hall & Format (e.g. 2D Dolby)"
            BookingCategory.SPORTS -> "Tournament & Stadium"
            BookingCategory.EVENTS -> "Event Type & Venue"
            BookingCategory.OFFERS -> "Tag"
        }

        AlertDialog(
            onDismissRequest = { showAddServiceDialog = false },
            title = { Text("Publish Service (${category.enShort})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BookingCategory.entries.filter { it != BookingCategory.OFFERS }.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.enShort) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Service Title") }, singleLine = true)
                    OutlinedTextField(value = providerName, onValueChange = { providerName = it }, label = { Text("Provider Name") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BdCity.entries.filter { it != BdCity.ALL }.forEach { c ->
                            FilterChip(selected = city == c, onClick = { city = c }, label = { Text(c.enName) })
                        }
                    }
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area / Venue") }, singleLine = true)
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Price (৳ BDT $unitHint)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = specSummary, onValueChange = { specSummary = it }, label = { Text(specLabel) }, singleLine = true)
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2)
                    OutlinedButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (pickedUri != null) "Image Selected" else "Upload Service Image (Photo Picker)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val price = priceText.toIntOrNull() ?: 1500
                    if (title.isNotBlank()) {
                        onAddService(
                            title.trim(),
                            providerName.trim(),
                            category,
                            city,
                            area.trim(),
                            price,
                            unitHint,
                            description.ifBlank { "Partner-listed service on BookBD." },
                            specSummary.trim()
                        )
                        showAddServiceDialog = false
                    }
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showAddServiceDialog = false }) { Text("Cancel") } }
        )
    }

    priceEditTarget?.let { svc ->
        var newPrice by remember { mutableStateOf(svc.priceBdt.toString()) }
        AlertDialog(
            onDismissRequest = { priceEditTarget = null },
            title = { Text("Update Price: ${svc.title}") },
            text = {
                OutlinedTextField(
                    value = newPrice,
                    onValueChange = { newPrice = it.filter { ch -> ch.isDigit() } },
                    label = { Text("New Price (৳ BDT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    newPrice.toIntOrNull()?.let { onUpdateServicePrice(svc.id, it) }
                    priceEditTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { priceEditTarget = null }) { Text("Cancel") } }
        )
    }

    if (showCreateOfferDialog) {
        var title by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("PARTNER15") }
        var discount by remember { mutableStateOf("15") }
        var category by remember { mutableStateOf(BookingCategory.FOOD) }
        AlertDialog(
            onDismissRequest = { showCreateOfferDialog = false },
            title = { Text("Create Partner Offer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Headline") }, singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Coupon Code") }, singleLine = true)
                    OutlinedTextField(
                        value = discount,
                        onValueChange = { discount = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Discount %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BookingCategory.entries.filter { it != BookingCategory.OFFERS }.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.enShort) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && code.isNotBlank()) {
                        onCreateOffer(title.trim(), code.trim(), discount.toIntOrNull() ?: 15, category, "BookBD Partner")
                        showCreateOfferDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateOfferDialog = false }) { Text("Cancel") } }
        )
    }

    replyTarget?.let { (serviceId, review) ->
        var replyText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyTarget = null },
            title = { Text("Reply to ${review.author}") },
            text = {
                OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Partner response") }, minLines = 2)
            },
            confirmButton = {
                Button(onClick = {
                    onReplyReview(serviceId, review.id, replyText)
                    replyTarget = null
                }) { Text("Post Reply") }
            },
            dismissButton = { TextButton(onClick = { replyTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PartnerStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
        }
    }
}
