import React, { useState } from 'react';
import {
  X,
  ShieldCheck,
  AlertTriangle,
  MapPin,
  Clock,
  Minus,
  Plus,
  ThermometerSnowflake,
  Flame,
  PackageCheck,
} from 'lucide-react';
import { Cook, EU_ALLERGENS, Meal, Review } from '../types/kind';
import { formatEur } from '../lib/pricing';
import { MealIllustration } from './BrandAssets';

interface MealDetailModalProps {
  meal: Meal;
  cook?: Cook;
  reviews: Review[];
  onClose: () => void;
  onOpenCook: (cook: Cook) => void;
  onAddToCart: (meal: Meal, quantity: number) => void;
}

export const MealDetailModal: React.FC<MealDetailModalProps> = ({
  meal,
  cook,
  reviews,
  onClose,
  onOpenCook,
  onAddToCart,
}) => {
  const [quantity, setQuantity] = useState(1);
  const isApproved = cook?.verificationStatus === 'approved';
  const isSoldOut = meal.portionsAvailable <= 0;
  const canOrder = isApproved && meal.published && !isSoldOut;

  const mealReviews = reviews.filter((r) => r.mealId === meal.id);

  return (
    <div
      className="fixed inset-0 z-50 bg-[#424B35]/50 backdrop-blur-xs flex items-end sm:items-center justify-center p-0 sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="meal-detail-title"
    >
      <div className="bg-[#FFFDF8] w-full sm:max-w-2xl max-h-[92vh] overflow-y-auto rounded-t-[22px] sm:rounded-[22px] border border-[#424B35]/20 shadow-xl">
        <div className="sticky top-0 z-10 bg-[#FFFDF8]/95 backdrop-blur-xs px-5 py-3.5 border-b border-[#424B35]/10 flex items-center justify-between">
          <span className="text-xs font-bold uppercase tracking-wider text-[#5D6750]">
            {meal.cuisine} • {meal.area}
          </span>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close meal details"
            className="min-h-[46px] min-w-[46px] rounded-full bg-[#E7E1D5] hover:bg-[#F5DF79] flex items-center justify-center text-[#424B35]"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-5 space-y-5">
          <MealIllustration
            illustrationKey={meal.illustrationKey}
            title={meal.title}
            className="h-52 w-full rounded-[22px] border border-[#424B35]/15"
          />

          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h2 id="meal-detail-title" className="font-serif text-2xl sm:text-3xl font-bold text-[#424B35]">
                {meal.title}
              </h2>
              <p className="text-sm text-[#5D6750] mt-1">
                Portion: <strong className="text-[#424B35]">{meal.portionSize}</strong> • ★ {meal.rating.toFixed(1)} ({meal.reviewCount} demo reviews)
              </p>
            </div>
            <div className="text-right">
              <div className="font-serif text-2xl font-bold text-[#424B35]">{formatEur(meal.priceCents)}</div>
              <div className="text-xs text-[#5D6750]">+ €0.80 service fee at checkout</div>
            </div>
          </div>

          <p className="text-sm sm:text-base text-[#424B35] leading-relaxed">{meal.description}</p>

          {cook && (
            <div className="bg-[#F0ECE4] rounded-[18px] p-4 border border-[#424B35]/15 flex flex-wrap items-center justify-between gap-3">
              <div>
                <div className="flex items-center gap-2 font-bold text-[#424B35]">
                  {isApproved ? (
                    <ShieldCheck className="w-4 h-4 text-[#424B35]" />
                  ) : (
                    <AlertTriangle className="w-4 h-4 text-[#E8772F]" />
                  )}
                  Prepared by {cook.name}
                </div>
                <div className="text-xs text-[#5D6750] mt-0.5">
                  <MapPin className="w-3.5 h-3.5 inline mr-1" />
                  {cook.area} • {isApproved ? 'Verified home cook (demo)' : 'Pending verification — preview only'}
                </div>
              </div>
              <button
                type="button"
                onClick={() => onOpenCook(cook)}
                className="min-h-[46px] px-4 rounded-full bg-[#FFFDF8] border border-[#424B35]/20 text-sm font-bold text-[#424B35] hover:bg-[#E7E1D5]"
              >
                Cook profile
              </button>
            </div>
          )}

          {/* Ingredients & 14 EU Allergens */}
          <section className="bg-[#F0ECE4] rounded-[18px] p-4 border border-[#424B35]/15 space-y-3">
            <h3 className="font-serif text-lg font-bold text-[#424B35] flex items-center gap-2">
              <AlertTriangle className="w-5 h-5 text-[#E8772F]" />
              Ingredients & 14 EU Allergens
            </h3>
            <p className="text-sm text-[#424B35]">
              <strong>Ingredients:</strong> {meal.ingredients.join(', ')}.
            </p>

            {meal.crossContactUnknown && (
              <div className="rounded-[14px] bg-[#F5DF79] border border-[#424B35]/25 p-3 text-xs sm:text-sm font-semibold text-[#424B35]">
                Cross-contact warning: Prepared in a home kitchen; trace cross-contact with other allergens is unknown. Never assume allergen-free.
              </div>
            )}

            {meal.allergenNotes && (
              <p className="text-xs text-[#5D6750] font-medium">{meal.allergenNotes}</p>
            )}

            <div className="grid grid-cols-2 sm:grid-cols-3 gap-1.5 text-xs">
              {EU_ALLERGENS.map((al) => {
                const present = meal.declaredAllergens.includes(al.key);
                return (
                  <div
                    key={al.key}
                    className={`px-2.5 py-1.5 rounded-[10px] border flex items-center justify-between gap-1 ${
                      present
                        ? 'bg-[#FF914D]/25 border-[#E8772F] font-bold text-[#424B35]'
                        : 'bg-[#FFFDF8] border-[#424B35]/10 text-[#6F7563]'
                    }`}
                  >
                    <span className="truncate">{al.label}</span>
                    <span>{present ? 'Yes' : meal.crossContactUnknown ? 'Unknown' : 'No'}</span>
                  </div>
                );
              })}
            </div>
          </section>

          {/* Storage, Reheating & Fulfilment */}
          <div className="grid sm:grid-cols-2 gap-3 text-xs sm:text-sm">
            <div className="bg-[#F0ECE4] rounded-[16px] p-3.5 border border-[#424B35]/10 space-y-1">
              <div className="font-bold text-[#424B35] flex items-center gap-1.5">
                <ThermometerSnowflake className="w-4 h-4" /> Storage
              </div>
              <p className="text-[#5D6750]">{meal.storageNotes}</p>
            </div>
            <div className="bg-[#F0ECE4] rounded-[16px] p-3.5 border border-[#424B35]/10 space-y-1">
              <div className="font-bold text-[#424B35] flex items-center gap-1.5">
                <Flame className="w-4 h-4" /> Reheating
              </div>
              <p className="text-[#5D6750]">{meal.reheatingNotes}</p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-3 text-xs text-[#5D6750]">
            <span className="inline-flex items-center gap-1.5">
              <Clock className="w-4 h-4" /> {meal.nextSlotLabel} ({meal.orderCutoffLabel})
            </span>
            <span className="inline-flex items-center gap-1.5">
              <PackageCheck className="w-4 h-4" /> {meal.packagingNote}
            </span>
          </div>

          {/* Verified Reviews */}
          {mealReviews.length > 0 && (
            <section className="space-y-2 pt-2 border-t border-[#424B35]/10">
              <h3 className="font-serif text-base font-bold text-[#424B35]">Verified Demo Order Reviews</h3>
              {mealReviews.map((rev) => (
                <div key={rev.id} className="bg-[#F0ECE4] rounded-[14px] p-3 text-sm">
                  <div className="flex items-center justify-between text-xs text-[#5D6750] mb-1">
                    <span className="font-bold text-[#424B35]">{rev.authorName}</span>
                    <span>★ {rev.rating}/5 • {rev.createdAt}</span>
                  </div>
                  <p className="text-[#424B35]">{rev.comment}</p>
                </div>
              ))}
            </section>
          )}

          {/* Action Bar */}
          <div className="sticky bottom-0 bg-[#FFFDF8] pt-3 pb-2 border-t border-[#424B35]/15 flex flex-wrap items-center justify-between gap-3">
            <div className="inline-flex items-center gap-2 bg-[#E7E1D5] rounded-full p-1">
              <button
                type="button"
                aria-label="Decrease quantity"
                onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                className="min-h-[46px] min-w-[46px] rounded-full bg-[#FFFDF8] flex items-center justify-center text-[#424B35]"
              >
                <Minus className="w-4 h-4" />
              </button>
              <span className="w-8 text-center font-bold text-[#424B35]">{quantity}</span>
              <button
                type="button"
                aria-label="Increase quantity"
                disabled={quantity >= Math.max(1, meal.portionsAvailable)}
                onClick={() => setQuantity((q) => Math.min(meal.portionsAvailable, q + 1))}
                className="min-h-[46px] min-w-[46px] rounded-full bg-[#FFFDF8] flex items-center justify-center text-[#424B35] disabled:opacity-40"
              >
                <Plus className="w-4 h-4" />
              </button>
            </div>

            <button
              type="button"
              disabled={!canOrder}
              onClick={() => {
                onAddToCart(meal, quantity);
                onClose();
              }}
              className={`min-h-[48px] flex-1 sm:flex-initial px-6 rounded-full font-bold text-sm sm:text-base transition-colors ${
                canOrder
                  ? 'bg-[#FF914D] hover:bg-[#E8772F] text-[#424B35]'
                  : 'bg-[#E7E1D5] text-[#6F7563] cursor-not-allowed'
              }`}
            >
              {!isApproved
                ? 'Pending Cook Verification (Preview Only)'
                : isSoldOut
                ? 'Sold Out'
                : `Add ${quantity} to cart • ${formatEur(meal.priceCents * quantity)}`}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
