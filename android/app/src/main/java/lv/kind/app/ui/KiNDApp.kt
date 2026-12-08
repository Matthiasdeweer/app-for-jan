package lv.kind.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import lv.kind.app.data.repository.ActionResult
import lv.kind.app.data.repository.KiNDRepository
import lv.kind.app.domain.model.OrderStatus
import lv.kind.app.domain.model.UserRole
import lv.kind.app.ui.components.DemoRoleSwitcherBar
import lv.kind.app.ui.screens.admin.AdminWorkspaceScreen
import lv.kind.app.ui.screens.cook.CookWorkspaceScreen
import lv.kind.app.ui.screens.customer.CartCheckoutScreen
import lv.kind.app.ui.screens.customer.CommunityScreen
import lv.kind.app.ui.screens.customer.CookProfileScreen
import lv.kind.app.ui.screens.customer.ExploreScreen
import lv.kind.app.ui.screens.customer.MealDetailScreen
import lv.kind.app.ui.screens.customer.OrdersScreen
import lv.kind.app.ui.screens.customer.SearchScreen
import lv.kind.app.ui.theme.KiNDColors

sealed interface CustomerRoute {
    data object Explore : CustomerRoute
    data class Search(val under7: Boolean = false) : CustomerRoute
    data object Orders : CustomerRoute
    data object Community : CustomerRoute
    data class MealDetail(val mealId: String) : CustomerRoute
    data class CookProfile(val cookId: String) : CustomerRoute
    data object CartCheckout : CustomerRoute
}

@Composable
fun KiNDApp(repository: KiNDRepository) {
    val state by repository.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var customerRoute by remember { mutableStateOf<CustomerRoute>(CustomerRoute.Explore) }
    var cookInitialTab by remember { mutableIntStateOf(0) }
    var pendingCartReplace by remember { mutableStateOf<Pair<String, Int>?>(null) }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun handleAddToCart(mealId: String, qty: Int = 1) {
        when (val res = repository.addToCart(mealId, qty, replaceDifferentCook = false)) {
            is ActionResult.Success -> showMessage("Added to cart")
            is ActionResult.Error -> {
                if (res.message == "ONE_COOK_CONFLICT") {
                    pendingCartReplace = mealId to qty
                } else {
                    showMessage(res.message)
                }
            }
        }
    }

    val totalCartItems = state.cart.sumOf { it.quantity }

    Scaffold(
        containerColor = KiNDColors.Cream,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            DemoRoleSwitcherBar(
                activeRole = state.activeRole,
                pointsBalance = state.pointsBalance,
                onSelectRole = { repository.switchRole(it) },
                onPointsClick = {
                    repository.switchRole(UserRole.CUSTOMER)
                    customerRoute = CustomerRoute.Community
                }
            )
        },
        bottomBar = {
            if (state.activeRole == UserRole.CUSTOMER) {
                NavigationBar(containerColor = KiNDColors.OffWhite) {
                    NavigationBarItem(
                        selected = customerRoute is CustomerRoute.Explore,
                        onClick = { customerRoute = CustomerRoute.Explore },
                        icon = { Icon(Icons.Outlined.Home, "Explore") },
                        label = { Text("Explore") }
                    )
                    NavigationBarItem(
                        selected = customerRoute is CustomerRoute.Search,
                        onClick = { customerRoute = CustomerRoute.Search(false) },
                        icon = { Icon(Icons.Outlined.Search, "Search") },
                        label = { Text("Search") }
                    )
                    NavigationBarItem(
                        selected = customerRoute is CustomerRoute.Orders,
                        onClick = { customerRoute = CustomerRoute.Orders },
                        icon = { Icon(Icons.Outlined.ReceiptLong, "Orders") },
                        label = { Text("Orders") }
                    )
                    NavigationBarItem(
                        selected = customerRoute is CustomerRoute.Community,
                        onClick = { customerRoute = CustomerRoute.Community },
                        icon = { Icon(Icons.Outlined.Groups, "Community") },
                        label = { Text("Community") }
                    )
                }
            }
        },
        floatingActionButton = {
            if (state.activeRole == UserRole.CUSTOMER &&
                customerRoute !is CustomerRoute.CartCheckout &&
                totalCartItems > 0
            ) {
                ExtendedFloatingActionButton(
                    onClick = { customerRoute = CustomerRoute.CartCheckout },
                    shape = CircleShape,
                    containerColor = KiNDColors.Orange,
                    contentColor = KiNDColors.DarkOlive,
                    icon = {
                        BadgedBox(badge = { Badge { Text("$totalCartItems") } }) {
                            Icon(Icons.Outlined.ShoppingBag, "Cart")
                        }
                    },
                    text = { Text("Checkout") }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (state.activeRole) {
                UserRole.CUSTOMER -> {
                    when (val route = customerRoute) {
                        is CustomerRoute.Explore -> ExploreScreen(
                            state = state,
                            onSelectArea = { repository.setSelectedArea(it) },
                            onSelectMode = { repository.setPreferredMode(it) },
                            onExploreMealsClick = { under7 -> customerRoute = CustomerRoute.Search(under7) },
                            onBecomeCookClick = {
                                cookInitialTab = 3
                                repository.switchRole(UserRole.COOK)
                            },
                            onOpenMeal = { customerRoute = CustomerRoute.MealDetail(it) },
                            onOpenCook = { customerRoute = CustomerRoute.CookProfile(it) },
                            onOpenCommunity = { customerRoute = CustomerRoute.Community },
                            onToggleFavourite = { repository.toggleFavouriteMeal(it) },
                            onAddToCart = { handleAddToCart(it, 1) }
                        )
                        is CustomerRoute.Search -> SearchScreen(
                            state = state,
                            initialUnder7 = route.under7,
                            onOpenMeal = { customerRoute = CustomerRoute.MealDetail(it) },
                            onToggleFavourite = { repository.toggleFavouriteMeal(it) },
                            onAddToCart = { handleAddToCart(it, 1) }
                        )
                        is CustomerRoute.MealDetail -> MealDetailScreen(
                            mealId = route.mealId,
                            state = state,
                            onBack = { customerRoute = CustomerRoute.Explore },
                            onOpenCook = { customerRoute = CustomerRoute.CookProfile(it) },
                            onAddToCart = { id, qty -> handleAddToCart(id, qty) }
                        )
                        is CustomerRoute.CookProfile -> CookProfileScreen(
                            cookId = route.cookId,
                            state = state,
                            onBack = { customerRoute = CustomerRoute.Explore },
                            onToggleFollow = { repository.toggleFollowCook(it) },
                            onOpenMeal = { customerRoute = CustomerRoute.MealDetail(it) },
                            onToggleFavourite = { repository.toggleFavouriteMeal(it) },
                            onAddToCart = { handleAddToCart(it, 1) }
                        )
                        is CustomerRoute.CartCheckout -> CartCheckoutScreen(
                            state = state,
                            onUpdateQty = { mealId, qty ->
                                when (val res = repository.updateCartQuantity(mealId, qty)) {
                                    is ActionResult.Error -> showMessage(res.message)
                                    is ActionResult.Success -> {}
                                }
                            },
                            onClearCart = { repository.clearCart() },
                            onPlaceOrder = { mode, slot, area, address, promo, eco, notes ->
                                when (val res = repository.placeMockOrder(mode, slot, area, address, promo, eco, notes)) {
                                    is ActionResult.Success -> res.value
                                    is ActionResult.Error -> {
                                        showMessage(res.message)
                                        null
                                    }
                                }
                            },
                            onBrowseMeals = { customerRoute = CustomerRoute.Search(false) },
                            onGoToOrders = { customerRoute = CustomerRoute.Orders }
                        )
                        is CustomerRoute.Orders -> OrdersScreen(
                            state = state,
                            onCancelOrder = { orderId ->
                                when (val res = repository.transitionOrder(orderId, OrderStatus.CANCELLED, UserRole.CUSTOMER, "Cancelled by customer")) {
                                    is ActionResult.Success -> showMessage("Order cancelled & stock restored")
                                    is ActionResult.Error -> showMessage(res.message)
                                }
                            },
                            onSubmitReview = { orderId, rating, comment ->
                                when (val res = repository.submitVerifiedReview(orderId, rating, comment)) {
                                    is ActionResult.Success -> showMessage("Verified review posted (+20 pts)")
                                    is ActionResult.Error -> showMessage(res.message)
                                }
                            },
                            onReportIssue = { orderId, cookId, desc ->
                                repository.reportSafetyIncident(orderId, cookId, UserRole.CUSTOMER, "Customer report", desc)
                                showMessage("Issue logged for Admin review")
                            },
                            onReorder = { orderId ->
                                when (val res = repository.reorder(orderId)) {
                                    is ActionResult.Success -> customerRoute = CustomerRoute.CartCheckout
                                    is ActionResult.Error -> showMessage(res.message)
                                }
                            }
                        )
                        is CustomerRoute.Community -> CommunityScreen(
                            state = state,
                            onToggleEventReservation = { eventId ->
                                when (val res = repository.toggleEventReservation(eventId)) {
                                    is ActionResult.Success -> showMessage("Event reservation updated")
                                    is ActionResult.Error -> showMessage(res.message)
                                }
                            }
                        )
                    }
                }

                UserRole.COOK -> CookWorkspaceScreen(
                    state = state,
                    initialTab = cookInitialTab,
                    onSelectCook = { repository.setActiveCookId(it) },
                    onTransitionOrder = { orderId, target, note ->
                        when (val res = repository.transitionOrder(orderId, target, UserRole.COOK, note)) {
                            is ActionResult.Success -> showMessage("Order → ${target.label}")
                            is ActionResult.Error -> showMessage(res.message)
                        }
                    },
                    onSaveMeal = { cookId, mealId, title, priceCents, portions, ingredients, allergens, crossContact, publishNow ->
                        when (val res = repository.saveOrPublishCookMeal(
                            cookId, mealId, title, priceCents, portions, ingredients, allergens, crossContact, publishNow
                        )) {
                            is ActionResult.Success -> showMessage("Saved ${res.value.title} (${res.value.publishStatus.label})")
                            is ActionResult.Error -> showMessage(res.message)
                        }
                    },
                    onToggleMealPublish = { mealId ->
                        when (val res = repository.toggleMealPublish(mealId)) {
                            is ActionResult.Success -> showMessage("${res.value.title} → ${res.value.publishStatus.label}")
                            is ActionResult.Error -> showMessage(res.message)
                        }
                    },
                    onSubmitCookApplication = { draft ->
                        when (val res = repository.submitCookApplication(draft)) {
                            is ActionResult.Success -> showMessage("Application submitted for ${res.value.name}")
                            is ActionResult.Error -> showMessage(res.message)
                        }
                    }
                )

                UserRole.ADMIN -> AdminWorkspaceScreen(
                    state = state,
                    onSetCookStatus = { cookId, status, reason ->
                        when (val res = repository.setCookVerificationStatus(cookId, status, reason)) {
                            is ActionResult.Success -> showMessage("${res.value.name} → ${status.label}")
                            is ActionResult.Error -> showMessage(res.message)
                        }
                    },
                    onSimulateRefund = { orderId, reason ->
                        when (val res = repository.simulateAdminRefund(orderId, reason)) {
                            is ActionResult.Success -> showMessage("Simulated refund completed for ${res.value.referenceCode}")
                            is ActionResult.Error -> showMessage(res.message)
                        }
                    },
                    onResolveIncident = { incidentId, note ->
                        repository.resolveSafetyIncident(incidentId, note)
                        showMessage("Safety incident resolved")
                    },
                    onResetDemoData = {
                        repository.resetDemoData()
                        customerRoute = CustomerRoute.Explore
                        showMessage("Demo data reset to deterministic seed")
                    }
                )
            }
        }
    }

    pendingCartReplace?.let { (mealId, qty) ->
        AlertDialog(
            onDismissRequest = { pendingCartReplace = null },
            title = { Text("One cook per checkout") },
            text = { Text("Your cart has items from another cook. Replace your cart with this meal?") },
            confirmButton = {
                TextButton(onClick = {
                    repository.addToCart(mealId, qty, replaceDifferentCook = true)
                    pendingCartReplace = null
                    showMessage("Cart updated")
                }) { Text("Replace cart") }
            },
            dismissButton = {
                TextButton(onClick = { pendingCartReplace = null }) { Text("Keep current") }
            }
        )
    }
}
