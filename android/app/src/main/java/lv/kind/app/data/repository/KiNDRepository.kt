package lv.kind.app.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import lv.kind.app.BuildConfig
import lv.kind.app.data.seed.SeedData
import lv.kind.app.domain.model.CartItem
import lv.kind.app.domain.model.CookApplicationDraft
import lv.kind.app.domain.model.CookProfile
import lv.kind.app.domain.model.CookStatus
import lv.kind.app.domain.model.DemoStateSnapshot
import lv.kind.app.domain.model.EuAllergen
import lv.kind.app.domain.model.FulfilmentMode
import lv.kind.app.domain.model.MealListing
import lv.kind.app.domain.model.MealPublishStatus
import lv.kind.app.domain.model.Order
import lv.kind.app.domain.model.OrderItem
import lv.kind.app.domain.model.OrderReview
import lv.kind.app.domain.model.OrderStatus
import lv.kind.app.domain.model.OrderTimelineEvent
import lv.kind.app.domain.model.PointsTransaction
import lv.kind.app.domain.model.SafetyIncident
import lv.kind.app.domain.model.UserRole
import lv.kind.app.domain.model.VerificationChecklist
import lv.kind.app.domain.pricing.PricingCalculator
import lv.kind.app.domain.state.OrderStateMachine
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

interface StatePersistence {
    fun loadJson(): String?
    fun saveJson(json: String)
    fun clear()
}

class InMemoryStatePersistence : StatePersistence {
    private var data: String? = null
    override fun loadJson(): String? = data
    override fun saveJson(json: String) { data = json }
    override fun clear() { data = null }
}

class SharedPrefsStatePersistence(context: Context) : StatePersistence {
    private val prefs = context.getSharedPreferences("kind_demo_store_v1", Context.MODE_PRIVATE)
    override fun loadJson(): String? = prefs.getString("snapshot", null)
    override fun saveJson(json: String) {
        prefs.edit().putString("snapshot", json).apply()
    }
    override fun clear() {
        prefs.edit().remove("snapshot").apply()
    }
}

sealed class ActionResult<out T> {
    data class Success<T>(val value: T) : ActionResult<T>()
    data class Error(val message: String) : ActionResult<Nothing>()
}

class KiNDRepository(
    private val persistence: StatePersistence = InMemoryStatePersistence(),
    private val supabaseClient: SupabaseClient = SupabaseClient(
        BuildConfig.SUPABASE_URL,
        BuildConfig.SUPABASE_ANON_KEY
    )
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val lock = Any()

    private val _state: MutableStateFlow<DemoStateSnapshot> = MutableStateFlow(loadInitial())
    val state: StateFlow<DemoStateSnapshot> = _state.asStateFlow()

    val isSupabaseConfigured: Boolean
        get() = supabaseClient.isConfigured

    private fun nowIso(): String =
        ZonedDateTime.now(ZoneId.of("Europe/Riga"))
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    private fun loadInitial(): DemoStateSnapshot {
        val raw = persistence.loadJson()
        if (raw != null) {
            runCatching { json.decodeFromString<DemoStateSnapshot>(raw) }
                .onSuccess { return it }
        }
        val seed = SeedData.createInitialSnapshot()
        persistence.saveJson(json.encodeToString(seed))
        return seed
    }

    private fun commit(transform: (DemoStateSnapshot) -> DemoStateSnapshot): DemoStateSnapshot {
        synchronized(lock) {
            val updated = transform(_state.value)
            _state.value = updated
            persistence.saveJson(json.encodeToString(updated))
            return updated
        }
    }

    fun resetDemoData() {
        synchronized(lock) {
            persistence.clear()
            val seed = SeedData.createInitialSnapshot()
            _state.value = seed
            persistence.saveJson(json.encodeToString(seed))
        }
    }

    fun switchRole(role: UserRole) {
        commit { it.copy(activeRole = role) }
    }

    fun setSelectedArea(area: String) {
        commit { it.copy(selectedArea = area) }
    }

    fun setPreferredMode(mode: FulfilmentMode) {
        commit { it.copy(preferredMode = mode) }
    }

    fun setActiveCookId(cookId: String) {
        commit { it.copy(activeCookId = cookId) }
    }

    fun toggleFavouriteMeal(mealId: String) {
        commit { s ->
            val next = if (mealId in s.favouriteMealIds) s.favouriteMealIds - mealId else s.favouriteMealIds + mealId
            s.copy(favouriteMealIds = next)
        }
    }

    fun toggleFollowCook(cookId: String) {
        commit { s ->
            val next = if (cookId in s.followedCookIds) s.followedCookIds - cookId else s.followedCookIds + cookId
            s.copy(followedCookIds = next)
        }
    }

    // --- Cart (1 cook per checkout) ---

    fun addToCart(mealId: String, quantity: Int = 1, replaceDifferentCook: Boolean = false): ActionResult<Unit> {
        if (quantity <= 0) return ActionResult.Error("Quantity must be at least 1.")
        val snapshot = _state.value
        val meal = snapshot.meals.find { it.id == mealId }
            ?: return ActionResult.Error("Meal not found.")
        val cook = snapshot.cooks.find { it.id == meal.cookId }
            ?: return ActionResult.Error("Cook not found.")

        if (!cook.status.isSellable) {
            return ActionResult.Error("${cook.name} is ${cook.status.label.lowercase()} and cannot accept orders until approved by admin.")
        }
        if (meal.publishStatus != MealPublishStatus.PUBLISHED) {
            return ActionResult.Error("This listing is currently ${meal.publishStatus.label.lowercase()}.")
        }
        if (meal.portionsAvailable <= 0) {
            return ActionResult.Error("${meal.title} is sold out.")
        }

        val currentCartCookId = snapshot.cart.firstOrNull()?.let { ci ->
            snapshot.meals.find { it.id == ci.mealId }?.cookId
        }
        if (currentCartCookId != null && currentCartCookId != meal.cookId && !replaceDifferentCook) {
            return ActionResult.Error("ONE_COOK_CONFLICT")
        }

        val existingQty = if (replaceDifferentCook && currentCartCookId != meal.cookId) {
            0
        } else {
            snapshot.cart.find { it.mealId == mealId }?.quantity ?: 0
        }

        if (existingQty + quantity > meal.portionsAvailable) {
            return ActionResult.Error("Only ${meal.portionsAvailable} portion(s) remaining.")
        }

        commit { s ->
            val baseCart = if (replaceDifferentCook && currentCartCookId != meal.cookId) emptyList() else s.cart
            val updatedCart = if (baseCart.any { it.mealId == mealId }) {
                baseCart.map {
                    if (it.mealId == mealId) it.copy(quantity = it.quantity + quantity) else it
                }
            } else {
                baseCart + CartItem(mealId, quantity)
            }
            s.copy(cart = updatedCart)
        }
        return ActionResult.Success(Unit)
    }

    fun updateCartQuantity(mealId: String, newQuantity: Int): ActionResult<Unit> {
        val snapshot = _state.value
        if (newQuantity <= 0) {
            commit { s -> s.copy(cart = s.cart.filterNot { it.mealId == mealId }) }
            return ActionResult.Success(Unit)
        }
        val meal = snapshot.meals.find { it.id == mealId }
            ?: return ActionResult.Error("Meal not found.")
        if (newQuantity > meal.portionsAvailable) {
            return ActionResult.Error("Only ${meal.portionsAvailable} portion(s) available.")
        }
        commit { s ->
            s.copy(cart = s.cart.map { if (it.mealId == mealId) it.copy(quantity = newQuantity) else it })
        }
        return ActionResult.Success(Unit)
    }

    fun clearCart() {
        commit { it.copy(cart = emptyList()) }
    }

    // --- Checkout (atomic stock reservation + idempotency + mock payment) ---

    fun placeMockOrder(
        fulfilmentMode: FulfilmentMode,
        slotLabel: String,
        deliveryArea: String?,
        deliveryAddress: String?,
        promoCode: String?,
        ecoPackagingOptIn: Boolean,
        notes: String = "",
        idempotencyKey: String = UUID.randomUUID().toString()
    ): ActionResult<Order> {
        synchronized(lock) {
            val s = _state.value
            // Idempotency check
            s.orders.find { it.idempotencyKey == idempotencyKey }?.let { existing ->
                return ActionResult.Success(existing)
            }

            if (s.cart.isEmpty()) return ActionResult.Error("Your cart is empty.")
            if (slotLabel.isBlank()) return ActionResult.Error("Please select a valid collection/delivery slot.")

            val resolvedMeals = s.cart.map { ci ->
                val meal = s.meals.find { it.id == ci.mealId }
                    ?: return ActionResult.Error("Meal in cart no longer exists.")
                ci to meal
            }

            val cookIds = resolvedMeals.map { it.second.cookId }.distinct()
            if (cookIds.size != 1) {
                return ActionResult.Error("Only one cook per checkout is supported in this demo.")
            }

            val cook = s.cooks.find { it.id == cookIds.first() }
                ?: return ActionResult.Error("Cook not found.")
            if (!cook.status.isSellable) {
                return ActionResult.Error("${cook.name} is ${cook.status.label.lowercase()} and cannot accept orders.")
            }

            for ((ci, meal) in resolvedMeals) {
                if (meal.publishStatus != MealPublishStatus.PUBLISHED) {
                    return ActionResult.Error("${meal.title} is no longer published.")
                }
                if (ci.quantity <= 0 || meal.portionsAvailable < ci.quantity) {
                    return ActionResult.Error("${meal.title} does not have enough portions remaining (left: ${meal.portionsAvailable}).")
                }
                if (fulfilmentMode == FulfilmentMode.PICKUP && !meal.supportsPickup) {
                    return ActionResult.Error("${meal.title} is not eligible for pickup.")
                }
                if (fulfilmentMode == FulfilmentMode.DELIVERY && !meal.supportsDelivery) {
                    return ActionResult.Error("${meal.title} is not eligible for delivery.")
                }
            }

            if (fulfilmentMode == FulfilmentMode.DELIVERY) {
                val eligibleAreas = setOf("Centrs", "Ķīpsala", "Āgenskalns", "Teika", "Purvciems")
                if (deliveryArea.isNullOrBlank() || deliveryArea !in eligibleAreas) {
                    return ActionResult.Error("Delivery is currently available only in pilot Riga zones (Centrs, Ķīpsala, Āgenskalns, Teika, Purvciems).")
                }
                if (deliveryAddress.isNullOrBlank() || deliveryAddress.trim().length < 5) {
                    return ActionResult.Error("Please enter an eligible Riga delivery address.")
                }
            }

            val foodSubtotalCents = resolvedMeals.sumOf { (ci, meal) -> meal.priceCents * ci.quantity }
            val breakdown = PricingCalculator.calculate(
                foodSubtotalCents = foodSubtotalCents,
                mode = fulfilmentMode,
                promoCode = promoCode,
                ecoPackagingOptIn = ecoPackagingOptIn
            )

            val ts = nowIso()
            val orderNum = 1003 + s.orders.size
            val refCode = "KND-$orderNum"
            val pickupCode = if (fulfilmentMode == FulfilmentMode.PICKUP) (1000 + (orderNum * 37) % 9000).toString() else null

            val order = Order(
                id = "ord-${UUID.randomUUID().toString().take(8)}",
                referenceCode = refCode,
                customerName = "Demo Student",
                cookId = cook.id,
                cookName = cook.name,
                items = resolvedMeals.map { (ci, meal) ->
                    OrderItem(
                        mealId = meal.id,
                        mealTitle = meal.title,
                        cookId = cook.id,
                        unitPriceCents = meal.priceCents,
                        quantity = ci.quantity
                    )
                },
                fulfilmentMode = fulfilmentMode,
                slotLabel = slotLabel,
                deliveryArea = deliveryArea,
                deliveryAddress = deliveryAddress,
                pickupCode = pickupCode,
                courierStatus = if (fulfilmentMode == FulfilmentMode.DELIVERY) "Awaiting cook preparation (simulated courier)" else null,
                promoCode = promoCode?.trim()?.uppercase()?.takeIf { it == PricingCalculator.PROMO_KIND10 },
                ecoPackagingOptIn = ecoPackagingOptIn,
                foodSubtotalCents = breakdown.foodSubtotalCents,
                discountCents = breakdown.discountCents,
                serviceFeeCents = breakdown.serviceFeeCents,
                deliveryFeeCents = breakdown.deliveryFeeCents,
                customerTotalCents = breakdown.customerTotalCents,
                commissionCents = breakdown.commissionCents,
                cookEarningsCents = breakdown.cookEarningsCents,
                status = OrderStatus.PENDING_COOK_ACCEPTANCE,
                batchReference = "BATCH-${cook.initials}-$orderNum",
                createdAtIso = ts,
                timeline = listOf(
                    OrderTimelineEvent(OrderStatus.RESERVED, ts, UserRole.CUSTOMER, "Stock reserved atomically"),
                    OrderTimelineEvent(OrderStatus.PAYMENT_AUTHORISED, ts, UserRole.CUSTOMER, "Mock payment authorised (test mode)"),
                    OrderTimelineEvent(OrderStatus.PENDING_COOK_ACCEPTANCE, ts, UserRole.CUSTOMER, "Sent to ${cook.name}")
                ),
                idempotencyKey = idempotencyKey,
                notes = notes
            )

            // Decrement stock atomically and clear cart
            val qtyByMeal = resolvedMeals.associate { it.second.id to it.first.quantity }
            commit { cur ->
                val updatedMeals = cur.meals.map { m ->
                    val dec = qtyByMeal[m.id] ?: 0
                    if (dec > 0) m.copy(portionsAvailable = (m.portionsAvailable - dec).coerceAtLeast(0)) else m
                }
                cur.copy(
                    meals = updatedMeals,
                    cart = emptyList(),
                    orders = listOf(order) + cur.orders,
                    notifications = listOf("Order $refCode placed (mock payment). Awaiting ${cook.name}'s acceptance.") + cur.notifications.take(9)
                )
            }
            return ActionResult.Success(order)
        }
    }

    // --- Order State Machine Transitions & Stock/Points Rules ---

    fun transitionOrder(
        orderId: String,
        targetStatus: OrderStatus,
        actor: UserRole,
        note: String = ""
    ): ActionResult<Order> {
        synchronized(lock) {
            val s = _state.value
            val order = s.orders.find { it.id == orderId }
                ?: return ActionResult.Error("Order not found.")

            val updatedOrder = try {
                OrderStateMachine.transition(
                    order = order,
                    targetStatus = targetStatus,
                    actor = actor,
                    timestampIso = nowIso(),
                    note = note.ifBlank { targetStatus.label }
                )
            } catch (e: IllegalArgumentException) {
                return ActionResult.Error(e.message ?: "Invalid order state transition.")
            }

            // Restore stock if cancelled/rejected before preparation
            val shouldRestore = (targetStatus == OrderStatus.CANCELLED || targetStatus == OrderStatus.REJECTED) &&
                OrderStateMachine.shouldRestoreStockOnCancelOrReject(order.status)

            // Award completion points once on COMPLETED (never duplicate)
            var pointsToAdd = 0
            val newTransactions = mutableListOf<PointsTransaction>()
            var finalOrder = updatedOrder

            if (targetStatus == OrderStatus.COMPLETED && !order.completionPointsAwarded) {
                val basePts = if (order.fulfilmentMode == FulfilmentMode.PICKUP) 15 else 10
                val ecoPts = if (order.ecoPackagingOptIn) 15 else 0
                pointsToAdd = basePts + ecoPts
                newTransactions += PointsTransaction(
                    id = "pts-${UUID.randomUUID().toString().take(8)}",
                    title = "Completed ${order.fulfilmentMode.label.lowercase()}: ${order.referenceCode}",
                    pointsDelta = basePts,
                    timestampIso = nowIso(),
                    referenceId = order.id
                )
                if (ecoPts > 0) {
                    newTransactions += PointsTransaction(
                        id = "pts-eco-${UUID.randomUUID().toString().take(6)}",
                        title = "Eco packaging opt-in (${order.referenceCode})",
                        pointsDelta = ecoPts,
                        timestampIso = nowIso(),
                        referenceId = order.id
                    )
                }
                finalOrder = finalOrder.copy(completionPointsAwarded = true)
            }

            // Reverse completion points if refunded after completion (never go negative)
            if (targetStatus == OrderStatus.REFUNDED && order.completionPointsAwarded) {
                val reversal = -minOf(s.pointsBalance, if (order.fulfilmentMode == FulfilmentMode.PICKUP) 15 else 10)
                if (reversal < 0) {
                    pointsToAdd = reversal
                    newTransactions += PointsTransaction(
                        id = "pts-rev-${UUID.randomUUID().toString().take(6)}",
                        title = "Points reversed on simulated refund (${order.referenceCode})",
                        pointsDelta = reversal,
                        timestampIso = nowIso(),
                        referenceId = order.id
                    )
                }
            }

            commit { cur ->
                val updatedMeals = if (shouldRestore) {
                    val restoreMap = order.items.associate { it.mealId to it.quantity }
                    cur.meals.map { m ->
                        val inc = restoreMap[m.id] ?: 0
                        if (inc > 0) m.copy(portionsAvailable = m.portionsAvailable + inc) else m
                    }
                } else {
                    cur.meals
                }

                cur.copy(
                    meals = updatedMeals,
                    orders = cur.orders.map { if (it.id == orderId) finalOrder else it },
                    pointsBalance = (cur.pointsBalance + pointsToAdd).coerceAtLeast(0),
                    pointsLedger = newTransactions + cur.pointsLedger,
                    notifications = listOf("Order ${order.referenceCode} → ${targetStatus.label}") + cur.notifications.take(9)
                )
            }

            return ActionResult.Success(finalOrder)
        }
    }

    fun submitVerifiedReview(orderId: String, rating: Int, comment: String): ActionResult<OrderReview> {
        synchronized(lock) {
            val s = _state.value
            val order = s.orders.find { it.id == orderId }
                ?: return ActionResult.Error("Order not found.")
            if (order.status != OrderStatus.COMPLETED) {
                return ActionResult.Error("Verified reviews can only be submitted after order completion.")
            }
            if (order.reviewSubmitted) {
                return ActionResult.Error("A verified review has already been submitted for this order.")
            }
            if (rating !in 1..5) {
                return ActionResult.Error("Rating must be between 1 and 5.")
            }

            val firstItem = order.items.firstOrNull()
                ?: return ActionResult.Error("Order has no items.")

            val review = OrderReview(
                id = "rev-${UUID.randomUUID().toString().take(8)}",
                orderId = order.id,
                mealId = firstItem.mealId,
                cookId = order.cookId,
                authorName = order.customerName,
                rating = rating,
                comment = comment.trim().ifBlank { "Verified order feedback." },
                createdAtIso = nowIso(),
                verifiedPurchase = true
            )

            // +20 honest verified review points (never conditioned on positive rating)
            val ptsTx = PointsTransaction(
                id = "pts-${UUID.randomUUID().toString().take(8)}",
                title = "Verified review (${order.referenceCode})",
                pointsDelta = 20,
                timestampIso = nowIso(),
                referenceId = review.id
            )

            commit { cur ->
                cur.copy(
                    orders = cur.orders.map { if (it.id == orderId) it.copy(reviewSubmitted = true) else it },
                    reviews = listOf(review) + cur.reviews,
                    pointsBalance = cur.pointsBalance + 20,
                    pointsLedger = listOf(ptsTx) + cur.pointsLedger
                )
            }
            return ActionResult.Success(review)
        }
    }

    fun reorder(orderId: String): ActionResult<Unit> {
        val order = _state.value.orders.find { it.id == orderId }
            ?: return ActionResult.Error("Order not found.")
        clearCart()
        for (item in order.items) {
            val res = addToCart(item.mealId, item.quantity, replaceDifferentCook = true)
            if (res is ActionResult.Error) return res
        }
        return ActionResult.Success(Unit)
    }

    // --- Community Events ---

    fun toggleEventReservation(eventId: String): ActionResult<Unit> {
        synchronized(lock) {
            val s = _state.value
            val evt = s.communityEvents.find { it.id == eventId }
                ?: return ActionResult.Error("Event not found.")
            if (!evt.userReserved && evt.remainingSeats <= 0) {
                return ActionResult.Error("No seats remaining for this event.")
            }
            commit { cur ->
                cur.copy(
                    communityEvents = cur.communityEvents.map { e ->
                        if (e.id == eventId) {
                            if (e.userReserved) {
                                e.copy(userReserved = false, reservedSeats = (e.reservedSeats - 1).coerceAtLeast(0))
                            } else {
                                e.copy(userReserved = true, reservedSeats = e.reservedSeats + 1)
                            }
                        } else e
                    }
                )
            }
            return ActionResult.Success(Unit)
        }
    }

    // --- Cook Workspace ---

    fun submitCookApplication(draft: CookApplicationDraft): ActionResult<CookProfile> {
        if (draft.fullName.isBlank() || draft.cuisine.isBlank()) {
            return ActionResult.Error("Please fill in your name and cuisine.")
        }
        val priceCents = ((draft.firstMealPriceEur.toDoubleOrNull() ?: 0.0) * 100).toInt()
        val portions = draft.firstMealPortions.toIntOrNull() ?: 0
        if (draft.firstMealTitle.isBlank() || priceCents <= 0 || portions <= 0) {
            return ActionResult.Error("Please provide a valid first meal title, positive EUR price, and portion count.")
        }

        val cookId = "cook-app-${UUID.randomUUID().toString().take(6)}"
        val initials = draft.fullName.trim().split(" ").take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifBlank { "NK" }

        val newCook = CookProfile(
            id = cookId,
            name = draft.fullName.trim(),
            cuisine = draft.cuisine.trim(),
            neighbourhood = draft.publicArea,
            languages = draft.languages.split(",").map { it.trim() }.filter { it.isNotBlank() },
            story = draft.biography.ifBlank { "New Riga home cook sharing homemade dishes." },
            specialties = draft.specialties.split(",").map { it.trim() }.filter { it.isNotBlank() },
            status = CookStatus.SUBMITTED,
            statusReason = "Application submitted for admin verification",
            rating = 5.0,
            reviewCount = 0,
            supportsPickup = draft.supportsPickup,
            supportsDelivery = draft.supportsDelivery,
            checklist = VerificationChecklist(
                identityVerified = draft.identityDocPlaceholder,
                pvdScopeSubmitted = draft.pvdRegistrationPlaceholder,
                kitchenHygieneChecked = draft.hygieneSelfCheck,
                allergenKnowledgePassed = draft.allergenQuizPassed,
                payoutDetailsVerified = false
            ),
            avatarColorHex = 0xFFF5DF79,
            initials = initials
        )

        val draftMeal = MealListing(
            id = "meal-app-${UUID.randomUUID().toString().take(6)}",
            cookId = cookId,
            title = draft.firstMealTitle.trim(),
            cuisine = draft.cuisine.trim(),
            description = "Draft homemade dish created during cook onboarding.",
            portionSize = "350 g",
            priceCents = priceCents,
            portionsAvailable = portions,
            ingredients = draft.firstMealIngredients.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("Homemade ingredients") },
            allergens = emptyList(),
            crossContactUnknown = true,
            dietaryTags = if (priceCents < 700) listOf("Under €7") else emptyList(),
            storageNotes = "Refrigerate at 2–4°C; consume within 24 hours.",
            reheatingNotes = "Reheat thoroughly until piping hot.",
            nextSlotLabel = "Tomorrow · 17:30–19:00",
            supportsPickup = draft.supportsPickup,
            supportsDelivery = draft.supportsDelivery,
            publishStatus = MealPublishStatus.DRAFT
        )

        commit { cur ->
            cur.copy(
                cooks = listOf(newCook) + cur.cooks,
                meals = listOf(draftMeal) + cur.meals,
                activeCookId = cookId,
                cookApplicationSubmitted = true,
                notifications = listOf("Cook application submitted for ${newCook.name}. Pending admin approval.") + cur.notifications.take(9)
            )
        }
        return ActionResult.Success(newCook)
    }

    fun saveOrPublishCookMeal(
        cookId: String,
        mealId: String?,
        title: String,
        priceCents: Int,
        portions: Int,
        ingredients: List<String>,
        allergens: List<EuAllergen>,
        crossContactUnknown: Boolean,
        publishImmediately: Boolean
    ): ActionResult<MealListing> {
        val s = _state.value
        val cook = s.cooks.find { it.id == cookId }
            ?: return ActionResult.Error("Cook not found.")
        if (title.isBlank()) return ActionResult.Error("Meal title is required.")
        if (priceCents <= 0) return ActionResult.Error("Price must be positive.")
        if (portions < 0) return ActionResult.Error("Portions cannot be negative.")
        if (publishImmediately && !cook.status.isSellable) {
            return ActionResult.Error("Publication blocked: ${cook.name} is ${cook.status.label}. Admin approval is required before publishing.")
        }

        val targetStatus = if (publishImmediately) MealPublishStatus.PUBLISHED else MealPublishStatus.DRAFT
        val existing = mealId?.let { id -> s.meals.find { it.id == id } }

        val resultMeal = if (existing != null) {
            existing.copy(
                title = title.trim(),
                priceCents = priceCents,
                portionsAvailable = portions,
                ingredients = ingredients,
                allergens = allergens,
                crossContactUnknown = crossContactUnknown,
                publishStatus = targetStatus
            )
        } else {
            MealListing(
                id = "meal-${UUID.randomUUID().toString().take(8)}",
                cookId = cookId,
                title = title.trim(),
                cuisine = cook.cuisine,
                description = "Freshly prepared homemade dish by ${cook.name}.",
                portionSize = "350 g",
                priceCents = priceCents,
                portionsAvailable = portions,
                ingredients = ingredients.ifEmpty { listOf("Homemade ingredients") },
                allergens = allergens,
                crossContactUnknown = crossContactUnknown,
                dietaryTags = if (priceCents < 700) listOf("Under €7") else emptyList(),
                storageNotes = "Refrigerate at 2–4°C; consume within 24 hours.",
                reheatingNotes = "Warm gently before serving.",
                nextSlotLabel = "Tomorrow · 18:00–19:30",
                supportsPickup = cook.supportsPickup,
                supportsDelivery = cook.supportsDelivery,
                publishStatus = targetStatus
            )
        }

        commit { cur ->
            val updatedMeals = if (existing != null) {
                cur.meals.map { if (it.id == existing.id) resultMeal else it }
            } else {
                listOf(resultMeal) + cur.meals
            }
            cur.copy(meals = updatedMeals)
        }
        return ActionResult.Success(resultMeal)
    }

    fun toggleMealPublish(mealId: String): ActionResult<MealListing> {
        val s = _state.value
        val meal = s.meals.find { it.id == mealId } ?: return ActionResult.Error("Meal not found.")
        val cook = s.cooks.find { it.id == meal.cookId } ?: return ActionResult.Error("Cook not found.")
        val next = if (meal.publishStatus == MealPublishStatus.PUBLISHED) {
            MealPublishStatus.PAUSED
        } else {
            if (!cook.status.isSellable) {
                return ActionResult.Error("Cannot publish while cook is ${cook.status.label}.")
            }
            MealPublishStatus.PUBLISHED
        }
        val updated = meal.copy(publishStatus = next)
        commit { cur ->
            cur.copy(meals = cur.meals.map { if (it.id == mealId) updated else it })
        }
        return ActionResult.Success(updated)
    }

    // --- Admin Actions ---

    fun setCookVerificationStatus(cookId: String, newStatus: CookStatus, reason: String): ActionResult<CookProfile> {
        if (reason.isBlank()) return ActionResult.Error("Please provide a decision reason for the audit log.")
        val s = _state.value
        val cook = s.cooks.find { it.id == cookId } ?: return ActionResult.Error("Cook not found.")
        val updatedCook = cook.copy(
            status = newStatus,
            statusReason = reason.trim(),
            checklist = if (newStatus == CookStatus.APPROVED) {
                VerificationChecklist(true, true, true, true, true)
            } else cook.checklist
        )
        commit { cur ->
            cur.copy(
                cooks = cur.cooks.map { if (it.id == cookId) updatedCook else it },
                notifications = listOf("Admin set ${cook.name} → ${newStatus.label}: $reason") + cur.notifications.take(9)
            )
        }
        return ActionResult.Success(updatedCook)
    }

    fun reportSafetyIncident(
        orderId: String,
        cookId: String,
        reporterRole: UserRole,
        category: String,
        description: String
    ): SafetyIncident {
        val inc = SafetyIncident(
            id = "inc-${UUID.randomUUID().toString().take(6)}",
            orderId = orderId,
            cookId = cookId,
            reporterRole = reporterRole,
            category = category,
            description = description.ifBlank { "Safety check requested." },
            status = "Open",
            createdAtIso = nowIso()
        )
        commit { cur ->
            cur.copy(safetyIncidents = listOf(inc) + cur.safetyIncidents)
        }
        return inc
    }

    fun resolveSafetyIncident(incidentId: String, resolutionNote: String) {
        commit { cur ->
            cur.copy(
                safetyIncidents = cur.safetyIncidents.map {
                    if (it.id == incidentId) {
                        it.copy(status = "Resolved", resolutionNote = resolutionNote.ifBlank { "Reviewed by Admin" })
                    } else it
                }
            )
        }
    }

    fun simulateAdminRefund(orderId: String, reason: String): ActionResult<Order> {
        val s = _state.value
        val order = s.orders.find { it.id == orderId } ?: return ActionResult.Error("Order not found.")
        var current = order
        if (current.status != OrderStatus.REFUND_PENDING && current.status != OrderStatus.REFUNDED) {
            val pendingRes = transitionOrder(current.id, OrderStatus.REFUND_PENDING, UserRole.ADMIN, reason)
            if (pendingRes is ActionResult.Error) return pendingRes
            current = (pendingRes as ActionResult.Success).value
        }
        return if (current.status == OrderStatus.REFUND_PENDING) {
            transitionOrder(current.id, OrderStatus.REFUNDED, UserRole.ADMIN, "Simulated refund completed: $reason")
        } else {
            ActionResult.Success(current)
        }
    }
}
