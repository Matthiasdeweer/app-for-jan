import React from 'react';
import {
  MapPin,
  ShieldCheck,
  ArrowRight,
  Sparkles,
  Users,
  ChefHat,
  Utensils,
} from 'lucide-react';
import { Cook, Meal } from '../types/kind';
import { useKind } from '../store/KindContext';
import { MealCard } from './MealCard';
import { CookPortrait, KindStar } from './BrandAssets';

interface ExploreViewProps {
  onNavigateTab: (tab: 'explore' | 'search' | 'orders' | 'community' | 'profile', presetUnder7?: boolean, presetCuisine?: string) => void;
  onBecomeCook: () => void;
  onOpenMeal: (meal: Meal) => void;
  onOpenCook: (cook: Cook) => void;
  onAddToCart: (meal: Meal) => void;
}

export const ExploreView: React.FC<ExploreViewProps> = ({
  onNavigateTab,
  onBecomeCook,
  onOpenMeal,
  onOpenCook,
  onAddToCart,
}) => {
  const {
    cooks,
    meals,
    events,
    selectedArea,
    setSelectedArea,
    favoriteMealIds,
    toggleFavoriteMeal,
    totalPoints,
    zones,
  } = useKind();

  const publishedMeals = meals.filter((m) => m.published);
  const areaMeals =
    selectedArea === 'All Riga'
      ? publishedMeals
      : publishedMeals.filter((m) => m.area === selectedArea);

  const featuredMeals = (areaMeals.length > 0 ? areaMeals : publishedMeals).slice(0, 4);
  const under7Meals = publishedMeals.filter((m) => m.priceCents < 700 && m.portionsAvailable > 0).slice(0, 4);
  const cuisines = Array.from(new Set(publishedMeals.map((m) => m.cuisine)));

  return (
    <div className="space-y-10 pb-8">
      {/* Hero */}
      <section className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-6 sm:p-10 grid lg:grid-cols-12 gap-6 items-center">
        <div className="lg:col-span-7 space-y-4">
          <div className="inline-flex items-center gap-2 rounded-full bg-[#B4FF54] px-3.5 py-1.5 text-xs font-bold text-[#424B35] border border-[#424B35]/15">
            <KindStar size={14} />
            Made with love. Shared with KiNDness. • Riga Pilot Demo
          </div>
          <h1 className="font-serif text-3xl sm:text-5xl font-bold text-[#424B35] leading-[1.1]">
            A taste of home, nearby.
          </h1>
          <p className="text-base sm:text-lg text-[#5D6750] max-w-xl">
            Discover homemade meals from local cooks in Riga. Transparent 14-allergen labels, student-friendly prices, and both pickup & delivery.
          </p>

          <div className="flex flex-wrap gap-3 pt-1">
            <button
              type="button"
              onClick={() => onNavigateTab('search')}
              className="min-h-[48px] px-6 rounded-full bg-[#FF914D] hover:bg-[#E8772F] text-[#424B35] font-bold text-sm sm:text-base inline-flex items-center gap-2 transition-colors"
            >
              Explore meals <ArrowRight className="w-4 h-4" />
            </button>
            <button
              type="button"
              onClick={onBecomeCook}
              className="min-h-[48px] px-6 rounded-full bg-[#E7E1D5] hover:bg-[#F5DF79] text-[#424B35] font-bold text-sm sm:text-base inline-flex items-center gap-2 transition-colors"
            >
              <ChefHat className="w-4 h-4" /> Become a cook
            </button>
          </div>
        </div>

        {/* Area & Quick Filter Card */}
        <div className="lg:col-span-5 bg-[#F0ECE4] rounded-[22px] p-5 border border-[#424B35]/15 space-y-4">
          <div>
            <label htmlFor="explore-area" className="block text-xs font-bold uppercase tracking-wider text-[#5D6750] mb-1.5">
              Riga Neighbourhood
            </label>
            <div className="relative">
              <MapPin className="w-4 h-4 text-[#424B35] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
              <select
                id="explore-area"
                value={selectedArea}
                onChange={(e) => setSelectedArea(e.target.value)}
                className="w-full min-h-[46px] rounded-[14px] bg-[#FFFDF8] border border-[#424B35]/20 pl-10 pr-4 text-[#424B35] font-semibold"
              >
                <option value="All Riga">All Riga (Demo neighbourhoods)</option>
                {zones.map((z) => (
                  <option key={z.name} value={z.name}>
                    {z.name} {z.pilotLaunchZone ? '• Pilot Launch Zone' : '• Demo Zone'}
                  </option>
                ))}
              </select>
            </div>
            <p className="text-[11px] text-[#6F7563] mt-1.5">
              Proposed launch zones: Centrs, Ķīpsala & Āgenskalns. Other areas shown are illustrative demo fixtures.
            </p>
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            <button
              type="button"
              onClick={() => onNavigateTab('search', true)}
              className="min-h-[54px] rounded-[16px] bg-[#F5DF79] hover:bg-[#FF914D]/40 p-3 text-left border border-[#424B35]/15 transition-colors"
            >
              <div className="text-xs font-bold text-[#424B35]">Under €7</div>
              <div className="text-[11px] text-[#5D6750]">Student-friendly meals</div>
            </button>
            <button
              type="button"
              onClick={() => onNavigateTab('community')}
              className="min-h-[54px] rounded-[16px] bg-[#B4FF54]/60 hover:bg-[#B4FF54] p-3 text-left border border-[#424B35]/15 transition-colors"
            >
              <div className="text-xs font-bold text-[#424B35] inline-flex items-center gap-1">
                <KindStar size={12} /> {totalPoints} pts
              </div>
              <div className="text-[11px] text-[#5D6750]">KiNDness Points</div>
            </button>
          </div>
        </div>
      </section>

      {/* Cuisines */}
      <section className="space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="font-serif text-2xl font-bold text-[#424B35] flex items-center gap-2">
            <Utensils className="w-5 h-5 text-[#FF914D]" /> Cuisines in Riga
          </h2>
          <button
            type="button"
            onClick={() => onNavigateTab('search')}
            className="text-sm font-bold text-[#424B35] underline decoration-[#FF914D]"
          >
            View all 15 meals
          </button>
        </div>
        <div className="flex flex-wrap gap-2">
          {cuisines.map((c) => (
            <button
              key={c}
              type="button"
              onClick={() => onNavigateTab('search', false, c)}
              className="min-h-[46px] px-5 rounded-full bg-[#FFFDF8] hover:bg-[#F5DF79] border border-[#424B35]/15 text-sm font-bold text-[#424B35] transition-colors"
            >
              {c}
            </button>
          ))}
        </div>
      </section>

      {/* Featured Meals */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="font-serif text-2xl font-bold text-[#424B35]">
            {selectedArea === 'All Riga' ? 'Featured Homemade Meals' : `Meals in ${selectedArea}`}
          </h2>
          <button
            type="button"
            onClick={() => onNavigateTab('search')}
            className="text-sm font-bold text-[#424B35] hover:text-[#E8772F]"
          >
            See all →
          </button>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {featuredMeals.map((meal) => (
            <MealCard
              key={meal.id}
              meal={meal}
              cook={cooks.find((c) => c.id === meal.cookId)}
              isFavorite={favoriteMealIds.includes(meal.id)}
              onToggleFavorite={toggleFavoriteMeal}
              onOpenMeal={onOpenMeal}
              onOpenCook={onOpenCook}
              onAddToCart={onAddToCart}
            />
          ))}
        </div>
      </section>

      {/* Under €7 */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="font-serif text-2xl font-bold text-[#424B35]">Under €7 Student Picks</h2>
            <p className="text-sm text-[#5D6750]">
              Affordability first: hearty homemade portions between €5.00 and €6.50.
            </p>
          </div>
          <button
            type="button"
            onClick={() => onNavigateTab('search', true)}
            className="text-sm font-bold text-[#424B35] hover:text-[#E8772F]"
          >
            Filter Under €7 →
          </button>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {under7Meals.map((meal) => (
            <MealCard
              key={meal.id}
              meal={meal}
              cook={cooks.find((c) => c.id === meal.cookId)}
              isFavorite={favoriteMealIds.includes(meal.id)}
              onToggleFavorite={toggleFavoriteMeal}
              onOpenMeal={onOpenMeal}
              onOpenCook={onOpenCook}
              onAddToCart={onAddToCart}
            />
          ))}
        </div>
      </section>

      {/* Meet Your Home Cooks */}
      <section className="space-y-4">
        <h2 className="font-serif text-2xl font-bold text-[#424B35]">Meet Your Home Cooks</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {cooks.map((cook) => (
            <button
              key={cook.id}
              type="button"
              onClick={() => onOpenCook(cook)}
              className="text-left bg-[#FFFDF8] hover:bg-[#E7E1D5]/50 rounded-[22px] border border-[#424B35]/15 p-4 flex items-start gap-3.5 transition-colors"
            >
              <CookPortrait cook={cook} size={56} />
              <div className="min-w-0 flex-1">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-serif font-bold text-base text-[#424B35] truncate">{cook.name}</span>
                  <span
                    className={`text-[11px] font-bold px-2.5 py-0.5 rounded-full ${
                      cook.verificationStatus === 'approved'
                        ? 'bg-[#B4FF54] text-[#424B35]'
                        : 'bg-[#F5DF79] text-[#424B35]'
                    }`}
                  >
                    {cook.verificationStatus === 'approved' ? 'Verified' : 'Pending'}
                  </span>
                </div>
                <div className="text-xs text-[#5D6750]">
                  {cook.cuisine} • {cook.area} • ★ {cook.rating.toFixed(1)}
                </div>
                <p className="text-xs text-[#424B35] line-clamp-2 mt-1.5">{cook.bio}</p>
              </div>
            </button>
          ))}
        </div>
      </section>

      {/* Community Preview & Safety Banner */}
      <section className="grid md:grid-cols-2 gap-4">
        <div className="bg-[#424B35] text-[#FFFDF8] rounded-[22px] p-6 flex flex-col justify-between gap-4">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-1.5 text-xs font-bold text-[#B4FF54] uppercase tracking-wider">
              <Users className="w-4 h-4" /> Community Tables
            </div>
            <h3 className="font-serif text-2xl font-bold">Reverse Restaurants & Workshops</h3>
            <p className="text-sm text-[#E7E1D5]">
              {events.length} upcoming demo gatherings in Riga — from dumpling folding to Erasmus winter supras.
            </p>
          </div>
          <button
            type="button"
            onClick={() => onNavigateTab('community')}
            className="min-h-[46px] self-start px-5 rounded-full bg-[#B4FF54] text-[#424B35] font-bold text-sm inline-flex items-center gap-2"
          >
            Explore Community & Points <Sparkles className="w-4 h-4" />
          </button>
        </div>

        <div className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-6 flex flex-col justify-between gap-4">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-1.5 text-xs font-bold text-[#5D6750] uppercase tracking-wider">
              <ShieldCheck className="w-4 h-4 text-[#FF914D]" /> Food Safety & Allergens
            </div>
            <h3 className="font-serif text-2xl font-bold text-[#424B35]">
              Every 14 EU allergens declared upfront
            </h3>
            <p className="text-sm text-[#5D6750]">
              We show declared allergens separately from unknown kitchen cross-contact, plus storage & reheating notes before checkout.
            </p>
          </div>
          <span className="text-xs font-semibold text-[#6F7563]">
            Demo prototype: fictional cooks & illustrative assets. Real launch requires PVD/VID/GDPR sign-off.
          </span>
        </div>
      </section>
    </div>
  );
};
