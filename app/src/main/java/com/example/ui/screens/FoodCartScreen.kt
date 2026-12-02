package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.BangladeshPaymentSelector
import com.example.ui.components.formatBdt
import com.example.ui.theme.BookError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodCartScreen(
    cart: List<CartItem>,
    savedAddresses: List<String>,
    activeCouponCode: String?,
    preferredPayment: PaymentMethod,
    language: AppLanguage,
    strings: AppStrings,
    calculateDiscount: (String?, Int) -> Pair<Boolean, Int>,
    onUpdateCartQty: (String, Int) -> Unit,
    onPlaceOrder: (deliveryMode: String, address: String, couponCode: String?, paymentMethod: PaymentMethod) -> BookingRecord?,
    onOrderCreated: (String) -> Unit,
    onBack: () -> Unit
) {
    var deliveryMode by remember { mutableStateOf("Delivery") }
    var address by remember(savedAddresses) { mutableStateOf(savedAddresses.firstOrNull() ?: "Dhanmondi Road 9A, Dhaka") }
    var selectedPayment by remember { mutableStateOf(preferredPayment) }
    var couponInput by remember(activeCouponCode) { mutableStateOf(activeCouponCode.orEmpty()) }
    var appliedDiscount by remember { mutableIntStateOf(0) }
    var couponMsg by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var placedRecord by remember { mutableStateOf<BookingRecord?>(null) }

    val itemsTotal = cart.sumOf { it.menuItem.priceBdt * it.quantity }
    val deliveryFee = if (deliveryMode == "Delivery" && cart.isNotEmpty()) 60 else 0
    val subtotal = itemsTotal + deliveryFee

    LaunchedEffect(couponInput, subtotal) {
        if (couponInput.isNotBlank() && subtotal > 0) {
            val (ok, disc) = calculateDiscount(couponInput, subtotal)
            appliedDiscount = if (ok) disc else 0
        } else appliedDiscount = 0
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Food Cart & Checkout") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (cart.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Your food cart is empty", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onBack) { Text("Browse Food") }
                }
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
            Text(
                text = "Ordering from ${cart.first().providerName}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            // Cart Items
            cart.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.menuItem.name, style = MaterialTheme.typography.titleSmall)
                            Text(formatBdt(item.menuItem.priceBdt * item.quantity), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onUpdateCartQty(item.menuItem.id, -1) }) {
                                Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Decrease")
                            }
                            Text("${item.quantity}", style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { onUpdateCartQty(item.menuItem.id, 1) }) {
                                Icon(Icons.Filled.AddCircleOutline, contentDescription = "Increase", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Delivery or Pickup
            Text("Fulfillment Method", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = deliveryMode == "Delivery",
                    onClick = { deliveryMode = "Delivery" },
                    label = { Text("Delivery (৳60)") }
                )
                FilterChip(
                    selected = deliveryMode == "Pickup",
                    onClick = { deliveryMode = "Pickup" },
                    label = { Text("Self Pickup (Free)") }
                )
            }

            if (deliveryMode == "Delivery") {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Delivery Address") },
                    modifier = Modifier.fillMaxWidth().testTag("delivery_address_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            if (errorMsg != null) {
                Text(errorMsg!!, color = BookError, style = MaterialTheme.typography.bodySmall)
            }

            BangladeshPaymentSelector(
                selectedMethod = selectedPayment,
                onSelectMethod = { selectedPayment = it },
                allowCod = true,
                couponInput = couponInput,
                onCouponInputChange = { couponInput = it },
                onApplyCoupon = {
                    val (ok, disc) = calculateDiscount(couponInput, subtotal)
                    appliedDiscount = if (ok) disc else 0
                    couponMsg = if (ok) "${strings.couponApplied}: -${formatBdt(disc)}" else strings.invalidCoupon
                },
                couponMessage = couponMsg,
                subtotalBdt = subtotal,
                discountBdt = appliedDiscount,
                language = language,
                strings = strings
            )

            Button(
                onClick = {
                    if (deliveryMode == "Delivery" && address.isBlank()) {
                        errorMsg = "Please enter a delivery address."
                        return@Button
                    }
                    errorMsg = null
                    placedRecord = onPlaceOrder(
                        deliveryMode,
                        if (deliveryMode == "Delivery") address.trim() else "Counter Pickup",
                        couponInput.takeIf { appliedDiscount > 0 },
                        selectedPayment
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("place_food_order_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("${strings.confirmBooking} • ${formatBdt((subtotal - appliedDiscount).coerceAtLeast(0))}")
            }
        }
    }

    placedRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { placedRecord = null },
            icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Order Placed (Demo)") },
            text = {
                Text("Order ${rec.bookingCode} is recorded under My Bookings for tracking (${rec.slotOrCheckOut}).")
            },
            confirmButton = {
                Button(onClick = {
                    val id = rec.id
                    placedRecord = null
                    onOrderCreated(id)
                }) { Text("Track Order") }
            }
        )
    }
}
