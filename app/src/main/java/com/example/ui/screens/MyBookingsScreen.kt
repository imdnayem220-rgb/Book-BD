package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.QrPlaceholderCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBdt
import com.example.ui.theme.*

@Composable
fun MyBookingsScreen(
    bookings: List<BookingRecord>,
    language: AppLanguage,
    strings: AppStrings,
    onOpenDetails: (String) -> Unit,
    onCancelBooking: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var cancelTarget by remember { mutableStateOf<BookingRecord?>(null) }

    val tabs = listOf(strings.allTab, strings.upcomingTab, strings.completedTab, strings.cancelledTab)

    val filtered = remember(bookings, selectedTab) {
        when (selectedTab) {
            1 -> bookings.filter { it.status == BookingStatus.UPCOMING || it.status == BookingStatus.PENDING_PARTNER }
            2 -> bookings.filter { it.status == BookingStatus.COMPLETED }
            3 -> bookings.filter { it.status == BookingStatus.CANCELLED }
            else -> bookings
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = strings.navBookings,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) },
                    modifier = Modifier.testTag("bookings_tab_$idx")
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.ConfirmationNumber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(strings.noBookingsYet, style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { booking ->
                    val (bg, fg) = when (booking.status) {
                        BookingStatus.UPCOMING -> BookPrimarySoft to BookDarkGreen
                        BookingStatus.COMPLETED -> BookInfoSoft to BookInfo
                        BookingStatus.CANCELLED -> BookErrorSoft to BookError
                        BookingStatus.PENDING_PARTNER -> BookWarningSoft to BookWarning
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("booking_card_${booking.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${booking.bookingCode} • ${booking.category.shortTitle(language)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                StatusPill(label = booking.status.label(language), containerColor = bg, contentColor = fg)
                            }
                            Text(
                                text = booking.serviceTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${booking.providerName} • ${booking.city.label(language)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${booking.dateLabel} • ${booking.slotOrCheckOut}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = booking.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatBdt(booking.amountBdt),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (booking.canCancel) {
                                        OutlinedButton(
                                            onClick = { cancelTarget = booking },
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .testTag("cancel_booking_${booking.id}"),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BookError),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(strings.cancelBooking)
                                        }
                                    }
                                    Button(
                                        onClick = { onOpenDetails(booking.id) },
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("view_booking_${booking.id}"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(strings.viewDetails)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    cancelTarget?.let { bk ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text("${strings.cancelBooking} (${bk.bookingCode})?") },
            text = { Text("Are you sure you want to cancel your booking with ${bk.providerName}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelBooking(bk.id)
                        cancelTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BookError)
                ) {
                    Text(strings.cancelBooking, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }) { Text("Keep") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingDetailsScreen(
    booking: BookingRecord?,
    language: AppLanguage,
    strings: AppStrings,
    onBack: () -> Unit,
    onCancel: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(booking?.bookingCode ?: "Booking Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (booking == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Booking record not found.")
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(booking.serviceTitle, style = MaterialTheme.typography.titleLarge)
                    Text("${booking.category.title(language)} • ${booking.providerName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    DetailRow("Booking ID", booking.bookingCode)
                    DetailRow("Status", booking.status.label(language))
                    DetailRow("City", booking.city.label(language))
                    DetailRow("Date", booking.dateLabel)
                    DetailRow("Slot / Info", booking.slotOrCheckOut)
                    DetailRow("Details", booking.summary)
                    if (booking.seatLabels.isNotEmpty()) {
                        DetailRow("Seats", booking.seatLabels.joinToString(", "))
                    }
                    DetailRow("Payment Choice", if (language == AppLanguage.BN) booking.paymentMethod.bnName else booking.paymentMethod.enName)
                    if (booking.discountBdt > 0) {
                        DetailRow("Discount (${booking.couponUsed ?: ""})", "-${formatBdt(booking.discountBdt)}")
                    }
                    DetailRow("Amount", formatBdt(booking.amountBdt))
                }
            }

            if (booking.hasQrTicket && booking.status != BookingStatus.CANCELLED) {
                QrPlaceholderCard(bookingCode = booking.bookingCode, strings = strings)
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BookInfoSoft
            ) {
                Text(
                    text = "Demo Booking Record: No live provider sync or real payment settlement occurred. Stored locally on device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BookTextPrimary,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (booking.canCancel) {
                OutlinedButton(
                    onClick = { onCancel(booking.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BookError),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.cancelBooking)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
    }
}
