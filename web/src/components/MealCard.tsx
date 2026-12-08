import React from 'react';
import { Heart, MapPin, ShieldCheck, Clock, Plus, AlertTriangle } from 'lucide-react';
import { Cook, Meal } from '../types/kind';
import { formatEur } from '../lib/pricing';
import { MealIllustration } from './BrandAssets';

interface MealCardProps {
  meal: Meal;
  cook?: Cook;
  isFavorite: boolean;
  onToggleFavorite: (mealId: string) => void;
  onOpenMeal: (meal: Meal) => void;
  onOpenCook: (cook: Cook) => void;
  onAddToCart: (meal: Meal) => void;
}

export const MealCard: React.FC<MealCardProps> = ({
  meal,
  cook,
  isFavorite,
  onToggleFavorite,
  onOpenMeal,
  onOpenCook,
  onAddToCart,
}) => {
  const isApproved = cook?.verificationStatus === 'approved';
  const isSoldOut = meal.portionsAvailable <= 0;
  const canOrder = isApproved && meal.published && !isSoldOut;

  return (
    <article className="group bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 overflow-hidden flex flex-col transition-shadow hover:shadow-md">
      <div className="relative">
        <button
          type="button"
          onClick={() => onOpenMeal(meal)}
          className="block w-full text-left focus-visible:outline-2 focus-visible:outline-[#424B35]"
          aria-label={`View details for ${meal.title}`}
        >
          <MealIllustration
            illustrationKey={meal.illustrationKey}
            title={meal.title}
            className="h-44 w-full"
          />
        </button>

        <button
          type="button"
          onClick={() => onToggleFavorite(meal.id)}
          aria-label={isFavorite ? `Remove ${meal.title} from favourites` : `Save ${meal.title} to favourites`}
          className="absolute top-3 right-3 min-h-[46px] min-w-[46px] rounded-full bg-[#FFFDF8]/95 border border-[#424B35]/15 flex items-center justify-center text-[#424B35] hover:bg-[#F5DF79] transition-colors"
        >
          <Heart className={`w-5 h-5 ${isFavorite ? 'fill-[#FF914D] text-[#FF914D]' : ''}`} />
        </button>

        <div className="absolute top-3 left-3 flex flex-wrap gap-1.5">
          <span className="rounded-full bg-[#424B35] text-[#FFFDF8] px-3 py-1 text-xs font-bold">
            {formatEur(meal.priceCents)}
          </span>
          {meal.priceCents < 700 && (
            <span className="rounded-full bg-[#B4FF54] text-[#424B35] px-2.5 py-1 text-xs font-bold border border-[#424B35]/15">
              Under €7
            </span>
          )}
        </div>
      </div>

      <div className="p-4 flex-1 flex flex-col gap-2.5">
        <div className="flex items-start justify-between gap-2">
          <button
            type="button"
            onClick={() => onOpenMeal(meal)}
            className="text-left font-serif text-lg font-bold leading-snug text-[#424B35] hover:text-[#E8772F]"
          >
            {meal.title}
          </button>
          <span className="shrink-0 text-xs font-bold bg-[#E7E1D5] text-[#424B35] px-2 py-1 rounded-full">
            ★ {meal.rating.toFixed(1)} ({meal.reviewCount})
          </span>
        </div>

        <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-[#5D6750]">
          {cook && (
            <button
              type="button"
              onClick={() => onOpenCook(cook)}
              className="inline-flex items-center gap-1 font-semibold text-[#424B35] underline decoration-[#424B35]/30 hover:decoration-[#FF914D]"
            >
              {isApproved ? (
                <ShieldCheck className="w-3.5 h-3.5 text-[#424B35]" aria-hidden="true" />
              ) : (
                <AlertTriangle className="w-3.5 h-3.5 text-[#E8772F]" aria-hidden="true" />
              )}
              {cook.name}
            </button>
          )}
          <span className="inline-flex items-center gap-1">
            <MapPin className="w-3.5 h-3.5" aria-hidden="true" />
            {meal.area}
          </span>
          <span>• {meal.cuisine}</span>
        </div>

        <div className="flex flex-wrap gap-1.5 text-[11px]">
          {meal.dietaryTags.slice(0, 3).map((tag) => (
            <span
              key={tag}
              className="rounded-full bg-[#F0ECE4] text-[#424B35] px-2.5 py-0.5 font-medium border border-[#424B35]/10"
            >
              {tag}
            </span>
          ))}
        </div>

        <div className="mt-auto pt-2 border-t border-[#424B35]/10 flex items-center justify-between gap-2">
          <div className="text-xs text-[#5D6750]">
            <div className="inline-flex items-center gap-1 font-medium">
              <Clock className="w-3.5 h-3.5" aria-hidden="true" />
              {meal.nextSlotLabel}
            </div>
            <div className="text-[11px]">
              {!isApproved ? (
                <span className="font-semibold text-[#E8772F]">
                  Preview only • Pending verification
                </span>
              ) : isSoldOut ? (
                <span className="font-semibold text-[#B93838]">Sold out for this batch</span>
              ) : (
                <span>
                  {meal.portionsAvailable} left • {meal.fulfilmentModes.join(' / ')}
                </span>
              )}
            </div>
          </div>

          <button
            type="button"
            disabled={!canOrder}
            onClick={() => onAddToCart(meal)}
            className={`min-h-[46px] px-4 rounded-full text-sm font-bold inline-flex items-center gap-1.5 transition-colors ${
              canOrder
                ? 'bg-[#FF914D] hover:bg-[#E8772F] text-[#424B35]'
                : 'bg-[#E7E1D5] text-[#6F7563] cursor-not-allowed'
            }`}
          >
            <Plus className="w-4 h-4" aria-hidden="true" />
            {!isApproved ? 'Preview' : isSoldOut ? 'Sold out' : 'Add'}
          </button>
        </div>
      </div>
    </article>
  );
};
