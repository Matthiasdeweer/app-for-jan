package lv.kind.app.ui.screens.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import lv.kind.app.domain.pricing.PricingCalculator
import lv.kind.app.ui.components.AllergenMatrix14
import lv.kind.app.ui.components.KiNDPillButton
import lv.kind.app.ui.components.StatusPill
import lv.kind.app.ui.theme.KiNDColors

@Composable
fun MealDetailScreen(
    mealId: String,
    state: DemoStateSnapshot,
    onBack: () -> Unit,
    onOpenCook: (String) -> Unit,
    onAddToCart: (mealId: String, qty: Int) -> Unit
) {
    val meal = state.meals.find { it.id == mealId }
    val cook = meal?.let { m -> state.cooks.find { it.id == m.cookId } }
    if (meal == null) {
        Column(
            modifier = Modifier.fillMaxSize().background(KiNDColors.Cream).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Meal not found", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            KiNDPillButton("Go back", onClick = onBack)
        }
        return
    }

    var qty by remember { mutableIntStateOf(1) }
    val isPendingCook = cook != null && !cook.status.isSellable
    val isSoldOut = meal.portionsAvailable <= 0
    val canOrder = !isPendingCook && !isSoldOut

    val pickupPricing = PricingCalculator.calculate(meal.priceCents * qty, FulfilmentMode.PICKUP)
    val deliveryPricing = PricingCalculator.calculate(meal.priceCents * qty, FulfilmentMode.DELIVERY)
    val mealReviews = state.reviews.filter { it.mealId == meal.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KiNDColors.Cream),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back")
                }
                Text("Meal details", style = MaterialTheme.typography.titleLarge)
            }
        }

        // Visual Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(meal.accentColorHex).copy(alpha = 0.5f))
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.BottomStart)) {
                    StatusPill(
                        label = "${meal.cuisine} · ${meal.portionSize}",
                        containerColor = KiNDColors.OffWhite
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(meal.title, style = MaterialTheme.typography.headlineSmall)
                }
                Surface(
                    shape = CircleShape,
                    color = KiNDColors.DarkOlive,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        PricingCalculator.formatEur(meal.priceCents),
                        style = MaterialTheme.typography.titleLarge,
                        color = KiNDColors.OffWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (isPendingCook) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KiNDColors.Yellow
                ) {
                    Text(
                        text = "Preview only: ${cook?.name} is currently ${cook?.status?.label}. Ordering opens once an admin verifies this kitchen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KiNDColors.DarkOlive,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Cook Link Card
        if (cook != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCook(cook.id) },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                    border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cooked by ${cook.name}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${cook.neighbourhood} · ${cook.languages.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            "View profile →",
                            style = MaterialTheme.typography.labelLarge,
                            color = KiNDColors.OrangeHover
                        )
                    }
                }
            }
        }

        // Description, Ingredients, Storage & Reheating
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(meal.description, style = MaterialTheme.typography.bodyLarge)
                    Text("Ingredients", style = MaterialTheme.typography.titleMedium)
                    Text(meal.ingredients.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                    Text("Storage & reheating", style = MaterialTheme.typography.titleMedium)
                    Text("• ${meal.storageNotes}\n• ${meal.reheatingNotes}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Next slot: ${meal.nextSlotLabel} · ${meal.portionsAvailable} portion(s) remaining",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSoldOut) KiNDColors.ErrorRed else KiNDColors.DarkOlive
                    )
                }
            }
        }

        // 14 EU Allergens
        item {
            AllergenMatrix14(
                declared = meal.allergens,
                crossContactUnknown = meal.crossContactUnknown
            )
        }

        // Transparent Fee Comparison + Quantity + Add to Cart
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Price comparison (€0.80 service fee)", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Pickup (€0): ${PricingCalculator.formatEur(pickupPricing.customerTotalCents)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (meal.supportsDelivery) {
                            Text(
                                "Delivery (€1.99): ${PricingCalculator.formatEur(deliveryPricing.customerTotalCents)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (qty > 1) qty-- },
                                enabled = canOrder && qty > 1
                            ) {
                                Icon(Icons.Outlined.Remove, "Decrease quantity")
                            }
                            Text("$qty", style = MaterialTheme.typography.titleLarge)
                            IconButton(
                                onClick = { if (qty < meal.portionsAvailable) qty++ },
                                enabled = canOrder && qty < meal.portionsAvailable
                            ) {
                                Icon(Icons.Outlined.Add, "Increase quantity")
                            }
                        }

                        KiNDPillButton(
                            text = when {
                                isSoldOut -> "Sold out"
                                isPendingCook -> "Pending cook"
                                else -> "Add $qty to cart"
                            },
                            onClick = { onAddToCart(meal.id, qty) },
                            enabled = canOrder
                        )
                    }
                }
            }
        }

        // Verified Reviews
        item {
            Text("Verified purchase reviews", style = MaterialTheme.typography.headlineSmall)
            if (mealReviews.isEmpty()) {
                Text(
                    "No verified reviews yet for this dish. Reviews unlock after an order is completed.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    mealReviews.forEach { rev ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Star, null, tint = KiNDColors.OrangeHover, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${rev.rating}/5 · ${rev.authorName} · Verified order", style = MaterialTheme.typography.labelMedium)
                                }
                                Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(72.dp))
        }
    }
}
