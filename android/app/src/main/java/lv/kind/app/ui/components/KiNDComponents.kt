package lv.kind.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lv.kind.app.domain.model.CookProfile
import lv.kind.app.domain.model.EuAllergen
import lv.kind.app.domain.model.MealListing
import lv.kind.app.domain.model.UserRole
import lv.kind.app.domain.pricing.PricingCalculator
import lv.kind.app.ui.theme.KiNDColors

@Composable
fun KiNDPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = KiNDColors.Orange,
    contentColor: Color = KiNDColors.DarkOlive
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = KiNDColors.WarmBeige,
            disabledContentColor = KiNDColors.MutedOliveGrey
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun KiNDSecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        border = BorderStroke(1.dp, KiNDColors.DarkOlive.copy(alpha = 0.35f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = KiNDColors.OffWhite,
            contentColor = KiNDColors.DarkOlive
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DemoRoleSwitcherBar(
    activeRole: UserRole,
    pointsBalance: Int,
    onSelectRole: (UserRole) -> Unit,
    onPointsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = KiNDColors.Cream,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KiNDWordmark(height = 28.dp)
                Surface(
                    shape = CircleShape,
                    color = KiNDColors.Lime,
                    border = BorderStroke(1.dp, KiNDColors.DarkOlive.copy(alpha = 0.25f)),
                    modifier = Modifier.clickable { onPointsClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KiNDStarIcon(size = 15.dp, tint = KiNDColors.DarkOlive)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$pointsBalance pts",
                            style = MaterialTheme.typography.labelMedium,
                            color = KiNDColors.DarkOlive
                        )
                    }
                }
            }

            // Explicit Demo Role Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(KiNDColors.WarmBeige)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserRole.entries.forEach { role ->
                    val selected = role == activeRole
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) KiNDColors.DarkOlive else Color.Transparent)
                            .clickable { onSelectRole(role) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Demo: ${role.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) KiNDColors.OffWhite else KiNDColors.DarkOlive,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DemoNoticeBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = KiNDColors.WarmBeige,
        border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Demo notice",
                tint = KiNDColors.SecondaryOlive,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = KiNDColors.DarkOlive
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color = KiNDColors.WarmBeige,
    contentColor: Color = KiNDColors.DarkOlive
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.2f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MealCard(
    meal: MealListing,
    cook: CookProfile?,
    isFavourite: Boolean,
    onToggleFavourite: () -> Unit,
    onOpenMeal: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPendingCook = cook != null && !cook.status.isSellable
    val isSoldOut = meal.portionsAvailable <= 0
    val canOrder = !isPendingCook && !isSoldOut

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenMeal() },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = KiNDColors.OffWhite),
        border = BorderStroke(1.dp, KiNDColors.OutlineSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top illustrative food header + favourite button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(meal.accentColorHex).copy(alpha = 0.45f))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(label = meal.cuisine, containerColor = KiNDColors.OffWhite)
                    if (isPendingCook) {
                        StatusPill(
                            label = "Preview · ${cook?.status?.label}",
                            containerColor = KiNDColors.Yellow,
                            contentColor = KiNDColors.DarkOlive
                        )
                    } else if (cook != null) {
                        Surface(shape = CircleShape, color = KiNDColors.OffWhite) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.VerifiedUser,
                                    contentDescription = "Verified demo cook",
                                    tint = KiNDColors.SuccessGreen,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Verified",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KiNDColors.SuccessGreen
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavourite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(KiNDColors.OffWhite.copy(alpha = 0.9f))
                ) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavourite) "Remove from favourites" else "Save to favourites",
                        tint = if (isFavourite) KiNDColors.OrangeHover else KiNDColors.DarkOlive,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Icon(
                    imageVector = Icons.Outlined.Restaurant,
                    contentDescription = null,
                    tint = KiNDColors.DarkOlive.copy(alpha = 0.35f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp)
                )

                Surface(
                    shape = CircleShape,
                    color = if (isSoldOut) KiNDColors.ErrorSoft else KiNDColors.OffWhite,
                    modifier = Modifier.align(Alignment.BottomStart)
                ) {
                    Text(
                        text = if (isSoldOut) "Sold out" else "${meal.portionsAvailable} portions left",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSoldOut) KiNDColors.ErrorRed else KiNDColors.DarkOlive,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = KiNDColors.DarkOlive,
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Text(
                        text = PricingCalculator.formatEur(meal.priceCents),
                        style = MaterialTheme.typography.titleMedium,
                        color = KiNDColors.OffWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = meal.title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${cook?.name ?: "Home Cook"} · ${cook?.neighbourhood ?: "Riga"}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Star,
                        contentDescription = "Rating",
                        tint = KiNDColors.OrangeHover,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "${meal.rating} (${meal.reviewCount})",
                        style = MaterialTheme.typography.bodySmall,
                        color = KiNDColors.DarkOlive
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Slot & Fulfilment badges
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (meal.supportsPickup) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Storefront, null, Modifier.size(14.dp), tint = KiNDColors.SecondaryOlive)
                        Spacer(Modifier.width(3.dp))
                        Text("Pickup €0", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (meal.supportsDelivery) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.LocalShipping, null, Modifier.size(14.dp), tint = KiNDColors.SecondaryOlive)
                        Spacer(Modifier.width(3.dp))
                        Text("Delivery €1.99", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("· ${meal.nextSlotLabel}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            if (meal.allergens.isNotEmpty() || meal.crossContactUnknown) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.WarningAmber,
                        contentDescription = "Allergen info",
                        tint = KiNDColors.WarningAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    val allergenSummary = buildString {
                        if (meal.allergens.isNotEmpty()) {
                            append("Allergens: ${meal.allergens.joinToString { it.displayName }}")
                        } else {
                            append("Cross-contact unknown")
                        }
                    }
                    Text(
                        text = allergenSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = KiNDColors.WarningAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KiNDSecondaryPillButton(
                    text = "Details",
                    onClick = onOpenMeal,
                    modifier = Modifier.weight(1f)
                )
                KiNDPillButton(
                    text = when {
                        isSoldOut -> "Sold out"
                        isPendingCook -> "Preview only"
                        else -> "Add to cart"
                    },
                    onClick = onAddToCart,
                    enabled = canOrder,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun AllergenMatrix14(
    declared: List<EuAllergen>,
    crossContactUnknown: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(KiNDColors.WarmBeige.copy(alpha = 0.55f))
            .border(1.dp, KiNDColors.OutlineSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Shield, null, tint = KiNDColors.DarkOlive, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("14 EU Allergen Disclosure (Demo)", style = MaterialTheme.typography.titleMedium)
        }

        if (crossContactUnknown) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = KiNDColors.Yellow.copy(alpha = 0.7f)
            ) {
                Text(
                    text = "Cross-contact unknown: prepared in a home kitchen. Never assume allergen-free.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KiNDColors.DarkOlive,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        val declaredSet = declared.toSet()
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            EuAllergen.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { allergen ->
                        val present = allergen in declaredSet
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (present) KiNDColors.Orange.copy(alpha = 0.25f) else KiNDColors.OffWhite,
                            border = BorderStroke(
                                1.dp,
                                if (present) KiNDColors.OrangeHover else KiNDColors.OutlineSubtle
                            )
                        ) {
                            Text(
                                text = (if (present) "● " else "○ ") + allergen.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (present) FontWeight.Bold else FontWeight.Normal,
                                color = KiNDColors.DarkOlive,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
