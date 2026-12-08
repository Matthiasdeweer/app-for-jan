import { ActorRole, FulfilmentMode, Order, OrderStatus } from '../types/kind';

interface TransitionRule {
  to: OrderStatus;
  actors: ActorRole[];
  modes?: FulfilmentMode[];
}

const TRANSITION_MAP: Record<OrderStatus, TransitionRule[]> = {
  draft: [
    { to: 'reserved', actors: ['customer', 'system'] },
    { to: 'cancelled', actors: ['customer', 'admin'] },
  ],
  reserved: [
    { to: 'payment_authorised', actors: ['customer', 'system'] },
    { to: 'payment_failed', actors: ['system'] },
    { to: 'expired', actors: ['system', 'admin'] },
    { to: 'cancelled', actors: ['customer', 'admin'] },
  ],
  payment_authorised: [
    { to: 'pending_cook', actors: ['system', 'customer'] },
    { to: 'cancelled', actors: ['customer', 'admin'] },
    { to: 'refund_pending', actors: ['admin', 'system'] },
  ],
  pending_cook: [
    { to: 'accepted', actors: ['cook', 'admin'] },
    { to: 'rejected', actors: ['cook', 'admin'] },
    { to: 'cancelled', actors: ['customer', 'admin'] },
    { to: 'expired', actors: ['system', 'admin'] },
  ],
  accepted: [
    { to: 'preparing', actors: ['cook', 'admin'] },
    { to: 'cancelled', actors: ['admin'] },
    { to: 'refund_pending', actors: ['admin'] },
  ],
  preparing: [
    { to: 'ready', actors: ['cook', 'admin'] },
    { to: 'refund_pending', actors: ['admin'] },
  ],
  ready: [
    { to: 'pickup_handover', actors: ['cook', 'admin'], modes: ['pickup'] },
    { to: 'completed', actors: ['cook', 'admin'], modes: ['pickup'] },
    { to: 'courier_collected', actors: ['cook', 'admin', 'system'], modes: ['delivery'] },
    { to: 'delivery_failed', actors: ['admin', 'system'], modes: ['delivery'] },
  ],
  pickup_handover: [
    { to: 'completed', actors: ['cook', 'customer', 'admin'], modes: ['pickup'] },
    { to: 'disputed', actors: ['customer', 'admin'] },
  ],
  courier_collected: [
    { to: 'in_transit', actors: ['system', 'admin', 'cook'], modes: ['delivery'] },
    { to: 'delivery_failed', actors: ['system', 'admin'], modes: ['delivery'] },
  ],
  in_transit: [
    { to: 'completed', actors: ['system', 'admin', 'customer'], modes: ['delivery'] },
    { to: 'delivery_failed', actors: ['system', 'admin'], modes: ['delivery'] },
  ],
  completed: [
    { to: 'disputed', actors: ['customer', 'admin'] },
    { to: 'refund_pending', actors: ['admin'] },
  ],
  rejected: [{ to: 'refund_pending', actors: ['system', 'admin'] }],
  cancelled: [{ to: 'refund_pending', actors: ['system', 'admin'] }],
  expired: [{ to: 'refund_pending', actors: ['system', 'admin'] }],
  payment_failed: [{ to: 'reserved', actors: ['customer', 'system'] }],
  refund_pending: [{ to: 'refunded', actors: ['admin', 'system'] }],
  refunded: [],
  delivery_failed: [
    { to: 'refund_pending', actors: ['admin'] },
    { to: 'disputed', actors: ['customer', 'admin'] },
  ],
  disputed: [
    { to: 'refund_pending', actors: ['admin'] },
    { to: 'completed', actors: ['admin'] },
  ],
};

export function canTransitionOrder(
  from: OrderStatus,
  to: OrderStatus,
  actor: ActorRole,
  mode: FulfilmentMode
): boolean {
  const rules = TRANSITION_MAP[from] ?? [];
  return rules.some(
    (rule) =>
      rule.to === to &&
      rule.actors.includes(actor) &&
      (!rule.modes || rule.modes.includes(mode))
  );
}

export function transitionOrder(
  order: Order,
  to: OrderStatus,
  actor: ActorRole,
  note: string
): Order {
  if (!canTransitionOrder(order.status, to, actor, order.fulfilmentMode)) {
    throw new Error(
      `Invalid order transition from "${order.status}" to "${to}" by "${actor}" for "${order.fulfilmentMode}"`
    );
  }
  const now = new Date().toISOString();
  return {
    ...order,
    status: to,
    updatedAt: now,
    timeline: [
      ...order.timeline,
      {
        id: `evt-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
        timestamp: now,
        status: to,
        actor,
        note,
      },
    ],
  };
}

export function canLeaveReview(order: Order): boolean {
  return order.status === 'completed' && !order.reviewId;
}

export function canCustomerCancel(order: Order): boolean {
  return (
    order.status === 'reserved' ||
    order.status === 'payment_authorised' ||
    order.status === 'pending_cook'
  );
}

export function getOrderStatusLabel(status: OrderStatus): string {
  const labels: Record<OrderStatus, string> = {
    draft: 'Draft',
    reserved: 'Reserved',
    payment_authorised: 'Mock Payment Authorised',
    pending_cook: 'Awaiting Cook Acceptance',
    accepted: 'Accepted by Cook',
    preparing: 'Preparing in Kitchen',
    ready: 'Ready for Handover',
    pickup_handover: 'Pickup Handover',
    courier_collected: 'Simulated Courier Collected',
    in_transit: 'Simulated Courier In Transit',
    completed: 'Completed',
    rejected: 'Declined by Cook',
    cancelled: 'Cancelled',
    expired: 'Expired',
    payment_failed: 'Payment Failed',
    refund_pending: 'Simulated Refund Pending',
    refunded: 'Simulated Refunded',
    delivery_failed: 'Delivery Failed',
    disputed: 'Disputed',
  };
  return labels[status];
}
