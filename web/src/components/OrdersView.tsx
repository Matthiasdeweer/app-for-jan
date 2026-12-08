import React, { useState } from 'react';
import {
  Receipt,
  Truck,
  Hand,
  Star,
  RotateCw,
  AlertCircle,
  XCircle,
  CheckCircle2,
} from 'lucide-react';
import { useKind } from '../store/KindContext';
import { formatEur } from '../lib/pricing';
import { canCustomerCancel, canLeaveReview, getOrderStatusLabel } from '../lib/orderStateMachine';
import { SafetyIncident } from '../types/kind';

interface OrdersViewProps {
  onOpenCart: () => void;
}

export const OrdersView: React.FC<OrdersViewProps> = ({ onOpenCart }) => {
  const {
    orders,
    cooks,
    cancelCustomerOrder,
    reorderOrder,
    submitReview,
    advanceSimulatedCourier,
    reportSafetyIssue,
  } = useKind();

  const [reviewOrderId, setReviewOrderId] = useState<string | null>(null);
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [issueOrderId, setIssueOrderId] = useState<string | null>(null);
  const [issueCategory, setIssueCategory] = useState<SafetyIncident['category']>('quality');
  const [issueSummary, setIssueSummary] = useState('');
  const [feedback, setFeedback] = useState<string | null>(null);

  const handleReviewSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!reviewOrderId) return;
    const res = submitReview(reviewOrderId, rating, comment);
    if (res.ok) {
      setFeedback('Verified review published! +20 KiNDness Points awarded.');
      setReviewOrderId(null);
      setComment('');
    } else {
      setFeedback(res.error ?? 'Could not submit review.');
    }
  };

  const handleIssueSubmit = (e: React.FormEvent, cookId: string, mealId?: string) => {
    e.preventDefault();
    if (!issueOrderId || !issueSummary.trim()) return;
    reportSafetyIssue({
      orderId: issueOrderId,
      mealId,
      cookId,
      category: issueCategory,
      summary: issueSummary,
    });
    setFeedback('Issue reported to KiND Admin Safety Queue.');
    setIssueOrderId(null);
    setIssueSummary('');
  };

  return (
    <div className="space-y-6 pb-8">
      <div>
        <h1 className="font-serif text-2xl sm:text-3xl font-bold text-[#424B35]">
          Your Orders & Live Timeline
        </h1>
        <p className="text-sm text-[#5D6750]">
          Customer, Cook, and Admin share the exact same order record. Switch roles at the top to progress an order!
        </p>
      </div>

      {feedback && (
        <div className="rounded-[16px] bg-[#B4FF54] border border-[#424B35]/20 px-4 py-3 text-sm font-bold text-[#424B35] flex items-center justify-between">
          <span>{feedback}</span>
          <button type="button" onClick={() => setFeedback(null)} className="underline text-xs">
            Dismiss
          </button>
        </div>
      )}

      {orders.length === 0 ? (
        <div className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-10 text-center space-y-2">
          <Receipt className="w-10 h-10 text-[#6F7563] mx-auto" />
          <h2 className="font-serif text-xl font-bold text-[#424B35]">No orders yet</h2>
          <p className="text-sm text-[#5D6750]">Place a mock order from the Marketplace to test the live timeline.</p>
        </div>
      ) : (
        <div className="space-y-4">
          {orders.map((order) => {
            const cook = cooks.find((c) => c.id === order.cookId);
            const reviewEligible = canLeaveReview(order);
            const cancellable = canCustomerCancel(order);

            return (
              <article
                key={order.id}
                className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-5 space-y-4"
              >
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-serif text-xl font-bold text-[#424B35]">{order.reference}</span>
                      <span className="rounded-full bg-[#F5DF79] px-3 py-1 text-xs font-bold text-[#424B35]">
                        {getOrderStatusLabel(order.status)}
                      </span>
                      <span className="rounded-full bg-[#E7E1D5] px-2.5 py-1 text-xs font-semibold text-[#424B35] inline-flex items-center gap-1">
                        {order.fulfilmentMode === 'delivery' ? (
                          <Truck className="w-3.5 h-3.5" />
                        ) : (
                          <Hand className="w-3.5 h-3.5" />
                        )}
                        {order.fulfilmentMode}
                      </span>
                    </div>
                    <div className="text-xs text-[#5D6750] mt-1">
                      Cook: <strong className="text-[#424B35]">{cook?.name ?? order.cookId}</strong> • {order.slotLabel} • {order.simulatedPaymentRef}
                    </div>
                  </div>

                  <div className="text-right">
                    <div className="font-serif text-xl font-bold text-[#424B35]">
                      {formatEur(order.pricing.customerTotalCents)}
                    </div>
                    {order.fulfilmentMode === 'pickup' && (
                      <div className="text-xs font-bold text-[#424B35] bg-[#B4FF54]/60 px-2.5 py-0.5 rounded-full inline-block mt-1">
                        Pickup Code: {order.pickupCode}
                      </div>
                    )}
                  </div>
                </div>

                {/* Items & Fee Receipt */}
                <div className="bg-[#F0ECE4] rounded-[16px] p-3.5 text-xs sm:text-sm space-y-1">
                  {order.items.map((item) => (
                    <div key={item.mealId} className="flex justify-between font-semibold text-[#424B35]">
                      <span>
                        {item.quantity}x {item.title}
                      </span>
                      <span>{formatEur(item.unitPriceCents * item.quantity)}</span>
                    </div>
                  ))}
                  <div className="pt-1.5 mt-1.5 border-t border-[#424B35]/10 flex flex-wrap justify-between gap-2 text-xs text-[#5D6750]">
                    <span>
                      Service {formatEur(order.pricing.serviceFeeCents)} •{' '}
                      {order.fulfilmentMode === 'delivery'
                        ? `Delivery ${formatEur(order.pricing.fulfilmentFeeCents)}`
                        : 'Pickup €0.00'}
                      {order.pricing.discountCents > 0
                        ? ` • Discount -${formatEur(order.pricing.discountCents)}`
                        : ''}
                    </span>
                    <span>Cook earnings: {formatEur(order.pricing.cookEarningsCents)}</span>
                  </div>
                </div>

                {/* Simulated Courier Stepper for Delivery */}
                {order.fulfilmentMode === 'delivery' &&
                  ['ready', 'courier_collected', 'in_transit'].includes(order.status) && (
                    <div className="bg-[#F5DF79]/50 rounded-[16px] p-3.5 border border-[#424B35]/20 flex flex-wrap items-center justify-between gap-2">
                      <div className="text-xs text-[#424B35]">
                        <strong>Simulated Courier (DEMO):</strong>{' '}
                        {order.simulatedCourierStatus?.replace('_', ' ') ?? 'assigned'}
                      </div>
                      <div className="flex flex-wrap gap-2">
                        {order.status === 'ready' && (
                          <button
                            type="button"
                            onClick={() => advanceSimulatedCourier(order.id, 'collected')}
                            className="min-h-[40px] px-3.5 rounded-full bg-[#424B35] text-[#FFFDF8] text-xs font-bold"
                          >
                            Simulate Courier Collected
                          </button>
                        )}
                        {order.status === 'courier_collected' && (
                          <button
                            type="button"
                            onClick={() => advanceSimulatedCourier(order.id, 'in_transit')}
                            className="min-h-[40px] px-3.5 rounded-full bg-[#424B35] text-[#FFFDF8] text-xs font-bold"
                          >
                            Simulate In Transit
                          </button>
                        )}
                        {order.status === 'in_transit' && (
                          <button
                            type="button"
                            onClick={() => advanceSimulatedCourier(order.id, 'delivered')}
                            className="min-h-[40px] px-3.5 rounded-full bg-[#B4FF54] text-[#424B35] border border-[#424B35] text-xs font-bold"
                          >
                            Simulate Delivered
                          </button>
                        )}
                      </div>
                    </div>
                  )}

                {/* Timeline */}
                <div className="space-y-1.5">
                  <div className="text-xs font-bold uppercase tracking-wider text-[#5D6750]">Timeline</div>
                  <div className="space-y-1">
                    {order.timeline.map((evt) => (
                      <div key={evt.id} className="text-xs text-[#424B35] flex items-center gap-2">
                        <CheckCircle2 className="w-3.5 h-3.5 text-[#5D6750] shrink-0" />
                        <span className="font-semibold">{getOrderStatusLabel(evt.status)}</span>
                        <span className="text-[#6F7563]">— {evt.note}</span>
                      </div>
                    ))}
                  </div>
                </div>

                {/* Actions */}
                <div className="flex flex-wrap gap-2 pt-2 border-t border-[#424B35]/10">
                  <button
                    type="button"
                    onClick={() => {
                      const res = reorderOrder(order.id);
                      if (res.ok) onOpenCart();
                      else setFeedback(res.error ?? 'Cannot reorder right now.');
                    }}
                    className="min-h-[46px] px-4 rounded-full bg-[#E7E1D5] hover:bg-[#F5DF79] text-xs font-bold text-[#424B35] inline-flex items-center gap-1.5"
                  >
                    <RotateCw className="w-3.5 h-3.5" /> Reorder
                  </button>

                  {reviewEligible && (
                    <button
                      type="button"
                      onClick={() => setReviewOrderId(order.id)}
                      className="min-h-[46px] px-4 rounded-full bg-[#FF914D] hover:bg-[#E8772F] text-xs font-bold text-[#424B35] inline-flex items-center gap-1.5"
                    >
                      <Star className="w-3.5 h-3.5" /> Leave Verified Review (+20 pts)
                    </button>
                  )}

                  {cancellable && (
                    <button
                      type="button"
                      onClick={() => {
                        const res = cancelCustomerOrder(order.id);
                        setFeedback(res.ok ? `Order ${order.reference} cancelled & stock restored.` : res.error ?? 'Error');
                      }}
                      className="min-h-[46px] px-4 rounded-full bg-[#FFFDF8] border border-[#B93838]/40 text-xs font-bold text-[#B93838] inline-flex items-center gap-1.5"
                    >
                      <XCircle className="w-3.5 h-3.5" /> Cancel Order
                    </button>
                  )}

                  <button
                    type="button"
                    onClick={() => setIssueOrderId(order.id)}
                    className="min-h-[46px] px-4 rounded-full bg-[#FFFDF8] border border-[#424B35]/20 text-xs font-bold text-[#5D6750] inline-flex items-center gap-1.5"
                  >
                    <AlertCircle className="w-3.5 h-3.5" /> Report Issue
                  </button>
                </div>

                {/* Review Form */}
                {reviewOrderId === order.id && (
                  <form onSubmit={handleReviewSubmit} className="bg-[#F0ECE4] rounded-[16px] p-4 space-y-3">
                    <div className="font-bold text-sm text-[#424B35]">Verified Purchase Review</div>
                    <div className="flex items-center gap-2">
                      <label htmlFor={`rating-${order.id}`} className="text-xs font-semibold">
                        Rating:
                      </label>
                      <select
                        id={`rating-${order.id}`}
                        value={rating}
                        onChange={(e) => setRating(Number(e.target.value))}
                        className="min-h-[40px] rounded-[12px] bg-[#FFFDF8] border border-[#424B35]/20 px-3"
                      >
                        {[5, 4, 3, 2, 1].map((n) => (
                          <option key={n} value={n}>
                            {n} ★
                          </option>
                        ))}
                      </select>
                    </div>
                    <textarea
                      required
                      rows={2}
                      value={comment}
                      onChange={(e) => setComment(e.target.value)}
                      placeholder="Share an honest review of the meal, portion, and packaging..."
                      className="w-full rounded-[14px] bg-[#FFFDF8] border border-[#424B35]/20 p-3 text-[#424B35]"
                    />
                    <div className="flex gap-2">
                      <button
                        type="submit"
                        className="min-h-[46px] px-5 rounded-full bg-[#FF914D] text-xs font-bold text-[#424B35]"
                      >
                        Submit Review
                      </button>
                      <button
                        type="button"
                        onClick={() => setReviewOrderId(null)}
                        className="min-h-[46px] px-4 rounded-full bg-[#E7E1D5] text-xs font-bold text-[#424B35]"
                      >
                        Cancel
                      </button>
                    </div>
                  </form>
                )}

                {/* Issue Form */}
                {issueOrderId === order.id && (
                  <form
                    onSubmit={(e) => handleIssueSubmit(e, order.cookId, order.items[0]?.mealId)}
                    className="bg-[#F0ECE4] rounded-[16px] p-4 space-y-3"
                  >
                    <div className="font-bold text-sm text-[#424B35]">Report Safety / Order Issue</div>
                    <select
                      value={issueCategory}
                      onChange={(e) => setIssueCategory(e.target.value as SafetyIncident['category'])}
                      className="w-full min-h-[44px] rounded-[12px] bg-[#FFFDF8] border border-[#424B35]/20 px-3"
                    >
                      <option value="quality">Quality / Temperature</option>
                      <option value="allergen">Allergen / Labelling Concern</option>
                      <option value="delivery">Delivery Delay / Handover</option>
                      <option value="hygiene">Hygiene Concern</option>
                      <option value="other">Other</option>
                    </select>
                    <textarea
                      required
                      rows={2}
                      value={issueSummary}
                      onChange={(e) => setIssueSummary(e.target.value)}
                      placeholder="Describe the issue for KiND Admin review..."
                      className="w-full rounded-[14px] bg-[#FFFDF8] border border-[#424B35]/20 p-3 text-[#424B35]"
                    />
                    <div className="flex gap-2">
                      <button
                        type="submit"
                        className="min-h-[46px] px-5 rounded-full bg-[#424B35] text-xs font-bold text-[#FFFDF8]"
                      >
                        Send to Admin
                      </button>
                      <button
                        type="button"
                        onClick={() => setIssueOrderId(null)}
                        className="min-h-[46px] px-4 rounded-full bg-[#E7E1D5] text-xs font-bold text-[#424B35]"
                      >
                        Cancel
                      </button>
                    </div>
                  </form>
                )}
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
};
