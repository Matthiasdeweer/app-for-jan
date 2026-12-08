package lv.kind.app.ui.screens.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lv.kind.app.domain.model.DemoStateSnapshot
import lv.kind.app.domain.model.FulfilmentMode
import lv.kind.app.domain.model.MealPublishStatus
import lv.kind.app.domain.pricing.PricingCalculator
import lv.kind.app.ui.components.DemoNoticeBanner
import lv.kind.app.ui.components.KiNDPillButton
import lv.kind.app.ui.components.KiNDSecondaryPillButton
import lv.kind.app.ui.components.KiNDStarIcon
import lv.kind.app.ui.components.MealCard
import lv.kind.app.ui.components.StatusPill
import lv.kind.app.ui.theme.KiNDColors

@Composable
fun ExploreScreen(
    state: DemoStateSnapshot,
    onSelectArea: (String) -> Unit,
    onSelectMode: (FulfilmentMode) -> Unit,
    onExploreMealsClick: (under7Only: Boolean) -> Unit,
    onBecomeCookClick: () -> Unit,
    onOpenMeal: (String) -> Unit,
    onOpenCook: (String) -> Unit,
    onOpenCommunity: () -> Unit,
    onToggleFavourite: (String) -> Unit,
    onAddToCart: (String) -> Unit
) {
    var under7Filter by remember { mutableStateOf(false) }
    val areas = listOf("All Riga", "Āgenskalns", "Centrs", "Ķīpsala", "Teika", "Purvciems")

    val publishedMeals = state.meals.filter { it.publishStatus == MealPublishStatus.PUBLISHED }
    val filteredMeals = publishedMeals.filter { meal ->
        val cook = state.cooks.find { it.id == meal.cookId }
        val areaMatch = state.selectedArea == "All Riga" || cook?.neighbourhood == state.selectedArea
        val modeMatch = if (state.preferredMode == FulfilmentMode.PICKUP) meal.supportsPickup else meal.supportsDelivery
        val priceMatch = !under7Filter || meal.priceCents < 700
        areaMatch && modeMatch && priceMatch
    }

    val featuredMeals = if (filteredMeals.isNotEmpty()) filteredMeals else publishedMeals.filter { it.isFeatured }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KiNDColors.Cream),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DemoNoticeBanner(
                text = "Riga pilot demo: fictional cooks, meals, mock payments & simulated courier. Initial pilot zones: Centrs, Ķīpsala, Āgenskalns."
            )
        }

        // Hero Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusPill(
                        label = "Made with love. Shared with KiNDness.",
                        containerColor = KiNDColors.Yellow
                    )
                    Text(
                        text = "A taste of home, nearby.",
                        style = MaterialTheme.typography.displaySmall
                    )
                    Text(
                        text = "Discover homemade meals from local cooks in Riga.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = KiNDColors.SecondaryOlive
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KiNDPillButton(
                            text = "Explore meals",
                            icon = Icons.Outlined.Search,
                            onClick = { onExploreMealsClick(under7Filter) },
                            modifier = Modifier.weight(1f)
                        )
                        KiNDSecondaryPillButton(
                            text = "Become a cook",
                            onClick = onBecomeCookClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Area + Fulfilment Mode + Under €7 Quick Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocationOn, null, tint = KiNDColors.DarkOlive, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Riga neighbourhood", style = MaterialTheme.typography.titleMedium)
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    areas.forEach { area ->
                        val selected = state.selectedArea == area
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectArea(area) },
                            label = { Text(area) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KiNDColors.DarkOlive,
                                selectedLabelColor = KiNDColors.OffWhite,
                                containerColor = KiNDColors.WarmBeige
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FulfilmentMode.entries.forEach { mode ->
                        val selected = state.preferredMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectMode(mode) },
                            label = {
                                Text(if (mode == FulfilmentMode.PICKUP) "Pickup (€0)" else "Delivery (€1.99)")
                            },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KiNDColors.Orange,
                                selectedLabelColor = KiNDColors.DarkOlive,
                                containerColor = KiNDColors.OffWhite
                            )
                        )
                    }
                    FilterChip(
                        selected = under7Filter,
                        onClick = { under7Filter = !under7Filter },
                        label = { Text("Under €7") },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KiNDColors.Lime,
                            selectedLabelColor = KiNDColors.DarkOlive,
                            containerColor = KiNDColors.OffWhite
                        )
                    )
                }
            }
        }

        // Featured Meals Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.selectedArea == "All Riga") "Featured homemade meals" else "Meals in ${state.selectedArea}",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "See all (${publishedMeals.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = KiNDColors.OrangeHover,
                    modifier = Modifier.clickable { onExploreMealsClick(under7Filter) }
                )
            }
        }

        items(featuredMeals.take(5), key = { it.id }) { meal ->
            val cook = state.cooks.find { it.id == meal.cookId }
            MealCard(
                meal = meal,
                cook = cook,
                isFavourite = meal.id in state.favouriteMealIds,
                onToggleFavourite = { onToggleFavourite(meal.id) },
                onOpenMeal = { onOpenMeal(meal.id) },
                onAddToCart = { onAddToCart(meal.id) }
            )
        }

        // Meet Your Home Cooks
        item {
            Spacer(Modifier.height(4.dp))
            Text("Meet your home cooks", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.cooks, key = { it.id }) { cook ->
                    Card(
                        modifier = Modifier
                            .width(210.dp)
                            .clickable { onOpenCook(cook.id) },
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                        border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color(cook.avatarColorHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cook.initials,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column {
                                    Text(cook.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${cook.cuisine} · ${cook.neighbourhood}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            StatusPill(
                                label = if (cook.status.isSellable) "Verified (${cook.rating})" else "Pending review",
                                containerColor = if (cook.status.isSellable) KiNDColors.Lime.copy(alpha = 0.5f) else KiNDColors.Yellow
                            )
                            Text(
                                text = cook.story,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }

        // Community & KiNDness Points Teaser
        item {
            val nextEvent = state.communityEvents.firstOrNull()
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCommunity() },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.DarkOlive)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KiNDStarIcon(size = 18.dp, tint = KiNDColors.Lime)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Community & KiNDness Points",
                            style = MaterialTheme.typography.titleMedium,
                            color = KiNDColors.OffWhite
                        )
                    }
                    if (nextEvent != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Event, null, tint = KiNDColors.Yellow, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${nextEvent.title} · ${nextEvent.remainingSeats} seats left · ${
                                    if (nextEvent.priceCents == 0) "Free" else PricingCalculator.formatEur(nextEvent.priceCents)
                                }",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KiNDColors.Cream
                            )
                        }
                    }
                    Text(
                        text = "Balance: ${state.pointsBalance} pts · Explore dinners, workshops & rewards →",
                        style = MaterialTheme.typography.labelLarge,
                        color = KiNDColors.Lime
                    )
                }
            }
        }

        // Safety & Transparency Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.WarmBeige)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Outlined.Shield, null, tint = KiNDColors.DarkOlive, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Transparent Pricing & Safety", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "€0.80 buyer service fee · €0 pickup / €1.99 delivery · 14 EU allergens disclosed before checkout. No hidden fees.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KiNDColors.DarkOlive
                        )
                    }
                }
            }
            Spacer(Modifier.height(72.dp))
        }
    }
}
