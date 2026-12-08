import React from 'react';
import { Calendar, MapPin, Users, Award, Gift } from 'lucide-react';
import { useKind } from '../store/KindContext';
import { formatEur } from '../lib/pricing';
import { KindStar } from './BrandAssets';

const TIERS = [
  { name: 'Neighbour', min: 0 },
  { name: 'Friend', min: 500 },
  { name: 'Family', min: 1000 },
  { name: 'Kitchen Legend', min: 2000 },
];

const PROTOTYPE_REWARDS = [
  { pts: 100, label: '€1 off food (prototype)' },
  { pts: 150, label: 'Free delivery voucher (prototype)' },
  { pts: 200, label: '€2 off food (prototype)' },
  { pts: 250, label: 'Community-fridge meal donation (prototype)' },
  { pts: 400, label: '€5 off meal over €8 (prototype)' },
  { pts: 500, label: 'Cooking workshop seat (prototype)' },
  { pts: 1000, label: 'Reverse Restaurant dinner for two (prototype)' },
];

export const CommunityView: React.FC = () => {
  const {
    events,
    pointsLedger,
    totalPoints,
    toggleEventReservation,
    simulateEventAttendance,
  } = useKind();

  const currentTier = [...TIERS].reverse().find((t) => totalPoints >= t.min) ?? TIERS[0];
  const nextTier = TIERS.find((t) => t.min > totalPoints);
  const progressPct = nextTier
    ? Math.min(100, Math.round(((totalPoints - currentTier.min) / (nextTier.min - currentTier.min)) * 100))
    : 100;

  return (
    <div className="space-y-8 pb-8">
      {/* KiNDness Points Header */}
      <section className="bg-[#424B35] text-[#FFFDF8] rounded-[22px] p-6 sm:p-8 grid md:grid-cols-12 gap-6 items-center">
        <div className="md:col-span-7 space-y-3">
          <div className="inline-flex items-center gap-2 rounded-full bg-[#B4FF54] text-[#424B35] px-3.5 py-1 text-xs font-bold">
            <KindStar size={14} /> KiNDness Points (Demo Ledger)
          </div>
          <div className="flex items-baseline gap-3">
            <span className="font-serif text-4xl sm:text-5xl font-bold">{totalPoints}</span>
            <span className="text-sm text-[#E7E1D5]">points • Tier: <strong className="text-[#B4FF54]">{currentTier.name}</strong></span>
          </div>
          <div className="w-full max-w-md bg-[#5D6750] h-3 rounded-full overflow-hidden">
            <div className="bg-[#B4FF54] h-full transition-all" style={{ width: `${progressPct}%` }} />
          </div>
          <p className="text-xs text-[#E7E1D5]">
            {nextTier
              ? `${nextTier.min - totalPoints} points to reach ${nextTier.name} (${nextTier.min} pts).`
              : 'Top tier reached!'}
          </p>
        </div>

        <div className="md:col-span-5 bg-[#5D6750]/60 rounded-[18px] p-4 text-xs space-y-1.5">
          <div className="font-bold text-[#F5DF79] flex items-center gap-1.5">
            <Award className="w-4 h-4" /> How Demo Points Are Earned
          </div>
          <div>• +10 completed order (+15 pickup bonus)</div>
          <div>• +20 honest verified review (never gated on 5★)</div>
          <div>• +50 attended community event (after check-in)</div>
          <div>• +30 qualifying referral / first support of new cook</div>
        </div>
      </section>

      {/* Community Events */}
      <section className="space-y-4">
        <div>
          <h2 className="font-serif text-2xl sm:text-3xl font-bold text-[#424B35]">
            Community Tables & Workshops
          </h2>
          <p className="text-sm text-[#5D6750]">
            Simulated reservations & attendance in Riga. No real venue bookings or external messages are sent.
          </p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {events.map((ev) => {
            const remaining = Math.max(0, ev.totalSeats - ev.reservedSeats);
            return (
              <article
                key={ev.id}
                className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-5 flex flex-col justify-between gap-4"
              >
                <div className="space-y-2">
                  <div className="flex items-center justify-between gap-2">
                    <span className="rounded-full bg-[#F5DF79] px-3 py-1 text-xs font-bold text-[#424B35]">
                      {ev.category}
                    </span>
                    <span className="font-bold text-sm text-[#424B35]">
                      {ev.priceCents === 0 ? 'Free' : formatEur(ev.priceCents)}
                    </span>
                  </div>
                  <h3 className="font-serif text-xl font-bold text-[#424B35]">{ev.title}</h3>
                  <div className="text-xs text-[#5D6750] space-y-1">
                    <div>Host: <strong className="text-[#424B35]">{ev.hostName}</strong></div>
                    <div className="flex items-center gap-1">
                      <MapPin className="w-3.5 h-3.5" /> {ev.areaVenue}
                    </div>
                    <div className="flex items-center gap-1">
                      <Calendar className="w-3.5 h-3.5" /> {ev.dateLabel}
                    </div>
                    <div className="flex items-center gap-1">
                      <Users className="w-3.5 h-3.5" /> {remaining} of {ev.totalSeats} seats left
                    </div>
                  </div>
                  <p className="text-xs bg-[#F0ECE4] rounded-[12px] p-2.5 text-[#424B35]">
                    {ev.dietaryInfo}
                  </p>
                </div>

                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    disabled={!ev.userReserved && remaining === 0}
                    onClick={() => toggleEventReservation(ev.id)}
                    className={`min-h-[46px] flex-1 px-4 rounded-full text-xs font-bold transition-colors ${
                      ev.userReserved
                        ? 'bg-[#E7E1D5] text-[#424B35]'
                        : 'bg-[#FF914D] hover:bg-[#E8772F] text-[#424B35] disabled:opacity-40'
                    }`}
                  >
                    {ev.userReserved ? 'Cancel Mock Seat' : 'Reserve Mock Seat'}
                  </button>

                  {ev.userReserved && !ev.userAttended && (
                    <button
                      type="button"
                      onClick={() => simulateEventAttendance(ev.id)}
                      className="min-h-[46px] px-4 rounded-full bg-[#B4FF54] border border-[#424B35] text-xs font-bold text-[#424B35]"
                    >
                      Check-in (+50 pts)
                    </button>
                  )}
                  {ev.userAttended && (
                    <span className="min-h-[46px] px-4 rounded-full bg-[#B4FF54]/40 text-xs font-bold text-[#424B35] inline-flex items-center">
                      Attended ✓
                    </span>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      </section>

      {/* Ledger & Prototype Rewards */}
      <section className="grid lg:grid-cols-12 gap-6">
        <div className="lg:col-span-7 bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-5 space-y-3">
          <h3 className="font-serif text-xl font-bold text-[#424B35]">Points Ledger</h3>
          <div className="divide-y divide-[#424B35]/10">
            {pointsLedger.map((tx) => (
              <div key={tx.id} className="py-2.5 flex items-center justify-between gap-3 text-sm">
                <div>
                  <div className="font-semibold text-[#424B35]">{tx.description}</div>
                  <div className="text-xs text-[#6F7563]">{tx.date}</div>
                </div>
                <span className={`font-bold ${tx.points >= 0 ? 'text-[#424B35]' : 'text-[#B93838]'}`}>
                  {tx.points >= 0 ? `+${tx.points}` : tx.points} pts
                </span>
              </div>
            ))}
          </div>
        </div>

        <div className="lg:col-span-5 bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-5 space-y-3">
          <h3 className="font-serif text-xl font-bold text-[#424B35] flex items-center gap-2">
            <Gift className="w-5 h-5 text-[#FF914D]" /> Prototype Reward Catalog
          </h3>
          <p className="text-xs text-[#5D6750]">
            Illustrative configurations only — live redemption is disabled until founders approve unit economics.
          </p>
          <div className="space-y-2">
            {PROTOTYPE_REWARDS.map((r) => (
              <div
                key={r.label}
                className="bg-[#F0ECE4] rounded-[14px] px-3.5 py-2.5 flex items-center justify-between text-xs sm:text-sm"
              >
                <span className="font-medium text-[#424B35]">{r.label}</span>
                <span className="font-bold text-[#5D6750]">{r.pts} pts</span>
              </div>
            ))}
          </div>
        </div>
      </section>
    </div>
  );
};
