package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBdt
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    partners: List<PartnerBusiness>,
    bookings: List<BookingRecord>,
    offers: List<OfferDeal>,
    services: List<ServiceListing>,
    supportTickets: List<SupportTicket>,
    enabledCategories: Set<BookingCategory>,
    maintenanceBannerEnabled: Boolean,
    language: AppLanguage,
    onSetPartnerStatus: (String, PartnerStatus) -> Unit,
    onUpdateCommission: (String, Int) -> Unit,
    onToggleCategory: (BookingCategory) -> Unit,
    onUpdateBookingStatus: (String, BookingStatus) -> Unit,
    onDeleteOffer: (String) -> Unit,
    onResolveTicket: (String) -> Unit,
    onToggleMaintenanceBanner: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Approvals", "Controls", "Support & Reports")

    val totalUsersDemo = 1420
    val pendingApprovals = partners.count { it.status == PartnerStatus.PENDING }
    val pendingBookings = bookings.count { it.status == BookingStatus.PENDING_PARTNER || it.status == BookingStatus.UPCOMING }
    val demoRevenue = bookings.filter { it.status != BookingStatus.CANCELLED }.sumOf { it.amountBdt } +
        partners.sumOf { it.earningsBdt }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Master Admin Dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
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
                        modifier = Modifier.testTag("admin_tab_$idx")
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
                            Text("Platform Metrics (Demo Data Only)", style = MaterialTheme.typography.titleMedium)
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AdminMetricCard("Total Users", "$totalUsersDemo", Modifier.weight(1f))
                                    AdminMetricCard("Total Providers", "${partners.size}", Modifier.weight(1f))
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AdminMetricCard("Total Bookings", "${bookings.size}", Modifier.weight(1f))
                                    AdminMetricCard("Demo Revenue", formatBdt(demoRevenue), Modifier.weight(1f))
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AdminMetricCard("Active/Pending Bookings", "$pendingBookings", Modifier.weight(1f))
                                    AdminMetricCard("Pending Approvals", "$pendingApprovals", Modifier.weight(1f))
                                }
                            }
                        }
                        item {
                            Text("Recent Customer Bookings", style = MaterialTheme.typography.titleMedium)
                        }
                        items(bookings, key = { it.id }) { bk ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${bk.bookingCode} • ${bk.serviceTitle}", style = MaterialTheme.typography.titleSmall)
                                        Text("${bk.providerName} • ${formatBdt(bk.amountBdt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick = {
                                        val next = if (bk.status == BookingStatus.UPCOMING) BookingStatus.COMPLETED else BookingStatus.UPCOMING
                                        onUpdateBookingStatus(bk.id, next)
                                    }) {
                                        Text(bk.status.enLabel)
                                    }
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
                            Text("Provider & Commission Management", style = MaterialTheme.typography.titleMedium)
                        }
                        items(partners, key = { it.id }) { partner ->
                            val (bg, fg) = when (partner.status) {
                                PartnerStatus.APPROVED -> BookPrimarySoft to BookDarkGreen
                                PartnerStatus.PENDING -> BookWarningSoft to BookWarning
                                PartnerStatus.REJECTED -> BookErrorSoft to BookError
                            }
                            Card(
                                modifier = Modifier.testTag("admin_partner_${partner.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(partner.businessName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        StatusPill(partner.status.label(language), bg, fg)
                                    }
                                    Text("${partner.category.enTitle} • ${partner.city.enName} • Owner: ${partner.ownerName}", style = MaterialTheme.typography.bodySmall)
                                    Text(partner.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Commission: ${partner.commissionPercent}%", style = MaterialTheme.typography.labelMedium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(onClick = { onUpdateCommission(partner.id, partner.commissionPercent - 1) }) { Text("-1%") }
                                            OutlinedButton(onClick = { onUpdateCommission(partner.id, partner.commissionPercent + 1) }) { Text("+1%") }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onSetPartnerStatus(partner.id, PartnerStatus.APPROVED) },
                                            modifier = Modifier.weight(1f).testTag("approve_partner_${partner.id}"),
                                            shape = RoundedCornerShape(10.dp)
                                        ) { Text("Approve") }
                                        OutlinedButton(
                                            onClick = { onSetPartnerStatus(partner.id, PartnerStatus.REJECTED) },
                                            modifier = Modifier.weight(1f).testTag("reject_partner_${partner.id}"),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BookError),
                                            shape = RoundedCornerShape(10.dp)
                                        ) { Text("Reject") }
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
                        item {
                            Text("Category Management (Toggle Active Modules)", style = MaterialTheme.typography.titleMedium)
                        }
                        items(BookingCategory.entries, key = { it.id }) { cat ->
                            val enabled = enabledCategories.contains(cat)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(cat.title(language), style = MaterialTheme.typography.titleSmall)
                                    Switch(checked = enabled, onCheckedChange = { onToggleCategory(cat) })
                                }
                            }
                        }
                        item {
                            Text("Offers Management (${offers.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(offers, key = { it.id }) { offer ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${offer.code} • ${offer.title}", style = MaterialTheme.typography.titleSmall)
                                        Text("${offer.providerName} • Exp: ${offer.expiryDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteOffer(offer.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete Offer", tint = BookError)
                                    }
                                }
                            }
                        }
                        item {
                            Text("App Settings", style = MaterialTheme.typography.titleMedium)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Home Maintenance Banner", style = MaterialTheme.typography.titleSmall)
                                        Text("Display platform notice on Home screen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = maintenanceBannerEnabled, onCheckedChange = onToggleMaintenanceBanner)
                                }
                            }
                        }
                    }
                }

                3 -> {
                    val reviewsCount = services.sumOf { it.reviews.size }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text("Analytics & Reviews Summary", style = MaterialTheme.typography.titleMedium)
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Active Services in Catalog: ${services.size}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Verified Customer Reviews: $reviewsCount", style = MaterialTheme.typography.bodyMedium)
                                    Text("Top City by Demand: Dhaka (${bookings.count { it.city == BdCity.DHAKA }} bookings)", style = MaterialTheme.typography.bodyMedium)
                                    Text("Customer Management: $totalUsersDemo registered demo accounts", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        item {
                            Text("Complaints & Support (${supportTickets.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(supportTickets, key = { it.id }) { ticket ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(ticket.subject, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusPill(
                                            label = if (ticket.isResolved) "Resolved" else "Open",
                                            containerColor = if (ticket.isResolved) BookPrimarySoft else BookWarningSoft,
                                            contentColor = if (ticket.isResolved) BookDarkGreen else BookWarning
                                        )
                                    }
                                    Text("${ticket.userName} • ${ticket.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(ticket.message, style = MaterialTheme.typography.bodySmall)
                                    if (!ticket.isResolved) {
                                        Button(
                                            onClick = { onResolveTicket(ticket.id) },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Mark Resolved")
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
}

@Composable
private fun AdminMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
        }
    }
}
