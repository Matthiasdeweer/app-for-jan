package lv.kind.app.domain.state

import lv.kind.app.domain.model.FulfilmentMode
import lv.kind.app.domain.model.Order
import lv.kind.app.domain.model.OrderStatus
import lv.kind.app.domain.model.OrderTimelineEvent
import lv.kind.app.domain.model.UserRole

object OrderStateMachine {

    fun allowedNextStatuses(
        current: OrderStatus,
        mode: FulfilmentMode
    ): Set<OrderStatus> = when (current) {
        OrderStatus.DRAFT_CART -> setOf(OrderStatus.RESERVED, OrderStatus.CANCELLED)
        OrderStatus.RESERVED -> setOf(
            OrderStatus.PAYMENT_AUTHORISED,
            OrderStatus.PAYMENT_FAILED,
            OrderStatus.EXPIRED,
            OrderStatus.CANCELLED
        )
        OrderStatus.PAYMENT_AUTHORISED -> setOf(
            OrderStatus.PENDING_COOK_ACCEPTANCE,
            OrderStatus.REFUND_PENDING
        )
        OrderStatus.PENDING_COOK_ACCEPTANCE -> setOf(
            OrderStatus.ACCEPTED,
            OrderStatus.REJECTED,
            OrderStatus.CANCELLED,
            OrderStatus.EXPIRED
        )
        OrderStatus.ACCEPTED -> setOf(
            OrderStatus.PREPARING,
            OrderStatus.CANCELLED,
            OrderStatus.DISPUTED
        )
        OrderStatus.PREPARING -> setOf(
            OrderStatus.READY,
            OrderStatus.DISPUTED
        )
        OrderStatus.READY -> when (mode) {
            FulfilmentMode.PICKUP -> setOf(
                OrderStatus.PICKUP_HANDOVER,
                OrderStatus.COMPLETED,
                OrderStatus.DISPUTED
            )
            FulfilmentMode.DELIVERY -> setOf(
                OrderStatus.COURIER_COLLECTED,
                OrderStatus.DELIVERY_FAILED,
                OrderStatus.DISPUTED
            )
        }
        OrderStatus.PICKUP_HANDOVER -> setOf(OrderStatus.COMPLETED, OrderStatus.DISPUTED)
        OrderStatus.COURIER_COLLECTED -> setOf(
            OrderStatus.IN_TRANSIT,
            OrderStatus.DELIVERY_FAILED,
            OrderStatus.DISPUTED
        )
        OrderStatus.IN_TRANSIT -> setOf(
            OrderStatus.COMPLETED,
            OrderStatus.DELIVERY_FAILED,
            OrderStatus.DISPUTED
        )
        OrderStatus.REJECTED,
        OrderStatus.CANCELLED,
        OrderStatus.EXPIRED,
        OrderStatus.DELIVERY_FAILED,
        OrderStatus.DISPUTED -> setOf(OrderStatus.REFUND_PENDING)
        OrderStatus.REFUND_PENDING -> setOf(OrderStatus.REFUNDED)
        OrderStatus.COMPLETED -> setOf(OrderStatus.DISPUTED, OrderStatus.REFUND_PENDING)
        OrderStatus.PAYMENT_FAILED,
        OrderStatus.REFUNDED -> emptySet()
    }

    fun canActorTransition(
        actor: UserRole,
        from: OrderStatus,
        to: OrderStatus,
        mode: FulfilmentMode
    ): Boolean {
        if (to !in allowedNextStatuses(from, mode)) return false
        return when (actor) {
            UserRole.ADMIN -> true
            UserRole.COOK -> to in setOf(
                OrderStatus.ACCEPTED,
                OrderStatus.REJECTED,
                OrderStatus.PREPARING,
                OrderStatus.READY,
                OrderStatus.PICKUP_HANDOVER,
                OrderStatus.COURIER_COLLECTED,
                OrderStatus.IN_TRANSIT,
                OrderStatus.COMPLETED
            )
            UserRole.CUSTOMER -> to in setOf(
                OrderStatus.RESERVED,
                OrderStatus.PAYMENT_AUTHORISED,
                OrderStatus.PENDING_COOK_ACCEPTANCE,
                OrderStatus.CANCELLED,
                OrderStatus.DISPUTED,
                OrderStatus.COMPLETED
            ) && !(to == OrderStatus.COMPLETED && from != OrderStatus.IN_TRANSIT && from != OrderStatus.PICKUP_HANDOVER)
        }
    }

    fun transition(
        order: Order,
        targetStatus: OrderStatus,
        actor: UserRole,
        timestampIso: String,
        note: String
    ): Order {
        require(canActorTransition(actor, order.status, targetStatus, order.fulfilmentMode)) {
            "Actor $actor cannot transition order ${order.referenceCode} from ${order.status} to $targetStatus"
        }

        val updatedCourierStatus = when (targetStatus) {
            OrderStatus.COURIER_COLLECTED -> "Simulated courier collected package"
            OrderStatus.IN_TRANSIT -> "Simulated courier in transit (Riga)"
            OrderStatus.COMPLETED -> if (order.fulfilmentMode == FulfilmentMode.DELIVERY) {
                "Delivered (simulated)"
            } else {
                order.courierStatus
            }
            OrderStatus.DELIVERY_FAILED -> "Delivery failed (simulated)"
            else -> order.courierStatus
        }

        return order.copy(
            status = targetStatus,
            courierStatus = updatedCourierStatus,
            timeline = order.timeline + OrderTimelineEvent(
                status = targetStatus,
                timestampIso = timestampIso,
                actor = actor,
                note = note
            )
        )
    }

    fun isCustomerCancellable(status: OrderStatus): Boolean =
        status in setOf(
            OrderStatus.RESERVED,
            OrderStatus.PAYMENT_AUTHORISED,
            OrderStatus.PENDING_COOK_ACCEPTANCE,
            OrderStatus.ACCEPTED
        )

    fun shouldRestoreStockOnCancelOrReject(fromStatus: OrderStatus): Boolean =
        fromStatus in setOf(
            OrderStatus.RESERVED,
            OrderStatus.PAYMENT_AUTHORISED,
            OrderStatus.PENDING_COOK_ACCEPTANCE,
            OrderStatus.ACCEPTED
        )
}
