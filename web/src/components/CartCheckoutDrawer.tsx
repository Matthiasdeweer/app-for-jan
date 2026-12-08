import React, { useState } from 'react';
import { X, Minus, Plus, Trash2, ShoppingBag, Truck, Hand, CheckCircle2, Info } from 'lucide-react';
import { useKind } from '../store/KindContext';
import { calculateOrderPricing, formatEur } from '../lib/pricing';
import { Order } from '../types/kind';

interface CartCheckoutDrawerProps {
  open: boolean;
  onClose: () => void;
  onOrderSuccess: (order: Order) => void;
}

export const CartCheckoutDrawer: React.FC<CartCheckoutDrawerProps> = ({
  open,
  onClose,
  onOrderSuccess,
}) => {
  const {
    cart,
    cooks,
    meals,
    zones,
    updateCartQuantity,
    removeFromCart,
    updateCartField,
    clearCart,
    placeMockOrder,
  } = useKind();

  const [error, setError] = useState<string | null>(null);

  if (!open) return null;

  const cook = cooks.find((c) => c.id === cart.cookId);
  const cartDetails = cart.items
    .map((ci) => {
      const meal = meals.find((m) => m.id === ci.mealId);
      return meal ? { ...ci, meal } : null;
    })
    .filter(Boolean) as { mealId: string; quantity: number; meal: NonNullable<ReturnType<typeof meals.find>> }[];

  const foodSubtotalCents = cartDetails.reduce(
    (sum, item) => sum + item.meal.priceCents * item.quantity,
    0
  );

  const pickupComparison = calculateOrderPricing({
    foodSubtotalCents,
    fulfilmentMode: 'pickup',
    promoCode: cart.promoCode,
    ecoPackagingOptIn: cart.ecoPackagingOptIn,
  });
  const deliveryComparison = calculateOrderPricing({
    foodSubtotalCents,
    fulfilmentMode: 'delivery',
    promoCode: cart.promoCode,
    ecoPackagingOptIn: cart.ecoPackagingOptIn,
  });

  const activePricing = cart.fulfilmentMode === 'delivery' ? deliveryComparison : pickupComparison;

  const handleCheckout = (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    const res = placeMockOrder();
    if (!res.ok || !res.order) {
      setError(res.error ?? 'Could not place mock order.');
      return;
    }
    onOrderSuccess(res.order);
    onClose();
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-[#424B35]/50 backdrop-blur-xs flex justify-end"
      role="dialog"
      aria-modal="true"
      aria-label="Cart and Mock Checkout"
    >
      <div className="bg-[#FFFDF8] w-full max-w-lg h-full overflow-y-auto flex flex-col border-l border-[#424B35]/20 shadow-2xl">
        <div className="sticky top-0 z-10 bg-[#FFFDF8]/95 px-5 py-4 border-b border-[#424B35]/10 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <ShoppingBag className="w-5 h-5 text-[#424B35]" />
            <h2 className="font-serif text-xl font-bold text-[#424B35]">Your Basket</h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close cart"
            className="min-h-[46px] min-w-[46px] rounded-full bg-[#E7E1D5] hover:bg-[#F5DF79] flex items-center justify-center text-[#424B35]"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {cartDetails.length === 0 ? (
          <div className="flex-1 flex flex-col items-center justify-center p-8 text-center space-y-3">
            <ShoppingBag className="w-12 h-12 text-[#6F7563]" />
            <h3 className="font-serif text-xl font-bold text-[#424B35]">Your basket is empty</h3>
            <p className="text-sm text-[#5D6750]">
              Add a homemade meal from a verified local cook in Riga. One cook per checkout keeps pickup and delivery simple and fee-transparent.
            </p>
            <button
              type="button"
              onClick={onClose}
              className="min-h-[46px] px-6 rounded-full bg-[#FF914D] text-[#424B35] font-bold text-sm"
            >
              Browse meals
            </button>
          </div>
        ) : (
          <form onSubmit={handleCheckout} className="flex-1 p-5 space-y-5">
            {cook && (
              <div className="flex items-center justify-between bg-[#F0ECE4] rounded-[16px] px-4 py-2.5 border border-[#424B35]/15">
                <div className="text-xs sm:text-sm">
                  <span className="text-[#5D6750]">Cooking for you: </span>
                  <strong className="text-[#424B35]">{cook.name}</strong> ({cook.area})
                </div>
                <button
                  type="button"
                  onClick={clearCart}
                  className="text-xs font-semibold text-[#B93838] hover:underline"
                >
                  Clear
                </button>
              </div>
            )}

            {/* Items */}
            <div className="space-y-2.5">
              {cartDetails.map(({ meal, quantity }) => (
                <div
                  key={meal.id}
                  className="bg-[#F0ECE4] rounded-[16px] p-3 border border-[#424B35]/10 flex items-center justify-between gap-3"
                >
                  <div className="min-w-0 flex-1">
                    <div className="font-bold text-sm text-[#424B35] truncate">{meal.title}</div>
                    <div className="text-xs text-[#5D6750]">
                      {formatEur(meal.priceCents)} each • {meal.portionsAvailable} left
                    </div>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      aria-label={`Decrease ${meal.title}`}
                      onClick={() => updateCartQuantity(meal.id, quantity - 1)}
                      className="min-h-[40px] min-w-[40px] rounded-full bg-[#FFFDF8] border border-[#424B35]/15 flex items-center justify-center"
                    >
                      <Minus className="w-3.5 h-3.5" />
                    </button>
                    <span className="w-6 text-center text-sm font-bold">{quantity}</span>
                    <button
                      type="button"
                      aria-label={`Increase ${meal.title}`}
                      disabled={quantity >= meal.portionsAvailable}
                      onClick={() => updateCartQuantity(meal.id, quantity + 1)}
                      className="min-h-[40px] min-w-[40px] rounded-full bg-[#FFFDF8] border border-[#424B35]/15 flex items-center justify-center disabled:opacity-40"
                    >
                      <Plus className="w-3.5 h-3.5" />
                    </button>
                    <button
                      type="button"
                      aria-label={`Remove ${meal.title}`}
                      onClick={() => removeFromCart(meal.id)}
                      className="min-h-[40px] min-w-[40px] rounded-full text-[#6F7563] hover:text-[#B93838] flex items-center justify-center"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>

            {/* Pickup vs Delivery Comparison */}
            <div className="space-y-2">
              <label className="block text-sm font-bold text-[#424B35]">
                Fulfilment Mode (Compare Totals)
              </label>
              <div className="grid grid-cols-2 gap-2.5">
                <button
                  type="button"
                  onClick={() => updateCartField('fulfilmentMode', 'pickup')}
                  className={`min-h-[60px] rounded-[16px] p-3 border text-left transition-colors ${
                    cart.fulfilmentMode === 'pickup'
                      ? 'bg-[#B4FF54]/40 border-[#424B35] ring-1 ring-[#424B35]'
                      : 'bg-[#F0ECE4] border-[#424B35]/15'
                  }`}
                >
                  <div className="flex items-center justify-between font-bold text-sm text-[#424B35]">
                    <span className="inline-flex items-center gap-1.5">
                      <Hand className="w-4 h-4" /> Pickup
                    </span>
                    <span>€0.00</span>
                  </div>
                  <div className="text-xs text-[#5D6750] mt-0.5">
                    Total: <strong>{formatEur(pickupComparison.customerTotalCents)}</strong>
                  </div>
                </button>

                <button
                  type="button"
                  onClick={() => updateCartField('fulfilmentMode', 'delivery')}
                  className={`min-h-[60px] rounded-[16px] p-3 border text-left transition-colors ${
                    cart.fulfilmentMode === 'delivery'
                      ? 'bg-[#B4FF54]/40 border-[#424B35] ring-1 ring-[#424B35]'
                      : 'bg-[#F0ECE4] border-[#424B35]/15'
                  }`}
                >
                  <div className="flex items-center justify-between font-bold text-sm text-[#424B35]">
                    <span className="inline-flex items-center gap-1.5">
                      <Truck className="w-4 h-4" /> Delivery
                    </span>
                    <span>€1.99</span>
                  </div>
                  <div className="text-xs text-[#5D6750] mt-0.5">
                    Total: <strong>{formatEur(deliveryComparison.customerTotalCents)}</strong>
                  </div>
                </button>
              </div>
            </div>

            {/* Slot & Address */}
            <div className="space-y-3">
              <div>
                <label htmlFor="cart-slot" className="block text-xs font-bold text-[#5D6750] mb-1">
                  Collection / Delivery Window
                </label>
                <input
                  id="cart-slot"
                  type="text"
                  value={cart.selectedSlot}
                  onChange={(e) => updateCartField('selectedSlot', e.target.value)}
                  className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5 text-[#424B35]"
                />
              </div>

              {cart.fulfilmentMode === 'delivery' && (
                <>
                  <div>
                    <label htmlFor="cart-zone" className="block text-xs font-bold text-[#5D6750] mb-1">
                      Riga Zone
                    </label>
                    <select
                      id="cart-zone"
                      value={cart.deliveryArea}
                      onChange={(e) => updateCartField('deliveryArea', e.target.value)}
                      className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5 text-[#424B35]"
                    >
                      {zones.map((z) => (
                        <option key={z.name} value={z.name}>
                          {z.name} ({z.pilotLaunchZone ? 'Pilot Launch Zone' : 'Demo Zone'}) — {z.etaLabel}
                        </option>
                      ))}
                      <option value="Outside Riga (Invalid)">Outside Riga (Test Blocked Zone)</option>
                    </select>
                  </div>
                  <div>
                    <label htmlFor="cart-address" className="block text-xs font-bold text-[#5D6750] mb-1">
                      Delivery Street Address
                    </label>
                    <input
                      id="cart-address"
                      type="text"
                      required
                      value={cart.deliveryAddress}
                      onChange={(e) => updateCartField('deliveryAddress', e.target.value)}
                      placeholder="e.g. Raiņa bulvāris 19, Centrs"
                      className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5 text-[#424B35]"
                    />
                  </div>
                </>
              )}

              <div>
                <label htmlFor="cart-phone" className="block text-xs font-bold text-[#5D6750] mb-1">
                  Contact Phone (Demo)
                </label>
                <input
                  id="cart-phone"
                  type="tel"
                  value={cart.contactPhone}
                  onChange={(e) => updateCartField('contactPhone', e.target.value)}
                  className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5 text-[#424B35]"
                />
              </div>

              <div>
                <label htmlFor="cart-promo" className="block text-xs font-bold text-[#5D6750] mb-1">
                  Promo Code (try <code className="font-bold">KIND10</code> for 10% off food)
                </label>
                <input
                  id="cart-promo"
                  type="text"
                  value={cart.promoCode}
                  onChange={(e) => updateCartField('promoCode', e.target.value)}
                  placeholder="KIND10"
                  className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5 text-[#424B35]"
                />
              </div>

              <label className="flex items-start gap-2.5 bg-[#F0ECE4] rounded-[14px] p-3 border border-[#424B35]/10 cursor-pointer">
                <input
                  type="checkbox"
                  checked={cart.ecoPackagingOptIn}
                  onChange={(e) => updateCartField('ecoPackagingOptIn', e.target.checked)}
                  className="mt-1 w-4 h-4 accent-[#424B35]"
                />
                <span className="text-xs text-[#424B35]">
                  <strong>Eco packaging preference (€0.00 demo opt-in)</strong> — request reusable/minimal packaging where available. No extra charge.
                </span>
              </label>
            </div>

            {/* Pricing Breakdown */}
            <div className="bg-[#F0ECE4] rounded-[18px] p-4 border border-[#424B35]/15 space-y-1.5 text-sm">
              <div className="flex justify-between">
                <span className="text-[#5D6750]">Food subtotal</span>
                <span className="font-semibold">{formatEur(activePricing.foodSubtotalCents)}</span>
              </div>
              {activePricing.discountCents > 0 && (
                <div className="flex justify-between text-[#424B35]">
                  <span>Promo ({activePricing.promoApplied})</span>
                  <span className="font-bold">-{formatEur(activePricing.discountCents)}</span>
                </div>
              )}
              <div className="flex justify-between">
                <span className="text-[#5D6750]">KiND service fee</span>
                <span>{formatEur(activePricing.serviceFeeCents)}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-[#5D6750]">
                  {cart.fulfilmentMode === 'delivery' ? 'Delivery fee' : 'Personal pickup'}
                </span>
                <span>{formatEur(activePricing.fulfilmentFeeCents)}</span>
              </div>
              <div className="pt-2 border-t border-[#424B35]/15 flex justify-between text-base font-bold text-[#424B35]">
                <span>Total (Test Mode)</span>
                <span>{formatEur(activePricing.customerTotalCents)}</span>
              </div>
              <div className="text-[11px] text-[#6F7563] pt-1">
                Cook receives {formatEur(activePricing.cookEarningsCents)} (85% of food) • KiND commission {formatEur(activePricing.commissionCents)} (15%).
              </div>
            </div>

            <div className="rounded-[14px] bg-[#F5DF79]/60 border border-[#424B35]/20 p-3 text-xs text-[#424B35] flex items-start gap-2">
              <Info className="w-4 h-4 shrink-0 mt-0.5" />
              <span>
                <strong>Mock Payment Simulation:</strong> No real card details or live charges. Clicking below creates a shared demo order visible in Customer, Cook, and Admin workspaces.
              </span>
            </div>

            {error && (
              <div className="rounded-[14px] bg-[#FF914D]/25 border border-[#B93838] p-3 text-xs font-bold text-[#B93838]">
                {error}
              </div>
            )}

            <button
              type="submit"
              className="w-full min-h-[50px] rounded-full bg-[#FF914D] hover:bg-[#E8772F] text-[#424B35] font-bold text-base inline-flex items-center justify-center gap-2 transition-colors"
            >
              <CheckCircle2 className="w-5 h-5" />
              Complete Mock Test Payment • {formatEur(activePricing.customerTotalCents)}
            </button>
          </form>
        )}
      </div>
    </div>
  );
};
