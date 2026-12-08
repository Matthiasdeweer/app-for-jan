package lv.kind.app.domain.pricing

import lv.kind.app.domain.model.FulfilmentMode

data class PriceBreakdown(
    val foodSubtotalCents: Int,
    val discountCents: Int,
    val discountedFoodCents: Int,
    val serviceFeeCents: Int,
    val deliveryFeeCents: Int,
    val ecoPackagingFeeCents: Int,
    val customerTotalCents: Int,
    val commissionCents: Int,
    val cookEarningsCents: Int,
    val pricingVersion: String = PricingCalculator.PRICING_VERSION
)

object PricingCalculator {
    const val PRICING_VERSION = "v1.0-pilot"
    const val COMMISSION_RATE_PERCENT = 15
    const val SERVICE_FEE_CENTS = 80
    const val DELIVERY_FEE_CENTS = 199
    const val PICKUP_FEE_CENTS = 0
    const val ECO_PACKAGING_FEE_CENTS = 0
    const val PROMO_KIND10 = "KIND10"
    const val KIND10_DISCOUNT_PERCENT = 10

    /**
     * Calculates all order amounts in integer cents using half-up rounding.
     * - Commission: 15% of food subtotal (half-up).
     * - Cook earnings: food subtotal minus commission (85% subject to cent rounding).
     * - Buyer service fee: €0.80 (80 cents) per order.
     * - Fulfilment fee: €0.00 pickup, €1.99 (199 cents) delivery.
     * - Eco-packaging: opt-in only, default OFF, €0.00 surcharge.
     * - Promo KIND10: 10% off food subtotal (half-up).
     */
    fun calculate(
        foodSubtotalCents: Int,
        mode: FulfilmentMode,
        promoCode: String? = null,
        ecoPackagingOptIn: Boolean = false
    ): PriceBreakdown {
        require(foodSubtotalCents >= 0) { "Food subtotal must be non-negative" }

        val normalizedPromo = promoCode?.trim()?.uppercase()
        val discountCents = if (normalizedPromo == PROMO_KIND10 && foodSubtotalCents > 0) {
            halfUpPercent(foodSubtotalCents, KIND10_DISCOUNT_PERCENT)
        } else {
            0
        }

        val discountedFoodCents = (foodSubtotalCents - discountCents).coerceAtLeast(0)
        val serviceFeeCents = if (foodSubtotalCents > 0) SERVICE_FEE_CENTS else 0
        val deliveryFeeCents = when {
            foodSubtotalCents == 0 -> 0
            mode == FulfilmentMode.DELIVERY -> DELIVERY_FEE_CENTS
            else -> PICKUP_FEE_CENTS
        }
        val ecoFeeCents = if (ecoPackagingOptIn) ECO_PACKAGING_FEE_CENTS else 0

        val commissionCents = halfUpPercent(foodSubtotalCents, COMMISSION_RATE_PERCENT)
        val cookEarningsCents = foodSubtotalCents - commissionCents
        val customerTotalCents = discountedFoodCents + serviceFeeCents + deliveryFeeCents + ecoFeeCents

        return PriceBreakdown(
            foodSubtotalCents = foodSubtotalCents,
            discountCents = discountCents,
            discountedFoodCents = discountedFoodCents,
            serviceFeeCents = serviceFeeCents,
            deliveryFeeCents = deliveryFeeCents,
            ecoPackagingFeeCents = ecoFeeCents,
            customerTotalCents = customerTotalCents,
            commissionCents = commissionCents,
            cookEarningsCents = cookEarningsCents
        )
    }

    fun halfUpPercent(amountCents: Int, percent: Int): Int {
        return (amountCents * percent + 50) / 100
    }

    fun formatEur(cents: Int): String {
        val sign = if (cents < 0) "-" else ""
        val abs = kotlin.math.abs(cents)
        val euros = abs / 100
        val rem = abs % 100
        return "$sign€$euros.${rem.toString().padStart(2, '0')}"
    }
}
