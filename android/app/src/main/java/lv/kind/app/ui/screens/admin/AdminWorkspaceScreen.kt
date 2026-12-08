package lv.kind.app.ui.screens.admin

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lv.kind.app.domain.model.CookStatus
import lv.kind.app.domain.model.DemoStateSnapshot
import lv.kind.app.domain.model.OrderStatus
import lv.kind.app.domain.pricing.PricingCalculator
import lv.kind.app.ui.components.DemoNoticeBanner
import lv.kind.app.ui.components.KiNDPillButton
import lv.kind.app.ui.components.KiNDSecondaryPillButton
import lv.kind.app.ui.components.StatusPill
import lv.kind.app.ui.theme.KiNDColors

@Composable
fun AdminWorkspaceScreen(
    state: DemoStateSnapshot,
    onSetCookStatus: (cookId: String, status: CookStatus, reason: String) -> Unit,
    onSimulateRefund: (orderId: String, reason: String) -> Unit,
    onResolveIncident: (incidentId: String, note: String) -> Unit,
    onResetDemoData: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Cooks", "Orders", "Safety", "KPIs")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KiNDColors.Cream)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Admin Operations (Demo)", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Approve/suspend cooks, process simulated refunds, review safety incidents, and inspect pilot KPIs.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = KiNDColors.OffWhite) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
            }
        }

        when (selectedTab) {
            0 -> AdminCooksTab(state, onSetCookStatus)
            1 -> AdminOrdersTab(state, onSimulateRefund)
            2 -> AdminSafetyTab(state, onResolveIncident)
            3 -> AdminKpisTab(state, onResetDemoData)
        }
    }
}

@Composable
private fun AdminCooksTab(
    state: DemoStateSnapshot,
    onSetCookStatus: (String, CookStatus, String) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(state.cooks, key = { it.id }) { cook ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cook.name, style = MaterialTheme.typography.titleLarge)
                            Text("${cook.cuisine} · ${cook.neighbourhood} · Checklist ${cook.checklist.completedCount}/5", style = MaterialTheme.typography.bodySmall)
                        }
                        StatusPill(
                            label = cook.status.label,
                            containerColor = when (cook.status) {
                                CookStatus.APPROVED -> KiNDColors.Lime
                                CookStatus.SUSPENDED, CookStatus.REJECTED -> KiNDColors.ErrorSoft
                                else -> KiNDColors.Yellow
                            }
                        )
                    }
                    if (!cook.statusReason.isNullOrBlank()) {
                        Text("Last decision: ${cook.statusReason}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (cook.status != CookStatus.APPROVED) {
                            KiNDPillButton(
                                text = "Approve",
                                onClick = { onSetCookStatus(cook.id, CookStatus.APPROVED, "Verified in demo admin review") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (cook.status != CookStatus.SUSPENDED) {
                            KiNDSecondaryPillButton(
                                text = "Suspend",
                                onClick = { onSetCookStatus(cook.id, CookStatus.SUSPENDED, "Suspended in demo admin review") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (cook.status != CookStatus.REJECTED && cook.status != CookStatus.APPROVED) {
                            KiNDSecondaryPillButton(
                                text = "Reject",
                                onClick = { onSetCookStatus(cook.id, CookStatus.REJECTED, "Incomplete hygiene scope") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun AdminOrdersTab(
    state: DemoStateSnapshot,
    onSimulateRefund: (String, String) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(state.orders, key = { it.id }) { ord ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${ord.referenceCode} · ${ord.cookName}", style = MaterialTheme.typography.titleMedium)
                        StatusPill(label = ord.status.label)
                    }
                    Text(
                        "Customer paid: ${PricingCalculator.formatEur(ord.customerTotalCents)} · Food GMV: ${PricingCalculator.formatEur(ord.foodSubtotalCents)} · Comm: ${PricingCalculator.formatEur(ord.commissionCents)} · Cook: ${PricingCalculator.formatEur(ord.cookEarningsCents)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (ord.status != OrderStatus.REFUNDED && ord.status != OrderStatus.PAYMENT_FAILED) {
                        KiNDSecondaryPillButton(
                            text = "Simulate refund",
                            onClick = { onSimulateRefund(ord.id, "Admin simulated refund") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun AdminSafetyTab(
    state: DemoStateSnapshot,
    onResolveIncident: (String, String) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.safetyIncidents.isEmpty()) {
            item { DemoNoticeBanner("No safety incidents reported.") }
        }
        items(state.safetyIncidents, key = { it.id }) { inc ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(inc.category, style = MaterialTheme.typography.titleMedium)
                        StatusPill(
                            label = inc.status,
                            containerColor = if (inc.status == "Resolved") KiNDColors.Lime else KiNDColors.Yellow
                        )
                    }
                    Text("Order: ${inc.orderId} · Cook: ${inc.cookId}", style = MaterialTheme.typography.bodySmall)
                    Text(inc.description, style = MaterialTheme.typography.bodyMedium)
                    if (inc.status != "Resolved") {
                        KiNDPillButton(
                            text = "Mark resolved",
                            onClick = { onResolveIncident(inc.id, "Verified & resolved by demo admin") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun AdminKpisTab(
    state: DemoStateSnapshot,
    onResetDemoData: () -> Unit
) {
    val completedOrders = state.orders.filter { it.status == OrderStatus.COMPLETED }
    val foodGmv = completedOrders.sumOf { it.foodSubtotalCents }
    val commission = completedOrders.sumOf { it.commissionCents }
    val serviceFees = completedOrders.sumOf { it.serviceFeeCents }
    val cookPayable = completedOrders.sumOf { it.cookEarningsCents }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Live Demo Financial Ledger", style = MaterialTheme.typography.titleLarge)
                    Text("Completed orders: ${completedOrders.size}", style = MaterialTheme.typography.bodyMedium)
                    Text("Food GMV: ${PricingCalculator.formatEur(foodGmv)}", style = MaterialTheme.typography.bodyMedium)
                    Text("KiND 15% Commission: ${PricingCalculator.formatEur(commission)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Buyer Service Fees (€0.80): ${PricingCalculator.formatEur(serviceFees)}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Cook Payable (85%): ${PricingCalculator.formatEur(cookPayable)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.WarmBeige)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("90-Day Pilot Targets (Planning Only)", style = MaterialTheme.typography.titleMedium)
                    Text("• 600+ completed orders · 20–25 verified cooks", style = MaterialTheme.typography.bodySmall)
                    Text("• 400–500 early users · 35% repeat rate · 4.5/5 rating", style = MaterialTheme.typography.bodySmall)
                    Text("• <2.5% order issues · 100% required verification", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            KiNDPillButton(
                text = "Reset Demo Data to Seed",
                onClick = onResetDemoData,
                containerColor = KiNDColors.DarkOlive,
                contentColor = KiNDColors.OffWhite,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(72.dp))
        }
    }
}
