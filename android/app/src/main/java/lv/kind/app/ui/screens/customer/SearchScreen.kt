package lv.kind.app.ui.screens.customer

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lv.kind.app.domain.model.DemoStateSnapshot
import lv.kind.app.domain.model.FulfilmentMode
import lv.kind.app.domain.model.MealPublishStatus
import lv.kind.app.ui.components.MealCard
import lv.kind.app.ui.theme.KiNDColors

enum class MealSortOption(val label: String) {
    RECOMMENDED("Recommended"),
    PRICE_LOW("Price: Low → High"),
    RATING("Highest rated"),
    AVAILABLE("Most portions")
}

@Composable
fun SearchScreen(
    state: DemoStateSnapshot,
    initialUnder7: Boolean = false,
    onOpenMeal: (String) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onAddToCart: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var under7 by remember(initialUnder7) { mutableStateOf(initialUnder7) }
    var vegOnly by remember { mutableStateOf(false) }
    var inStockOnly by remember { mutableStateOf(false) }
    var selectedCuisine by remember { mutableStateOf("All") }
    var selectedSort by remember { mutableStateOf(MealSortOption.RECOMMENDED) }

    val cuisines = listOf("All", "Ukrainian", "Latvian", "Italian", "Georgian", "Indian", "Turkish")

    val activeFilterCount = listOf(
        under7,
        vegOnly,
        inStockOnly,
        selectedCuisine != "All",
        state.selectedArea != "All Riga"
    ).count { it }

    val publishedMeals = state.meals.filter { it.publishStatus == MealPublishStatus.PUBLISHED }
    val filtered = publishedMeals.filter { meal ->
        val cook = state.cooks.find { it.id == meal.cookId }
        val q = query.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            meal.title.lowercase().contains(q) ||
            meal.cuisine.lowercase().contains(q) ||
            meal.ingredients.any { it.lowercase().contains(q) } ||
            (cook?.name?.lowercase()?.contains(q) == true)
        val matchesArea = state.selectedArea == "All Riga" || cook?.neighbourhood == state.selectedArea
        val matchesUnder7 = !under7 || meal.priceCents < 700
        val matchesVeg = !vegOnly || meal.dietaryTags.any {
            it.equals("Vegetarian", ignoreCase = true) || it.equals("Plant-based", ignoreCase = true)
        }
        val matchesStock = !inStockOnly || meal.portionsAvailable > 0
        val matchesCuisine = selectedCuisine == "All" || meal.cuisine == selectedCuisine
        val matchesMode = if (state.preferredMode == FulfilmentMode.PICKUP) meal.supportsPickup else meal.supportsDelivery

        matchesQuery && matchesArea && matchesUnder7 && matchesVeg && matchesStock && matchesCuisine && matchesMode
    }.let { list ->
        when (selectedSort) {
            MealSortOption.RECOMMENDED -> list.sortedByDescending { it.isFeatured }
            MealSortOption.PRICE_LOW -> list.sortedBy { it.priceCents }
            MealSortOption.RATING -> list.sortedByDescending { it.rating }
            MealSortOption.AVAILABLE -> list.sortedByDescending { it.portionsAvailable }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KiNDColors.Cream),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Marketplace", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search meal, ingredient, cuisine, cook…") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Clear, "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = KiNDColors.OffWhite,
                    unfocusedContainerColor = KiNDColors.OffWhite,
                    focusedBorderColor = KiNDColors.DarkOlive,
                    unfocusedBorderColor = KiNDColors.OutlineSubtle
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = under7,
                    onClick = { under7 = !under7 },
                    label = { Text("Under €7") },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KiNDColors.Lime,
                        containerColor = KiNDColors.OffWhite
                    )
                )
                FilterChip(
                    selected = vegOnly,
                    onClick = { vegOnly = !vegOnly },
                    label = { Text("Veg / Plant-based") },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KiNDColors.Lime,
                        containerColor = KiNDColors.OffWhite
                    )
                )
                FilterChip(
                    selected = inStockOnly,
                    onClick = { inStockOnly = !inStockOnly },
                    label = { Text("In stock only") },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KiNDColors.Lime,
                        containerColor = KiNDColors.OffWhite
                    )
                )
            }
        }

        // Cuisines
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cuisines.forEach { c ->
                    FilterChip(
                        selected = selectedCuisine == c,
                        onClick = { selectedCuisine = c },
                        label = { Text(c) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KiNDColors.DarkOlive,
                            selectedLabelColor = KiNDColors.OffWhite,
                            containerColor = KiNDColors.WarmBeige
                        )
                    )
                }
            }
        }

        // Sort + Active Filter Count + Reset
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealSortOption.entries.forEach { opt ->
                        FilterChip(
                            selected = selectedSort == opt,
                            onClick = { selectedSort = opt },
                            label = { Text(opt.label, style = MaterialTheme.typography.bodySmall) },
                            shape = CircleShape
                        )
                    }
                }
                if (activeFilterCount > 0 || query.isNotEmpty()) {
                    TextButton(onClick = {
                        query = ""
                        under7 = false
                        vegOnly = false
                        inStockOnly = false
                        selectedCuisine = "All"
                        selectedSort = MealSortOption.RECOMMENDED
                    }) {
                        Text("Reset ($activeFilterCount)", color = KiNDColors.OrangeHover)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("No meals match those filters", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Try clearing a filter or switching Riga area to All Riga.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { meal ->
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
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
