import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';
import {
  ActorRole,
  AppNotification,
  CartState,
  CommunityEvent,
  Cook,
  CookVerificationStatus,
  Meal,
  Order,
  OrderStatus,
  PointsTransaction,
  Review,
  Role,
  SafetyIncident,
  ZoneConfig,
} from '../types/kind';
import {
  INITIAL_COOKS,
  INITIAL_EVENTS,
  INITIAL_INCIDENTS,
  INITIAL_MEALS,
  INITIAL_NOTIFICATIONS,
  INITIAL_ORDERS,
  INITIAL_POINTS_LEDGER,
  INITIAL_REVIEWS,
  INITIAL_ZONES,
} from '../lib/seedData';
import { calculateOrderPricing } from '../lib/pricing';
import { canCustomerCancel, canLeaveReview, transitionOrder } from '../lib/orderStateMachine';
import { isSupabaseConfigured } from '../lib/supabaseClient';

const STORAGE_KEY = 'kind_demo_state_v1';

export interface KindPersistedState {
  role: Role;
  activeCookId: string;
  selectedArea: string;
  cooks: Cook[];
  meals: Meal[];
  orders: Order[];
  reviews: Review[];
  events: CommunityEvent[];
  pointsLedger: PointsTransaction[];
  incidents: SafetyIncident[];
  zones: ZoneConfig[];
  notifications: AppNotification[];
  favoriteMealIds: string[];
  followedCookIds: string[];
  cart: CartState;
}

function createInitialState(): KindPersistedState {
  return {
    role: 'customer',
    activeCookId: 'cook-olena',
    selectedArea: 'All Riga',
    cooks: INITIAL_COOKS,
    meals: INITIAL_MEALS,
    orders: INITIAL_ORDERS,
    reviews: INITIAL_REVIEWS,
    events: INITIAL_EVENTS,
    pointsLedger: INITIAL_POINTS_LEDGER,
    incidents: INITIAL_INCIDENTS,
    zones: INITIAL_ZONES,
    notifications: INITIAL_NOTIFICATIONS,
    favoriteMealIds: ['meal-varenyky', 'meal-chana-masala'],
    followedCookIds: ['cook-olena'],
    cart: {
      cookId: null,
      items: [],
      fulfilmentMode: 'pickup',
      selectedSlot: 'Today, 18:00–19:30',
      deliveryAddress: 'Raiņa bulvāris 19, Centrs, Rīga',
      deliveryArea: 'Centrs',
      contactPhone: '+371 2000 0141',
      orderNotes: '',
      promoCode: '',
      ecoPackagingOptIn: false,
    },
  };
}

function loadPersistedState(): KindPersistedState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return createInitialState();
    const parsed = JSON.parse(raw) as Partial<KindPersistedState>;
    const fallback = createInitialState();
    return {
      ...fallback,
      ...parsed,
      cart: { ...fallback.cart, ...(parsed.cart ?? {}) },
    };
  } catch {
    return createInitialState();
  }
}

interface AddToCartResult {
  ok: boolean;
  conflictCookName?: string;
  error?: string;
}

interface CheckoutResult {
  ok: boolean;
  order?: Order;
  error?: string;
}

interface KindContextValue extends KindPersistedState {
  isSupabaseConfigured: boolean;
  totalPoints: number;
  setRole: (role: Role) => void;
  setActiveCookId: (cookId: string) => void;
  setSelectedArea: (area: string) => void;
  addToCart: (mealId: string, quantity?: number, forceReplace?: boolean) => AddToCartResult;
  updateCartQuantity: (mealId: string, quantity: number) => void;
  removeFromCart: (mealId: string) => void;
  updateCartField: <K extends keyof CartState>(key: K, value: CartState[K]) => void;
  clearCart: () => void;
  placeMockOrder: () => CheckoutResult;
  advanceOrder: (orderId: string, toStatus: OrderStatus, actor: ActorRole, note?: string) => { ok: boolean; error?: string };
  advanceSimulatedCourier: (orderId: string, next: 'assigned' | 'collected' | 'in_transit' | 'delivered') => void;
  cancelCustomerOrder: (orderId: string) => { ok: boolean; error?: string };
  reorderOrder: (orderId: string) => AddToCartResult;
  submitReview: (orderId: string, rating: number, comment: string) => { ok: boolean; error?: string };
  toggleFavoriteMeal: (mealId: string) => void;
  toggleFollowCook: (cookId: string) => void;
  toggleEventReservation: (eventId: string) => void;
  simulateEventAttendance: (eventId: string) => void;
  reportSafetyIssue: (payload: {
    orderId?: string;
    mealId?: string;
    cookId: string;
    category: SafetyIncident['category'];
    summary: string;
  }) => void;
  submitCookApplication: (cookData: Omit<Cook, 'id' | 'rating' | 'reviewCount' | 'verificationStatus' | 'joinedDate'>, firstMeal: Omit<Meal, 'id' | 'cookId' | 'rating' | 'reviewCount' | 'published'>) => { cookId: string };
  upsertMeal: (meal: Meal) => { ok: boolean; error?: string };
  toggleMealPublished: (mealId: string) => { ok: boolean; error?: string };
  updateCookVerification: (cookId: string, status: CookVerificationStatus, reason: string) => void;
  issueSimulatedRefund: (orderId: string, reason: string) => void;
  resolveSafetyIncident: (incidentId: string, status: SafetyIncident['status'], resolutionNote: string) => void;
  settleCookPayouts: (cookId: string) => void;
  markNotificationsRead: () => void;
  resetDemoData: () => void;
}

const KindContext = createContext<KindContextValue | null>(null);

export const KindProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [state, setState] = useState<KindPersistedState>(() => loadPersistedState());

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Ignore storage quota errors in demo mode
    }
  }, [state]);

  useEffect(() => {
    const onStorage = (e: StorageEvent) => {
      if (e.key === STORAGE_KEY && e.newValue) {
        try {
          setState(JSON.parse(e.newValue));
        } catch {
          // Ignore malformed storage payload
        }
      }
    };
    window.addEventListener('storage', onStorage);
    return () => window.removeEventListener('storage', onStorage);
  }, []);

  const totalPoints = useMemo(() => {
    const sum = state.pointsLedger.reduce((acc, t) => acc + t.points, 0);
    return Math.max(0, sum);
  }, [state.pointsLedger]);

  const awardPointsIdempotent = (
    ledger: PointsTransaction[],
    eventKey: string,
    description: string,
    points: number
  ): PointsTransaction[] => {
    if (ledger.some((t) => t.eventKey === eventKey)) return ledger;
    const currentTotal = ledger.reduce((acc, t) => acc + t.points, 0);
    if (currentTotal + points < 0) return ledger;
    return [
      {
        id: `pts-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
        date: new Date().toISOString().slice(0, 10),
        description,
        points,
        eventKey,
      },
      ...ledger,
    ];
  };

  const setRole = (role: Role) => setState((s) => ({ ...s, role }));
  const setActiveCookId = (activeCookId: string) => setState((s) => ({ ...s, activeCookId }));
  const setSelectedArea = (selectedArea: string) => setState((s) => ({ ...s, selectedArea }));

  const addToCart = (mealId: string, quantity = 1, forceReplace = false): AddToCartResult => {
    const meal = state.meals.find((m) => m.id === mealId);
    if (!meal) return { ok: false, error: 'Meal not found.' };
    const cook = state.cooks.find((c) => c.id === meal.cookId);
    if (!cook || cook.verificationStatus !== 'approved') {
      return { ok: false, error: 'This cook is currently pending verification and cannot accept orders yet.' };
    }
    if (!meal.published || meal.portionsAvailable <= 0) {
      return { ok: false, error: 'This meal is currently sold out or paused.' };
    }

    if (state.cart.cookId && state.cart.cookId !== meal.cookId && state.cart.items.length > 0 && !forceReplace) {
      const existingCook = state.cooks.find((c) => c.id === state.cart.cookId);
      return { ok: false, conflictCookName: existingCook?.name ?? 'another cook' };
    }

    setState((s) => {
      const sameCook = s.cart.cookId === meal.cookId && !forceReplace;
      const baseItems = sameCook ? [...s.cart.items] : [];
      const existingIdx = baseItems.findIndex((i) => i.mealId === mealId);
      if (existingIdx >= 0) {
        const nextQty = Math.min(meal.portionsAvailable, baseItems[existingIdx].quantity + quantity);
        baseItems[existingIdx] = { ...baseItems[existingIdx], quantity: nextQty };
      } else {
        baseItems.push({ mealId, quantity: Math.min(meal.portionsAvailable, quantity) });
      }
      const allowedMode = meal.fulfilmentModes.includes(s.cart.fulfilmentMode)
        ? s.cart.fulfilmentMode
        : meal.fulfilmentModes[0];
      return {
        ...s,
        cart: {
          ...s.cart,
          cookId: meal.cookId,
          items: baseItems,
          fulfilmentMode: allowedMode,
          selectedSlot: meal.nextSlotLabel,
        },
      };
    });

    return { ok: true };
  };

  const updateCartQuantity = (mealId: string, quantity: number) => {
    setState((s) => {
      const meal = s.meals.find((m) => m.id === mealId);
      const maxStock = meal?.portionsAvailable ?? 1;
      const nextItems =
        quantity <= 0
          ? s.cart.items.filter((i) => i.mealId !== mealId)
          : s.cart.items.map((i) =>
              i.mealId === mealId ? { ...i, quantity: Math.min(maxStock, quantity) } : i
            );
      return {
        ...s,
        cart: {
          ...s.cart,
          items: nextItems,
          cookId: nextItems.length === 0 ? null : s.cart.cookId,
        },
      };
    });
  };

  const removeFromCart = (mealId: string) => updateCartQuantity(mealId, 0);

  const updateCartField = <K extends keyof CartState>(key: K, value: CartState[K]) => {
    setState((s) => ({
      ...s,
      cart: { ...s.cart, [key]: value },
    }));
  };

  const clearCart = () => {
    setState((s) => ({
      ...s,
      cart: { ...s.cart, cookId: null, items: [], promoCode: '' },
    }));
  };

  const placeMockOrder = (): CheckoutResult => {
    const { cart, meals, cooks, zones } = state;
    if (!cart.cookId || cart.items.length === 0) {
      return { ok: false, error: 'Your cart is empty.' };
    }
    const cook = cooks.find((c) => c.id === cart.cookId);
    if (!cook || cook.verificationStatus !== 'approved') {
      return { ok: false, error: 'Cook is not approved for live or demo orders.' };
    }
    if (cart.fulfilmentMode === 'delivery') {
      const zone = zones.find((z) => z.name === cart.deliveryArea);
      if (!zone || !zone.deliveryEligible) {
        return { ok: false, error: 'Selected delivery zone is outside the eligible demo area.' };
      }
      if (!cart.deliveryAddress.trim()) {
        return { ok: false, error: 'Please enter a delivery address.' };
      }
    }

    // Validate stock & mode
    let foodSubtotalCents = 0;
    const orderItems: Order['items'] = [];
    for (const ci of cart.items) {
      const meal = meals.find((m) => m.id === ci.mealId);
      if (!meal || !meal.published) {
        return { ok: false, error: `${meal?.title ?? 'Meal'} is no longer available.` };
      }
      if (!meal.fulfilmentModes.includes(cart.fulfilmentMode)) {
        return { ok: false, error: `${meal.title} does not support ${cart.fulfilmentMode}.` };
      }
      if (meal.portionsAvailable < ci.quantity) {
        return { ok: false, error: `Only ${meal.portionsAvailable} portion(s) of ${meal.title} left.` };
      }
      foodSubtotalCents += meal.priceCents * ci.quantity;
      orderItems.push({
        mealId: meal.id,
        title: meal.title,
        quantity: ci.quantity,
        unitPriceCents: meal.priceCents,
      });
    }

    const pricing = calculateOrderPricing({
      foodSubtotalCents,
      fulfilmentMode: cart.fulfilmentMode,
      promoCode: cart.promoCode,
      ecoPackagingOptIn: cart.ecoPackagingOptIn,
    });

    const now = new Date().toISOString();
    const orderNum = 1043 + state.orders.length;
    const ref = `KND-${orderNum}`;
    const pickupCode = String(1000 + Math.floor(Math.random() * 9000));

    const newOrder: Order = {
      id: `ord-${Date.now()}`,
      reference: ref,
      customerName: 'Marta (Demo Student)',
      cookId: cook.id,
      area: cart.fulfilmentMode === 'delivery' ? cart.deliveryArea : cook.area,
      fulfilmentMode: cart.fulfilmentMode,
      slotLabel: cart.selectedSlot,
      deliveryAddress: cart.fulfilmentMode === 'delivery' ? cart.deliveryAddress : undefined,
      contactPhone: cart.contactPhone || '+371 2000 0141',
      orderNotes: cart.orderNotes || undefined,
      ecoPackagingOptIn: cart.ecoPackagingOptIn,
      pickupCode,
      items: orderItems,
      pricing,
      status: 'pending_cook',
      timeline: [
        { id: `tl-r-${Date.now()}`, timestamp: now, status: 'reserved', actor: 'system', note: 'Portions reserved atomically' },
        { id: `tl-p-${Date.now() + 1}`, timestamp: now, status: 'payment_authorised', actor: 'customer', note: 'Mock test payment authorised (DEMO — no real charge)' },
        { id: `tl-c-${Date.now() + 2}`, timestamp: now, status: 'pending_cook', actor: 'system', note: `Sent to ${cook.name} for acceptance` },
      ],
      createdAt: now,
      updatedAt: now,
      simulatedPaymentRef: `MOCK-PAY-${orderNum}`,
      simulatedCourierStatus: cart.fulfilmentMode === 'delivery' ? 'awaiting_booking' : undefined,
      pointsAwarded: false,
      payoutSettled: false,
    };

    setState((s) => ({
      ...s,
      meals: s.meals.map((m) => {
        const ordered = orderItems.find((oi) => oi.mealId === m.id);
        return ordered ? { ...m, portionsAvailable: Math.max(0, m.portionsAvailable - ordered.quantity) } : m;
      }),
      orders: [newOrder, ...s.orders],
      cart: { ...s.cart, cookId: null, items: [], promoCode: '', orderNotes: '' },
      notifications: [
        {
          id: `notif-${Date.now()}`,
          role: 'cook',
          title: `New ${newOrder.fulfilmentMode} order ${newOrder.reference}`,
          body: `${orderItems.map((i) => `${i.quantity}x ${i.title}`).join(', ')} — awaiting acceptance.`,
          createdAt: now,
          read: false,
        },
        ...s.notifications,
      ],
    }));

    return { ok: true, order: newOrder };
  };

  const advanceOrder = (orderId: string, toStatus: OrderStatus, actor: ActorRole, note = '') => {
    const order = state.orders.find((o) => o.id === orderId);
    if (!order) return { ok: false, error: 'Order not found.' };
    try {
      let updated = transitionOrder(order, toStatus, actor, note || `Moved to ${toStatus}`);
      if (toStatus === 'ready' && updated.fulfilmentMode === 'delivery') {
        updated = { ...updated, simulatedCourierStatus: 'assigned' };
      }

      setState((s) => {
        let nextMeals = s.meals;
        if (toStatus === 'rejected' || toStatus === 'cancelled') {
          // Release safe inventory
          nextMeals = s.meals.map((m) => {
            const oi = order.items.find((i) => i.mealId === m.id);
            return oi ? { ...m, portionsAvailable: m.portionsAvailable + oi.quantity } : m;
          });
        }

        let nextLedger = s.pointsLedger;
        if (toStatus === 'completed' && !updated.pointsAwarded) {
          nextLedger = awardPointsIdempotent(
            nextLedger,
            `order-complete-${updated.id}`,
            `Completed order ${updated.reference}`,
            10
          );
          if (updated.fulfilmentMode === 'pickup') {
            nextLedger = awardPointsIdempotent(
              nextLedger,
              `pickup-bonus-${updated.id}`,
              `Pickup bonus ${updated.reference}`,
              15
            );
          }
          updated = { ...updated, pointsAwarded: true };
        }

        return {
          ...s,
          meals: nextMeals,
          orders: s.orders.map((o) => (o.id === orderId ? updated : o)),
          pointsLedger: nextLedger,
        };
      });
      return { ok: true };
    } catch (err) {
      return { ok: false, error: err instanceof Error ? err.message : 'Invalid transition' };
    }
  };

  const advanceSimulatedCourier = (
    orderId: string,
    next: 'assigned' | 'collected' | 'in_transit' | 'delivered'
  ) => {
    const order = state.orders.find((o) => o.id === orderId);
    if (!order || order.fulfilmentMode !== 'delivery') return;

    const statusMap: Record<typeof next, OrderStatus | null> = {
      assigned: null,
      collected: 'courier_collected',
      in_transit: 'in_transit',
      delivered: 'completed',
    };
    const targetStatus = statusMap[next];
    if (!targetStatus) {
      setState((s) => ({
        ...s,
        orders: s.orders.map((o) => (o.id === orderId ? { ...o, simulatedCourierStatus: 'assigned' } : o)),
      }));
      return;
    }

    const res = advanceOrder(
      orderId,
      targetStatus,
      'system',
      `Simulated courier status: ${next.replace('_', ' ')} (DEMO)`
    );
    if (res.ok) {
      setState((s) => ({
        ...s,
        orders: s.orders.map((o) => (o.id === orderId ? { ...o, simulatedCourierStatus: next } : o)),
      }));
    }
  };

  const cancelCustomerOrder = (orderId: string) => {
    const order = state.orders.find((o) => o.id === orderId);
    if (!order) return { ok: false, error: 'Order not found.' };
    if (!canCustomerCancel(order)) {
      return { ok: false, error: 'This order is already being prepared and cannot be self-cancelled.' };
    }
    return advanceOrder(orderId, 'cancelled', 'customer', 'Cancelled by customer before cook preparation');
  };

  const reorderOrder = (orderId: string): AddToCartResult => {
    const order = state.orders.find((o) => o.id === orderId);
    if (!order) return { ok: false, error: 'Order not found.' };
    const firstItem = order.items[0];
    if (!firstItem) return { ok: false, error: 'No items in order.' };
    return addToCart(firstItem.mealId, firstItem.quantity, true);
  };

  const submitReview = (orderId: string, rating: number, comment: string) => {
    const order = state.orders.find((o) => o.id === orderId);
    if (!order) return { ok: false, error: 'Order not found.' };
    if (!canLeaveReview(order)) {
      return { ok: false, error: 'Reviews are only unlocked after order completion.' };
    }
    const reviewId = `rev-${Date.now()}`;
    const firstItem = order.items[0];
    const newReview: Review = {
      id: reviewId,
      orderId: order.id,
      mealId: firstItem.mealId,
      cookId: order.cookId,
      authorName: order.customerName,
      rating,
      comment: comment.trim(),
      createdAt: new Date().toISOString().slice(0, 10),
      verifiedPurchase: true,
    };

    setState((s) => ({
      ...s,
      reviews: [newReview, ...s.reviews],
      orders: s.orders.map((o) => (o.id === orderId ? { ...o, reviewId } : o)),
      pointsLedger: awardPointsIdempotent(
        s.pointsLedger,
        `review-${orderId}`,
        `Honest verified review on ${firstItem.title}`,
        20
      ),
    }));
    return { ok: true };
  };

  const toggleFavoriteMeal = (mealId: string) => {
    setState((s) => ({
      ...s,
      favoriteMealIds: s.favoriteMealIds.includes(mealId)
        ? s.favoriteMealIds.filter((id) => id !== mealId)
        : [...s.favoriteMealIds, mealId],
    }));
  };

  const toggleFollowCook = (cookId: string) => {
    setState((s) => ({
      ...s,
      followedCookIds: s.followedCookIds.includes(cookId)
        ? s.followedCookIds.filter((id) => id !== cookId)
        : [...s.followedCookIds, cookId],
    }));
  };

  const toggleEventReservation = (eventId: string) => {
    setState((s) => ({
      ...s,
      events: s.events.map((ev) => {
        if (ev.id !== eventId) return ev;
        if (ev.userReserved) {
          return { ...ev, userReserved: false, reservedSeats: Math.max(0, ev.reservedSeats - 1) };
        }
        if (ev.reservedSeats >= ev.totalSeats) return ev;
        return { ...ev, userReserved: true, reservedSeats: ev.reservedSeats + 1 };
      }),
    }));
  };

  const simulateEventAttendance = (eventId: string) => {
    setState((s) => {
      const ev = s.events.find((e) => e.id === eventId);
      if (!ev || !ev.userReserved || ev.userAttended) return s;
      return {
        ...s,
        events: s.events.map((e) => (e.id === eventId ? { ...e, userAttended: true } : e)),
        pointsLedger: awardPointsIdempotent(
          s.pointsLedger,
          `event-attend-${eventId}`,
          `Attended ${ev.title} (demo)`,
          50
        ),
      };
    });
  };

  const reportSafetyIssue: KindContextValue['reportSafetyIssue'] = (payload) => {
    const newIncident: SafetyIncident = {
      id: `inc-${Date.now()}`,
      orderId: payload.orderId,
      mealId: payload.mealId,
      cookId: payload.cookId,
      reportedBy: 'Marta (Demo Student)',
      category: payload.category,
      summary: payload.summary,
      status: 'open',
      createdAt: new Date().toISOString().slice(0, 10),
    };
    setState((s) => ({
      ...s,
      incidents: [newIncident, ...s.incidents],
      notifications: [
        {
          id: `notif-${Date.now()}`,
          role: 'admin',
          title: 'New safety / support case',
          body: `${payload.category.toUpperCase()}: ${payload.summary.slice(0, 80)}`,
          createdAt: new Date().toISOString(),
          read: false,
        },
        ...s.notifications,
      ],
    }));
  };

  const submitCookApplication: KindContextValue['submitCookApplication'] = (cookData, firstMeal) => {
    const cookId = `cook-${Date.now()}`;
    const newCook: Cook = {
      ...cookData,
      id: cookId,
      rating: 5.0,
      reviewCount: 0,
      verificationStatus: 'submitted',
      verificationReason: 'New application submitted; awaiting Admin review',
      joinedDate: new Date().toISOString().slice(0, 10),
    };
    const newMeal: Meal = {
      ...firstMeal,
      id: `meal-${Date.now()}`,
      cookId,
      rating: 5.0,
      reviewCount: 0,
      published: false, // Blocked from publishing until cook is approved
    };
    setState((s) => ({
      ...s,
      cooks: [newCook, ...s.cooks],
      meals: [newMeal, ...s.meals],
      activeCookId: cookId,
      notifications: [
        {
          id: `notif-${Date.now()}`,
          role: 'admin',
          title: `New Cook Application: ${newCook.name}`,
          body: `${newCook.cuisine} in ${newCook.area} awaiting verification.`,
          createdAt: new Date().toISOString(),
          read: false,
        },
        ...s.notifications,
      ],
    }));
    return { cookId };
  };

  const upsertMeal = (meal: Meal) => {
    if (!meal.title.trim() || meal.priceCents <= 0 || meal.portionsAvailable < 0) {
      return { ok: false, error: 'Please provide a valid meal title, positive price, and non-negative portions.' };
    }
    const cook = state.cooks.find((c) => c.id === meal.cookId);
    if (meal.published && cook?.verificationStatus !== 'approved') {
      return { ok: false, error: 'Publishing is blocked until your cook profile is approved by Admin.' };
    }
    setState((s) => {
      const exists = s.meals.some((m) => m.id === meal.id);
      return {
        ...s,
        meals: exists ? s.meals.map((m) => (m.id === meal.id ? meal : m)) : [meal, ...s.meals],
      };
    });
    return { ok: true };
  };

  const toggleMealPublished = (mealId: string) => {
    const meal = state.meals.find((m) => m.id === mealId);
    if (!meal) return { ok: false, error: 'Meal not found.' };
    const cook = state.cooks.find((c) => c.id === meal.cookId);
    if (!meal.published && cook?.verificationStatus !== 'approved') {
      return { ok: false, error: 'Cannot publish while cook verification is pending or suspended.' };
    }
    setState((s) => ({
      ...s,
      meals: s.meals.map((m) => (m.id === mealId ? { ...m, published: !m.published } : m)),
    }));
    return { ok: true };
  };

  const updateCookVerification = (cookId: string, status: CookVerificationStatus, reason: string) => {
    setState((s) => ({
      ...s,
      cooks: s.cooks.map((c) =>
        c.id === cookId ? { ...c, verificationStatus: status, verificationReason: reason } : c
      ),
      notifications: [
        {
          id: `notif-${Date.now()}`,
          role: 'cook',
          title: `Cook verification updated: ${status}`,
          body: reason || `Status changed to ${status}`,
          createdAt: new Date().toISOString(),
          read: false,
        },
        ...s.notifications,
      ],
    }));
  };

  const issueSimulatedRefund = (orderId: string, reason: string) => {
    setState((s) => {
      const order = s.orders.find((o) => o.id === orderId);
      if (!order) return s;
      const now = new Date().toISOString();
      const updatedOrder: Order = {
        ...order,
        status: 'refunded',
        updatedAt: now,
        payoutSettled: false,
        timeline: [
          ...order.timeline,
          {
            id: `tl-ref-${Date.now()}`,
            timestamp: now,
            status: 'refund_pending',
            actor: 'admin',
            note: `Simulated refund initiated: ${reason}`,
          },
          {
            id: `tl-ref2-${Date.now() + 1}`,
            timestamp: now,
            status: 'refunded',
            actor: 'system',
            note: 'Simulated refund completed (DEMO — no real card transaction)',
          },
        ],
      };

      // Reverse order points if previously awarded, never negative
      let nextLedger = s.pointsLedger;
      if (order.pointsAwarded) {
        nextLedger = awardPointsIdempotent(
          nextLedger,
          `refund-reversal-${order.id}`,
          `Points reversal for refunded order ${order.reference}`,
          order.fulfilmentMode === 'pickup' ? -25 : -10
        );
      }

      return {
        ...s,
        orders: s.orders.map((o) => (o.id === orderId ? updatedOrder : o)),
        pointsLedger: nextLedger,
      };
    });
  };

  const resolveSafetyIncident = (
    incidentId: string,
    status: SafetyIncident['status'],
    resolutionNote: string
  ) => {
    setState((s) => ({
      ...s,
      incidents: s.incidents.map((inc) =>
        inc.id === incidentId ? { ...inc, status, resolutionNote } : inc
      ),
    }));
  };

  const settleCookPayouts = (cookId: string) => {
    setState((s) => ({
      ...s,
      orders: s.orders.map((o) =>
        o.cookId === cookId && o.status === 'completed' ? { ...o, payoutSettled: true } : o
      ),
    }));
  };

  const markNotificationsRead = () => {
    setState((s) => ({
      ...s,
      notifications: s.notifications.map((n) => ({ ...n, read: true })),
    }));
  };

  const resetDemoData = () => {
    const fresh = createInitialState();
    localStorage.setItem(STORAGE_KEY, JSON.stringify(fresh));
    setState(fresh);
  };

  return (
    <KindContext.Provider
      value={{
        ...state,
        isSupabaseConfigured,
        totalPoints,
        setRole,
        setActiveCookId,
        setSelectedArea,
        addToCart,
        updateCartQuantity,
        removeFromCart,
        updateCartField,
        clearCart,
        placeMockOrder,
        advanceOrder,
        advanceSimulatedCourier,
        cancelCustomerOrder,
        reorderOrder,
        submitReview,
        toggleFavoriteMeal,
        toggleFollowCook,
        toggleEventReservation,
        simulateEventAttendance,
        reportSafetyIssue,
        submitCookApplication,
        upsertMeal,
        toggleMealPublished,
        updateCookVerification,
        issueSimulatedRefund,
        resolveSafetyIncident,
        settleCookPayouts,
        markNotificationsRead,
        resetDemoData,
      }}
    >
      {children}
    </KindContext.Provider>
  );
};

export function useKind(): KindContextValue {
  const ctx = useContext(KindContext);
  if (!ctx) throw new Error('useKind must be used inside KindProvider');
  return ctx;
}
