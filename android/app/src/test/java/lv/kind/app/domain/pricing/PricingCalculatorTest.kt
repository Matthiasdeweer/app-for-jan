package lv.kind.app.domain.pricing

import lv.kind.app.domain.model.FulfilmentMode
import org.junit.Assert.assertEquals
import org.junit.Test

class PricingCalculatorTest {

    @Test
    fun `pickup varenyky 6_00 matches confirmed business rules`() {
        val result = PricingCalculator.calculate(
            foodSubtotalCents = 600,
            mode = FulfilmentMode.PICKUP
        )
        assertEquals(600, result.foodSubtotalCents)
        assertEquals(80, result.serviceFeeCents)
        assertEquals(0, result.deliveryFeeCents)
        assertEquals(680, result.customerTotalCents)
        assertEquals(90, result.commissionCents)
        assertEquals(510, result.cookEarningsCents)
    }

    @Test
    fun `delivery varenyky 6_00 matches confirmed business rules`() {
        val result = PricingCalculator.calculate(
            foodSubtotalCents = 600,
            mode = FulfilmentMode.DELIVERY
        )
        assertEquals(600, result.foodSubtotalCents)
        assertEquals(80, result.serviceFeeCents)
        assertEquals(199, result.deliveryFeeCents)
        assertEquals(879, result.customerTotalCents)
        assertEquals(90, result.commissionCents)
        assertEquals(510, result.cookEarningsCents)
    }

    @Test
    fun `pickup 9_50 basket uses half-up rounding for 15 percent commission`() {
        val result = PricingCalculator.calculate(
            foodSubtotalCents = 950,
            mode = FulfilmentMode.PICKUP
        )
        // 950 * 15 / 100 = 142.5 -> half-up = 143 cents (€1.43)
        assertEquals(950, result.foodSubtotalCents)
        assertEquals(80, result.serviceFeeCents)
        assertEquals(0, result.deliveryFeeCents)
        assertEquals(1030, result.customerTotalCents)
        assertEquals(143, result.commissionCents)
        assertEquals(807, result.cookEarningsCents)
    }

    @Test
    fun `delivery 9_50 basket matches confirmed business rules`() {
        val result = PricingCalculator.calculate(
            foodSubtotalCents = 950,
            mode = FulfilmentMode.DELIVERY
        )
        assertEquals(950, result.foodSubtotalCents)
        assertEquals(80, result.serviceFeeCents)
        assertEquals(199, result.deliveryFeeCents)
        assertEquals(1229, result.customerTotalCents)
        assertEquals(143, result.commissionCents)
        assertEquals(807, result.cookEarningsCents)
    }

    @Test
    fun `KIND10 promo applies 10 percent food discount and eco packaging adds zero`() {
        val result = PricingCalculator.calculate(
            foodSubtotalCents = 600,
            mode = FulfilmentMode.PICKUP,
            promoCode = "kind10",
            ecoPackagingOptIn = true
        )
        assertEquals(60, result.discountCents)
        assertEquals(540, result.discountedFoodCents)
        assertEquals(0, result.ecoPackagingFeeCents)
        assertEquals(620, result.customerTotalCents) // 540 + 80 + 0
    }
}
