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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lv.kind.app.domain.model.DemoStateSnapshot
import lv.kind.app.domain.model.Order
import lv.kind.app.domain.model.OrderStatus
import lv.kind.app.domain.pricing.PricingCalculator
import lv.kind.app.domain.state.OrderStateMachine
import lv.kind.app.ui.components.KiNDPillButton
import lv.kind.app.ui.components.KiNDSecondaryPillButton
import lv.kind.app.ui.components.StatusPill
import lv.kind.app.ui.theme.KiNDColors
import kotlin.math.roundToInt

@Composable
fun OrdersScreen(
    state: DemoStateSnapshot,
    onCancelOrder: (String) -> Unit,
    onSubmitReview: (orderId: String, rating: Int, comment: String) -> Unit,
    onReportIssue: (orderId: String, cookId: String, description: String) -> Unit,
    onReorder: (String) -> Unit
) {
    var reviewTarget by remember { mutableStateOf<Order?>(null) }
    var issueTarget by remember { mutableStateOf<Order?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(KiNDColors.Cream),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Your Orders", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Live shared order state across Customer, Cook, and Admin. Verified reviews unlock after completion.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        items(state.orders, key = { it.id }) { order ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${order.referenceCode} · ${order.cookName}", style = MaterialTheme.typography.titleLarge)
                        StatusPill(
                            label = order.status.label,
                            containerColor = when (order.status) {
                                OrderStatus.COMPLETED -> KiNDColors.Lime
                                OrderStatus.CANCELLED, OrderStatus.REJECTED, OrderStatus.REFUNDED -> KiNDColors.ErrorSoft
                                else -> KiNDColors.Yellow
                            }
                        )
                    }

                    order.items.forEach { item ->
                        Text(
                            "${item.quantity}× ${item.mealTitle} (${PricingCalculator.formatEur(item.unitPriceCents * item.quantity)})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Text(
                        "${order.fulfilmentMode.label} · ${order.slotLabel} · Paid ${PricingCalculator.formatEur(order.customerTotalCents)}",
                        style = MaterialTheme.typography.bodySmall
                    )

                    if (order.pickupCode != null) {
                        Text("Pickup handover code: ${order.pickupCode}", style = MaterialTheme.typography.labelLarge, color = KiNDColors.OrangeHover)
                    }
                    if (order.courierStatus != null) {
                        Text("Courier: ${order.courierStatus}", style = MaterialTheme.typography.labelLarge, color = KiNDColors.SecondaryOlive)
                    }

                    // Timeline
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Timeline", style = MaterialTheme.typography.labelMedium)
                        order.timeline.takeLast(4).forEach { ev ->
                            Text(
                                "• ${ev.status.label} (${ev.actor.label}): ${ev.note}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (OrderStateMachine.isCustomerCancellable(order.status)) {
                            KiNDSecondaryPillButton(
                                text = "Cancel",
                                onClick = { onCancelOrder(order.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (order.status == OrderStatus.COMPLETED && !order.reviewSubmitted) {
                            KiNDPillButton(
                                text = "Leave review (+20 pts)",
                                onClick = { reviewTarget = order },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        KiNDSecondaryPillButton(
                            text = "Reorder",
                            onClick = { onReorder(order.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    TextButton(onClick = { issueTarget = order }) {
                        Text("Report an issue / safety concern", color = KiNDColors.MutedOliveGrey)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    reviewTarget?.let { ord ->
        var rating by remember { mutableFloatStateOf(5f) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            title = { Text("Verified review for ${ord.referenceCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Rating: ${rating.roundToInt()}/5 (+20 KiNDness Points for honest feedback)")
                    Slider(value = rating, onValueChange = { rating = it }, valueRange = 1f..5f, steps = 3)
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Share your experience") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSubmitReview(ord.id, rating.roundToInt(), comment)
                    reviewTarget = null
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { reviewTarget = null }) { Text("Cancel") }
            }
        )
    }

    issueTarget?.let { ord ->
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { issueTarget = null },
            title = { Text("Report issue (${ord.referenceCode})") },
            text = {
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Describe the issue or safety concern") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onReportIssue(ord.id, ord.cookId, desc)
                    issueTarget = null
                }) { Text("Send to Admin") }
            },
            dismissButton = {
                TextButton(onClick = { issueTarget = null }) { Text("Cancel") }
            }
        )
    }
}
