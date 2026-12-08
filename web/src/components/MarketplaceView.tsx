import React, { useMemo, useState } from 'react';
import { Search, SlidersHorizontal, RotateCcw } from 'lucide-react';
import { Cook, FulfilmentMode, Meal } from '../types/kind';
import { useKind } from '../store/KindContext';
import { MealCard } from './MealCard';

interface MarketplaceViewProps {
  initialUnder7?: boolean;
  initialCuisine?: string;
  onOpenMeal: (meal: Meal) => void;
  onOpenCook: (cook: Cook) => void;
  onAddToCart: (meal: Meal) => void;
}

export const MarketplaceView: React.FC<MarketplaceViewProps> = ({
  initialUnder7 = false,
  initialCuisine = 'All',
  onOpenMeal,
  onOpenCook,
  onAddToCart,
}) => {
  const { meals, cooks, zones, selectedArea, setSelectedArea, favoriteMealIds, toggleFavoriteMeal } =
    useKind();

  const [query, setQuery] = useState('');
  const [under7Only, setUnder7Only] = useState(initialUnder7);
  const [cuisine, setCuisine] = useState(initialCuisine);
  const [dietary, setDietary] = useState('All');
  const [mode, setMode] = useState<'all' | FulfilmentMode>('all');
  const [availableOnly, setAvailableOnly] = useState(false);
  const [sortBy, setSortBy] = useState<'recommended' | 'price_asc' | 'rating_desc'>('recommended');

  const publishedMeals = useMemo(() => meals.filter((m) => m.published), [meals]);
  const cuisines = useMemo(() => ['All', ...Array.from(new Set(publishedMeals.map((m) => m.cuisine)))], [publishedMeals]);
  const dietaryOptions = ['All', 'Vegetarian', 'Plant-Based', 'High Protein'];

  const activeFilterCount =
    (query.trim() ? 1 : 0) +
    (under7Only ? 1 : 0) +
    (cuisine !== 'All' ? 1 : 0) +
    (dietary !== 'All' ? 1 : 0) +
    (selectedArea !== 'All Riga' ? 1 : 0) +
    (mode !== 'all' ? 1 : 0) +
    (availableOnly ? 1 : 0);

  const resetFilters = () => {
    setQuery('');
    setUnder7Only(false);
    setCuisine('All');
    setDietary('All');
    setSelectedArea('All Riga');
    setMode('all');
    setAvailableOnly(false);
    setSortBy('recommended');
  };

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    const list = publishedMeals.filter((m) => {
      const cook = cooks.find((c) => c.id === m.cookId);
      if (q) {
        const hay = `${m.title} ${m.cuisine} ${m.area} ${m.ingredients.join(' ')} ${cook?.name ?? ''}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      if (under7Only && m.priceCents >= 700) return false;
      if (cuisine !== 'All' && m.cuisine !== cuisine) return false;
      if (dietary !== 'All' && !m.dietaryTags.includes(dietary)) return false;
      if (selectedArea !== 'All Riga' && m.area !== selectedArea) return false;
      if (mode !== 'all' && !m.fulfilmentModes.includes(mode)) return false;
      if (availableOnly && (m.portionsAvailable <= 0 || cook?.verificationStatus !== 'approved')) {
        return false;
      }
      return true;
    });

    if (sortBy === 'price_asc') {
      return [...list].sort((a, b) => a.priceCents - b.priceCents);
    }
    if (sortBy === 'rating_desc') {
      return [...list].sort((a, b) => b.rating - a.rating);
    }
    return list;
  }, [publishedMeals, cooks, query, under7Only, cuisine, dietary, selectedArea, mode, availableOnly, sortBy]);

  return (
    <div className="space-y-6 pb-8">
      <div className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-4 sm:p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h1 className="font-serif text-2xl sm:text-3xl font-bold text-[#424B35]">
              Marketplace
            </h1>
            <p className="text-sm text-[#5D6750]">
              {filtered.length} meal{filtered.length === 1 ? '' : 's'} shown • Pending cooks are preview-only until Admin approval
            </p>
          </div>
          {activeFilterCount > 0 && (
            <button
              type="button"
              onClick={resetFilters}
              className="min-h-[46px] px-4 rounded-full bg-[#E7E1D5] hover:bg-[#F5DF79] text-xs font-bold text-[#424B35] inline-flex items-center gap-1.5"
            >
              <RotateCcw className="w-3.5 h-3.5" /> Reset ({activeFilterCount})
            </button>
          )}
        </div>

        {/* Search & Sort */}
        <div className="grid grid-cols-1 md:grid-cols-12 gap-3">
          <div className="md:col-span-7 relative">
            <Search className="w-4 h-4 text-[#5D6750] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search meal, ingredient, cuisine, or cook..."
              aria-label="Search meals"
              className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 pl-10 pr-4 text-[#424B35]"
            />
          </div>

          <div className="md:col-span-3">
            <select
              aria-label="Filter by Riga area"
              value={selectedArea}
              onChange={(e) => setSelectedArea(e.target.value)}
              className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5 text-[#424B35] font-medium"
            >
              <option value="All Riga">All Riga</option>
              {zones.map((z) => (
                <option key={z.name} value={z.name}>
                  {z.name}
                </option>
              ))}
            </select>
          </div>

          <div className="md:col-span-2">
            <select
              aria-label="Sort meals"
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value as typeof sortBy)}
              className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5 text-[#424B35] font-medium"
            >
              <option value="recommended">Recommended</option>
              <option value="price_asc">Price: Low to High</option>
              <option value="rating_desc">Top Rated</option>
            </select>
          </div>
        </div>

        {/* Filter Chips */}
        <div className="flex flex-wrap items-center gap-2">
          <span className="inline-flex items-center gap-1 text-xs font-bold text-[#5D6750] mr-1">
            <SlidersHorizontal className="w-3.5 h-3.5" /> Filters:
          </span>

          <button
            type="button"
            onClick={() => setUnder7Only((v) => !v)}
            className={`min-h-[40px] px-4 rounded-full text-xs font-bold border transition-colors ${
              under7Only
                ? 'bg-[#B4FF54] border-[#424B35] text-[#424B35]'
                : 'bg-[#F0ECE4] border-[#424B35]/15 text-[#424B35]'
            }`}
          >
            Under €7
          </button>

          <button
            type="button"
            onClick={() => setAvailableOnly((v) => !v)}
            className={`min-h-[40px] px-4 rounded-full text-xs font-bold border transition-colors ${
              availableOnly
                ? 'bg-[#B4FF54] border-[#424B35] text-[#424B35]'
                : 'bg-[#F0ECE4] border-[#424B35]/15 text-[#424B35]'
            }`}
          >
            Orderable now
          </button>

          <select
            aria-label="Filter by cuisine"
            value={cuisine}
            onChange={(e) => setCuisine(e.target.value)}
            className="min-h-[40px] rounded-full bg-[#F0ECE4] border border-[#424B35]/15 px-3.5 text-xs font-bold text-[#424B35]"
          >
            {cuisines.map((c) => (
              <option key={c} value={c}>
                Cuisine: {c}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by dietary tag"
            value={dietary}
            onChange={(e) => setDietary(e.target.value)}
            className="min-h-[40px] rounded-full bg-[#F0ECE4] border border-[#424B35]/15 px-3.5 text-xs font-bold text-[#424B35]"
          >
            {dietaryOptions.map((d) => (
              <option key={d} value={d}>
                Dietary: {d}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by fulfilment mode"
            value={mode}
            onChange={(e) => setMode(e.target.value as typeof mode)}
            className="min-h-[40px] rounded-full bg-[#F0ECE4] border border-[#424B35]/15 px-3.5 text-xs font-bold text-[#424B35]"
          >
            <option value="all">Pickup & Delivery</option>
            <option value="pickup">Pickup only</option>
            <option value="delivery">Delivery eligible</option>
          </select>
        </div>
      </div>

      {filtered.length === 0 ? (
        <div className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-10 text-center space-y-3">
          <h2 className="font-serif text-xl font-bold text-[#424B35]">No matching meals found</h2>
          <p className="text-sm text-[#5D6750]">
            Try clearing one of your filters or switching back to All Riga.
          </p>
          <button
            type="button"
            onClick={resetFilters}
            className="min-h-[46px] px-6 rounded-full bg-[#FF914D] text-[#424B35] font-bold text-sm"
          >
            Reset all filters
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {filtered.map((meal) => (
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
      )}
    </div>
  );
};
