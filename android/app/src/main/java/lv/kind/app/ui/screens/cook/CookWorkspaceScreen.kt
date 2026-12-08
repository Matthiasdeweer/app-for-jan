package lv.kind.app.ui.screens.cook

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lv.kind.app.domain.model.CookApplicationDraft
import lv.kind.app.domain.model.DemoStateSnapshot
import lv.kind.app.domain.model.EuAllergen
import lv.kind.app.domain.model.FulfilmentMode
import lv.kind.app.domain.model.MealListing
import lv.kind.app.domain.model.MealPublishStatus
import lv.kind.app.domain.model.OrderStatus
import lv.kind.app.domain.pricing.PricingCalculator
import lv.kind.app.ui.components.DemoNoticeBanner
import lv.kind.app.ui.components.KiNDPillButton
import lv.kind.app.ui.components.KiNDSecondaryPillButton
import lv.kind.app.ui.components.StatusPill
import lv.kind.app.ui.theme.KiNDColors

@Composable
fun CookWorkspaceScreen(
    state: DemoStateSnapshot,
    initialTab: Int = 0,
    onSelectCook: (String) -> Unit,
    onTransitionOrder: (orderId: String, target: OrderStatus, note: String) -> Unit,
    onSaveMeal: (
        cookId: String,
        mealId: String?,
        title: String,
        priceCents: Int,
        portions: Int,
        ingredients: List<String>,
        allergens: List<EuAllergen>,
        crossContactUnknown: Boolean,
        publishImmediately: Boolean
    ) -> Unit,
    onToggleMealPublish: (String) -> Unit,
    onSubmitCookApplication: (CookApplicationDraft) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Orders", "Menu", "Earnings", "Become Cook")

    val activeCook = state.cooks.find { it.id == state.activeCookId } ?: state.cooks.first()
    val cookOrders = state.orders.filter { it.cookId == activeCook.id }
    val cookMeals = state.meals.filter { it.cookId == activeCook.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KiNDColors.Cream)
    ) {
        // Cook Switcher for Demo
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Cook Workspace", style = MaterialTheme.typography.headlineSmall)
                StatusPill(
                    label = activeCook.status.label,
                    containerColor = if (activeCook.status.isSellable) KiNDColors.Lime else KiNDColors.Yellow
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.cooks.forEach { c ->
                    FilterChip(
                        selected = c.id == activeCook.id,
                        onClick = { onSelectCook(c.id) },
                        label = { Text(c.name) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KiNDColors.DarkOlive,
                            selectedLabelColor = KiNDColors.OffWhite
                        )
                    )
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = KiNDColors.OffWhite) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1) }
                )
            }
        }

        when (selectedTab) {
            0 -> CookOrdersTab(cookOrders, onTransitionOrder)
            1 -> CookMenuTab(
                cookId = activeCook.id,
                cookSellable = activeCook.status.isSellable,
                cookStatusLabel = activeCook.status.label,
                meals = cookMeals,
                onSaveMeal = onSaveMeal,
                onToggleMealPublish = onToggleMealPublish
            )
            2 -> CookEarningsTab(cookOrders)
            3 -> BecomeCookFlowTab(onSubmitCookApplication = {
                onSubmitCookApplication(it)
                selectedTab = 1
            })
        }
    }
}

@Composable
private fun CookOrdersTab(
    orders: List<lv.kind.app.domain.model.Order>,
    onTransitionOrder: (String, OrderStatus, String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (orders.isEmpty()) {
            item {
                DemoNoticeBanner("No orders yet for this cook. Place an order as Customer to see it appear live here.")
            }
        }
        items(orders, key = { it.id }) { ord ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${ord.referenceCode} · ${ord.fulfilmentMode.label}", style = MaterialTheme.typography.titleLarge)
                        StatusPill(label = ord.status.label, containerColor = KiNDColors.Yellow)
                    }
                    ord.items.forEach {
                        Text("${it.quantity}× ${it.mealTitle}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        "Slot: ${ord.slotLabel} · Cook net: ${PricingCalculator.formatEur(ord.cookEarningsCents)}",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (ord.status) {
                            OrderStatus.PENDING_COOK_ACCEPTANCE -> {
                                KiNDPillButton(
                                    text = "Accept",
                                    onClick = { onTransitionOrder(ord.id, OrderStatus.ACCEPTED, "Cook accepted order") },
                                    modifier = Modifier.weight(1f)
                                )
                                KiNDSecondaryPillButton(
                                    text = "Decline",
                                    onClick = { onTransitionOrder(ord.id, OrderStatus.REJECTED, "Declined by cook") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OrderStatus.ACCEPTED -> {
                                KiNDPillButton(
                                    text = "Start preparing",
                                    onClick = { onTransitionOrder(ord.id, OrderStatus.PREPARING, "Cooking started") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OrderStatus.PREPARING -> {
                                KiNDPillButton(
                                    text = "Mark Ready",
                                    onClick = { onTransitionOrder(ord.id, OrderStatus.READY, "Meal packed and ready") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OrderStatus.READY -> {
                                if (ord.fulfilmentMode == FulfilmentMode.PICKUP) {
                                    KiNDPillButton(
                                        text = "Confirm pickup handover (${ord.pickupCode ?: "code"})",
                                        onClick = { onTransitionOrder(ord.id, OrderStatus.PICKUP_HANDOVER, "Pickup handover confirmed") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    KiNDPillButton(
                                        text = "Courier collected (Sim)",
                                        onClick = { onTransitionOrder(ord.id, OrderStatus.COURIER_COLLECTED, "Simulated courier collected") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            OrderStatus.PICKUP_HANDOVER -> {
                                KiNDPillButton(
                                    text = "Complete order",
                                    onClick = { onTransitionOrder(ord.id, OrderStatus.COMPLETED, "Pickup completed") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OrderStatus.COURIER_COLLECTED -> {
                                KiNDPillButton(
                                    text = "Courier in transit (Sim)",
                                    onClick = { onTransitionOrder(ord.id, OrderStatus.IN_TRANSIT, "Courier in transit") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OrderStatus.IN_TRANSIT -> {
                                KiNDPillButton(
                                    text = "Mark Delivered (Sim)",
                                    onClick = { onTransitionOrder(ord.id, OrderStatus.COMPLETED, "Simulated delivery completed") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            else -> {}
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun CookMenuTab(
    cookId: String,
    cookSellable: Boolean,
    cookStatusLabel: String,
    meals: List<MealListing>,
    onSaveMeal: (String, String?, String, Int, Int, List<String>, List<EuAllergen>, Boolean, Boolean) -> Unit,
    onToggleMealPublish: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!cookSellable) {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = KiNDColors.Yellow) {
                    Text(
                        "Publishing blocked: your cook status is $cookStatusLabel. You can create drafts, and Admin approval unlocks publishing.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item {
            KiNDPillButton(
                text = "+ Create new meal listing",
                onClick = { showCreateDialog = true },
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(meals, key = { it.id }) { meal ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(meal.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(label = meal.publishStatus.label)
                    }
                    Text(
                        "${PricingCalculator.formatEur(meal.priceCents)} · ${meal.portionsAvailable} portions · ${meal.nextSlotLabel}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    KiNDSecondaryPillButton(
                        text = if (meal.publishStatus == MealPublishStatus.PUBLISHED) "Pause listing" else "Publish listing",
                        onClick = { onToggleMealPublish(meal.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var priceText by remember { mutableStateOf("6.50") }
        var portionsText by remember { mutableStateOf("6") }
        var ingredientsText by remember { mutableStateOf("Wheat flour, potato, onion") }
        var publishNow by remember { mutableStateOf(cookSellable) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New meal listing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Meal title") })
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("Price (EUR)") })
                    OutlinedTextField(value = portionsText, onValueChange = { portionsText = it }, label = { Text("Portions") })
                    OutlinedTextField(value = ingredientsText, onValueChange = { ingredientsText = it }, label = { Text("Ingredients (comma-separated)") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = publishNow, onCheckedChange = { publishNow = it })
                        Text("Publish immediately (requires Approved status)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cents = ((priceText.toDoubleOrNull() ?: 0.0) * 100).toInt()
                    val portions = portionsText.toIntOrNull() ?: 0
                    onSaveMeal(
                        cookId,
                        null,
                        title,
                        cents,
                        portions,
                        ingredientsText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                        listOf(EuAllergen.GLUTEN),
                        false,
                        publishNow
                    )
                    showCreateDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CookEarningsTab(orders: List<lv.kind.app.domain.model.Order>) {
    val activeOrDone = orders.filter {
        it.status !in setOf(OrderStatus.CANCELLED, OrderStatus.REJECTED, OrderStatus.REFUNDED, OrderStatus.PAYMENT_FAILED)
    }
    val completed = activeOrDone.filter { it.status == OrderStatus.COMPLETED }
    val pending = activeOrDone.filter { it.status != OrderStatus.COMPLETED }

    val grossFood = activeOrDone.sumOf { it.foodSubtotalCents }
    val commission = activeOrDone.sumOf { it.commissionCents }
    val net = activeOrDone.sumOf { it.cookEarningsCents }
    val settledNet = completed.sumOf { it.cookEarningsCents }
    val pendingNet = pending.sumOf { it.cookEarningsCents }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Earnings ledger (15% KiND commission)", style = MaterialTheme.typography.titleLarge)
                    Text("Gross food sales: ${PricingCalculator.formatEur(grossFood)}", style = MaterialTheme.typography.bodyLarge)
                    Text("KiND commission (15%): -${PricingCalculator.formatEur(commission)}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Cook net earnings (85%): ${PricingCalculator.formatEur(net)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KiNDColors.SuccessGreen
                    )
                    Text(
                        "Completed balance: ${PricingCalculator.formatEur(settledNet)} · In-progress: ${PricingCalculator.formatEur(pendingNet)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Demo settlement note: weekly Monday payout is simulated only; service/delivery fees are never deducted from cook earnings.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun BecomeCookFlowTab(onSubmitCookApplication: (CookApplicationDraft) -> Unit) {
    var step by remember { mutableIntStateOf(1) }
    var draft by remember { mutableStateOf(CookApplicationDraft()) }

    val previewPriceCents = ((draft.firstMealPriceEur.toDoubleOrNull() ?: 6.5) * 100).toInt()
    val previewPricing = PricingCalculator.calculate(previewPriceCents.coerceAtLeast(0), FulfilmentMode.PICKUP)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Become a KiND Cook · Step $step of 4", style = MaterialTheme.typography.titleLarge)
            DemoNoticeBanner("Demo onboarding: fictional sample details only. Admin approval is separate from self-declaration.")
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (step) {
                        1 -> {
                            Text("1. Contact & Riga area", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value = draft.fullName, onValueChange = { draft = draft.copy(fullName = it) }, label = { Text("Full name (e.g. Marta K.)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = draft.email, onValueChange = { draft = draft.copy(email = it) }, label = { Text("Email (demo)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = draft.privateAddress, onValueChange = { draft = draft.copy(privateAddress = it) }, label = { Text("Private kitchen address (hidden publicly)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = draft.publicArea, onValueChange = { draft = draft.copy(publicArea = it) }, label = { Text("Public neighbourhood (e.g. Centrs)") }, modifier = Modifier.fillMaxWidth())
                        }
                        2 -> {
                            Text("2. Cuisine, story & fulfilment", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value = draft.cuisine, onValueChange = { draft = draft.copy(cuisine = it) }, label = { Text("Cuisine (e.g. Polish)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = draft.languages, onValueChange = { draft = draft.copy(languages = it) }, label = { Text("Languages") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = draft.biography, onValueChange = { draft = draft.copy(biography = it) }, label = { Text("Your food story") }, modifier = Modifier.fillMaxWidth())
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = draft.supportsPickup, onCheckedChange = { draft = draft.copy(supportsPickup = it) })
                                Text("Offer Pickup (€0)")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = draft.supportsDelivery, onCheckedChange = { draft = draft.copy(supportsDelivery = it) })
                                Text("Offer Delivery (€1.99)")
                            }
                        }
                        3 -> {
                            Text("3. Verification checklist (demo placeholders)", style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = draft.identityDocPlaceholder, onCheckedChange = { draft = draft.copy(identityDocPlaceholder = it) })
                                Text("Upload ID placeholder (fictional demo)")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = draft.pvdRegistrationPlaceholder, onCheckedChange = { draft = draft.copy(pvdRegistrationPlaceholder = it) })
                                Text("PVD home-kitchen scope placeholder")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = draft.hygieneSelfCheck, onCheckedChange = { draft = draft.copy(hygieneSelfCheck = it) })
                                Text("Hygiene self-check completed")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = draft.allergenQuizPassed, onCheckedChange = { draft = draft.copy(allergenQuizPassed = it) })
                                Text("14 EU allergen declaration acknowledged")
                            }
                        }
                        4 -> {
                            Text("4. Draft your first meal", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value = draft.firstMealTitle, onValueChange = { draft = draft.copy(firstMealTitle = it) }, label = { Text("First dish title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = draft.firstMealPriceEur, onValueChange = { draft = draft.copy(firstMealPriceEur = it) }, label = { Text("Price (EUR)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = draft.firstMealPortions, onValueChange = { draft = draft.copy(firstMealPortions = it) }, label = { Text("Portions available") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = draft.firstMealIngredients, onValueChange = { draft = draft.copy(firstMealIngredients = it) }, label = { Text("Ingredients") }, modifier = Modifier.fillMaxWidth())
                            Text(
                                "Expected net earnings per portion (85%): ${PricingCalculator.formatEur(previewPricing.cookEarningsCents)} (15% commission ${PricingCalculator.formatEur(previewPricing.commissionCents)})",
                                style = MaterialTheme.typography.labelLarge,
                                color = KiNDColors.SuccessGreen
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (step > 1) {
                            KiNDSecondaryPillButton("Back", onClick = { step-- }, modifier = Modifier.weight(1f))
                        }
                        if (step < 4) {
                            KiNDPillButton("Next", onClick = { step++ }, modifier = Modifier.weight(1f))
                        } else {
                            KiNDPillButton("Submit application", onClick = { onSubmitCookApplication(draft) }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}
