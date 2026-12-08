import { FulfilmentMode, OrderPricingSnapshot } from '../types/kind';

export const PRICING_CONFIG = {
  version: '2026.1-pilot',
  commissionRateBps: 1500, // 15.00%
  serviceFeeCents: 80, // €0.80
  deliveryFeeCents: 199, // €1.99
  pickupFeeCents: 0, // €0.00
  ecoPackagingFeeCents: 0, // Opt-in demo only, default OFF, €0.00
  kind10PromoCode: 'KIND10',
  kind10DiscountBps: 1000, // 10% off food subtotal
} as const;

export interface PricingInput {
  foodSubtotalCents: number;
  fulfilmentMode: FulfilmentMode;
  promoCode?: string;
  ecoPackagingOptIn?: boolean;
}

/**
 * Half-up integer-cent rounding for bps:
 * e.g. 950 * 1500 / 10000 = 142.5 -> 143 cents (€1.43)
 */
export function roundHalfUpBps(amountCents: number, bps: number): number {
  if (amountCents <= 0 || bps <= 0) return 0;
  return Math.floor((amountCents * bps + 5000) / 10000);
}

/**
 * Calculates all KiND order amounts in integer cents.
 * Confirmed rules:
 * - 15% commission on food subtotal (after food discount), half-up rounded
 * - Cook receives remaining 85% (foodAfterDiscount - commission)
 * - €0.80 buyer service fee per order
 * - €1.99 delivery / €0.00 pickup
 * - Eco-packaging: €0.00 opt-in demo only
 * - KIND10: 10% off food subtotal
 */
export function calculateOrderPricing(input: PricingInput): OrderPricingSnapshot {
  const foodSubtotalCents = Math.max(0, Math.round(input.foodSubtotalCents));
  const normalizedPromo = (input.promoCode ?? '').trim().toUpperCase();
  const isKind10 = normalizedPromo === PRICING_CONFIG.kind10PromoCode;

  const discountCents = isKind10
    ? roundHalfUpBps(foodSubtotalCents, PRICING_CONFIG.kind10DiscountBps)
    : 0;

  const discountedFoodCents = Math.max(0, foodSubtotalCents - discountCents);
  const serviceFeeCents = foodSubtotalCents > 0 ? PRICING_CONFIG.serviceFeeCents : 0;
  const fulfilmentFeeCents =
    foodSubtotalCents > 0
      ? input.fulfilmentMode === 'delivery'
        ? PRICING_CONFIG.deliveryFeeCents
        : PRICING_CONFIG.pickupFeeCents
      : 0;
  const ecoPackagingFeeCents = input.ecoPackagingOptIn ? PRICING_CONFIG.ecoPackagingFeeCents : 0;

  const commissionCents = roundHalfUpBps(discountedFoodCents, PRICING_CONFIG.commissionRateBps);
  const cookEarningsCents = discountedFoodCents - commissionCents;

  const customerTotalCents =
    discountedFoodCents + serviceFeeCents + fulfilmentFeeCents + ecoPackagingFeeCents;

  return {
    foodSubtotalCents,
    discountCents,
    discountedFoodCents,
    serviceFeeCents,
    fulfilmentFeeCents,
    ecoPackagingFeeCents,
    customerTotalCents,
    commissionCents,
    cookEarningsCents,
    commissionRateBps: PRICING_CONFIG.commissionRateBps,
    promoApplied: isKind10 ? PRICING_CONFIG.kind10PromoCode : null,
  };
}

export function formatEur(cents: number): string {
  const sign = cents < 0 ? '-' : '';
  const abs = Math.abs(Math.round(cents));
  const euros = Math.floor(abs / 100);
  const rem = abs % 100;
  return `${sign}€${euros}.${rem.toString().padStart(2, '0')}`;
}
