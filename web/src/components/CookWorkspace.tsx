import React, { useState } from 'react';
import {
  ChefHat,
  Wallet,
  ClipboardList,
  UtensilsCrossed,
  CheckCircle2,
  AlertTriangle,
  Plus,
  Eye,
  EyeOff,
} from 'lucide-react';
import { useKind } from '../store/KindContext';
import { calculateOrderPricing, formatEur } from '../lib/pricing';
import { getOrderStatusLabel } from '../lib/orderStateMachine';
import { EuAllergen, EU_ALLERGENS, FulfilmentMode, Meal } from '../types/kind';

interface CookWorkspaceProps {
  initialView?: 'dashboard' | 'onboarding';
}

export const CookWorkspace: React.FC<CookWorkspaceProps> = ({ initialView = 'dashboard' }) => {
  const {
    cooks,
    activeCookId,
    setActiveCookId,
    meals,
    orders,
    zones,
    advanceOrder,
    toggleMealPublished,
    upsertMeal,
    submitCookApplication,
  } = useKind();

  const [tab, setTab] = useState<'orders' | 'menu' | 'earnings' | 'onboarding'>(
    initialView === 'onboarding' ? 'onboarding' : 'orders'
  );
  const [feedback, setFeedback] = useState<string | null>(null);

  // New meal modal/inline state
  const [showMealForm, setShowMealForm] = useState(false);
  const [mealTitle, setMealTitle] = useState('');
  const [mealDesc, setMealDesc] = useState('');
  const [mealPriceEur, setMealPriceEur] = useState('6.50');
  const [mealPortions, setMealPortions] = useState('6');
  const [mealIngredients, setMealIngredients] = useState('Wheat flour, potato, onion, butter');
  const [mealAllergens, setMealAllergens] = useState<EuAllergen[]>(['gluten', 'milk']);

  // 4-step Onboarding state
  const [step, setStep] = useState(1);
  const [appName, setAppName] = useState('Sofija M.');
  const [appArea, setAppArea] = useState('Centrs');
  const [appPrivateAddress, setAppPrivateAddress] = useState('Lāčplēša iela 24, Apt 5, Centrs, Rīga');
  const [appCuisine, setAppCuisine] = useState('Lithuanian');
  const [appLanguages, setAppLanguages] = useState('Lithuanian, English, Latvian');
  const [appBio, setAppBio] = useState('Sharing warm Cepelinai and traditional cold beet soup from my family kitchen.');
  const [appModes, setAppModes] = useState<FulfilmentMode[]>(['pickup', 'delivery']);
  const [appPvd, setAppPvd] = useState(true);
  const [appHygiene, setAppHygiene] = useState(true);
  const [appAllergen, setAppAllergen] = useState(true);
  const [draftTitle, setDraftTitle] = useState('Cepelinai with sour cream & bacon');
  const [draftPriceEur, setDraftPriceEur] = useState('7.00');
  const [draftPortions, setDraftPortions] = useState('6');

  const activeCook = cooks.find((c) => c.id === activeCookId) ?? cooks[0];
  const cookMeals = meals.filter((m) => m.cookId === activeCook.id);
  const cookOrders = orders.filter((o) => o.cookId === activeCook.id);

  const completedCookOrders = cookOrders.filter((o) => o.status === 'completed');
  const grossFoodCents = completedCookOrders.reduce((s, o) => s + o.pricing.discountedFoodCents, 0);
  const commissionCents = completedCookOrders.reduce((s, o) => s + o.pricing.commissionCents, 0);
  const netEarningsCents = completedCookOrders.reduce((s, o) => s + o.pricing.cookEarningsCents, 0);
  const pendingBalanceCents = completedCookOrders
    .filter((o) => !o.payoutSettled)
    .reduce((s, o) => s + o.pricing.cookEarningsCents, 0);

  const isApproved = activeCook.verificationStatus === 'approved';

  const handleCreateMeal = (e: React.FormEvent) => {
    e.preventDefault();
    const priceCents = Math.round(parseFloat(mealPriceEur) * 100);
    const portions = parseInt(mealPortions, 10);
    if (Number.isNaN(priceCents) || priceCents <= 0 || Number.isNaN(portions) || portions < 0) {
      setFeedback('Enter a valid positive price and portion count.');
      return;
    }

    const newMeal: Meal = {
      id: `meal-${Date.now()}`,
      cookId: activeCook.id,
      title: mealTitle.trim(),
      cuisine: activeCook.cuisine,
      area: activeCook.area,
      description: mealDesc.trim() || 'Fresh homemade batch cooked in small quantities.',
      portionSize: '380 g',
      priceCents,
      portionsAvailable: portions,
      ingredients: mealIngredients.split(',').map((s) => s.trim()).filter(Boolean),
      declaredAllergens: mealAllergens,
      crossContactUnknown: false,
      dietaryTags: priceCents < 700 ? ['Under €7'] : ['Homemade'],
      storageNotes: 'Refrigerate at 2–4°C; consume within 24 hours.',
      reheatingNotes: 'Warm gently in pan or microwave for 2–3 minutes.',
      fulfilmentModes: activeCook.fulfilmentModes,
      nextSlotLabel: 'Tomorrow, 18:00–19:30',
      prepDateIso: new Date(Date.now() + 86400000).toISOString(),
      orderCutoffLabel: 'Order 2h before slot',
      packagingNote: 'Recyclable food-safe container',
      rating: 5.0,
      reviewCount: 0,
      published: isApproved,
      illustrationKey: 'varenyky',
    };

    const res = upsertMeal(newMeal);
    if (res.ok) {
      setFeedback(
        isApproved
          ? `Meal "${newMeal.title}" published to Marketplace!`
          : `Meal "${newMeal.title}" saved as draft (publishing blocked until Admin approval).`
      );
      setShowMealForm(false);
      setMealTitle('');
      setMealDesc('');
    } else {
      setFeedback(res.error ?? 'Failed to save meal.');
    }
  };

  const handleOnboardingSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const priceCents = Math.max(100, Math.round(parseFloat(draftPriceEur) * 100) || 700);
    const portions = Math.max(1, parseInt(draftPortions, 10) || 6);

    submitCookApplication(
      {
        name: appName.trim(),
        cuisine: appCuisine.trim(),
        area: appArea,
        privateAddress: appPrivateAddress.trim(),
        languages: appLanguages.split(',').map((s) => s.trim()).filter(Boolean),
        bio: appBio.trim(),
        specialties: [draftTitle.trim()],
        verificationReason: 'Submitted via Become a Cook 4-step demo flow',
        checklist: {
          identityChecked: true,
          pvdScopeDeclared: appPvd,
          kitchenHygieneSelfCheck: appHygiene,
          allergenTrainingDone: appAllergen,
          vidPayoutDetailsProvided: true,
        },
        fulfilmentModes: appModes,
        illustrationKey: 'default',
      },
      {
        title: draftTitle.trim(),
        cuisine: appCuisine.trim(),
        area: appArea,
        description: 'First draft homemade dish awaiting Admin cook verification.',
        portionSize: '400 g',
        priceCents,
        portionsAvailable: portions,
        ingredients: ['Potatoes', 'Flour', 'Sour cream', 'Herbs'],
        declaredAllergens: ['gluten', 'milk'],
        crossContactUnknown: false,
        dietaryTags: priceCents < 700 ? ['Under €7'] : ['Homemade'],
        storageNotes: 'Keep chilled at 2–4°C; consume within 24 hours.',
        reheatingNotes: 'Reheat gently for 4 minutes.',
        fulfilmentModes: appModes,
        nextSlotLabel: 'Tomorrow, 18:00–19:30',
        prepDateIso: new Date(Date.now() + 86400000).toISOString(),
        orderCutoffLabel: 'Order 2h before slot',
        packagingNote: 'Food-safe recyclable box',
        illustrationKey: 'varenyky',
      }
    );
    setFeedback(`Application submitted for ${appName}! Switch to Admin to approve & publish.`);
    setTab('menu');
    setStep(1);
  };

  const draftPricingPreview = calculateOrderPricing({
    foodSubtotalCents: Math.max(0, Math.round((parseFloat(draftPriceEur) || 0) * 100)),
    fulfilmentMode: 'pickup',
  });

  return (
    <div className="space-y-6 pb-8">
      {/* Cook Header & Switcher */}
      <section className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-5 flex flex-wrap items-center justify-between gap-4">
        <div>
          <span className="text-xs font-bold uppercase tracking-wider text-[#5D6750]">
            Cook Workspace (Demo)
          </span>
          <h1 className="font-serif text-2xl sm:text-3xl font-bold text-[#424B35] flex items-center gap-2">
            <ChefHat className="w-6 h-6 text-[#FF914D]" /> {activeCook.name}
          </h1>
          <div className="flex flex-wrap items-center gap-2 text-xs text-[#5D6750] mt-1">
            <span>{activeCook.cuisine} • {activeCook.area}</span>
            <span
              className={`rounded-full px-2.5 py-0.5 font-bold ${
                isApproved ? 'bg-[#B4FF54] text-[#424B35]' : 'bg-[#F5DF79] text-[#424B35]'
              }`}
            >
              Status: {activeCook.verificationStatus}
            </span>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <label htmlFor="cook-switcher" className="text-xs font-bold text-[#5D6750]">
            Active Cook:
          </label>
          <select
            id="cook-switcher"
            value={activeCook.id}
            onChange={(e) => setActiveCookId(e.target.value)}
            className="min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5 text-sm font-bold text-[#424B35]"
          >
            {cooks.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name} ({c.verificationStatus})
              </option>
            ))}
          </select>
        </div>
      </section>

      {!isApproved && (
        <div className="rounded-[18px] bg-[#F5DF79] border border-[#424B35]/20 p-4 text-sm text-[#424B35] flex items-start gap-2.5">
          <AlertTriangle className="w-5 h-5 text-[#E8772F] shrink-0 mt-0.5" />
          <div>
            <strong>Publishing Blocked ({activeCook.verificationStatus}):</strong>{' '}
            {activeCook.verificationReason ?? 'Admin verification is required before your listings can accept orders.'}
          </div>
        </div>
      )}

      {feedback && (
        <div className="rounded-[16px] bg-[#B4FF54] border border-[#424B35]/20 px-4 py-3 text-sm font-bold text-[#424B35] flex items-center justify-between">
          <span>{feedback}</span>
          <button type="button" onClick={() => setFeedback(null)} className="underline text-xs">
            Dismiss
          </button>
        </div>
      )}

      {/* Workspace Tabs */}
      <div className="flex flex-wrap gap-2">
        {[
          { id: 'orders', label: `Orders (${cookOrders.length})`, icon: ClipboardList },
          { id: 'menu', label: `Menu (${cookMeals.length})`, icon: UtensilsCrossed },
          { id: 'earnings', label: 'Earnings Ledger', icon: Wallet },
          { id: 'onboarding', label: 'Become a Cook (4-Step)', icon: Plus },
        ].map((t) => {
          const Icon = t.icon;
          return (
            <button
              key={t.id}
              type="button"
              onClick={() => setTab(t.id as typeof tab)}
              className={`min-h-[46px] px-4 rounded-full text-xs sm:text-sm font-bold inline-flex items-center gap-1.5 border transition-colors ${
                tab === t.id
                  ? 'bg-[#424B35] text-[#FFFDF8] border-[#424B35]'
                  : 'bg-[#FFFDF8] text-[#424B35] border-[#424B35]/15 hover:bg-[#E7E1D5]'
              }`}
            >
              <Icon className="w-4 h-4" /> {t.label}
            </button>
          );
        })}
      </div>

      {/* ORDERS TAB */}
      {tab === 'orders' && (
        <div className="space-y-4">
          {cookOrders.length === 0 ? (
            <div className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-8 text-center text-sm text-[#5D6750]">
              No orders for {activeCook.name} yet. Place a test order as Customer!
            </div>
          ) : (
            cookOrders.map((order) => (
              <article
                key={order.id}
                className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-5 space-y-3"
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <span className="font-serif text-lg font-bold text-[#424B35]">{order.reference}</span>
                    <span className="ml-2 rounded-full bg-[#F5DF79] px-3 py-0.5 text-xs font-bold text-[#424B35]">
                      {getOrderStatusLabel(order.status)}
                    </span>
                    <div className="text-xs text-[#5D6750] mt-0.5">
                      {order.fulfilmentMode.toUpperCase()} • {order.slotLabel} • Buyer: {order.customerName}
                      {order.fulfilmentMode === 'pickup' ? ` • Pickup Code: ${order.pickupCode}` : ''}
                    </div>
                  </div>
                  <div className="text-right">
                    <div className="font-bold text-[#424B35]">
                      Cook Net: {formatEur(order.pricing.cookEarningsCents)}
                    </div>
                    <div className="text-xs text-[#6F7563]">
                      Gross food: {formatEur(order.pricing.discountedFoodCents)} (15% fee:{' '}
                      {formatEur(order.pricing.commissionCents)})
                    </div>
                  </div>
                </div>

                <div className="bg-[#F0ECE4] rounded-[14px] p-3 text-sm font-medium text-[#424B35]">
                  {order.items.map((i) => `${i.quantity}x ${i.title}`).join(', ')}
                </div>

                <div className="flex flex-wrap gap-2">
                  {order.status === 'pending_cook' && (
                    <>
                      <button
                        type="button"
                        onClick={() => advanceOrder(order.id, 'accepted', 'cook', `Accepted by ${activeCook.name}`)}
                        className="min-h-[46px] px-4 rounded-full bg-[#B4FF54] border border-[#424B35] text-xs font-bold text-[#424B35]"
                      >
                        Accept Order
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          advanceOrder(order.id, 'rejected', 'cook', `Declined by ${activeCook.name}; stock released`)
                        }
                        className="min-h-[46px] px-4 rounded-full bg-[#FFFDF8] border border-[#B93838]/40 text-xs font-bold text-[#B93838]"
                      >
                        Decline
                      </button>
                    </>
                  )}
                  {order.status === 'accepted' && (
                    <button
                      type="button"
                      onClick={() => advanceOrder(order.id, 'preparing', 'cook', 'Cooking in progress')}
                      className="min-h-[46px] px-4 rounded-full bg-[#FF914D] text-xs font-bold text-[#424B35]"
                    >
                      Mark Preparing
                    </button>
                  )}
                  {order.status === 'preparing' && (
                    <button
                      type="button"
                      onClick={() => advanceOrder(order.id, 'ready', 'cook', 'Meal packed & ready')}
                      className="min-h-[46px] px-4 rounded-full bg-[#FF914D] text-xs font-bold text-[#424B35]"
                    >
                      Mark Ready
                    </button>
                  )}
                  {order.status === 'ready' && order.fulfilmentMode === 'pickup' && (
                    <button
                      type="button"
                      onClick={() =>
                        advanceOrder(
                          order.id,
                          'completed',
                          'cook',
                          `Pickup handover confirmed (code ${order.pickupCode})`
                        )
                      }
                      className="min-h-[46px] px-4 rounded-full bg-[#B4FF54] border border-[#424B35] text-xs font-bold text-[#424B35]"
                    >
                      Confirm Pickup Handover ({order.pickupCode})
                    </button>
                  )}
                </div>
              </article>
            ))
          )}
        </div>
      )}

      {/* MENU TAB */}
      {tab === 'menu' && (
        <div className="space-y-4">
          <div className="flex justify-between items-center">
            <h2 className="font-serif text-xl font-bold text-[#424B35]">Your Dishes</h2>
            <button
              type="button"
              onClick={() => setShowMealForm((v) => !v)}
              className="min-h-[46px] px-4 rounded-full bg-[#FF914D] hover:bg-[#E8772F] text-xs font-bold text-[#424B35] inline-flex items-center gap-1.5"
            >
              <Plus className="w-4 h-4" /> {showMealForm ? 'Close Form' : 'New Dish'}
            </button>
          </div>

          {showMealForm && (
            <form
              onSubmit={handleCreateMeal}
              className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-5 space-y-4"
            >
              <h3 className="font-serif text-lg font-bold text-[#424B35]">Create Dish Listing</h3>
              <div className="grid sm:grid-cols-3 gap-3">
                <div className="sm:col-span-2">
                  <label className="block text-xs font-bold text-[#5D6750] mb-1">Dish Title</label>
                  <input
                    required
                    value={mealTitle}
                    onChange={(e) => setMealTitle(e.target.value)}
                    placeholder="e.g. Homemade Syrnyky with berry jam"
                    className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-[#5D6750] mb-1">Price (€)</label>
                  <input
                    required
                    type="number"
                    step="0.50"
                    min="1"
                    value={mealPriceEur}
                    onChange={(e) => setMealPriceEur(e.target.value)}
                    className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                  />
                </div>
              </div>
              <div className="grid sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-[#5D6750] mb-1">Available Portions</label>
                  <input
                    required
                    type="number"
                    min="0"
                    value={mealPortions}
                    onChange={(e) => setMealPortions(e.target.value)}
                    className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-[#5D6750] mb-1">Ingredients (comma separated)</label>
                  <input
                    required
                    value={mealIngredients}
                    onChange={(e) => setMealIngredients(e.target.value)}
                    className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                  />
                </div>
              </div>
              <div>
                <label className="block text-xs font-bold text-[#5D6750] mb-1">Description</label>
                <textarea
                  rows={2}
                  value={mealDesc}
                  onChange={(e) => setMealDesc(e.target.value)}
                  className="w-full rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 p-3"
                />
              </div>
              <div>
                <span className="block text-xs font-bold text-[#5D6750] mb-1.5">Declared EU Allergens</span>
                <div className="flex flex-wrap gap-1.5">
                  {EU_ALLERGENS.map((al) => {
                    const active = mealAllergens.includes(al.key);
                    return (
                      <button
                        key={al.key}
                        type="button"
                        onClick={() =>
                          setMealAllergens((prev) =>
                            active ? prev.filter((k) => k !== al.key) : [...prev, al.key]
                          )
                        }
                        className={`px-3 py-1.5 rounded-full text-xs font-bold border ${
                          active
                            ? 'bg-[#FF914D]/30 border-[#E8772F] text-[#424B35]'
                            : 'bg-[#F0ECE4] border-[#424B35]/15 text-[#5D6750]'
                        }`}
                      >
                        {al.label}
                      </button>
                    );
                  })}
                </div>
              </div>
              <button
                type="submit"
                className="min-h-[46px] px-6 rounded-full bg-[#424B35] text-[#FFFDF8] text-sm font-bold"
              >
                {isApproved ? 'Save & Publish Dish' : 'Save Draft (Blocked Until Approved)'}
              </button>
            </form>
          )}

          <div className="grid sm:grid-cols-2 gap-4">
            {cookMeals.map((m) => (
              <div
                key={m.id}
                className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-4 flex flex-col justify-between gap-3"
              >
                <div>
                  <div className="flex items-start justify-between gap-2">
                    <h3 className="font-serif font-bold text-lg text-[#424B35]">{m.title}</h3>
                    <span className="font-bold text-sm">{formatEur(m.priceCents)}</span>
                  </div>
                  <div className="text-xs text-[#5D6750] mt-1">
                    {m.portionsAvailable} portions left • {m.nextSlotLabel}
                  </div>
                </div>

                <div className="flex items-center justify-between gap-2 pt-2 border-t border-[#424B35]/10">
                  <span
                    className={`text-xs font-bold px-2.5 py-1 rounded-full ${
                      m.published ? 'bg-[#B4FF54] text-[#424B35]' : 'bg-[#E7E1D5] text-[#5D6750]'
                    }`}
                  >
                    {m.published ? 'Published' : 'Draft / Paused'}
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      const res = toggleMealPublished(m.id);
                      if (!res.ok) setFeedback(res.error ?? 'Blocked');
                    }}
                    className="min-h-[42px] px-4 rounded-full bg-[#E7E1D5] hover:bg-[#F5DF79] text-xs font-bold text-[#424B35] inline-flex items-center gap-1.5"
                  >
                    {m.published ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                    {m.published ? 'Pause' : 'Publish'}
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* EARNINGS TAB */}
      {tab === 'earnings' && (
        <div className="space-y-4">
          <div className="grid sm:grid-cols-4 gap-3">
            {[
              { label: 'Gross Food Sales', value: formatEur(grossFoodCents) },
              { label: 'KiND Commission (15%)', value: `-${formatEur(commissionCents)}` },
              { label: 'Cook Net Earnings (85%)', value: formatEur(netEarningsCents) },
              { label: 'Pending Payout', value: formatEur(pendingBalanceCents) },
            ].map((stat) => (
              <div key={stat.label} className="bg-[#FFFDF8] rounded-[18px] border border-[#424B35]/15 p-4">
                <div className="text-xs text-[#5D6750] font-semibold">{stat.label}</div>
                <div className="font-serif text-2xl font-bold text-[#424B35] mt-1">{stat.value}</div>
              </div>
            ))}
          </div>
          <p className="text-xs text-[#6F7563]">
            Weekly Monday settlement is simulated in demo mode. Delivery and service fees are never deducted from the cook’s 85% food share.
          </p>
        </div>
      )}

      {/* 4-STEP BECOME A COOK ONBOARDING */}
      {tab === 'onboarding' && (
        <form
          onSubmit={handleOnboardingSubmit}
          className="bg-[#FFFDF8] rounded-[22px] border border-[#424B35]/15 p-6 space-y-5"
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="font-serif text-2xl font-bold text-[#424B35]">
              Become a Home Cook (Step {step} of 4)
            </h2>
            <div className="flex gap-1.5">
              {[1, 2, 3, 4].map((n) => (
                <button
                  key={n}
                  type="button"
                  onClick={() => setStep(n)}
                  className={`w-9 h-9 rounded-full text-xs font-bold ${
                    step === n ? 'bg-[#FF914D] text-[#424B35]' : 'bg-[#E7E1D5] text-[#5D6750]'
                  }`}
                >
                  {n}
                </button>
              ))}
            </div>
          </div>

          {step === 1 && (
            <div className="space-y-3">
              <h3 className="font-bold text-sm text-[#424B35]">1. Contact & Area (Private Address Protected)</h3>
              <div className="grid sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-[#5D6750] mb-1">Display Name</label>
                  <input
                    required
                    value={appName}
                    onChange={(e) => setAppName(e.target.value)}
                    className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-[#5D6750] mb-1">Public Neighbourhood</label>
                  <select
                    value={appArea}
                    onChange={(e) => setAppArea(e.target.value)}
                    className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                  >
                    {zones.map((z) => (
                      <option key={z.name} value={z.name}>
                        {z.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
              <div>
                <label className="block text-xs font-bold text-[#5D6750] mb-1">
                  Private Kitchen Address (Never shown publicly)
                </label>
                <input
                  required
                  value={appPrivateAddress}
                  onChange={(e) => setAppPrivateAddress(e.target.value)}
                  className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                />
              </div>
            </div>
          )}

          {step === 2 && (
            <div className="space-y-3">
              <h3 className="font-bold text-sm text-[#424B35]">2. Cuisine, Languages & Story</h3>
              <div className="grid sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-[#5D6750] mb-1">Cuisine</label>
                  <input
                    required
                    value={appCuisine}
                    onChange={(e) => setAppCuisine(e.target.value)}
                    className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-[#5D6750] mb-1">Languages</label>
                  <input
                    required
                    value={appLanguages}
                    onChange={(e) => setAppLanguages(e.target.value)}
                    className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                  />
                </div>
              </div>
              <div>
                <label className="block text-xs font-bold text-[#5D6750] mb-1">Your Food Story</label>
                <textarea
                  rows={3}
                  value={appBio}
                  onChange={(e) => setAppBio(e.target.value)}
                  className="w-full rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 p-3"
                />
              </div>
              <div className="flex gap-3">
                {(['pickup', 'delivery'] as FulfilmentMode[]).map((m) => (
                  <label key={m} className="inline-flex items-center gap-2 text-sm font-semibold">
                    <input
                      type="checkbox"
                      checked={appModes.includes(m)}
                      onChange={() =>
                        setAppModes((prev) =>
                          prev.includes(m) ? prev.filter((x) => x !== m) : [...prev, m]
                        )
                      }
                      className="w-4 h-4 accent-[#424B35]"
                    />
                    Offer {m}
                  </label>
                ))}
              </div>
            </div>
          )}

          {step === 3 && (
            <div className="space-y-3">
              <h3 className="font-bold text-sm text-[#424B35]">
                3. Verification Checklist & Sample Document Placeholders (Demo Only)
              </h3>
              <label className="flex items-center gap-2.5 text-sm">
                <input type="checkbox" checked={appPvd} onChange={(e) => setAppPvd(e.target.checked)} className="w-4 h-4" />
                PVD home-kitchen registration scope declared (fictional demo)
              </label>
              <label className="flex items-center gap-2.5 text-sm">
                <input type="checkbox" checked={appHygiene} onChange={(e) => setAppHygiene(e.target.checked)} className="w-4 h-4" />
                Kitchen hygiene self-check completed (fictional demo)
              </label>
              <label className="flex items-center gap-2.5 text-sm">
                <input type="checkbox" checked={appAllergen} onChange={(e) => setAppAllergen(e.target.checked)} className="w-4 h-4" />
                14 EU allergen declaration training completed
              </label>
              <p className="text-xs text-[#6F7563]">
                Admin verification is separate from seller self-declaration. No “certified” badge is granted automatically.
              </p>
            </div>
          )}

          {step === 4 && (
            <div className="space-y-3">
              <h3 className="font-bold text-sm text-[#424B35]">4. Draft First Meal & Net Earnings Preview</h3>
              <div className="grid sm:grid-cols-3 gap-3">
                <div className="sm:col-span-2">
                  <label className="block text-xs font-bold text-[#5D6750] mb-1">First Meal Title</label>
                  <input
                    required
                    value={draftTitle}
                    onChange={(e) => setDraftTitle(e.target.value)}
                    className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-[#5D6750] mb-1">Price (€)</label>
                  <input
                    required
                    type="number"
                    step="0.50"
                    value={draftPriceEur}
                    onChange={(e) => setDraftPriceEur(e.target.value)}
                    className="w-full min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                  />
                </div>
              </div>
              <div>
                <label className="block text-xs font-bold text-[#5D6750] mb-1">Initial Portions</label>
                <input
                  required
                  type="number"
                  min="1"
                  value={draftPortions}
                  onChange={(e) => setDraftPortions(e.target.value)}
                  className="w-32 min-h-[46px] rounded-[14px] bg-[#F0ECE4] border border-[#424B35]/20 px-3.5"
                />
              </div>
              <div className="bg-[#B4FF54]/40 rounded-[16px] p-3.5 text-sm text-[#424B35]">
                Per portion sold at <strong>{formatEur(draftPricingPreview.foodSubtotalCents)}</strong>: KiND 15% commission is{' '}
                <strong>{formatEur(draftPricingPreview.commissionCents)}</strong>, and you earn{' '}
                <strong>{formatEur(draftPricingPreview.cookEarningsCents)}</strong> (85%).
              </div>
            </div>
          )}

          <div className="flex justify-between pt-2">
            <button
              type="button"
              disabled={step === 1}
              onClick={() => setStep((s) => Math.max(1, s - 1))}
              className="min-h-[46px] px-5 rounded-full bg-[#E7E1D5] text-xs font-bold text-[#424B35] disabled:opacity-40"
            >
              Back
            </button>
            {step < 4 ? (
              <button
                type="button"
                onClick={() => setStep((s) => Math.min(4, s + 1))}
                className="min-h-[46px] px-6 rounded-full bg-[#FF914D] text-xs font-bold text-[#424B35]"
              >
                Next Step
              </button>
            ) : (
              <button
                type="submit"
                className="min-h-[46px] px-6 rounded-full bg-[#424B35] text-[#FFFDF8] text-xs font-bold inline-flex items-center gap-1.5"
              >
                <CheckCircle2 className="w-4 h-4" /> Submit Cook Application
              </button>
            )}
          </div>
        </form>
      )}
    </div>
  );
};
