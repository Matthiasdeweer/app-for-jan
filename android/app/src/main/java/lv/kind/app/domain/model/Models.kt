package lv.kind.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class UserRole(val label: String) {
    CUSTOMER("Customer"),
    COOK("Cook"),
    ADMIN("Admin")
}

@Serializable
enum class FulfilmentMode(val label: String) {
    PICKUP("Pickup"),
    DELIVERY("Delivery")
}

@Serializable
enum class CookStatus(val label: String, val isSellable: Boolean) {
    DRAFT("Draft", false),
    SUBMITTED("Submitted", false),
    UNDER_REVIEW("Under review", false),
    APPROVED("Approved", true),
    CHANGES_REQUESTED("Changes requested", false),
    REJECTED("Rejected", false),
    EXPIRED("Expired", false),
    SUSPENDED("Suspended", false)
}

@Serializable
enum class MealPublishStatus(val label: String) {
    DRAFT("Draft"),
    PUBLISHED("Published"),
    PAUSED("Paused"),
    SUSPENDED("Suspended")
}

@Serializable
enum class EuAllergen(val displayName: String) {
    GLUTEN("Cereals containing gluten"),
    CRUSTACEANS("Crustaceans"),
    EGGS("Eggs"),
    FISH("Fish"),
    PEANUTS("Peanuts"),
    SOYBEANS("Soybeans"),
    MILK("Milk"),
    NUTS("Tree nuts"),
    CELERY("Celery"),
    MUSTARD("Mustard"),
    SESAME("Sesame seeds"),
    SULPHITES("Sulphur dioxide / sulphites"),
    LUPIN("Lupin"),
    MOLLUSCS("Molluscs")
}

@Serializable
enum class OrderStatus(val label: String, val isTerminal: Boolean = false) {
    DRAFT_CART("Draft cart"),
    RESERVED("Reserved"),
    PAYMENT_AUTHORISED("Mock payment authorised"),
    PENDING_COOK_ACCEPTANCE("Pending cook acceptance"),
    ACCEPTED("Accepted by cook"),
    PREPARING("Preparing"),
    READY("Ready"),
    PICKUP_HANDOVER("Pickup handover"),
    COURIER_COLLECTED("Courier collected"),
    IN_TRANSIT("In transit"),
    COMPLETED("Completed", isTerminal = true),
    REJECTED("Rejected by cook", isTerminal = true),
    CANCELLED("Cancelled", isTerminal = true),
    EXPIRED("Expired", isTerminal = true),
    PAYMENT_FAILED("Payment failed", isTerminal = true),
    REFUND_PENDING("Refund pending"),
    REFUNDED("Refunded", isTerminal = true),
    DELIVERY_FAILED("Delivery failed"),
    DISPUTED("Disputed")
}

@Serializable
enum class PointsTier(val title: String, val minPoints: Int, val nextPoints: Int?) {
    NEIGHBOUR("Neighbour", 0, 500),
    FRIEND("Friend", 500, 1000),
    FAMILY("Family", 1000, 2000),
    KITCHEN_LEGEND("Kitchen legend", 2000, null);

    companion object {
        fun forPoints(points: Int): PointsTier = when {
            points >= 2000 -> KITCHEN_LEGEND
            points >= 1000 -> FAMILY
            points >= 500 -> FRIEND
            else -> NEIGHBOUR
        }
    }
}

@Serializable
data class VerificationChecklist(
    val identityVerified: Boolean,
    val pvdScopeSubmitted: Boolean,
    val kitchenHygieneChecked: Boolean,
    val allergenKnowledgePassed: Boolean,
    val payoutDetailsVerified: Boolean
) {
    val completedCount: Int
        get() = listOf(
            identityVerified,
            pvdScopeSubmitted,
            kitchenHygieneChecked,
            allergenKnowledgePassed,
            payoutDetailsVerified
        ).count { it }
}

@Serializable
data class CookProfile(
    val id: String,
    val name: String,
    val cuisine: String,
    val neighbourhood: String,
    val languages: List<String>,
    val story: String,
    val specialties: List<String>,
    val status: CookStatus,
    val statusReason: String? = null,
    val rating: Double,
    val reviewCount: Int,
    val supportsPickup: Boolean,
    val supportsDelivery: Boolean,
    val checklist: VerificationChecklist,
    val avatarColorHex: Long,
    val initials: String,
    val privateAddressProtected: String = "Protected until order accepted"
)

@Serializable
data class MealListing(
    val id: String,
    val cookId: String,
    val title: String,
    val cuisine: String,
    val description: String,
    val portionSize: String,
    val priceCents: Int,
    val portionsAvailable: Int,
    val ingredients: List<String>,
    val allergens: List<EuAllergen>,
    val crossContactUnknown: Boolean,
    val dietaryTags: List<String>,
    val storageNotes: String,
    val reheatingNotes: String,
    val nextSlotLabel: String,
    val supportsPickup: Boolean,
    val supportsDelivery: Boolean,
    val publishStatus: MealPublishStatus = MealPublishStatus.PUBLISHED,
    val rating: Double = 4.8,
    val reviewCount: Int = 12,
    val accentColorHex: Long = 0xFFF5DF79,
    val isFeatured: Boolean = false
)

@Serializable
data class CartItem(
    val mealId: String,
    val quantity: Int
)

@Serializable
data class OrderItem(
    val mealId: String,
    val mealTitle: String,
    val cookId: String,
    val unitPriceCents: Int,
    val quantity: Int
)

@Serializable
data class OrderTimelineEvent(
    val status: OrderStatus,
    val timestampIso: String,
    val actor: UserRole,
    val note: String
)

@Serializable
data class OrderReview(
    val id: String,
    val orderId: String,
    val mealId: String,
    val cookId: String,
    val authorName: String,
    val rating: Int,
    val comment: String,
    val createdAtIso: String,
    val verifiedPurchase: Boolean = true
)

@Serializable
data class Order(
    val id: String,
    val referenceCode: String,
    val customerName: String,
    val cookId: String,
    val cookName: String,
    val items: List<OrderItem>,
    val fulfilmentMode: FulfilmentMode,
    val slotLabel: String,
    val deliveryArea: String? = null,
    val deliveryAddress: String? = null,
    val pickupCode: String? = null,
    val courierStatus: String? = null,
    val promoCode: String? = null,
    val ecoPackagingOptIn: Boolean = false,
    val foodSubtotalCents: Int,
    val discountCents: Int,
    val serviceFeeCents: Int,
    val deliveryFeeCents: Int,
    val customerTotalCents: Int,
    val commissionCents: Int,
    val cookEarningsCents: Int,
    val status: OrderStatus,
    val batchReference: String,
    val createdAtIso: String,
    val timeline: List<OrderTimelineEvent>,
    val idempotencyKey: String,
    val reviewSubmitted: Boolean = false,
    val completionPointsAwarded: Boolean = false,
    val notes: String = ""
)

@Serializable
data class CommunityEvent(
    val id: String,
    val title: String,
    val host: String,
    val areaVenue: String,
    val dateTimeLabel: String,
    val priceCents: Int,
    val totalSeats: Int,
    val reservedSeats: Int,
    val dietaryInfo: String,
    val description: String,
    val userReserved: Boolean = false
) {
    val remainingSeats: Int get() = (totalSeats - reservedSeats).coerceAtLeast(0)
}

@Serializable
data class PointsTransaction(
    val id: String,
    val title: String,
    val pointsDelta: Int,
    val timestampIso: String,
    val referenceId: String? = null
)

@Serializable
data class SafetyIncident(
    val id: String,
    val orderId: String,
    val cookId: String,
    val reporterRole: UserRole,
    val category: String,
    val description: String,
    val status: String,
    val createdAtIso: String,
    val resolutionNote: String? = null
)

@Serializable
data class CookApplicationDraft(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val privateAddress: String = "",
    val publicArea: String = "Centrs",
    val cuisine: String = "",
    val languages: String = "English, Latvian",
    val biography: String = "",
    val specialties: String = "",
    val supportsPickup: Boolean = true,
    val supportsDelivery: Boolean = true,
    val identityDocPlaceholder: Boolean = false,
    val pvdRegistrationPlaceholder: Boolean = false,
    val hygieneSelfCheck: Boolean = false,
    val allergenQuizPassed: Boolean = false,
    val firstMealTitle: String = "",
    val firstMealPriceEur: String = "6.50",
    val firstMealPortions: String = "6",
    val firstMealIngredients: String = ""
)

@Serializable
data class DemoStateSnapshot(
    val activeRole: UserRole = UserRole.CUSTOMER,
    val selectedArea: String = "All Riga",
    val preferredMode: FulfilmentMode = FulfilmentMode.PICKUP,
    val cooks: List<CookProfile>,
    val meals: List<MealListing>,
    val favouriteMealIds: Set<String>,
    val followedCookIds: Set<String>,
    val cart: List<CartItem>,
    val orders: List<Order>,
    val reviews: List<OrderReview>,
    val communityEvents: List<CommunityEvent>,
    val pointsBalance: Int,
    val pointsLedger: List<PointsTransaction>,
    val safetyIncidents: List<SafetyIncident>,
    val activeCookId: String = "cook-olena",
    val cookApplicationSubmitted: Boolean = false,
    val notifications: List<String> = emptyList()
)
