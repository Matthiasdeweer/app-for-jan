package lv.kind.app.data.repository

import lv.kind.app.domain.model.CookStatus
import lv.kind.app.domain.model.EuAllergen
import lv.kind.app.domain.model.FulfilmentMode
import lv.kind.app.domain.model.OrderStatus
import lv.kind.app.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RepositoryIntegrationTest {

    private lateinit var repo: KiNDRepository

    @Before
    fun setup() {
        repo = KiNDRepository(
            persistence = InMemoryStatePersistence(),
            supabaseClient = SupabaseClient("", "")
        )
    }

    @Test
    fun `seed contains 6 cooks, 15 meals, 6 events, 320 opening points, and 14 EU allergens enum`() {
        val s = repo.state.value
        assertEquals(6, s.cooks.size)
        assertEquals(15, s.meals.size)
        assertEquals(6, s.communityEvents.size)
        assertEquals(320, s.pointsBalance)
        assertEquals(14, EuAllergen.entries.size)
        assertEquals(0, s.meals.first { it.id == "meal-khinkali" }.portionsAvailable)
    }

    @Test
    fun `pending cook blocks checkout until admin approves`() {
        // Nino is pending (UNDER_REVIEW)
        val blocked = repo.addToCart("meal-khachapuri", 1)
        assertTrue(blocked is ActionResult.Error)

        // Admin approves Nino
        val approve = repo.setCookVerificationStatus("cook-nino", CookStatus.APPROVED, "Verified in test")
        assertTrue(approve is ActionResult.Success)

        // Now customer can add Khachapuri to cart
        val allowed = repo.addToCart("meal-khachapuri", 1)
        assertTrue(allowed is ActionResult.Success)

        // Sold-out Khinkali still blocked
        val soldOut = repo.addToCart("meal-khinkali", 1)
        assertTrue(soldOut is ActionResult.Error)
    }

    @Test
    fun `last portion reservation prevents overselling and cancellation restores stock`() {
        // Lasagne has 3 portions
        val initialStock = repo.state.value.meals.first { it.id == "meal-lasagne" }.portionsAvailable
        assertEquals(3, initialStock)

        assertTrue(repo.addToCart("meal-lasagne", 3) is ActionResult.Success)
        val orderRes = repo.placeMockOrder(
            fulfilmentMode = FulfilmentMode.DELIVERY,
            slotLabel = "Today · 18:30–20:00",
            deliveryArea = "Centrs",
            deliveryAddress = "Brīvības iela 42",
            promoCode = null,
            ecoPackagingOptIn = false,
            idempotencyKey = "idem-last-portion"
        )
        assertTrue(orderRes is ActionResult.Success)
        val order = (orderRes as ActionResult.Success).value

        // Stock should now be 0
        assertEquals(0, repo.state.value.meals.first { it.id == "meal-lasagne" }.portionsAvailable)

        // Idempotent retry returns same order without error
        val retryRes = repo.placeMockOrder(
            fulfilmentMode = FulfilmentMode.DELIVERY,
            slotLabel = "Today · 18:30–20:00",
            deliveryArea = "Centrs",
            deliveryAddress = "Brīvības iela 42",
            promoCode = null,
            ecoPackagingOptIn = false,
            idempotencyKey = "idem-last-portion"
        )
        assertTrue(retryRes is ActionResult.Success)
        assertEquals(order.id, (retryRes as ActionResult.Success).value.id)

        // Customer cancels before preparation -> stock restored to 3
        val cancelRes = repo.transitionOrder(order.id, OrderStatus.CANCELLED, UserRole.CUSTOMER, "Changed plans")
        assertTrue(cancelRes is ActionResult.Success)
        assertEquals(3, repo.state.value.meals.first { it.id == "meal-lasagne" }.portionsAvailable)
    }

    @Test
    fun `verified review blocked before completed and awards 20 points after completion`() {
        assertTrue(repo.addToCart("meal-varenyky", 1) is ActionResult.Success)
        val order = (repo.placeMockOrder(
            fulfilmentMode = FulfilmentMode.PICKUP,
            slotLabel = "Today · 17:30–19:00",
            deliveryArea = null,
            deliveryAddress = null,
            promoCode = null,
            ecoPackagingOptIn = false
        ) as ActionResult.Success).value

        // Review before completed must fail
        assertTrue(repo.submitVerifiedReview(order.id, 5, "Early") is ActionResult.Error)

        // Progress to COMPLETED
        repo.transitionOrder(order.id, OrderStatus.ACCEPTED, UserRole.COOK)
        repo.transitionOrder(order.id, OrderStatus.PREPARING, UserRole.COOK)
        repo.transitionOrder(order.id, OrderStatus.READY, UserRole.COOK)
        repo.transitionOrder(order.id, OrderStatus.PICKUP_HANDOVER, UserRole.COOK)
        repo.transitionOrder(order.id, OrderStatus.COMPLETED, UserRole.COOK)

        // 320 + 15 (pickup completion) = 335
        assertEquals(335, repo.state.value.pointsBalance)

        // Review now succeeds (+20 pts -> 355)
        assertTrue(repo.submitVerifiedReview(order.id, 5, "Delicious!") is ActionResult.Success)
        assertEquals(355, repo.state.value.pointsBalance)

        // Duplicate review blocked
        assertTrue(repo.submitVerifiedReview(order.id, 5, "Again") is ActionResult.Error)
    }
}
