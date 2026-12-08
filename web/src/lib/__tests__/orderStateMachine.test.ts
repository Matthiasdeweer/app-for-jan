import { describe, expect, it } from 'vitest';
import {
  canCustomerCancel,
  canLeaveReview,
  canTransitionOrder,
  transitionOrder,
} from '../orderStateMachine';
import { INITIAL_ORDERS } from '../seedData';

describe('KiND order state machine', () => {
  it('allows valid pickup lifecycle transitions', () => {
    expect(canTransitionOrder('pending_cook', 'accepted', 'cook', 'pickup')).toBe(true);
    expect(canTransitionOrder('accepted', 'preparing', 'cook', 'pickup')).toBe(true);
    expect(canTransitionOrder('preparing', 'ready', 'cook', 'pickup')).toBe(true);
    expect(canTransitionOrder('ready', 'completed', 'cook', 'pickup')).toBe(true);
  });

  it('blocks courier transitions on pickup orders', () => {
    expect(canTransitionOrder('ready', 'courier_collected', 'system', 'pickup')).toBe(false);
    expect(canTransitionOrder('ready', 'courier_collected', 'system', 'delivery')).toBe(true);
  });

  it('blocks invalid actor transitions', () => {
    expect(canTransitionOrder('pending_cook', 'accepted', 'customer', 'pickup')).toBe(false);
    expect(() =>
      transitionOrder(
        { ...INITIAL_ORDERS[0], status: 'pending_cook' },
        'accepted',
        'customer',
        'Invalid attempt'
      )
    ).toThrow();
  });

  it('gates verified reviews strictly on completed orders without existing reviewId', () => {
    const completedNoReview = { ...INITIAL_ORDERS[0], status: 'completed' as const, reviewId: undefined };
    const preparingOrder = { ...INITIAL_ORDERS[0], status: 'preparing' as const, reviewId: undefined };
    const alreadyReviewed = { ...INITIAL_ORDERS[0], status: 'completed' as const, reviewId: 'rev-1' };

    expect(canLeaveReview(completedNoReview)).toBe(true);
    expect(canLeaveReview(preparingOrder)).toBe(false);
    expect(canLeaveReview(alreadyReviewed)).toBe(false);
  });

  it('allows customer cancellation only before cook starts preparing', () => {
    expect(canCustomerCancel({ ...INITIAL_ORDERS[0], status: 'pending_cook' })).toBe(true);
    expect(canCustomerCancel({ ...INITIAL_ORDERS[0], status: 'preparing' })).toBe(false);
  });
});
