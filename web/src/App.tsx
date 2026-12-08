import React, { useState } from 'react';
import {
  Home,
  Search,
  Receipt,
  User,
  ShoppingBag,
  Users,
  ChefHat,
  Shield,
  MapPin,
} from 'lucide-react';
import { KindProvider, useKind } from './store/KindContext';
import { Cook, Meal, Order, Role } from './types/kind';
import { KindStar, KindWordmark } from './components/BrandAssets';
import { ExploreView } from './components/ExploreView';
import { MarketplaceView } from './components/MarketplaceView';
import { OrdersView } from './components/OrdersView';
import { CommunityView } from './components/CommunityView';
import { ProfileView } from './components/ProfileView';
import { CookWorkspace } from './components/CookWorkspace';
import { AdminWorkspace } from './components/AdminWorkspace';
import { MealDetailModal } from './components/MealDetailModal';
import { CookProfileModal } from './components/CookProfileModal';
import { CartCheckoutDrawer } from './components/CartCheckoutDrawer';

type CustomerTab = 'explore' | 'search' | 'orders' | 'community' | 'profile';

const KiNDAppShell: React.FC = () => {
  const {
    role,
    setRole,
    cart,
    cooks,
    meals,
    reviews,
    zones,
    selectedArea,
    setSelectedArea,
    totalPoints,
    followedCookIds,
    toggleFollowCook,
    addToCart,
    isSupabaseConfigured,
  } = useKind();

  const [customerTab, setCustomerTab] = useState<CustomerTab>('explore');
  const [searchPresetUnder7, setSearchPresetUnder7] = useState(false);
  const [searchPresetCuisine, setSearchPresetCuisine] = useState('All');
  const [cookInitialView, setCookInitialView] = useState<'dashboard' | 'onboarding'>('dashboard');

  const [selectedMeal, setSelectedMeal] = useState<Meal | null>(null);
  const [selectedCook, setSelectedCook] = useState<Cook | null>(null);
  const [cartOpen, setCartOpen] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const [cartConflict, setCartConflict] = useState<{
    meal: Meal;
    quantity: number;
    existingCookName: string;
  } | null>(null);

  const cartItemCount = cart.items.reduce((sum, i) => sum + i.quantity, 0);

  const showToast = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast((curr) => (curr === msg ? null : curr)), 4000);
  };

  const handleAddToCart = (meal: Meal, quantity = 1) => {
    const res = addToCart(meal.id, quantity, false);
    if (res.ok) {
      showToast(`Added ${quantity}x ${meal.title} to your basket.`);
    } else if (res.conflictCookName) {
      setCartConflict({ meal, quantity, existingCookName: res.conflictCookName });
    } else if (res.error) {
      showToast(res.error);
    }
  };

  const handleNavigateCustomerTab = (
    tab: CustomerTab,
    presetUnder7 = false,
    presetCuisine = 'All'
  ) => {
    setRole('customer');
    setSearchPresetUnder7(presetUnder7);
    setSearchPresetCuisine(presetCuisine);
    setCustomerTab(tab);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleBecomeCook = () => {
    setCookInitialView('onboarding');
    setRole('cook');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleOrderSuccess = (order: Order) => {
    setRole('customer');
    setCustomerTab('orders');
    showToast(`Mock order ${order.reference} placed! Switch to Cook to accept it.`);
  };

  return (
    <div className="min-h-screen flex flex-col bg-[#F0ECE4] text-[#424B35]">
      {/* Demo Mode & Role Switch Banner */}
      <div className="bg-[#424B35] text-[#FFFDF8] text-xs py-2 px-4">
        <div className="max-w-[1240px] mx-auto flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <span className="rounded-full bg-[#B4FF54] text-[#424B35] px-2.5 py-0.5 font-bold text-[11px]">
              DEMO MODE
            </span>
            <span className="text-[#E7E1D5]">
              {isSupabaseConfigured
                ? 'Supabase configured + local sync'
                : 'Synchronized local store (Customer, Cook & Admin share live state)'}
            </span>
          </div>

          <div className="flex items-center gap-1.5" role="group" aria-label="Demo Role Switch">
            <span className="text-[#E7E1D5] mr-1 hidden sm:inline">Demo Role:</span>
            {(['customer', 'cook', 'admin'] as Role[]).map((r) => (
              <button
                key={r}
                type="button"
                onClick={() => {
                  if (r === 'cook') setCookInitialView('dashboard');
                  setRole(r);
                }}
                className={`px-3 py-1 rounded-full font-bold capitalize transition-colors ${
                  role === r
                    ? 'bg-[#FF914D] text-[#424B35]'
                    : 'bg-[#5D6750] text-[#FFFDF8] hover:bg-[#6F7563]'
                }`}
              >
                {r}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* Sticky Header */}
      <header className="sticky top-0 z-30 bg-[#F0ECE4]/95 backdrop-blur-xs border-b border-[#424B35]/15">
        <div className="max-w-[1240px] mx-auto px-4 h-16 flex items-center justify-between gap-3">
          <div className="flex items-center gap-6">
            <button
              type="button"
              onClick={() => handleNavigateCustomerTab('explore')}
              className="flex items-center focus-visible:outline-2"
              aria-label="KiND Home"
            >
              <KindWordmark height={32} />
            </button>

            <nav className="hidden md:flex items-center gap-1" aria-label="Main navigation">
              <button
                type="button"
                onClick={() => handleNavigateCustomerTab('search')}
                className={`min-h-[42px] px-3.5 rounded-full text-sm font-bold ${
                  role === 'customer' && customerTab === 'search'
                    ? 'bg-[#E7E1D5]'
                    : 'hover:bg-[#E7E1D5]/60'
                }`}
              >
                Meals
              </button>
              <button
                type="button"
                onClick={() => handleNavigateCustomerTab('explore')}
                className={`min-h-[42px] px-3.5 rounded-full text-sm font-bold ${
                  role === 'customer' && customerTab === 'explore'
                    ? 'bg-[#E7E1D5]'
                    : 'hover:bg-[#E7E1D5]/60'
                }`}
              >
                Home cooks
              </button>
              <button
                type="button"
                onClick={() => handleNavigateCustomerTab('community')}
                className={`min-h-[42px] px-3.5 rounded-full text-sm font-bold inline-flex items-center gap-1.5 ${
                  role === 'customer' && customerTab === 'community'
                    ? 'bg-[#E7E1D5]'
                    : 'hover:bg-[#E7E1D5]/60'
                }`}
              >
                <Users className="w-4 h-4" /> Community
              </button>
              <button
                type="button"
                onClick={handleBecomeCook}
                className={`min-h-[42px] px-3.5 rounded-full text-sm font-bold inline-flex items-center gap-1.5 ${
                  role === 'cook' ? 'bg-[#E7E1D5]' : 'hover:bg-[#E7E1D5]/60'
                }`}
              >
                <ChefHat className="w-4 h-4" /> Become a cook
              </button>
            </nav>
          </div>

          <div className="flex items-center gap-2">
            {/* Area Selector (desktop) */}
            <div className="hidden lg:flex items-center gap-1 bg-[#FFFDF8] border border-[#424B35]/15 rounded-full px-3 h-[42px]">
              <MapPin className="w-3.5 h-3.5 text-[#FF914D]" />
              <select
                aria-label="Select Riga area"
                value={selectedArea}
                onChange={(e) => setSelectedArea(e.target.value)}
                className="bg-transparent text-xs font-bold text-[#424B35] focus:outline-none"
              >
                <option value="All Riga">All Riga</option>
                {zones.map((z) => (
                  <option key={z.name} value={z.name}>
                    {z.name}
                  </option>
                ))}
              </select>
            </div>

            {/* Points Pill */}
            <button
              type="button"
              onClick={() => handleNavigateCustomerTab('community')}
              className="hidden sm:inline-flex items-center gap-1.5 min-h-[42px] px-3.5 rounded-full bg-[#B4FF54] border border-[#424B35]/15 text-xs font-bold text-[#424B35]"
            >
              <KindStar size={14} /> {totalPoints} pts
            </button>

            {/* Orders shortcut (desktop) */}
            <button
              type="button"
              onClick={() => handleNavigateCustomerTab('orders')}
              className="hidden md:inline-flex items-center gap-1.5 min-h-[42px] px-3.5 rounded-full bg-[#FFFDF8] border border-[#424B35]/15 text-xs font-bold text-[#424B35] hover:bg-[#E7E1D5]"
            >
              <Receipt className="w-4 h-4" /> Orders
            </button>

            {/* Cart Button */}
            <button
              type="button"
              onClick={() => setCartOpen(true)}
              aria-label={`Open basket with ${cartItemCount} items`}
              className="min-h-[46px] px-4 rounded-full bg-[#FF914D] hover:bg-[#E8772F] text-[#424B35] font-bold text-sm inline-flex items-center gap-2 transition-colors"
            >
              <ShoppingBag className="w-4 h-4" />
              <span>{cartItemCount}</span>
            </button>

            {role === 'admin' && (
              <span className="hidden sm:inline-flex items-center gap-1 px-3 py-1.5 rounded-full bg-[#424B35] text-[#FFFDF8] text-xs font-bold">
                <Shield className="w-3.5 h-3.5 text-[#B4FF54]" /> Admin
              </span>
            )}
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-[1240px] w-full mx-auto px-4 pt-6 pb-28 md:pb-10">
        {role === 'customer' && customerTab === 'explore' && (
          <ExploreView
            onNavigateTab={handleNavigateCustomerTab}
            onBecomeCook={handleBecomeCook}
            onOpenMeal={setSelectedMeal}
            onOpenCook={setSelectedCook}
            onAddToCart={(m) => handleAddToCart(m, 1)}
          />
        )}

        {role === 'customer' && customerTab === 'search' && (
          <MarketplaceView
            key={`${searchPresetUnder7}-${searchPresetCuisine}`}
            initialUnder7={searchPresetUnder7}
            initialCuisine={searchPresetCuisine}
            onOpenMeal={setSelectedMeal}
            onOpenCook={setSelectedCook}
            onAddToCart={(m) => handleAddToCart(m, 1)}
          />
        )}

        {role === 'customer' && customerTab === 'orders' && (
          <OrdersView onOpenCart={() => setCartOpen(true)} />
        )}

        {role === 'customer' && customerTab === 'community' && <CommunityView />}

        {role === 'customer' && customerTab === 'profile' && (
          <ProfileView
            onOpenMeal={setSelectedMeal}
            onOpenCook={setSelectedCook}
            onAddToCart={(m) => handleAddToCart(m, 1)}
            onOpenCommunity={() => handleNavigateCustomerTab('community')}
            onOpenCookWorkspace={handleBecomeCook}
          />
        )}

        {role === 'cook' && <CookWorkspace initialView={cookInitialView} />}

        {role === 'admin' && <AdminWorkspace />}
      </main>

      {/* Desktop Footer */}
      <footer className="hidden md:block border-t border-[#424B35]/15 bg-[#E7E1D5]/60 py-6 px-4 text-xs text-[#5D6750]">
        <div className="max-w-[1240px] mx-auto flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <KindWordmark height={22} />
            <span>Made with love. Shared with KiNDness. • Riga, Latvia (EUR)</span>
          </div>
          <div className="flex flex-wrap gap-4 font-semibold">
            <span>Trust & Safety</span>
            <span>• 14 EU Allergens</span>
            <span>• Demo Prototype (No Real Payments)</span>
          </div>
        </div>
      </footer>

      {/* Persistent Mobile Cart Shortcut above Bottom Nav */}
      {cartItemCount > 0 && !cartOpen && (
        <div className="md:hidden fixed bottom-[76px] right-4 z-30 pb-safe">
          <button
            type="button"
            onClick={() => setCartOpen(true)}
            className="min-h-[48px] px-5 rounded-full bg-[#FF914D] text-[#424B35] font-bold text-sm shadow-lg border border-[#424B35]/20 inline-flex items-center gap-2"
          >
            <ShoppingBag className="w-4 h-4" /> Basket ({cartItemCount})
          </button>
        </div>
      )}

      {/* Mobile Bottom Navigation (iOS Safe Area) */}
      <nav
        aria-label="Mobile navigation"
        className="md:hidden fixed bottom-0 inset-x-0 z-30 bg-[#FFFDF8]/95 backdrop-blur-xs border-t border-[#424B35]/15 pb-safe"
      >
        <div className="grid grid-cols-4 h-16">
          {[
            { id: 'explore' as CustomerTab, label: 'Explore', icon: Home },
            { id: 'search' as CustomerTab, label: 'Search', icon: Search },
            { id: 'orders' as CustomerTab, label: 'Orders', icon: Receipt },
            { id: 'profile' as CustomerTab, label: 'Profile', icon: User },
          ].map((item) => {
            const Icon = item.icon;
            const active = role === 'customer' && customerTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => handleNavigateCustomerTab(item.id)}
                className={`flex flex-col items-center justify-center gap-0.5 text-[11px] font-bold ${
                  active ? 'text-[#E8772F]' : 'text-[#5D6750]'
                }`}
              >
                <Icon className="w-5 h-5" />
                <span>{item.label}</span>
              </button>
            );
          })}
        </div>
      </nav>

      {/* Modals & Drawers */}
      {selectedMeal && (
        <MealDetailModal
          meal={selectedMeal}
          cook={cooks.find((c) => c.id === selectedMeal.cookId)}
          reviews={reviews}
          onClose={() => setSelectedMeal(null)}
          onOpenCook={(c) => {
            setSelectedMeal(null);
            setSelectedCook(c);
          }}
          onAddToCart={(m, q) => handleAddToCart(m, q)}
        />
      )}

      {selectedCook && (
        <CookProfileModal
          cook={selectedCook}
          meals={meals}
          reviews={reviews}
          isFollowing={followedCookIds.includes(selectedCook.id)}
          onToggleFollow={toggleFollowCook}
          onOpenMeal={(m) => setSelectedMeal(m)}
          onClose={() => setSelectedCook(null)}
        />
      )}

      <CartCheckoutDrawer
        open={cartOpen}
        onClose={() => setCartOpen(false)}
        onOrderSuccess={handleOrderSuccess}
      />

      {/* Single-cook per checkout conflict dialog */}
      {cartConflict && (
        <div
          className="fixed inset-0 z-50 bg-[#424B35]/50 flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
        >
          <div className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/20 max-w-md w-full p-6 space-y-4 shadow-xl">
            <h3 className="font-serif text-xl font-bold text-[#424B35]">
              One cook per checkout
            </h3>
            <p className="text-sm text-[#5D6750]">
              Your basket currently has items from <strong>{cartConflict.existingCookName}</strong>.
              Replace your basket with <strong>{cartConflict.meal.title}</strong>?
            </p>
            <div className="flex gap-2 justify-end">
              <button
                type="button"
                onClick={() => setCartConflict(null)}
                className="min-h-[46px] px-4 rounded-full bg-[#E7E1D5] text-xs font-bold text-[#424B35]"
              >
                Keep existing
              </button>
              <button
                type="button"
                onClick={() => {
                  addToCart(cartConflict.meal.id, cartConflict.quantity, true);
                  showToast(`Replaced basket with ${cartConflict.meal.title}.`);
                  setCartConflict(null);
                }}
                className="min-h-[46px] px-5 rounded-full bg-[#FF914D] text-xs font-bold text-[#424B35]"
              >
                Start new basket
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Toast */}
      {toast && (
        <div
          role="status"
          className="fixed top-20 right-4 z-50 max-w-sm rounded-[16px] bg-[#424B35] text-[#FFFDF8] px-4 py-3 text-xs sm:text-sm font-semibold shadow-lg border border-[#B4FF54]/40"
        >
          {toast}
        </div>
      )}
    </div>
  );
};

export function App() {
  return (
    <KindProvider>
      <KiNDAppShell />
    </KindProvider>
  );
}

export default App;
