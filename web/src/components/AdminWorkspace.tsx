import React, { useState } from 'react';
import {
  ShieldCheck,
  RotateCcw,
  AlertTriangle,
  Receipt,
  BarChart3,
  CheckCircle2,
  Ban,
} from 'lucide-react';
import { useKind } from '../store/KindContext';
import { formatEur } from '../lib/pricing';
import { getOrderStatusLabel } from '../lib/orderStateMachine';

export const AdminWorkspace: React.FC = () => {
  const {
    cooks,
    orders,
    incidents,
    updateCookVerification,
    issueSimulatedRefund,
    resolveSafetyIncident,
    settleCookPayouts,
    resetDemoData,
  } = useKind();

  const [tab, setTab] = useState<'cooks' | 'orders' | 'safety' | 'ledger'>('cooks');
  const [reasonDraft, setReasonDraft] = useState('Verified in demo Admin queue');

  // Financial aggregations
  const activeOrders = orders.filter((o) => o.status !== 'refunded' && o.status !== 'cancelled' && o.status !== 'rejected');
  const foodGmvCents = activeOrders.reduce((s, o) => s + o.pricing.discountedFoodCents, 0);
  const grossCollectionsCents = activeOrders.reduce((s, o) => s + o.pricing.customerTotalCents, 0);
  const commissionCents = activeOrders.reduce((s, o) => s + o.pricing.commissionCents, 0);
  const serviceFeeCents = activeOrders.reduce((s, o) => s + o.pricing.serviceFeeCents, 0);
  const deliveryFeeCents = activeOrders.reduce((s, o) => s + o.pricing.fulfilmentFeeCents, 0);
  const cookPayableCents = activeOrders.reduce((s, o) => s + o.pricing.cookEarningsCents, 0);
  const refundedCents = orders
    .filter((o) => o.status === 'refunded')
    .reduce((s, o) => s + o.pricing.customerTotalCents, 0);

  return (
    <div className="space-y-6 pb-8">
      <section className="bg-[#424B35] text-[#FFFDF8] rounded-[22px] p-5 sm:p-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <span className="text-xs font-bold uppercase tracking-wider text-[#B4FF54]">
            Admin & Operations (Demo Mode Only)
          </span>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold mt-0.5">
            Verification, Orders, Safety & Ledger
          </h1>
        </div>
        <button
          type="button"
          onClick={resetDemoData}
          className="min-h-[46px] px-4 rounded-full bg-[#FF914D] hover:bg-[#E8772F] text-[#424B35] text-xs font-bold inline-flex items-center gap-1.5"
        >
          <RotateCcw className="w-4 h-4" /> Reset Demo Data
        </button>
      </section>

      <div className="flex flex-wrap gap-2">
        {[
          { id: 'cooks', label: `Cook Queue (${cooks.length})`, icon: ShieldCheck },
          { id: 'orders', label: `Orders & Refunds (${orders.length})`, icon: Receipt },
          { id: 'safety', label: `Safety Cases (${incidents.length})`, icon: AlertTriangle },
          { id: 'ledger', label: 'Ledger & Pilot KPIs', icon: BarChart3 },
        ].map((t) => {
          const Icon = t.icon;
          return (
            <button
              key={t.id}
              type="button"
              onClick={() => setTab(t.id as typeof tab)}
              className={`min-h-[46px] px-4 rounded-full text-xs sm:text-sm font-bold inline-flex items-center gap-1.5 border ${
                tab === t.id
                  ? 'bg-[#424B35] text-[#FFFDF8] border-[#424B35]'
                  : 'bg-[#FFFDF8] text-[#424B35] border-[#424B35]/15'
              }`}
            >
              <Icon className="w-4 h-4" /> {t.label}
            </button>
          );
        })}
      </div>

      {/* COOK VERIFICATION QUEUE */}
      {tab === 'cooks' && (
        <div className="space-y-4">
          <div className="bg-[#FFFDF8] rounded-[18px] border border-[#424B35]/15 p-4">
            <label htmlFor="admin-reason" className="block text-xs font-bold text-[#5D6750] mb-1">
              Decision Reason / Audit Note
            </label>
            <input
              id="admin-reason"
              value={reasonDraft}
              onChange={(e) => setReasonDraft(e.target.value)}
              className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
            />
          </div>

          <div className="grid md:grid-cols-2 gap-4">
            {cooks.map((cook) => (
              <div
                key={cook.id}
                className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-5 space-y-3"
              >
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="font-serif text-lg font-bold text-[#424B35]">{cook.name}</h3>
                    <div className="text-xs text-[#5D6750]">
                      {cook.cuisine} • {cook.area} • Joined {cook.joinedDate}
                    </div>
                  </div>
                  <span
                    className={`rounded-full px-3 py-1 text-xs font-bold ${
                      cook.verificationStatus === 'approved'
                        ? 'bg-[#B4FF54] text-[#424B35]'
                        : cook.verificationStatus === 'suspended' || cook.verificationStatus === 'rejected'
                        ? 'bg-[#FF914D]/30 text-[#B93838]'
                        : 'bg-[#F5DF79] text-[#424B35]'
                    }`}
                  >
                    {cook.verificationStatus}
                  </span>
                </div>

                {cook.verificationReason && (
                  <p className="text-xs text-[#5D6750] bg-[#F0ECE4] rounded-[12px] p-2.5">
                    {cook.verificationReason}
                  </p>
                )}

                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={() => updateCookVerification(cook.id, 'approved', reasonDraft)}
                    className="min-h-[42px] px-4 rounded-full bg-[#B4FF54] border border-[#424B35] text-xs font-bold text-[#424B35] inline-flex items-center gap-1"
                  >
                    <CheckCircle2 className="w-3.5 h-3.5" /> Approve
                  </button>
                  <button
                    type="button"
                    onClick={() => updateCookVerification(cook.id, 'suspended', reasonDraft || 'Suspended by Admin')}
                    className="min-h-[42px] px-4 rounded-full bg-[#FFFDF8] border border-[#B93838]/40 text-xs font-bold text-[#B93838] inline-flex items-center gap-1"
                  >
                    <Ban className="w-3.5 h-3.5" /> Suspend
                  </button>
                  <button
                    type="button"
                    onClick={() => settleCookPayouts(cook.id)}
                    className="min-h-[42px] px-4 rounded-full bg-[#E7E1D5] text-xs font-bold text-[#424B35]"
                  >
                    Mark Payout Settled
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* ORDERS & SIMULATED REFUNDS */}
      {tab === 'orders' && (
        <div className="space-y-3">
          {orders.map((o) => {
            const cook = cooks.find((c) => c.id === o.cookId);
            return (
              <div
                key={o.id}
                className="bg-[#FFFDF8] rounded-[18px] border border-[#424B35]/15 p-4 flex flex-wrap items-center justify-between gap-3"
              >
                <div>
                  <div className="font-bold text-sm text-[#424B35]">
                    {o.reference} • {getOrderStatusLabel(o.status)}
                  </div>
                  <div className="text-xs text-[#5D6750]">
                    Cook: {cook?.name} • Total: {formatEur(o.pricing.customerTotalCents)} • Commission:{' '}
                    {formatEur(o.pricing.commissionCents)} • Cook Net: {formatEur(o.pricing.cookEarningsCents)}
                  </div>
                </div>

                {o.status !== 'refunded' && (
                  <button
                    type="button"
                    onClick={() => issueSimulatedRefund(o.id, 'Admin simulated refund')}
                    className="min-h-[42px] px-4 rounded-full bg-[#FFFDF8] border border-[#B93838]/40 text-xs font-bold text-[#B93838]"
                  >
                    Issue Simulated Refund
                  </button>
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* SAFETY INCIDENTS */}
      {tab === 'safety' && (
        <div className="space-y-3">
          {incidents.map((inc) => (
            <div
              key={inc.id}
              className="bg-[#FFFDF8] rounded-[18px] border border-[#424B35]/15 p-4 space-y-2"
            >
              <div className="flex items-center justify-between">
                <span className="font-bold text-sm text-[#424B35]">
                  [{inc.category.toUpperCase()}] {inc.summary}
                </span>
                <span className="rounded-full bg-[#F5DF79] px-3 py-0.5 text-xs font-bold text-[#424B35]">
                  {inc.status}
                </span>
              </div>
              <div className="text-xs text-[#5D6750]">
                Reported by {inc.reportedBy} on {inc.createdAt} {inc.orderId ? `• Order ${inc.orderId}` : ''}
              </div>
              {inc.status !== 'resolved' && (
                <button
                  type="button"
                  onClick={() =>
                    resolveSafetyIncident(inc.id, 'resolved', 'Reviewed and resolved in demo Admin queue')
                  }
                  className="min-h-[40px] px-4 rounded-full bg-[#B4FF54] border border-[#424B35] text-xs font-bold text-[#424B35]"
                >
                  Mark Resolved
                </button>
              )}
            </div>
          ))}
        </div>
      )}

      {/* FINANCIAL LEDGER & PILOT KPIS */}
      {tab === 'ledger' && (
        <div className="space-y-6">
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
            {[
              { label: 'Food GMV', value: formatEur(foodGmvCents) },
              { label: 'Gross Collections', value: formatEur(grossCollectionsCents) },
              { label: 'KiND 15% Commission', value: formatEur(commissionCents) },
              { label: 'Service Fees (€0.80)', value: formatEur(serviceFeeCents) },
              { label: 'Delivery Fees (€1.99)', value: formatEur(deliveryFeeCents) },
              { label: 'Cook Payable (85%)', value: formatEur(cookPayableCents) },
              { label: 'Simulated Refunds', value: formatEur(refundedCents) },
              { label: 'Verified Cooks', value: String(cooks.filter((c) => c.verificationStatus === 'approved').length) },
            ].map((k) => (
              <div key={k.label} className="bg-[#FFFDF8] rounded-[18px] border border-[#424B35]/15 p-4">
                <div className="text-xs text-[#5D6750] font-semibold">{k.label}</div>
                <div className="font-serif text-xl font-bold text-[#424B35] mt-1">{k.value}</div>
              </div>
            ))}
          </div>

          <div className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-5 space-y-2">
            <h3 className="font-serif text-lg font-bold text-[#424B35]">
              90-Day Pilot KPI Targets (Planning Assumptions — Not Achieved Metrics)
            </h3>
            <div className="grid sm:grid-cols-3 gap-2 text-xs sm:text-sm text-[#5D6750]">
              <div>• 600+ completed orders in 90 days</div>
              <div>• 20–25 verified cooks</div>
              <div>• 400–500 early users</div>
              <div>• 35% repeat rate & 4.5/5 rating</div>
              <div>• 92% on-time fulfilment</div>
              <div>• &lt;2.5% order issues, 0 unresolved safety cases</div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
