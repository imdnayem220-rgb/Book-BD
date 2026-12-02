package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.BookingCategory
import com.example.model.OfferDeal
import com.example.ui.components.OfferDealCard

@Composable
fun OffersScreen(
    offers: List<OfferDeal>,
    language: AppLanguage,
    strings: AppStrings,
    onViewDeal: (String) -> Unit,
    onRedeemOffer: (OfferDeal) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<BookingCategory?>(null) }
    var selectedTermsDeal by remember { mutableStateOf<OfferDeal?>(null) }

    val filtered = remember(offers, selectedCategory) {
        if (selectedCategory == null) offers
        else offers.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = BookingCategory.OFFERS.title(language),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(strings.allTab) }
                )
                listOf(
                    BookingCategory.RESTAURANT_HOTEL,
                    BookingCategory.FOOD,
                    BookingCategory.TRAVEL_TOUR,
                    BookingCategory.TURF,
                    BookingCategory.MOVIES
                ).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.shortTitle(language)) }
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { offer ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OfferDealCard(
                        offer = offer,
                        language = language,
                        strings = strings,
                        onViewDeal = {
                            if (offer.linkedServiceId != null) onViewDeal(offer.linkedServiceId)
                            else selectedTermsDeal = offer
                        },
                        onRedeem = { onRedeemOffer(offer) }
                    )
                    TextButton(onClick = { selectedTermsDeal = offer }) {
                        Text(strings.termsAndConditions, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    selectedTermsDeal?.let { deal ->
        AlertDialog(
            onDismissRequest = { selectedTermsDeal = null },
            title = { Text("${deal.code} • ${strings.termsAndConditions}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(deal.terms, style = MaterialTheme.typography.bodyMedium)
                    Text("Minimum spend: ৳${deal.minSpendBdt}", style = MaterialTheme.typography.bodySmall)
                    Text("Expires: ${deal.expiryDate}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRedeemOffer(deal)
                    selectedTermsDeal = null
                }) {
                    Text(strings.redeemOffer)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedTermsDeal = null }) { Text("Close") }
            }
        )
    }
}
