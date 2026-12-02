package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.theme.BookError
import com.example.ui.theme.BookPrimarySoft

@Composable
fun ProfileScreen(
    profile: UserProfile,
    services: List<ServiceListing>,
    language: AppLanguage,
    strings: AppStrings,
    onToggleLanguage: (AppLanguage) -> Unit,
    onUpdateProfile: (String, String, String) -> Unit,
    onAddAddress: (String) -> Unit,
    onSetPreferredPayment: (PaymentMethod) -> Unit,
    onUpdateNotifications: (Boolean, Boolean) -> Unit,
    onOpenService: (String) -> Unit,
    onOpenPartnerDashboard: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSubmitComplaint: (String, String) -> Unit,
    onToggleSignedIn: (Boolean) -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showAddressDialog by remember { mutableStateOf(false) }
    var showFavoritesDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (profile.isSignedIn) profile.name.take(1).uppercase() else "G",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (profile.isSignedIn) profile.name else "Guest User",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = if (profile.isSignedIn) profile.phone else "Signed out",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (profile.isSignedIn) profile.email else "Tap sign in below",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (profile.isSignedIn) {
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_btn")) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit Profile")
                    }
                }
            }
        }

        // Language Switcher (English / বাংলা)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.languageSetting, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = language == lang
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleLanguage(lang) },
                            label = { Text(lang.displayLabel) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lang_chip_${lang.code}")
                        )
                    }
                }
            }
        }

        // Partner & Admin Portals
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = BookPrimarySoft.copy(alpha = 0.55f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Marketplace Management Portals",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary
                )
                Button(
                    onClick = onOpenPartnerDashboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_partner_dashboard"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Storefront, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.partnerDashboard)
                }
                OutlinedButton(
                    onClick = onOpenAdminDashboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_admin_dashboard"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.adminDashboard)
                }
            }
        }

        // Account Settings & Links
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column {
                ProfileMenuItem(
                    icon = Icons.Outlined.LocationOn,
                    title = strings.savedAddresses,
                    subtitle = "${profile.savedAddresses.size} saved in Bangladesh",
                    onClick = { showAddressDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                ProfileMenuItem(
                    icon = Icons.Outlined.FavoriteBorder,
                    title = strings.favoriteServices,
                    subtitle = "${profile.favoriteServiceIds.size} saved services",
                    onClick = { showFavoritesDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                ProfileMenuItem(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = strings.paymentMethods,
                    subtitle = if (language == AppLanguage.BN) profile.preferredPayment.bnName else profile.preferredPayment.enName,
                    onClick = { showPaymentDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(strings.notificationSettings, style = MaterialTheme.typography.titleSmall)
                            Text("Booking alerts & deals", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = profile.notificationsEnabled,
                        onCheckedChange = { onUpdateNotifications(it, profile.promoAlertsEnabled) }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                ProfileMenuItem(
                    icon = Icons.Outlined.SupportAgent,
                    title = strings.helpAndSupport,
                    subtitle = "Submit complaint or booking inquiry",
                    onClick = { showSupportDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                ProfileMenuItem(
                    icon = Icons.Outlined.PrivacyTip,
                    title = strings.privacyPolicy,
                    subtitle = "Data protection & local storage notice",
                    onClick = {
                        infoDialogTitle = strings.privacyPolicy
                        infoDialogBody = "BookBD stores your demo profile, bookings, addresses, and preferences locally on your device. No personal financial credentials are transmitted."
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                ProfileMenuItem(
                    icon = Icons.Outlined.Description,
                    title = strings.termsAndConditions,
                    subtitle = "Marketplace booking & cancellation rules",
                    onClick = {
                        infoDialogTitle = strings.termsAndConditions
                        infoDialogBody = "Bookings confirmed in this demo marketplace represent frontend workflows. Partner cancellations, refunds, and live gateway settlements activate only when official provider APIs are connected."
                    }
                )
            }
        }

        Button(
            onClick = { onToggleSignedIn(!profile.isSignedIn) },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (profile.isSignedIn) BookError else MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("logout_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(if (profile.isSignedIn) strings.logout else strings.signInDemo, color = Color.White)
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile.name) }
        var phone by remember { mutableStateOf(profile.phone) }
        var email by remember { mutableStateOf(profile.email) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (+880)") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onUpdateProfile(name.trim(), phone.trim(), email.trim())
                        showEditDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddressDialog) {
        var newAddress by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddressDialog = false },
            title = { Text(strings.savedAddresses) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    profile.savedAddresses.forEach { addr ->
                        Text("• $addr", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedTextField(
                        value = newAddress,
                        onValueChange = { newAddress = it },
                        label = { Text("Add new address") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newAddress.isNotBlank()) {
                        onAddAddress(newAddress)
                        newAddress = ""
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddressDialog = false }) { Text("Close") } }
        )
    }

    if (showFavoritesDialog) {
        val favServices = services.filter { profile.favoriteServiceIds.contains(it.id) }
        AlertDialog(
            onDismissRequest = { showFavoritesDialog = false },
            title = { Text(strings.favoriteServices) },
            text = {
                if (favServices.isEmpty()) {
                    Text("No favorite services saved yet.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        favServices.forEach { svc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showFavoritesDialog = false
                                        onOpenService(svc.id)
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(svc.localizedTitle(language), modifier = Modifier.weight(1f))
                                Icon(Icons.Filled.ChevronRight, contentDescription = null)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFavoritesDialog = false }) { Text("Close") } }
        )
    }

    if (showPaymentDialog) {
        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text(strings.paymentMethods) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { method ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetPreferredPayment(method)
                                    showPaymentDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (language == AppLanguage.BN) method.bnName else method.enName)
                            RadioButton(selected = profile.preferredPayment == method, onClick = {
                                onSetPreferredPayment(method)
                                showPaymentDialog = false
                            })
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPaymentDialog = false }) { Text("Done") } }
        )
    }

    if (showSupportDialog) {
        var subject by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text(strings.helpAndSupport) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("Describe your issue") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject.isNotBlank() && msg.isNotBlank()) {
                        onSubmitComplaint(subject.trim(), msg.trim())
                        showSupportDialog = false
                    }
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showSupportDialog = false }) { Text("Cancel") } }
        )
    }

    infoDialogTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            title = { Text(title) },
            text = { Text(infoDialogBody) },
            confirmButton = { TextButton(onClick = { infoDialogTitle = null }) { Text("OK") } }
        )
    }
}

@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
