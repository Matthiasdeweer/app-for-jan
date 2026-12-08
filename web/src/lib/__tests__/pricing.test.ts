import { describe, expect, it } from 'vitest';
import { calculateOrderPricing, formatEur } from '../pricing';

describe('KiND integer-cent pricing engine', () => {
  it('calculates Pickup: Varenyky (€6.00) accurately', () => {
    const res = calculateOrderPricing({
      foodSubtotalCents: 600,
      fulfilmentMode: 'pickup',
    });
    expect(res.foodSubtotalCents).toBe(600);
    expect(res.serviceFeeCents).toBe(80);
    expect(res.fulfilmentFeeCents).toBe(0);
    expect(res.customerTotalCents).toBe(680);
    expect(res.commissionCents).toBe(90);
    expect(res.cookEarningsCents).toBe(510);
  });

  it('calculates Delivery: Varenyky (€6.00) accurately', () => {
    const res = calculateOrderPricing({
      foodSubtotalCents: 600,
      fulfilmentMode: 'delivery',
    });
    expect(res.foodSubtotalCents).toBe(600);
    expect(res.serviceFeeCents).toBe(80);
    expect(res.fulfilmentFeeCents).toBe(199);
    expect(res.customerTotalCents).toBe(879);
    expect(res.commissionCents).toBe(90);
    expect(res.cookEarningsCents).toBe(510);
  });

  it('calculates Pickup: €9.50 basket with half-up commission rounding', () => {
    const res = calculateOrderPricing({
      foodSubtotalCents: 950,
      fulfilmentMode: 'pickup',
    });
    expect(res.foodSubtotalCents).toBe(950);
    expect(res.serviceFeeCents).toBe(80);
    expect(res.fulfilmentFeeCents).toBe(0);
    expect(res.customerTotalCents).toBe(1030);
    expect(res.commissionCents).toBe(143);
    expect(res.cookEarningsCents).toBe(807);
  });

  it('calculates Delivery: €9.50 basket with half-up commission rounding', () => {
    const res = calculateOrderPricing({
      foodSubtotalCents: 950,
      fulfilmentMode: 'delivery',
    });
    expect(res.foodSubtotalCents).toBe(950);
    expect(res.serviceFeeCents).toBe(80);
    expect(res.fulfilmentFeeCents).toBe(199);
    expect(res.customerTotalCents).toBe(1229);
    expect(res.commissionCents).toBe(143);
    expect(res.cookEarningsCents).toBe(807);
  });

  it('applies KIND10 10% food discount and keeps eco packaging €0.00', () => {
    const res = calculateOrderPricing({
      foodSubtotalCents: 600,
      fulfilmentMode: 'pickup',
      promoCode: 'kind10',
      ecoPackagingOptIn: true,
    });
    expect(res.promoApplied).toBe('KIND10');
    expect(res.discountCents).toBe(60);
    expect(res.discountedFoodCents).toBe(540);
    expect(res.ecoPackagingFeeCents).toBe(0);
    expect(res.customerTotalCents).toBe(620); // 540 + 80 + 0
    expect(res.commissionCents).toBe(81);
    expect(res.cookEarningsCents).toBe(459);
  });

  it('formats cents to EUR strings', () => {
    expect(formatEur(680)).toBe('€6.80');
    expect(formatEur(1229)).toBe('€12.29');
  });
});
