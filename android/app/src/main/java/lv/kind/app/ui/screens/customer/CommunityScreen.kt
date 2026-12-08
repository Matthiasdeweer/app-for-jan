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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lv.kind.app.domain.model.DemoStateSnapshot
import lv.kind.app.domain.model.PointsTier
import lv.kind.app.domain.pricing.PricingCalculator
import lv.kind.app.ui.components.DemoNoticeBanner
import lv.kind.app.ui.components.KiNDPillButton
import lv.kind.app.ui.components.KiNDSecondaryPillButton
import lv.kind.app.ui.components.KiNDStarIcon
import lv.kind.app.ui.components.StatusPill
import lv.kind.app.ui.theme.KiNDColors

@Composable
fun CommunityScreen(
    state: DemoStateSnapshot,
    onToggleEventReservation: (String) -> Unit
) {
    val tier = PointsTier.forPoints(state.pointsBalance)
    val nextPts = tier.nextPoints ?: 2000
    val progress = (state.pointsBalance.toFloat() / nextPts.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(KiNDColors.Cream),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Community & KiNDness", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            DemoNoticeBanner("Simulated community bookings & prototype rewards showcase. No real venues or paid redemptions are active.")
        }

        // Points & Tier Dashboard
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.DarkOlive)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KiNDStarIcon(size = 22.dp, tint = KiNDColors.Lime)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${state.pointsBalance} KiNDness Points",
                            style = MaterialTheme.typography.headlineSmall,
                            color = KiNDColors.OffWhite
                        )
                    }
                    Text(
                        "Tier: ${tier.title} · Next tier at $nextPts pts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KiNDColors.Cream
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        color = KiNDColors.Lime,
                        trackColor = KiNDColors.SecondaryOlive,
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                    Text(
                        "Earn: +10 order · +15 pickup · +20 verified review · +50 attended event · +30 referral",
                        style = MaterialTheme.typography.bodySmall,
                        color = KiNDColors.Yellow
                    )
                }
            }
        }

        // 6 Community Events
        item {
            Text("Riga community gatherings", style = MaterialTheme.typography.headlineSmall)
        }

        items(state.communityEvents, key = { it.id }) { evt ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(
                            label = if (evt.priceCents == 0) "Free" else PricingCalculator.formatEur(evt.priceCents),
                            containerColor = KiNDColors.Yellow
                        )
                        StatusPill(label = "${evt.remainingSeats} / ${evt.totalSeats} seats left")
                    }
                    Text(evt.title, style = MaterialTheme.typography.titleLarge)
                    Text("${evt.host} · ${evt.areaVenue}", style = MaterialTheme.typography.bodyMedium)
                    Text("${evt.dateTimeLabel} · ${evt.dietaryInfo}", style = MaterialTheme.typography.bodySmall)
                    Text(evt.description, style = MaterialTheme.typography.bodyMedium)

                    Spacer(Modifier.height(4.dp))
                    if (evt.userReserved) {
                        KiNDSecondaryPillButton(
                            text = "Seat reserved (mock) · Tap to cancel",
                            onClick = { onToggleEventReservation(evt.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        KiNDPillButton(
                            text = if (evt.remainingSeats > 0) "Reserve mock seat" else "Full",
                            enabled = evt.remainingSeats > 0,
                            onClick = { onToggleEventReservation(evt.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Points Ledger
        item {
            Text("Points ledger", style = MaterialTheme.typography.headlineSmall)
        }
        items(state.pointsLedger, key = { it.id }) { tx ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tx.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(
                        text = if (tx.pointsDelta >= 0) "+${tx.pointsDelta} pts" else "${tx.pointsDelta} pts",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (tx.pointsDelta >= 0) KiNDColors.SuccessGreen else KiNDColors.ErrorRed
                    )
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
