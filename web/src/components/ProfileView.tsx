import React from 'react';
import { Heart, Users, ChefHat, ShieldCheck, HelpCircle } from 'lucide-react';
import { Cook, Meal } from '../types/kind';
import { useKind } from '../store/KindContext';
import { MealCard } from './MealCard';
import { CookPortrait } from './BrandAssets';

interface ProfileViewProps {
  onOpenMeal: (meal: Meal) => void;
  onOpenCook: (cook: Cook) => void;
  onAddToCart: (meal: Meal) => void;
  onOpenCommunity: () => void;
  onOpenCookWorkspace: () => void;
}

export const ProfileView: React.FC<ProfileViewProps> = ({
  onOpenMeal,
  onOpenCook,
  onAddToCart,
  onOpenCommunity,
  onOpenCookWorkspace,
}) => {
  const {
    meals,
    cooks,
    favoriteMealIds,
    followedCookIds,
    toggleFavoriteMeal,
    totalPoints,
  } = useKind();

  const favMeals = meals.filter((m) => favoriteMealIds.includes(m.id));
  const followedCooks = cooks.filter((c) => followedCookIds.includes(c.id));

  return (
    <div className="space-y-8 pb-8">
      <section className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <span className="text-xs font-bold uppercase tracking-wider text-[#5D6750]">
            Demo Customer Account
          </span>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-[#424B35]">
            Marta L. (Erasmus+ Student)
          </h1>
          <p className="text-sm text-[#5D6750]">
            Riga Centrs • {totalPoints} KiNDness Points • {favMeals.length} saved meals
          </p>
        </div>

        <div className="flex flex-wrap gap-2.5">
          <button
            type="button"
            onClick={onOpenCommunity}
            className="min-h-[46px] px-4 rounded-full bg-[#B4FF54] text-[#424B35] font-bold text-xs sm:text-sm inline-flex items-center gap-1.5"
          >
            <Users className="w-4 h-4" /> Community & Points
          </button>
          <button
            type="button"
            onClick={onOpenCookWorkspace}
            className="min-h-[46px] px-4 rounded-full bg-[#E7E1D5] hover:bg-[#F5DF79] text-[#424B35] font-bold text-xs sm:text-sm inline-flex items-center gap-1.5"
          >
            <ChefHat className="w-4 h-4" /> Become a Cook
          </button>
        </div>
      </section>

      {/* Followed Cooks */}
      <section className="space-y-3">
        <h2 className="font-serif text-xl font-bold text-[#424B35]">Followed Home Cooks ({followedCooks.length})</h2>
        {followedCooks.length === 0 ? (
          <p className="text-sm text-[#5D6750]">You haven’t followed any cooks yet.</p>
        ) : (
          <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-3">
            {followedCooks.map((c) => (
              <button
                key={c.id}
                type="button"
                onClick={() => onOpenCook(c)}
                className="text-left bg-[#FFFDF8] rounded-[18px] border border-[#424B35]/15 p-4 flex items-center gap-3"
              >
                <CookPortrait cook={c} size={48} />
                <div>
                  <div className="font-bold text-sm text-[#424B35]">{c.name}</div>
                  <div className="text-xs text-[#5D6750]">
                    {c.cuisine} • {c.area}
                  </div>
                </div>
              </button>
            ))}
          </div>
        )}
      </section>

      {/* Saved Meals */}
      <section className="space-y-3">
        <h2 className="font-serif text-xl font-bold text-[#424B35] flex items-center gap-2">
          <Heart className="w-5 h-5 text-[#FF914D]" /> Saved Meals ({favMeals.length})
        </h2>
        {favMeals.length === 0 ? (
          <p className="text-sm text-[#5D6750]">Tap the heart on any meal to save it here.</p>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {favMeals.map((m) => (
              <MealCard
                key={m.id}
                meal={m}
                cook={cooks.find((c) => c.id === m.cookId)}
                isFavorite={true}
                onToggleFavorite={toggleFavoriteMeal}
                onOpenMeal={onOpenMeal}
                onOpenCook={onOpenCook}
                onAddToCart={onAddToCart}
              />
            ))}
          </div>
        )}
      </section>

      {/* Trust & Safety + Help */}
      <section className="grid sm:grid-cols-2 gap-4">
        <div className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-5 space-y-2">
          <h3 className="font-serif text-lg font-bold text-[#424B35] flex items-center gap-2">
            <ShieldCheck className="w-5 h-5 text-[#424B35]" /> Trust & Safety
          </h3>
          <p className="text-xs sm:text-sm text-[#5D6750]">
            Local cooks are independent sellers. Private addresses & verification files are never exposed publicly. Production launch requires PVD, VID, and GDPR sign-off.
          </p>
        </div>
        <div className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-5 space-y-2">
          <h3 className="font-serif text-lg font-bold text-[#424B35] flex items-center gap-2">
            <HelpCircle className="w-5 h-5 text-[#FF914D]" /> Demo Support & Info
          </h3>
          <p className="text-xs sm:text-sm text-[#5D6750]">
            Use the Demo Role Switch in the top bar to test Customer checkout, Cook order acceptance/menu management, and Admin verification/refunds.
          </p>
        </div>
      </section>
    </div>
  );
};
