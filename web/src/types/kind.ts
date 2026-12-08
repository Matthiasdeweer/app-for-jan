export type Role = 'customer' | 'cook' | 'admin';

export type FulfilmentMode = 'pickup' | 'delivery';

export type CookVerificationStatus =
  | 'draft'
  | 'submitted'
  | 'under_review'
  | 'approved'
  | 'changes_requested'
  | 'rejected'
  | 'expired'
  | 'suspended';

export type EuAllergen =
  | 'gluten'
  | 'crustaceans'
  | 'eggs'
  | 'fish'
  | 'peanuts'
  | 'soybeans'
  | 'milk'
  | 'nuts'
  | 'celery'
  | 'mustard'
  | 'sesame'
  | 'sulphites'
  | 'lupin'
  | 'molluscs';

export const EU_ALLERGENS: { key: EuAllergen; label: string }[] = [
  { key: 'gluten', label: 'Cereals containing gluten' },
  { key: 'crustaceans', label: 'Crustaceans' },
  { key: 'eggs', label: 'Eggs' },
  { key: 'fish', label: 'Fish' },
  { key: 'peanuts', label: 'Peanuts' },
  { key: 'soybeans', label: 'Soybeans' },
  { key: 'milk', label: 'Milk' },
  { key: 'nuts', label: 'Tree nuts' },
  { key: 'celery', label: 'Celery' },
  { key: 'mustard', label: 'Mustard' },
  { key: 'sesame', label: 'Sesame' },
  { key: 'sulphites', label: 'Sulphites' },
  { key: 'lupin', label: 'Lupin' },
  { key: 'molluscs', label: 'Molluscs' },
];

export type OrderStatus =
  | 'draft'
  | 'reserved'
  | 'payment_authorised'
  | 'pending_cook'
  | 'accepted'
  | 'preparing'
  | 'ready'
  | 'pickup_handover'
  | 'courier_collected'
  | 'in_transit'
  | 'completed'
  | 'rejected'
  | 'cancelled'
  | 'expired'
  | 'payment_failed'
  | 'refund_pending'
  | 'refunded'
  | 'delivery_failed'
  | 'disputed';

export type ActorRole = 'customer' | 'cook' | 'admin' | 'system';

export interface CookChecklist {
  identityChecked: boolean;
  pvdScopeDeclared: boolean;
  kitchenHygieneSelfCheck: boolean;
  allergenTrainingDone: boolean;
  vidPayoutDetailsProvided: boolean;
}

export interface Cook {
  id: string;
  name: string;
  cuisine: string;
  area: string;
  /** Private address is NEVER shown publicly on Cook Profile; only used internally or revealed post-acceptance for pickup */
  privateAddress: string;
  languages: string[];
  bio: string;
  specialties: string[];
  rating: number;
  reviewCount: number;
  verificationStatus: CookVerificationStatus;
  verificationReason?: string;
  checklist: CookChecklist;
  fulfilmentModes: FulfilmentMode[];
  illustrationKey: 'olena' | 'ilze' | 'giulia' | 'nino' | 'priya' | 'kemal' | 'default';
  joinedDate: string;
}

export interface Meal {
  id: string;
  cookId: string;
  title: string;
  cuisine: string;
  area: string;
  description: string;
  portionSize: string;
  priceCents: number;
  portionsAvailable: number;
  ingredients: string[];
  declaredAllergens: EuAllergen[];
  allergenNotes?: string;
  crossContactUnknown: boolean;
  dietaryTags: string[];
  storageNotes: string;
  reheatingNotes: string;
  fulfilmentModes: FulfilmentMode[];
  nextSlotLabel: string;
  prepDateIso: string;
  orderCutoffLabel: string;
  packagingNote: string;
  rating: number;
  reviewCount: number;
  published: boolean;
  illustrationKey:
    | 'varenyky'
    | 'borscht'
    | 'peas'
    | 'pancakes'
    | 'pink_soup'
    | 'lasagne'
    | 'pasta_fagioli'
    | 'khachapuri'
    | 'lobio'
    | 'khinkali'
    | 'chana'
    | 'dal'
    | 'paneer'
    | 'mercimek'
    | 'imam';
}

export interface CartItem {
  mealId: string;
  quantity: number;
}

export interface CartState {
  cookId: string | null;
  items: CartItem[];
  fulfilmentMode: FulfilmentMode;
  selectedSlot: string;
  deliveryAddress: string;
  deliveryArea: string;
  contactPhone: string;
  orderNotes: string;
  promoCode: string;
  ecoPackagingOptIn: boolean;
}

export interface OrderPricingSnapshot {
  foodSubtotalCents: number;
  discountCents: number;
  discountedFoodCents: number;
  serviceFeeCents: number;
  fulfilmentFeeCents: number;
  ecoPackagingFeeCents: number;
  customerTotalCents: number;
  commissionCents: number;
  cookEarningsCents: number;
  commissionRateBps: number;
  promoApplied: string | null;
}

export interface OrderTimelineEvent {
  id: string;
  timestamp: string;
  status: OrderStatus;
  actor: ActorRole;
  note: string;
}

export interface Order {
  id: string;
  reference: string;
  customerName: string;
  cookId: string;
  area: string;
  fulfilmentMode: FulfilmentMode;
  slotLabel: string;
  deliveryAddress?: string;
  contactPhone: string;
  orderNotes?: string;
  ecoPackagingOptIn: boolean;
  pickupCode: string;
  items: {
    mealId: string;
    title: string;
    quantity: number;
    unitPriceCents: number;
  }[];
  pricing: OrderPricingSnapshot;
  status: OrderStatus;
  timeline: OrderTimelineEvent[];
  createdAt: string;
  updatedAt: string;
  simulatedPaymentRef: string;
  simulatedCourierStatus?: 'awaiting_booking' | 'assigned' | 'collected' | 'in_transit' | 'delivered' | 'failed';
  reviewId?: string;
  pointsAwarded?: boolean;
  payoutSettled?: boolean;
}

export interface Review {
  id: string;
  orderId: string;
  mealId: string;
  cookId: string;
  authorName: string;
  rating: number;
  comment: string;
  createdAt: string;
  verifiedPurchase: boolean;
}

export interface CommunityEvent {
  id: string;
  title: string;
  hostName: string;
  areaVenue: string;
  dateLabel: string;
  priceCents: number;
  totalSeats: number;
  reservedSeats: number;
  dietaryInfo: string;
  category: string;
  userReserved: boolean;
  userAttended: boolean;
}

export interface PointsTransaction {
  id: string;
  date: string;
  description: string;
  points: number;
  eventKey: string;
}

export interface SafetyIncident {
  id: string;
  orderId?: string;
  mealId?: string;
  cookId: string;
  reportedBy: string;
  category: 'allergen' | 'hygiene' | 'delivery' | 'quality' | 'other';
  summary: string;
  status: 'open' | 'investigating' | 'resolved';
  createdAt: string;
  resolutionNote?: string;
}

export interface ZoneConfig {
  name: string;
  pilotLaunchZone: boolean;
  deliveryEligible: boolean;
  etaLabel: string;
}

export interface AppNotification {
  id: string;
  role: Role | 'all';
  title: string;
  body: string;
  createdAt: string;
  read: boolean;
}
