package lv.kind.app.domain.state

import lv.kind.app.domain.model.FulfilmentMode
import lv.kind.app.domain.model.Order
import lv.kind.app.domain.model.OrderItem
import lv.kind.app.domain.model.OrderStatus
import lv.kind.app.domain.model.OrderTimelineEvent
import lv.kind.app.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderStateMachineTest {

    private fun sampleOrder(
        status: OrderStatus = OrderStatus.PENDING_COOK_ACCEPTANCE,
        mode: FulfilmentMode = FulfilmentMode.PICKUP
    ) = Order(
        id = "ord-test",
        referenceCode = "KND-TEST",
        customerName = "Test Student",
        cookId = "cook-olena",
        cookName = "Olena K.",
        items = listOf(OrderItem("meal-varenyky", "Varenyky", "cook-olena", 600, 1)),
        fulfilmentMode = mode,
        slotLabel = "Today · 18:00–19:30",
        foodSubtotalCents = 600,
        discountCents = 0,
        serviceFeeCents = 80,
        deliveryFeeCents = if (mode == FulfilmentMode.DELIVERY) 199 else 0,
        customerTotalCents = if (mode == FulfilmentMode.DELIVERY) 879 else 680,
        commissionCents = 90,
        cookEarningsCents = 510,
        status = status,
        batchReference = "BATCH-TEST",
        createdAtIso = "2026-12-08T12:00:00+02:00",
        timeline = listOf(OrderTimelineEvent(status, "2026-12-08T12:00:00+02:00", UserRole.CUSTOMER, "Placed")),
        idempotencyKey = "idem-test"
    )

    @Test
    fun `valid pickup lifecycle reaches completed`() {
        var order = sampleOrder(OrderStatus.PENDING_COOK_ACCEPTANCE, FulfilmentMode.PICKUP)
        order = OrderStateMachine.transition(order, OrderStatus.ACCEPTED, UserRole.COOK, "t1", "Accepted")
        order = OrderStateMachine.transition(order, OrderStatus.PREPARING, UserRole.COOK, "t2", "Preparing")
        order = OrderStateMachine.transition(order, OrderStatus.READY, UserRole.COOK, "t3", "Ready")
        order = OrderStateMachine.transition(order, OrderStatus.PICKUP_HANDOVER, UserRole.COOK, "t4", "Handover")
        order = OrderStateMachine.transition(order, OrderStatus.COMPLETED, UserRole.COOK, "t5", "Done")
        assertEquals(OrderStatus.COMPLETED, order.status)
        assertEquals(6, order.timeline.size)
    }

    @Test
    fun `valid delivery lifecycle goes through courier collected and in transit`() {
        var order = sampleOrder(OrderStatus.READY, FulfilmentMode.DELIVERY)
        assertFalse(OrderStateMachine.canActorTransition(UserRole.COOK, OrderStatus.READY, OrderStatus.PICKUP_HANDOVER, FulfilmentMode.DELIVERY))
        order = OrderStateMachine.transition(order, OrderStatus.COURIER_COLLECTED, UserRole.COOK, "t1", "Collected")
        order = OrderStateMachine.transition(order, OrderStatus.IN_TRANSIT, UserRole.COOK, "t2", "In transit")
        order = OrderStateMachine.transition(order, OrderStatus.COMPLETED, UserRole.COOK, "t3", "Delivered")
        assertEquals(OrderStatus.COMPLETED, order.status)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `customer cannot self-accept order`() {
        val order = sampleOrder(OrderStatus.PENDING_COOK_ACCEPTANCE, FulfilmentMode.PICKUP)
        OrderStateMachine.transition(order, OrderStatus.ACCEPTED, UserRole.CUSTOMER, "t1", "Cheat")
    }

    @Test
    fun `stock restoration is enabled before preparation and disabled during preparing`() {
        assertTrue(OrderStateMachine.shouldRestoreStockOnCancelOrReject(OrderStatus.PENDING_COOK_ACCEPTANCE))
        assertTrue(OrderStateMachine.shouldRestoreStockOnCancelOrReject(OrderStatus.ACCEPTED))
        assertFalse(OrderStateMachine.shouldRestoreStockOnCancelOrReject(OrderStatus.PREPARING))
        assertFalse(OrderStateMachine.shouldRestoreStockOnCancelOrReject(OrderStatus.COMPLETED))
    }
}
