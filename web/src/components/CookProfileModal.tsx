import React from 'react';
import { X, ShieldCheck, AlertTriangle, MapPin, Languages, CheckCircle2, Heart } from 'lucide-react';
import { Cook, Meal, Review } from '../types/kind';
import { CookPortrait } from './BrandAssets';
import { formatEur } from '../lib/pricing';

interface CookProfileModalProps {
  cook: Cook;
  meals: Meal[];
  reviews: Review[];
  isFollowing: boolean;
  onToggleFollow: (cookId: string) => void;
  onOpenMeal: (meal: Meal) => void;
  onClose: () => void;
}

export const CookProfileModal: React.FC<CookProfileModalProps> = ({
  cook,
  meals,
  reviews,
  isFollowing,
  onToggleFollow,
  onOpenMeal,
  onClose,
}) => {
  const isApproved = cook.verificationStatus === 'approved';
  const cookMeals = meals.filter((m) => m.cookId === cook.id && m.published);
  const cookReviews = reviews.filter((r) => r.cookId === cook.id);

  return (
    <div
      className="fixed inset-0 z-50 bg-[#424B35]/50 backdrop-blur-xs flex items-end sm:items-center justify-center p-0 sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="cook-profile-title"
    >
      <div className="bg-[#FFFDF8] w-full sm:max-w-2xl max-h-[92vh] overflow-y-auto rounded-t-[22px] sm:rounded-[22px] border border-[#424B35]/20 shadow-xl">
        <div className="sticky top-0 z-10 bg-[#FFFDF8]/95 px-5 py-3.5 border-b border-[#424B35]/10 flex items-center justify-between">
          <span className="text-xs font-bold uppercase tracking-wider text-[#5D6750]">
            Meet Your Home Cook (Demo Profile)
          </span>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close cook profile"
            className="min-h-[46px] min-w-[46px] rounded-full bg-[#E7E1D5] hover:bg-[#F5DF79] flex items-center justify-center text-[#424B35]"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-5 space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-4">
              <CookPortrait cook={cook} size={72} />
              <div>
                <h2 id="cook-profile-title" className="font-serif text-2xl font-bold text-[#424B35]">
                  {cook.name}
                </h2>
                <div className="flex flex-wrap items-center gap-2 text-sm text-[#5D6750]">
                  <span className="inline-flex items-center gap-1">
                    <MapPin className="w-4 h-4" /> {cook.area}, Riga
                  </span>
                  <span>• {cook.cuisine}</span>
                  <span>• ★ {cook.rating.toFixed(1)} ({cook.reviewCount})</span>
                </div>
                <div className="flex items-center gap-1.5 text-xs text-[#5D6750] mt-1">
                  <Languages className="w-3.5 h-3.5" />
                  {cook.languages.join(', ')}
                </div>
              </div>
            </div>

            <button
              type="button"
              onClick={() => onToggleFollow(cook.id)}
              className={`min-h-[46px] px-5 rounded-full text-sm font-bold inline-flex items-center gap-2 border transition-colors ${
                isFollowing
                  ? 'bg-[#B4FF54] border-[#424B35] text-[#424B35]'
                  : 'bg-[#F0ECE4] border-[#424B35]/20 text-[#424B35] hover:bg-[#E7E1D5]'
              }`}
            >
              <Heart className={`w-4 h-4 ${isFollowing ? 'fill-[#424B35]' : ''}`} />
              {isFollowing ? 'Following' : 'Follow cook'}
            </button>
          </div>

          <div
            className={`rounded-[16px] p-3.5 border text-sm ${
              isApproved
                ? 'bg-[#B4FF54]/30 border-[#424B35]/20 text-[#424B35]'
                : 'bg-[#F5DF79]/60 border-[#E8772F]/40 text-[#424B35]'
            }`}
          >
            <div className="font-bold flex items-center gap-2">
              {isApproved ? (
                <>
                  <ShieldCheck className="w-4 h-4" /> Verified Demo Cook
                </>
              ) : (
                <>
                  <AlertTriangle className="w-4 h-4 text-[#E8772F]" /> Verification Status: {cook.verificationStatus.replace('_', ' ')}
                </>
              )}
            </div>
            <p className="text-xs text-[#5D6750] mt-1">
              Private home address & verification documents are protected. Exact pickup instructions are shared only with confirmed buyers.
            </p>
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2 mt-2.5 text-xs">
              {[
                { label: 'ID check', ok: cook.checklist.identityChecked },
                { label: 'PVD scope declared', ok: cook.checklist.pvdScopeDeclared },
                { label: 'Hygiene self-check', ok: cook.checklist.kitchenHygieneSelfCheck },
                { label: 'Allergen knowledge', ok: cook.checklist.allergenTrainingDone },
                { label: 'VID/payout details', ok: cook.checklist.vidPayoutDetailsProvided },
              ].map((item) => (
                <span key={item.label} className="inline-flex items-center gap-1">
                  <CheckCircle2 className={`w-3.5 h-3.5 ${item.ok ? 'text-[#424B35]' : 'text-[#6F7563]/40'}`} />
                  {item.label}
                </span>
              ))}
            </div>
          </div>

          <div>
            <h3 className="font-serif text-lg font-bold text-[#424B35] mb-1">Food Story</h3>
            <p className="text-sm text-[#424B35] leading-relaxed">{cook.bio}</p>
            <div className="flex flex-wrap gap-1.5 mt-2">
              {cook.specialties.map((sp) => (
                <span key={sp} className="rounded-full bg-[#E7E1D5] px-3 py-1 text-xs font-semibold text-[#424B35]">
                  {sp}
                </span>
              ))}
            </div>
          </div>

          <div>
            <h3 className="font-serif text-lg font-bold text-[#424B35] mb-2">
              Menu ({cookMeals.length})
            </h3>
            <div className="grid sm:grid-cols-2 gap-3">
              {cookMeals.map((m) => (
                <button
                  key={m.id}
                  type="button"
                  onClick={() => {
                    onClose();
                    onOpenMeal(m);
                  }}
                  className="text-left bg-[#F0ECE4] hover:bg-[#E7E1D5] rounded-[16px] p-3.5 border border-[#424B35]/15 transition-colors"
                >
                  <div className="flex items-center justify-between gap-2 font-bold text-sm text-[#424B35]">
                    <span className="truncate">{m.title}</span>
                    <span>{formatEur(m.priceCents)}</span>
                  </div>
                  <div className="text-xs text-[#5D6750] mt-1">
                    {m.portionsAvailable > 0 ? `${m.portionsAvailable} portions left` : 'Sold out'} • {m.nextSlotLabel}
                  </div>
                </button>
              ))}
            </div>
          </div>

          {cookReviews.length > 0 && (
            <div>
              <h3 className="font-serif text-lg font-bold text-[#424B35] mb-2">Verified Reviews</h3>
              <div className="space-y-2">
                {cookReviews.map((r) => (
                  <div key={r.id} className="bg-[#F0ECE4] rounded-[14px] p-3 text-sm">
                    <div className="flex justify-between text-xs text-[#5D6750] mb-1">
                      <strong className="text-[#424B35]">{r.authorName}</strong>
                      <span>★ {r.rating}/5</span>
                    </div>
                    <p className="text-[#424B35]">{r.comment}</p>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
