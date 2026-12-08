package lv.kind.app.ui.screens.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lv.kind.app.domain.model.DemoStateSnapshot
import lv.kind.app.domain.model.FulfilmentMode
import lv.kind.app.domain.model.Order
import lv.kind.app.domain.pricing.PricingCalculator
import lv.kind.app.ui.components.DemoNoticeBanner
import lv.kind.app.ui.components.KiNDPillButton
import lv.kind.app.ui.theme.KiNDColors

@Composable
fun CartCheckoutScreen(
    state: DemoStateSnapshot,
    onUpdateQty: (mealId: String, qty: Int) -> Unit,
    onClearCart: () -> Unit,
    onPlaceOrder: (
        mode: FulfilmentMode,
        slot: String,
        area: String?,
        address: String?,
        promo: String?,
        ecoOptIn: Boolean,
        notes: String
    ) -> Order?,
    onBrowseMeals: () -> Unit,
    onGoToOrders: () -> Unit
) {
    var mode by remember(state.preferredMode) { mutableStateOf(state.preferredMode) }
    var selectedSlot by remember { mutableStateOf("Today · 18:00–19:30") }
    var deliveryArea by remember { mutableStateOf("Āgenskalns") }
    var deliveryAddress by remember { mutableStateOf("Nometņu iela 18, Riga (Demo)") }
    var promoInput by remember { mutableStateOf("") }
    var ecoOptIn by remember { mutableStateOf(false) } // Default OFF €0
    var notes by remember { mutableStateOf("") }
    var confirmedOrder by remember { mutableStateOf<Order?>(null) }

    val slots = listOf("Today · 18:00–19:30", "Tomorrow · 12:30–14:00", "Tomorrow · 18:00–19:30")
    val pilotAreas = listOf("Centrs", "Ķīpsala", "Āgenskalns", "Teika", "Purvciems")

    if (confirmedOrder != null) {
        val ord = confirmedOrder!!
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KiNDColors.Cream)
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(shape = CircleShape, color = KiNDColors.Lime) {
                        Text(
                            "Mock payment authorised (Test mode)",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Text("Order ${ord.referenceCode} sent!", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Awaiting ${ord.cookName}'s acceptance. Total: ${PricingCalculator.formatEur(ord.customerTotalCents)}.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (ord.pickupCode != null) {
                        Text(
                            "Pickup code: ${ord.pickupCode}",
                            style = MaterialTheme.typography.titleLarge,
                            color = KiNDColors.OrangeHover
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    KiNDPillButton(
                        text = "Track order status",
                        onClick = {
                            confirmedOrder = null
                            onGoToOrders()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        return
    }

    if (state.cart.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KiNDColors.Cream)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Your cart is empty", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "Choose a homemade meal from a Riga cook. Demo uses one cook per checkout.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(16.dp))
            KiNDPillButton("Explore meals", onClick = onBrowseMeals)
        }
        return
    }

    val cartPairs = state.cart.mapNotNull { ci ->
        state.meals.find { it.id == ci.mealId }?.let { ci to it }
    }
    val cook = cartPairs.firstOrNull()?.second?.let { m -> state.cooks.find { it.id == m.cookId } }
    val foodSubtotalCents = cartPairs.sumOf { (ci, m) -> m.priceCents * ci.quantity }
    val breakdown = PricingCalculator.calculate(
        foodSubtotalCents = foodSubtotalCents,
        mode = mode,
        promoCode = promoInput,
        ecoPackagingOptIn = ecoOptIn
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(KiNDColors.Cream),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Cart & Checkout", style = MaterialTheme.typography.headlineMedium)
                    Text("One cook per checkout · ${cook?.name ?: ""}", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = onClearCart) {
                    Icon(Icons.Outlined.DeleteOutline, null)
                    Text("Clear")
                }
            }
        }

        items(cartPairs, key = { it.first.mealId }) { (ci, meal) ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(meal.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${PricingCalculator.formatEur(meal.priceCents)} each · ${meal.portionsAvailable} left",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onUpdateQty(meal.id, ci.quantity - 1) }) {
                            Icon(Icons.Outlined.Remove, "Decrease")
                        }
                        Text("${ci.quantity}", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { onUpdateQty(meal.id, ci.quantity + 1) }) {
                            Icon(Icons.Outlined.Add, "Increase")
                        }
                    }
                }
            }
        }

        // Fulfilment & Slot
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Fulfilment mode", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FulfilmentMode.entries.forEach { fm ->
                            FilterChip(
                                selected = mode == fm,
                                onClick = { mode = fm },
                                label = {
                                    Text(if (fm == FulfilmentMode.PICKUP) "Pickup (€0.00)" else "Delivery (€1.99)")
                                },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KiNDColors.Orange,
                                    containerColor = KiNDColors.WarmBeige
                                )
                            )
                        }
                    }

                    Text("Time slot (Europe/Riga)", style = MaterialTheme.typography.titleMedium)
                    slots.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot) },
                            shape = CircleShape
                        )
                    }

                    if (mode == FulfilmentMode.DELIVERY) {
                        Text("Riga pilot zone", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pilotAreas.take(3).forEach { area ->
                                FilterChip(
                                    selected = deliveryArea == area,
                                    onClick = { deliveryArea = area },
                                    label = { Text(area) },
                                    shape = CircleShape
                                )
                            }
                        }
                        OutlinedTextField(
                            value = deliveryAddress,
                            onValueChange = { deliveryAddress = it },
                            label = { Text("Delivery address (Demo)") },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = KiNDColors.OffWhite,
                                unfocusedContainerColor = KiNDColors.OffWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            "Pickup instructions: ${cook?.neighbourhood ?: "Riga"} — exact pickup door/code shared after cook accepts.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Promo & Eco Packaging (default OFF €0)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = promoInput,
                        onValueChange = { promoInput = it },
                        label = { Text("Promo code (try KIND10 for 10% off food)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = ecoOptIn, onCheckedChange = { ecoOptIn = it })
                        Text(
                            "Eco-friendly packaging opt-in (default OFF · €0.00)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Dietary or handover notes (optional)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Transparent Totals + Mock Payment
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Order summary", style = MaterialTheme.typography.titleLarge)
                    SummaryRow("Food subtotal", PricingCalculator.formatEur(breakdown.foodSubtotalCents))
                    if (breakdown.discountCents > 0) {
                        SummaryRow("Promo KIND10 (10%)", "-${PricingCalculator.formatEur(breakdown.discountCents)}")
                    }
                    SummaryRow("Buyer service fee", PricingCalculator.formatEur(breakdown.serviceFeeCents))
                    SummaryRow(
                        if (mode == FulfilmentMode.PICKUP) "Pickup fee" else "Delivery fee",
                        PricingCalculator.formatEur(breakdown.deliveryFeeCents)
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total to pay", style = MaterialTheme.typography.titleLarge)
                        Text(
                            PricingCalculator.formatEur(breakdown.customerTotalCents),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "Cook receives ${PricingCalculator.formatEur(breakdown.cookEarningsCents)} (85% of food) · KiND commission ${PricingCalculator.formatEur(breakdown.commissionCents)} (15%).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(6.dp))
                    DemoNoticeBanner("Simulated checkout: no real card credentials or real charges occur.")
                    Spacer(Modifier.height(6.dp))
                    KiNDPillButton(
                        text = "Pay with Mock Payment · ${PricingCalculator.formatEur(breakdown.customerTotalCents)}",
                        onClick = {
                            val res = onPlaceOrder(
                                mode,
                                selectedSlot,
                                if (mode == FulfilmentMode.DELIVERY) deliveryArea else null,
                                if (mode == FulfilmentMode.DELIVERY) deliveryAddress else null,
                                promoInput.takeIf { it.isNotBlank() },
                                ecoOptIn,
                                notes
                            )
                            if (res != null) confirmedOrder = res
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(72.dp))
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
