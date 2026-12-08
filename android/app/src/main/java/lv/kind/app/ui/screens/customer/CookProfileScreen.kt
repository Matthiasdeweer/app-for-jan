package lv.kind.app.ui.screens.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lv.kind.app.domain.model.DemoStateSnapshot
import lv.kind.app.domain.model.MealPublishStatus
import lv.kind.app.ui.components.KiNDPillButton
import lv.kind.app.ui.components.KiNDSecondaryPillButton
import lv.kind.app.ui.components.MealCard
import lv.kind.app.ui.components.StatusPill
import lv.kind.app.ui.theme.KiNDColors

@Composable
fun CookProfileScreen(
    cookId: String,
    state: DemoStateSnapshot,
    onBack: () -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenMeal: (String) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onAddToCart: (String) -> Unit
) {
    val cook = state.cooks.find { it.id == cookId }
    if (cook == null) {
        Column(
            modifier = Modifier.fillMaxSize().background(KiNDColors.Cream).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Cook not found", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            KiNDPillButton("Go back", onClick = onBack)
        }
        return
    }

    val isFollowing = cook.id in state.followedCookIds
    val cookMeals = state.meals.filter { it.cookId == cook.id && it.publishStatus == MealPublishStatus.PUBLISHED }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(KiNDColors.Cream),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back")
                }
                Text("Meet your home cook", style = MaterialTheme.typography.titleLarge)
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(cook.avatarColorHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(cook.initials, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cook.name, style = MaterialTheme.typography.headlineSmall)
                            Text("${cook.cuisine} · ${cook.neighbourhood}", style = MaterialTheme.typography.bodyMedium)
                            Text("Languages: ${cook.languages.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            label = "Status: ${cook.status.label}",
                            containerColor = if (cook.status.isSellable) KiNDColors.Lime else KiNDColors.Yellow
                        )
                        StatusPill(label = "★ ${cook.rating} (${cook.reviewCount})")
                    }

                    Text(cook.story, style = MaterialTheme.typography.bodyLarge)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lock, null, tint = KiNDColors.SecondaryOlive, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Home address & private documents are protected until an authorised pickup order.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    KiNDSecondaryPillButton(
                        text = if (isFollowing) "Following ${cook.name}" else "Follow ${cook.name}",
                        onClick = { onToggleFollow(cook.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Verification Checklist Summary
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
                border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Verification checklist (${cook.checklist.completedCount}/5)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    ChecklistRow("Identity check (demo)", cook.checklist.identityVerified)
                    ChecklistRow("PVD registration / scope submitted", cook.checklist.pvdScopeSubmitted)
                    ChecklistRow("Kitchen & hygiene check", cook.checklist.kitchenHygieneChecked)
                    ChecklistRow("14-allergen knowledge check", cook.checklist.allergenKnowledgePassed)
                    ChecklistRow("Payout details verified", cook.checklist.payoutDetailsVerified)
                }
            }
        }

        item {
            Text("Menu from ${cook.name}", style = MaterialTheme.typography.headlineSmall)
        }

        items(cookMeals, key = { it.id }) { meal ->
            MealCard(
                meal = meal,
                cook = cook,
                isFavourite = meal.id in state.favouriteMealIds,
                onToggleFavourite = { onToggleFavourite(meal.id) },
                onOpenMeal = { onOpenMeal(meal.id) },
                onAddToCart = { onAddToCart(meal.id) }
            )
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun ChecklistRow(label: String, checked: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (checked) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (checked) KiNDColors.SuccessGreen else KiNDColors.MutedOliveGrey,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
