-- ============================================================================
-- KiND (KitchenNextDoor) — Initial PostgreSQL / Supabase Schema
-- Version: 001
-- Currency: EUR (integer cents) | Timezone: Europe/Riga
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ----------------------------------------------------------------------------
-- 1. Helper Functions
-- ----------------------------------------------------------------------------

CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
  NEW.updated_at = now();
  RETURN NEW;
END;
$$;

-- ----------------------------------------------------------------------------
-- 2. Core Tables
-- ----------------------------------------------------------------------------

-- Profiles (customer, cook, admin)
CREATE TABLE IF NOT EXISTS public.profiles (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  role text NOT NULL DEFAULT 'customer' CHECK (role IN ('customer', 'cook', 'admin')),
  display_name text NOT NULL,
  email text UNIQUE,
  area text NOT NULL DEFAULT 'Āgenskalns',
  demo_points integer NOT NULL DEFAULT 0 CHECK (demo_points >= 0),
  lifetime_points integer NOT NULL DEFAULT 0 CHECK (lifetime_points >= 0),
  consent_version text NOT NULL DEFAULT 'v1-demo',
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TRIGGER trg_profiles_updated_at
  BEFORE UPDATE ON public.profiles
  FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- Helper role check functions (SECURITY DEFINER to avoid RLS recursion)
CREATE OR REPLACE FUNCTION public.is_admin(p_uid uuid DEFAULT auth.uid())
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT EXISTS (
    SELECT 1 FROM public.profiles WHERE id = p_uid AND role = 'admin'
  );
$$;

-- Cooks (contains private_address & verification docs — protected by RLS)
CREATE TABLE IF NOT EXISTS public.cooks (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  profile_id uuid UNIQUE REFERENCES public.profiles(id) ON DELETE CASCADE,
  name text NOT NULL,
  cuisine text NOT NULL,
  neighbourhood text NOT NULL,
  private_address text NOT NULL,
  pickup_instructions text NOT NULL DEFAULT 'Ring bell at main entrance; pickup code required.',
  languages text[] NOT NULL DEFAULT '{}',
  bio text NOT NULL DEFAULT '',
  specialties text[] NOT NULL DEFAULT '{}',
  verification_status text NOT NULL DEFAULT 'draft' CHECK (
    verification_status IN (
      'draft',
      'submitted',
      'under_review',
      'approved',
      'changes_requested',
      'rejected',
      'expired',
      'suspended'
    )
  ),
  checklist_json jsonb NOT NULL DEFAULT '{}'::jsonb,
  admin_notes text NOT NULL DEFAULT '',
  rating_avg numeric(3,2) NOT NULL DEFAULT 0.00,
  review_count integer NOT NULL DEFAULT 0 CHECK (review_count >= 0),
  follower_count integer NOT NULL DEFAULT 0 CHECK (follower_count >= 0),
  pickup_enabled boolean NOT NULL DEFAULT true,
  delivery_enabled boolean NOT NULL DEFAULT true,
  portrait_url text,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TRIGGER trg_cooks_updated_at
  BEFORE UPDATE ON public.cooks
  FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

CREATE INDEX IF NOT EXISTS idx_cooks_verification_status ON public.cooks(verification_status);
CREATE INDEX IF NOT EXISTS idx_cooks_neighbourhood ON public.cooks(neighbourhood);

CREATE OR REPLACE FUNCTION public.current_cook_id(p_uid uuid DEFAULT auth.uid())
RETURNS uuid
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT id FROM public.cooks WHERE profile_id = p_uid LIMIT 1;
$$;

-- Public-safe view of cooks (omits private_address, admin_notes, checklist_json)
CREATE OR REPLACE VIEW public.public_cooks AS
SELECT
  id,
  profile_id,
  name,
  cuisine,
  neighbourhood,
  languages,
  bio,
  specialties,
  verification_status,
  rating_avg,
  review_count,
  follower_count,
  pickup_enabled,
  delivery_enabled,
  portrait_url,
  created_at
FROM public.cooks;

GRANT SELECT ON public.public_cooks TO anon, authenticated;

-- Meals
CREATE TABLE IF NOT EXISTS public.meals (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  cook_id uuid NOT NULL REFERENCES public.cooks(id) ON DELETE CASCADE,
  title text NOT NULL,
  cuisine text NOT NULL,
  description text NOT NULL DEFAULT '',
  portion_size text NOT NULL DEFAULT '1 portion (~350g)',
  ingredients text[] NOT NULL DEFAULT '{}',
  -- Must represent all 14 EU allergens:
  -- gluten, crustaceans, eggs, fish, peanuts, soybeans, milk, nuts,
  -- celery, mustard, sesame, sulphites, lupin, molluscs
  allergens_json jsonb NOT NULL DEFAULT '{
    "gluten": false,
    "crustaceans": false,
    "eggs": false,
    "fish": false,
    "peanuts": false,
    "soybeans": false,
    "milk": false,
    "nuts": false,
    "celery": false,
    "mustard": false,
    "sesame": false,
    "sulphites": false,
    "lupin": false,
    "molluscs": false
  }'::jsonb,
  allergen_notes text NOT NULL DEFAULT '',
  cross_contact_unknown boolean NOT NULL DEFAULT false,
  dietary_tags text[] NOT NULL DEFAULT '{}',
  storage_notes text NOT NULL DEFAULT 'Keep refrigerated at 2-4°C. Consume within 24 hours.',
  reheating_notes text NOT NULL DEFAULT 'Reheat thoroughly until piping hot (75°C+) before serving.',
  packaging_notes text NOT NULL DEFAULT 'Food-safe recyclable container with allergen label.',
  price_cents integer NOT NULL CHECK (price_cents > 0),
  stock integer NOT NULL DEFAULT 0 CHECK (stock >= 0),
  prep_date date NOT NULL DEFAULT (now() AT TIME ZONE 'Europe/Riga')::date,
  cutoff_at timestamptz NOT NULL,
  pickup_enabled boolean NOT NULL DEFAULT true,
  delivery_enabled boolean NOT NULL DEFAULT true,
  slots_json jsonb NOT NULL DEFAULT '[]'::jsonb,
  status text NOT NULL DEFAULT 'draft' CHECK (status IN ('draft', 'published', 'paused', 'archived')),
  photo_url text,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TRIGGER trg_meals_updated_at
  BEFORE UPDATE ON public.meals
  FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

CREATE INDEX IF NOT EXISTS idx_meals_cook_id ON public.meals(cook_id);
CREATE INDEX IF NOT EXISTS idx_meals_status ON public.meals(status);
CREATE INDEX IF NOT EXISTS idx_meals_price_cents ON public.meals(price_cents);

-- App Config (versioned fee settings & pilot zones)
CREATE TABLE IF NOT EXISTS public.app_config (
  version text PRIMARY KEY,
  is_active boolean NOT NULL DEFAULT true,
  commission_bps integer NOT NULL DEFAULT 1500 CHECK (commission_bps >= 0 AND commission_bps <= 10000),
  service_fee_cents integer NOT NULL DEFAULT 80 CHECK (service_fee_cents >= 0),
  delivery_fee_cents integer NOT NULL DEFAULT 199 CHECK (delivery_fee_cents >= 0),
  pickup_fee_cents integer NOT NULL DEFAULT 0 CHECK (pickup_fee_cents >= 0),
  eco_packaging_cents integer NOT NULL DEFAULT 0 CHECK (eco_packaging_cents >= 0),
  kind10_discount_bps integer NOT NULL DEFAULT 1000 CHECK (kind10_discount_bps >= 0 AND kind10_discount_bps <= 10000),
  pilot_zones jsonb NOT NULL DEFAULT '["Centrs", "Ķīpsala", "Āgenskalns"]'::jsonb,
  demo_mode boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TRIGGER trg_app_config_updated_at
  BEFORE UPDATE ON public.app_config
  FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- Orders
CREATE TABLE IF NOT EXISTS public.orders (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  order_ref text NOT NULL UNIQUE,
  customer_id uuid NOT NULL REFERENCES public.profiles(id),
  cook_id uuid NOT NULL REFERENCES public.cooks(id),
  fulfilment_mode text NOT NULL CHECK (fulfilment_mode IN ('pickup', 'delivery')),
  slot_label text NOT NULL,
  delivery_address text,
  delivery_zone text,
  order_notes text NOT NULL DEFAULT '',
  promo_code text,
  eco_packaging boolean NOT NULL DEFAULT false,
  food_subtotal_cents integer NOT NULL CHECK (food_subtotal_cents >= 0),
  discount_cents integer NOT NULL DEFAULT 0 CHECK (discount_cents >= 0),
  service_fee_cents integer NOT NULL CHECK (service_fee_cents >= 0),
  delivery_fee_cents integer NOT NULL CHECK (delivery_fee_cents >= 0),
  customer_total_cents integer NOT NULL CHECK (customer_total_cents >= 0),
  commission_cents integer NOT NULL CHECK (commission_cents >= 0),
  cook_earnings_cents integer NOT NULL CHECK (cook_earnings_cents >= 0),
  fee_rule_version text NOT NULL REFERENCES public.app_config(version),
  status text NOT NULL DEFAULT 'reserved' CHECK (
    status IN (
      'draft_cart',
      'reserved',
      'payment_authorised',
      'pending_cook_acceptance',
      'accepted',
      'preparing',
      'ready',
      'pickup_handover',
      'courier_collected',
      'in_transit',
      'completed',
      'rejected',
      'cancelled',
      'expired',
      'payment_failed',
      'refund_pending',
      'refunded',
      'delivery_failed',
      'disputed'
    )
  ),
  pickup_code text,
  courier_status text,
  idempotency_key text UNIQUE,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TRIGGER trg_orders_updated_at
  BEFORE UPDATE ON public.orders
  FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

CREATE INDEX IF NOT EXISTS idx_orders_customer_id ON public.orders(customer_id);
CREATE INDEX IF NOT EXISTS idx_orders_cook_id ON public.orders(cook_id);
CREATE INDEX IF NOT EXISTS idx_orders_status ON public.orders(status);

-- Order Items
CREATE TABLE IF NOT EXISTS public.order_items (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id uuid NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
  meal_id uuid NOT NULL REFERENCES public.meals(id),
  meal_title text NOT NULL,
  unit_price_cents integer NOT NULL CHECK (unit_price_cents > 0),
  quantity integer NOT NULL CHECK (quantity > 0),
  line_total_cents integer NOT NULL CHECK (line_total_cents >= 0)
);

CREATE INDEX IF NOT EXISTS idx_order_items_order_id ON public.order_items(order_id);

-- Order Events (audit timeline)
CREATE TABLE IF NOT EXISTS public.order_events (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id uuid NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
  from_status text,
  to_status text NOT NULL,
  actor_id uuid REFERENCES public.profiles(id) ON DELETE SET NULL,
  actor_role text NOT NULL CHECK (actor_role IN ('customer', 'cook', 'admin', 'system')),
  reason text NOT NULL DEFAULT '',
  batch_ref text,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_order_events_order_id ON public.order_events(order_id);

-- Financial Ledger Entries
CREATE TABLE IF NOT EXISTS public.ledger_entries (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  entry_type text NOT NULL CHECK (
    entry_type IN (
      'food_gmv',
      'customer_collection',
      'commission',
      'service_fee',
      'delivery_fee',
      'cook_payable',
      'discount',
      'refund',
      'payout',
      'adjustment'
    )
  ),
  order_id uuid REFERENCES public.orders(id) ON DELETE SET NULL,
  cook_id uuid REFERENCES public.cooks(id) ON DELETE SET NULL,
  amount_cents integer NOT NULL,
  description text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_ledger_entries_order_id ON public.ledger_entries(order_id);
CREATE INDEX IF NOT EXISTS idx_ledger_entries_cook_id ON public.ledger_entries(cook_id);

-- Reviews (1 per completed order)
CREATE TABLE IF NOT EXISTS public.reviews (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id uuid NOT NULL UNIQUE REFERENCES public.orders(id) ON DELETE CASCADE,
  customer_id uuid NOT NULL REFERENCES public.profiles(id),
  cook_id uuid NOT NULL REFERENCES public.cooks(id),
  meal_id uuid REFERENCES public.meals(id),
  rating integer NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment text NOT NULL DEFAULT '',
  is_verified_purchase boolean NOT NULL DEFAULT true,
  moderation_status text NOT NULL DEFAULT 'published' CHECK (moderation_status IN ('published', 'hidden', 'flagged')),
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_reviews_cook_id ON public.reviews(cook_id);
CREATE INDEX IF NOT EXISTS idx_reviews_meal_id ON public.reviews(meal_id);

-- KiNDness Points Transactions (idempotent via unique event_id)
CREATE TABLE IF NOT EXISTS public.points_transactions (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  profile_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  event_id text NOT NULL UNIQUE,
  delta_points integer NOT NULL,
  reason text NOT NULL,
  order_id uuid REFERENCES public.orders(id) ON DELETE SET NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_points_transactions_profile_id ON public.points_transactions(profile_id);

-- Community Events
CREATE TABLE IF NOT EXISTS public.community_events (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  title text NOT NULL,
  event_type text NOT NULL,
  host_name text NOT NULL,
  cook_id uuid REFERENCES public.cooks(id) ON DELETE SET NULL,
  area text NOT NULL,
  venue_label text NOT NULL,
  starts_at timestamptz NOT NULL,
  price_cents integer NOT NULL DEFAULT 0 CHECK (price_cents >= 0),
  capacity integer NOT NULL CHECK (capacity > 0),
  seats_remaining integer NOT NULL CHECK (seats_remaining >= 0),
  dietary_info text NOT NULL DEFAULT '',
  description text NOT NULL DEFAULT '',
  is_demo boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now()
);

-- Event Reservations
CREATE TABLE IF NOT EXISTS public.event_reservations (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  event_id uuid NOT NULL REFERENCES public.community_events(id) ON DELETE CASCADE,
  profile_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  seats integer NOT NULL DEFAULT 1 CHECK (seats > 0),
  status text NOT NULL DEFAULT 'reserved' CHECK (status IN ('reserved', 'cancelled', 'attended')),
  created_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (event_id, profile_id)
);

-- Safety & Support Cases
CREATE TABLE IF NOT EXISTS public.safety_cases (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id uuid REFERENCES public.orders(id) ON DELETE SET NULL,
  cook_id uuid REFERENCES public.cooks(id) ON DELETE SET NULL,
  reporter_id uuid REFERENCES public.profiles(id) ON DELETE SET NULL,
  case_type text NOT NULL CHECK (case_type IN ('allergen_concern', 'food_safety', 'missing_item', 'delivery_issue', 'quality', 'other')),
  severity text NOT NULL DEFAULT 'medium' CHECK (severity IN ('low', 'medium', 'high', 'critical')),
  status text NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'investigating', 'resolved', 'closed')),
  description text NOT NULL,
  resolution_notes text NOT NULL DEFAULT '',
  batch_ref text,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TRIGGER trg_safety_cases_updated_at
  BEFORE UPDATE ON public.safety_cases
  FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- Favourites & Follows (for Customer profile / discovery)
CREATE TABLE IF NOT EXISTS public.meal_favourites (
  profile_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  meal_id uuid NOT NULL REFERENCES public.meals(id) ON DELETE CASCADE,
  created_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (profile_id, meal_id)
);

CREATE TABLE IF NOT EXISTS public.cook_follows (
  profile_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  cook_id uuid NOT NULL REFERENCES public.cooks(id) ON DELETE CASCADE,
  created_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (profile_id, cook_id)
);

-- ----------------------------------------------------------------------------
-- 3. Row-Level Security (RLS)
-- ----------------------------------------------------------------------------

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.cooks ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.meals ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.app_config ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.order_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.order_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ledger_entries ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.reviews ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.points_transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.community_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.event_reservations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.safety_cases ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.meal_favourites ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.cook_follows ENABLE ROW LEVEL SECURITY;

-- Profiles: users read/update own profile; admins read/manage all
CREATE POLICY profiles_select_own_or_admin ON public.profiles
  FOR SELECT USING (id = auth.uid() OR public.is_admin());

CREATE POLICY profiles_insert_own ON public.profiles
  FOR INSERT WITH CHECK (id = auth.uid() OR public.is_admin());

CREATE POLICY profiles_update_own_or_admin ON public.profiles
  FOR UPDATE USING (id = auth.uid() OR public.is_admin());

-- Cooks: ONLY owner cook and admin can read full cooks row (protects private_address, admin_notes, checklist_json)
-- Public/customers MUST use public_cooks view.
CREATE POLICY cooks_select_owner_or_admin ON public.cooks
  FOR SELECT USING (profile_id = auth.uid() OR public.is_admin());

CREATE POLICY cooks_insert_owner_or_admin ON public.cooks
  FOR INSERT WITH CHECK (profile_id = auth.uid() OR public.is_admin());

CREATE POLICY cooks_update_owner_or_admin ON public.cooks
  FOR UPDATE USING (profile_id = auth.uid() OR public.is_admin());

-- Meals:
-- Public/customer can preview published meals from approved OR pending ('submitted'/'under_review') cooks;
-- suspended/rejected/expired/draft cooks are hidden from public discovery.
-- Cooks see all their own meals; admins see all.
CREATE POLICY meals_select_public_or_owner ON public.meals
  FOR SELECT USING (
    public.is_admin()
    OR cook_id = public.current_cook_id()
    OR (
      status = 'published'
      AND EXISTS (
        SELECT 1 FROM public.cooks c
        WHERE c.id = meals.cook_id
          AND c.verification_status IN ('approved', 'submitted', 'under_review')
      )
    )
  );

CREATE POLICY meals_insert_cook_or_admin ON public.meals
  FOR INSERT WITH CHECK (
    public.is_admin() OR cook_id = public.current_cook_id()
  );

CREATE POLICY meals_update_cook_or_admin ON public.meals
  FOR UPDATE USING (
    public.is_admin() OR cook_id = public.current_cook_id()
  );

-- App Config: readable by everyone, writable by admin only
CREATE POLICY app_config_select_all ON public.app_config
  FOR SELECT USING (true);

CREATE POLICY app_config_admin_all ON public.app_config
  FOR ALL USING (public.is_admin());

-- Orders: customer, assigned cook, or admin
CREATE POLICY orders_select_participant_or_admin ON public.orders
  FOR SELECT USING (
    public.is_admin()
    OR customer_id = auth.uid()
    OR cook_id = public.current_cook_id()
  );

-- Order items & order events follow order visibility
CREATE POLICY order_items_select_participant_or_admin ON public.order_items
  FOR SELECT USING (
    EXISTS (
      SELECT 1 FROM public.orders o
      WHERE o.id = order_items.order_id
        AND (public.is_admin() OR o.customer_id = auth.uid() OR o.cook_id = public.current_cook_id())
    )
  );

CREATE POLICY order_events_select_participant_or_admin ON public.order_events
  FOR SELECT USING (
    EXISTS (
      SELECT 1 FROM public.orders o
      WHERE o.id = order_events.order_id
        AND (public.is_admin() OR o.customer_id = auth.uid() OR o.cook_id = public.current_cook_id())
    )
  );

-- Ledger entries: cook sees own cook_id entries, admin sees all
CREATE POLICY ledger_select_cook_or_admin ON public.ledger_entries
  FOR SELECT USING (
    public.is_admin() OR cook_id = public.current_cook_id()
  );

-- Reviews: public sees published reviews; customer can insert only for own completed order
CREATE POLICY reviews_select_published_or_admin ON public.reviews
  FOR SELECT USING (
    moderation_status = 'published' OR customer_id = auth.uid() OR public.is_admin()
  );

CREATE POLICY reviews_insert_verified_order ON public.reviews
  FOR INSERT WITH CHECK (
    customer_id = auth.uid()
    AND EXISTS (
      SELECT 1 FROM public.orders o
      WHERE o.id = reviews.order_id
        AND o.customer_id = auth.uid()
        AND o.status = 'completed'
    )
  );

CREATE POLICY reviews_update_admin ON public.reviews
  FOR UPDATE USING (public.is_admin());

-- Points transactions: owner or admin
CREATE POLICY points_select_own_or_admin ON public.points_transactions
  FOR SELECT USING (profile_id = auth.uid() OR public.is_admin());

-- Community events: public read, admin write
CREATE POLICY community_events_select_all ON public.community_events
  FOR SELECT USING (true);

CREATE POLICY community_events_admin_all ON public.community_events
  FOR ALL USING (public.is_admin());

-- Event reservations: owner or admin
CREATE POLICY event_reservations_select_own_or_admin ON public.event_reservations
  FOR SELECT USING (profile_id = auth.uid() OR public.is_admin());

-- Safety cases: reporter, involved cook, or admin
CREATE POLICY safety_cases_select_involved_or_admin ON public.safety_cases
  FOR SELECT USING (
    public.is_admin()
    OR reporter_id = auth.uid()
    OR cook_id = public.current_cook_id()
  );

CREATE POLICY safety_cases_insert_authenticated ON public.safety_cases
  FOR INSERT WITH CHECK (
    reporter_id = auth.uid() OR public.is_admin()
  );

CREATE POLICY safety_cases_update_admin ON public.safety_cases
  FOR UPDATE USING (public.is_admin());

-- Favourites & follows: own profile
CREATE POLICY meal_favourites_own ON public.meal_favourites
  FOR ALL USING (profile_id = auth.uid() OR public.is_admin());

CREATE POLICY cook_follows_own ON public.cook_follows
  FOR ALL USING (profile_id = auth.uid() OR public.is_admin());

-- ----------------------------------------------------------------------------
-- 4. Atomic PostgreSQL RPCs
-- ----------------------------------------------------------------------------

-- 4A. Create and reserve order atomically (integer-cent math, half-up rounding)
CREATE OR REPLACE FUNCTION public.create_and_reserve_order(
  p_customer_id uuid,
  p_cook_id uuid,
  p_items jsonb,
  p_fulfilment_mode text,
  p_slot_label text,
  p_delivery_address text DEFAULT NULL,
  p_delivery_zone text DEFAULT NULL,
  p_order_notes text DEFAULT '',
  p_promo_code text DEFAULT NULL,
  p_eco_packaging boolean DEFAULT false,
  p_idempotency_key text DEFAULT NULL
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_existing_order public.orders%ROWTYPE;
  v_config public.app_config%ROWTYPE;
  v_cook public.cooks%ROWTYPE;
  v_meal public.meals%ROWTYPE;
  v_item record;
  v_food_subtotal_cents integer := 0;
  v_discount_cents integer := 0;
  v_commission_cents integer := 0;
  v_cook_earnings_cents integer := 0;
  v_service_fee_cents integer := 0;
  v_delivery_fee_cents integer := 0;
  v_customer_total_cents integer := 0;
  v_order_id uuid;
  v_order_ref text;
  v_pickup_code text;
  v_batch_ref text;
  v_zone_valid boolean := false;
  v_slot_valid boolean := false;
BEGIN
  -- 1. Idempotency check
  IF p_idempotency_key IS NOT NULL AND length(trim(p_idempotency_key)) > 0 THEN
    SELECT * INTO v_existing_order
    FROM public.orders
    WHERE idempotency_key = p_idempotency_key;

    IF FOUND THEN
      RETURN jsonb_build_object(
        'order', to_jsonb(v_existing_order),
        'idempotent_replay', true
      );
    END IF;
  END IF;

  -- 2. Validate fulfilment mode and items
  IF p_fulfilment_mode NOT IN ('pickup', 'delivery') THEN
    RAISE EXCEPTION 'Invalid fulfilment_mode: %', p_fulfilment_mode;
  END IF;

  IF p_items IS NULL OR jsonb_typeof(p_items) <> 'array' OR jsonb_array_length(p_items) = 0 THEN
    RAISE EXCEPTION 'Order must contain at least one item';
  END IF;

  -- 3. Load active fee configuration
  SELECT * INTO v_config
  FROM public.app_config
  WHERE is_active = true
  ORDER BY created_at DESC
  LIMIT 1;

  IF NOT FOUND THEN
    RAISE EXCEPTION 'No active app_config found';
  END IF;

  -- 4. Validate delivery zone & address if delivery
  IF p_fulfilment_mode = 'delivery' THEN
    IF p_delivery_address IS NULL OR length(trim(p_delivery_address)) = 0 THEN
      RAISE EXCEPTION 'Delivery address is required for delivery orders';
    END IF;

    IF p_delivery_zone IS NULL OR NOT (v_config.pilot_zones ? p_delivery_zone) THEN
      RAISE EXCEPTION 'Delivery zone "%" is outside pilot coverage', COALESCE(p_delivery_zone, '');
    END IF;
  END IF;

  -- 5. Lock and validate cook (must be approved!)
  SELECT * INTO v_cook
  FROM public.cooks
  WHERE id = p_cook_id
  FOR SHARE;

  IF NOT FOUND THEN
    RAISE EXCEPTION 'Cook not found';
  END IF;

  IF v_cook.verification_status <> 'approved' THEN
    RAISE EXCEPTION 'Cook "%" is not approved to accept orders (status: %)', v_cook.name, v_cook.verification_status;
  END IF;

  IF p_fulfilment_mode = 'pickup' AND NOT v_cook.pickup_enabled THEN
    RAISE EXCEPTION 'Pickup is not enabled for this cook';
  END IF;

  IF p_fulfilment_mode = 'delivery' AND NOT v_cook.delivery_enabled THEN
    RAISE EXCEPTION 'Delivery is not enabled for this cook';
  END IF;

  -- 6. Lock meal rows in deterministic order to prevent deadlocks, validate stock & slots
  FOR v_item IN
    SELECT
      (elem->>'meal_id')::uuid AS meal_id,
      (elem->>'quantity')::integer AS quantity
    FROM jsonb_array_elements(p_items) AS elem
    ORDER BY (elem->>'meal_id')::uuid
  LOOP
    IF v_item.quantity IS NULL OR v_item.quantity <= 0 THEN
      RAISE EXCEPTION 'Quantity must be positive';
    END IF;

    SELECT * INTO v_meal
    FROM public.meals
    WHERE id = v_item.meal_id
    FOR UPDATE;

    IF NOT FOUND THEN
      RAISE EXCEPTION 'Meal % not found', v_item.meal_id;
    END IF;

    IF v_meal.cook_id <> p_cook_id THEN
      RAISE EXCEPTION 'All items in one checkout must belong to the same cook';
    END IF;

    IF v_meal.status <> 'published' THEN
      RAISE EXCEPTION 'Meal "%" is not available (status: %)', v_meal.title, v_meal.status;
    END IF;

    IF v_meal.cutoff_at <= now() THEN
      RAISE EXCEPTION 'Order cutoff has passed for meal "%"', v_meal.title;
    END IF;

    IF p_fulfilment_mode = 'pickup' AND NOT v_meal.pickup_enabled THEN
      RAISE EXCEPTION 'Pickup is not enabled for meal "%"', v_meal.title;
    END IF;

    IF p_fulfilment_mode = 'delivery' AND NOT v_meal.delivery_enabled THEN
      RAISE EXCEPTION 'Delivery is not enabled for meal "%"', v_meal.title;
    END IF;

    IF jsonb_array_length(v_meal.slots_json) > 0 THEN
      SELECT EXISTS (
        SELECT 1
        FROM jsonb_array_elements(v_meal.slots_json) s
        WHERE s->>'label' = p_slot_label
          AND COALESCE((s->>'available')::boolean, true) = true
      ) INTO v_slot_valid;

      IF NOT v_slot_valid THEN
        RAISE EXCEPTION 'Selected slot "%" is unavailable for meal "%"', p_slot_label, v_meal.title;
      END IF;
    END IF;

    IF v_meal.stock < v_item.quantity THEN
      RAISE EXCEPTION 'Insufficient stock for "%" (requested %, available %)', v_meal.title, v_item.quantity, v_meal.stock;
    END IF;

    UPDATE public.meals
    SET stock = stock - v_item.quantity
    WHERE id = v_meal.id;

    v_food_subtotal_cents := v_food_subtotal_cents + (v_meal.price_cents * v_item.quantity);
  END LOOP;

  -- 7. Integer-cent fee & rounding calculations (half-up)
  IF upper(trim(COALESCE(p_promo_code, ''))) = 'KIND10' THEN
    v_discount_cents := ((v_food_subtotal_cents * v_config.kind10_discount_bps) + 5000) / 10000;
  END IF;

  v_commission_cents := ((v_food_subtotal_cents * v_config.commission_bps) + 5000) / 10000;
  v_cook_earnings_cents := v_food_subtotal_cents - v_commission_cents;
  v_service_fee_cents := v_config.service_fee_cents;
  v_delivery_fee_cents := CASE
    WHEN p_fulfilment_mode = 'delivery' THEN v_config.delivery_fee_cents
    ELSE v_config.pickup_fee_cents
  END;
  v_customer_total_cents := GREATEST(0, v_food_subtotal_cents - v_discount_cents)
    + v_service_fee_cents
    + v_delivery_fee_cents;

  -- 8. Generate references & insert order
  v_order_id := gen_random_uuid();
  v_order_ref := 'KIND-' || to_char(now() AT TIME ZONE 'Europe/Riga', 'YYYYMMDD') || '-' || upper(substr(replace(v_order_id::text, '-', ''), 1, 5));
  v_batch_ref := 'BATCH-' || to_char(now() AT TIME ZONE 'Europe/Riga', 'YYYYMMDD') || '-' || upper(substr(replace(p_cook_id::text, '-', ''), 1, 4));
  v_pickup_code := CASE
    WHEN p_fulfilment_mode = 'pickup' THEN lpad((floor(random() * 9000) + 1000)::text, 4, '0')
    ELSE NULL
  END;

  INSERT INTO public.orders (
    id, order_ref, customer_id, cook_id, fulfilment_mode, slot_label,
    delivery_address, delivery_zone, order_notes, promo_code, eco_packaging,
    food_subtotal_cents, discount_cents, service_fee_cents, delivery_fee_cents,
    customer_total_cents, commission_cents, cook_earnings_cents, fee_rule_version,
    status, pickup_code, courier_status, idempotency_key
  ) VALUES (
    v_order_id, v_order_ref, p_customer_id, p_cook_id, p_fulfilment_mode, p_slot_label,
    p_delivery_address, p_delivery_zone, COALESCE(p_order_notes, ''), NULLIF(trim(COALESCE(p_promo_code, '')), ''),
    COALESCE(p_eco_packaging, false),
    v_food_subtotal_cents, v_discount_cents, v_service_fee_cents, v_delivery_fee_cents,
    v_customer_total_cents, v_commission_cents, v_cook_earnings_cents, v_config.version,
    'pending_cook_acceptance', v_pickup_code,
    CASE WHEN p_fulfilment_mode = 'delivery' THEN 'awaiting_cook_acceptance' ELSE NULL END,
    NULLIF(trim(COALESCE(p_idempotency_key, '')), '')
  );

  -- 9. Insert order items
  INSERT INTO public.order_items (order_id, meal_id, meal_title, unit_price_cents, quantity, line_total_cents)
  SELECT
    v_order_id,
    m.id,
    m.title,
    m.price_cents,
    (elem->>'quantity')::integer,
    m.price_cents * (elem->>'quantity')::integer
  FROM jsonb_array_elements(p_items) AS elem
  JOIN public.meals m ON m.id = (elem->>'meal_id')::uuid;

  -- 10. Record state trail in order_events
  INSERT INTO public.order_events (order_id, from_status, to_status, actor_id, actor_role, reason, batch_ref)
  VALUES
    (v_order_id, NULL, 'reserved', p_customer_id, 'customer', 'Stock reserved at checkout', v_batch_ref),
    (v_order_id, 'reserved', 'payment_authorised', p_customer_id, 'system', 'Mock payment authorised (demo)', v_batch_ref),
    (v_order_id, 'payment_authorised', 'pending_cook_acceptance', p_customer_id, 'system', 'Sent to cook for acceptance', v_batch_ref);

  -- 11. Record accounting ledger entries
  INSERT INTO public.ledger_entries (entry_type, order_id, cook_id, amount_cents, description)
  VALUES
    ('food_gmv', v_order_id, p_cook_id, v_food_subtotal_cents, 'Food GMV for ' || v_order_ref),
    ('commission', v_order_id, p_cook_id, v_commission_cents, 'KiND 15% commission for ' || v_order_ref),
    ('cook_payable', v_order_id, p_cook_id, v_cook_earnings_cents, 'Cook net earnings (85%) for ' || v_order_ref),
    ('service_fee', v_order_id, p_cook_id, v_service_fee_cents, 'Buyer service fee for ' || v_order_ref),
    ('customer_collection', v_order_id, p_cook_id, v_customer_total_cents, 'Mock customer payment for ' || v_order_ref);

  IF v_delivery_fee_cents > 0 THEN
    INSERT INTO public.ledger_entries (entry_type, order_id, cook_id, amount_cents, description)
    VALUES ('delivery_fee', v_order_id, p_cook_id, v_delivery_fee_cents, 'Delivery fee collected for ' || v_order_ref);
  END IF;

  IF v_discount_cents > 0 THEN
    INSERT INTO public.ledger_entries (entry_type, order_id, cook_id, amount_cents, description)
    VALUES ('discount', v_order_id, p_cook_id, -v_discount_cents, 'Promo discount (' || upper(trim(p_promo_code)) || ') for ' || v_order_ref);
  END IF;

  SELECT * INTO v_existing_order FROM public.orders WHERE id = v_order_id;
  RETURN jsonb_build_object(
    'order', to_jsonb(v_existing_order),
    'idempotent_replay', false
  );
END;
$$;

-- 4B. Transition order status with role/state validation, safe stock restore & idempotent completion points
CREATE OR REPLACE FUNCTION public.transition_order_status(
  p_order_id uuid,
  p_to_status text,
  p_actor_id uuid,
  p_actor_role text,
  p_reason text DEFAULT ''
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_order public.orders%ROWTYPE;
  v_cook_profile_id uuid;
  v_legal boolean := false;
  v_item record;
  v_points_inserted integer := 0;
BEGIN
  IF p_actor_role NOT IN ('customer', 'cook', 'admin', 'system') THEN
    RAISE EXCEPTION 'Invalid actor_role: %', p_actor_role;
  END IF;

  SELECT * INTO v_order
  FROM public.orders
  WHERE id = p_order_id
  FOR UPDATE;

  IF NOT FOUND THEN
    RAISE EXCEPTION 'Order % not found', p_order_id;
  END IF;

  -- Idempotent no-op if already in target status
  IF v_order.status = p_to_status THEN
    RETURN jsonb_build_object('order', to_jsonb(v_order), 'changed', false);
  END IF;

  -- Actor ownership validation
  IF p_actor_role = 'customer' AND v_order.customer_id <> p_actor_id THEN
    RAISE EXCEPTION 'Customer is not authorised for this order';
  END IF;

  IF p_actor_role = 'cook' THEN
    SELECT profile_id INTO v_cook_profile_id FROM public.cooks WHERE id = v_order.cook_id;
    IF v_cook_profile_id <> p_actor_id THEN
      RAISE EXCEPTION 'Cook is not authorised for this order';
    END IF;
  END IF;

  -- State transition matrix
  v_legal := CASE v_order.status
    WHEN 'reserved' THEN p_to_status IN ('payment_authorised', 'payment_failed', 'cancelled', 'expired')
    WHEN 'payment_authorised' THEN p_to_status IN ('pending_cook_acceptance', 'cancelled', 'refund_pending')
    WHEN 'pending_cook_acceptance' THEN p_to_status IN ('accepted', 'rejected', 'cancelled', 'expired')
    WHEN 'accepted' THEN p_to_status IN ('preparing', 'cancelled')
    WHEN 'preparing' THEN p_to_status IN ('ready', 'cancelled')
    WHEN 'ready' THEN p_to_status IN ('pickup_handover', 'courier_collected', 'completed', 'cancelled', 'delivery_failed')
    WHEN 'pickup_handover' THEN p_to_status IN ('completed', 'disputed')
    WHEN 'courier_collected' THEN p_to_status IN ('in_transit', 'delivery_failed')
    WHEN 'in_transit' THEN p_to_status IN ('completed', 'delivery_failed')
    WHEN 'completed' THEN p_to_status IN ('disputed', 'refund_pending')
    WHEN 'delivery_failed' THEN p_to_status IN ('refund_pending', 'disputed', 'completed')
    WHEN 'disputed' THEN p_to_status IN ('refund_pending', 'completed')
    WHEN 'refund_pending' THEN p_to_status IN ('refunded')
    ELSE false
  END;

  IF NOT v_legal THEN
    RAISE EXCEPTION 'Illegal order status transition: % -> %', v_order.status, p_to_status;
  END IF;

  -- Role-specific transition permissions
  IF p_actor_role = 'cook' AND p_to_status NOT IN ('accepted', 'rejected', 'preparing', 'ready', 'pickup_handover', 'completed') THEN
    RAISE EXCEPTION 'Cook role cannot transition order to %', p_to_status;
  END IF;

  IF p_actor_role = 'customer' AND p_to_status NOT IN ('cancelled', 'completed', 'disputed') THEN
    RAISE EXCEPTION 'Customer role cannot transition order to %', p_to_status;
  END IF;

  -- Restore stock ONLY if cancelled/rejected/expired before food preparation started
  IF p_to_status IN ('cancelled', 'rejected', 'expired')
     AND v_order.status IN ('reserved', 'payment_authorised', 'pending_cook_acceptance', 'accepted') THEN
    FOR v_item IN SELECT meal_id, quantity FROM public.order_items WHERE order_id = p_order_id LOOP
      UPDATE public.meals
      SET stock = stock + v_item.quantity
      WHERE id = v_item.meal_id;
    END LOOP;
  END IF;

  -- Update order status (and simulated courier status if delivery)
  UPDATE public.orders
  SET
    status = p_to_status,
    courier_status = CASE
      WHEN fulfilment_mode = 'delivery' AND p_to_status = 'accepted' THEN 'courier_scheduled_demo'
      WHEN fulfilment_mode = 'delivery' AND p_to_status = 'ready' THEN 'awaiting_courier_pickup_demo'
      WHEN fulfilment_mode = 'delivery' AND p_to_status = 'courier_collected' THEN 'collected_demo'
      WHEN fulfilment_mode = 'delivery' AND p_to_status = 'in_transit' THEN 'in_transit_demo'
      WHEN fulfilment_mode = 'delivery' AND p_to_status = 'completed' THEN 'delivered_demo'
      WHEN fulfilment_mode = 'delivery' AND p_to_status = 'delivery_failed' THEN 'failed_demo'
      ELSE courier_status
    END
  WHERE id = p_order_id;

  -- Record audit event
  INSERT INTO public.order_events (order_id, from_status, to_status, actor_id, actor_role, reason)
  VALUES (p_order_id, v_order.status, p_to_status, p_actor_id, p_actor_role, COALESCE(p_reason, ''));

  -- Award KiNDness Points idempotently ONLY on transition to completed
  IF p_to_status = 'completed' THEN
    INSERT INTO public.points_transactions (profile_id, event_id, delta_points, reason, order_id)
    VALUES (
      v_order.customer_id,
      'order_completed_' || p_order_id::text,
      10,
      'Completed order ' || v_order.order_ref,
      p_order_id
    )
    ON CONFLICT (event_id) DO NOTHING;

    GET DIAGNOSTICS v_points_inserted = ROW_COUNT;
    IF v_points_inserted > 0 THEN
      UPDATE public.profiles
      SET demo_points = demo_points + 10,
          lifetime_points = lifetime_points + 10
      WHERE id = v_order.customer_id;
    END IF;

    IF v_order.fulfilment_mode = 'pickup' THEN
      INSERT INTO public.points_transactions (profile_id, event_id, delta_points, reason, order_id)
      VALUES (
        v_order.customer_id,
        'order_pickup_' || p_order_id::text,
        15,
        'Completed personal pickup for ' || v_order.order_ref,
        p_order_id
      )
      ON CONFLICT (event_id) DO NOTHING;

      GET DIAGNOSTICS v_points_inserted = ROW_COUNT;
      IF v_points_inserted > 0 THEN
        UPDATE public.profiles
        SET demo_points = demo_points + 15,
            lifetime_points = lifetime_points + 15
        WHERE id = v_order.customer_id;
      END IF;
    END IF;
  END IF;

  -- Record refund ledger entry when refunded
  IF p_to_status = 'refunded' THEN
    INSERT INTO public.ledger_entries (entry_type, order_id, cook_id, amount_cents, description)
    VALUES ('refund', p_order_id, v_order.cook_id, -v_order.customer_total_cents, 'Simulated refund for ' || v_order.order_ref);
  END IF;

  SELECT * INTO v_order FROM public.orders WHERE id = p_order_id;
  RETURN jsonb_build_object('order', to_jsonb(v_order), 'changed', true);
END;
$$;

-- 4C. Reveal pickup address only to authorised buyer at appropriate order stage
CREATE OR REPLACE FUNCTION public.get_order_pickup_details(
  p_order_id uuid,
  p_actor_id uuid DEFAULT auth.uid()
)
RETURNS jsonb
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_order public.orders%ROWTYPE;
  v_cook public.cooks%ROWTYPE;
BEGIN
  SELECT * INTO v_order FROM public.orders WHERE id = p_order_id;
  IF NOT FOUND THEN
    RAISE EXCEPTION 'Order not found';
  END IF;

  IF v_order.customer_id <> p_actor_id AND NOT public.is_admin(p_actor_id) THEN
    RAISE EXCEPTION 'Not authorised to view pickup details';
  END IF;

  IF v_order.fulfilment_mode <> 'pickup' THEN
    RAISE EXCEPTION 'Pickup details only apply to pickup orders';
  END IF;

  IF v_order.status NOT IN ('accepted', 'preparing', 'ready', 'pickup_handover', 'completed') THEN
    RETURN jsonb_build_object(
      'revealed', false,
      'message', 'Pickup address is revealed once the cook accepts your order.'
    );
  END IF;

  SELECT * INTO v_cook FROM public.cooks WHERE id = v_order.cook_id;
  RETURN jsonb_build_object(
    'revealed', true,
    'pickup_address', v_cook.private_address,
    'pickup_instructions', v_cook.pickup_instructions,
    'pickup_code', v_order.pickup_code,
    'slot_label', v_order.slot_label
  );
END;
$$;

-- 4D. Reserve community event seat atomically (no attendance points before attendance)
CREATE OR REPLACE FUNCTION public.reserve_event_seat(
  p_event_id uuid,
  p_profile_id uuid,
  p_seats integer DEFAULT 1
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_event public.community_events%ROWTYPE;
  v_res public.event_reservations%ROWTYPE;
BEGIN
  IF p_seats IS NULL OR p_seats <= 0 THEN
    RAISE EXCEPTION 'Seats must be at least 1';
  END IF;

  SELECT * INTO v_event
  FROM public.community_events
  WHERE id = p_event_id
  FOR UPDATE;

  IF NOT FOUND THEN
    RAISE EXCEPTION 'Community event not found';
  END IF;

  SELECT * INTO v_res
  FROM public.event_reservations
  WHERE event_id = p_event_id AND profile_id = p_profile_id;

  IF FOUND AND v_res.status = 'reserved' THEN
    RETURN jsonb_build_object('reservation', to_jsonb(v_res), 'already_reserved', true);
  END IF;

  IF v_event.seats_remaining < p_seats THEN
    RAISE EXCEPTION 'Not enough seats remaining (requested %, remaining %)', p_seats, v_event.seats_remaining;
  END IF;

  UPDATE public.community_events
  SET seats_remaining = seats_remaining - p_seats
  WHERE id = p_event_id;

  INSERT INTO public.event_reservations (event_id, profile_id, seats, status)
  VALUES (p_event_id, p_profile_id, p_seats, 'reserved')
  ON CONFLICT (event_id, profile_id)
  DO UPDATE SET seats = EXCLUDED.seats, status = 'reserved'
  RETURNING * INTO v_res;

  RETURN jsonb_build_object('reservation', to_jsonb(v_res), 'already_reserved', false);
END;
$$;

-- ----------------------------------------------------------------------------
-- 5. Storage Buckets & Policies
-- ----------------------------------------------------------------------------

INSERT INTO storage.buckets (id, name, public)
VALUES
  ('meal-photos', 'meal-photos', true),
  ('cook-verification-docs', 'cook-verification-docs', false)
ON CONFLICT (id) DO NOTHING;

-- meal-photos: public read, authenticated cook/admin upload
CREATE POLICY meal_photos_public_read ON storage.objects
  FOR SELECT USING (bucket_id = 'meal-photos');

CREATE POLICY meal_photos_auth_insert ON storage.objects
  FOR INSERT WITH CHECK (
    bucket_id = 'meal-photos' AND auth.role() = 'authenticated'
  );

-- cook-verification-docs: private, only folder owner (uid) or admin
CREATE POLICY cook_docs_owner_or_admin_read ON storage.objects
  FOR SELECT USING (
    bucket_id = 'cook-verification-docs'
    AND (
      public.is_admin()
      OR (storage.foldername(name))[1] = auth.uid()::text
    )
  );

CREATE POLICY cook_docs_owner_or_admin_insert ON storage.objects
  FOR INSERT WITH CHECK (
    bucket_id = 'cook-verification-docs'
    AND (
      public.is_admin()
      OR (storage.foldername(name))[1] = auth.uid()::text
    )
  );

-- 4E. Reset deterministic demo data (restricted to demo_mode = true)
CREATE OR REPLACE FUNCTION public.reset_demo_data()
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_demo_mode boolean := false;
BEGIN
  SELECT demo_mode INTO v_demo_mode
  FROM public.app_config
  WHERE is_active = true
  ORDER BY created_at DESC
  LIMIT 1;

  IF NOT COALESCE(v_demo_mode, false) THEN
    RAISE EXCEPTION 'reset_demo_data is disabled when demo_mode is false';
  END IF;

  TRUNCATE TABLE
    public.meal_favourites,
    public.cook_follows,
    public.safety_cases,
    public.event_reservations,
    public.points_transactions,
    public.reviews,
    public.ledger_entries,
    public.order_events,
    public.order_items,
    public.orders,
    public.community_events,
    public.meals,
    public.cooks,
    public.profiles,
    public.app_config
  RESTART IDENTITY CASCADE;

  -- Re-seed config
  INSERT INTO public.app_config (
    version, is_active, commission_bps, service_fee_cents,
    delivery_fee_cents, pickup_fee_cents, eco_packaging_cents,
    kind10_discount_bps, pilot_zones, demo_mode
  ) VALUES (
    'v1', true, 1500, 80, 199, 0, 0, 1000,
    '["Centrs", "Ķīpsala", "Āgenskalns"]'::jsonb, true
  );

  -- Re-seed profiles
  INSERT INTO public.profiles (id, role, display_name, email, area, demo_points, lifetime_points, consent_version)
  VALUES
    ('00000000-0000-4000-8000-000000000001', 'customer', 'Janis B. (Demo Student)', 'janis.demo@kind.local', 'Āgenskalns', 320, 320, 'v1-demo'),
    ('00000000-0000-4000-8000-000000000002', 'admin', 'KiND Ops Admin (Demo)', 'admin.demo@kind.local', 'Centrs', 0, 0, 'v1-demo'),
    ('11111111-1111-4111-8111-000000000001', 'cook', 'Olena K.', 'olena.demo@kind.local', 'Āgenskalns', 0, 0, 'v1-demo'),
    ('11111111-1111-4111-8111-000000000002', 'cook', 'Ilze B.', 'ilze.demo@kind.local', 'Teika', 0, 0, 'v1-demo'),
    ('11111111-1111-4111-8111-000000000003', 'cook', 'Giulia R.', 'giulia.demo@kind.local', 'Centrs', 0, 0, 'v1-demo'),
    ('11111111-1111-4111-8111-000000000004', 'cook', 'Nino G.', 'nino.demo@kind.local', 'Grīziņkalns', 0, 0, 'v1-demo'),
    ('11111111-1111-4111-8111-000000000005', 'cook', 'Priya S.', 'priya.demo@kind.local', 'Purvciems', 0, 0, 'v1-demo'),
    ('11111111-1111-4111-8111-000000000006', 'cook', 'Kemal A.', 'kemal.demo@kind.local', 'Ķengarags', 0, 0, 'v1-demo');

  -- Re-seed cooks
  INSERT INTO public.cooks (
    id, profile_id, name, cuisine, neighbourhood, private_address, pickup_instructions,
    languages, bio, specialties, verification_status, checklist_json, admin_notes,
    rating_avg, review_count, follower_count, pickup_enabled, delivery_enabled
  ) VALUES
  ('22222222-2222-4222-8222-000000000001', '11111111-1111-4111-8111-000000000001', 'Olena K.', 'Ukrainian', 'Āgenskalns', 'Nometņu iela 42-8, Āgenskalns, Rīga (Demo)', 'Ring intercom #8 at the wooden courtyard gate. Bring your 4-digit pickup code.', ARRAY['Ukrainian', 'English', 'Latvian (some)'], 'Cooking my grandmother''s Sunday recipes in Āgenskalns. Warm, comforting dumplings and slow-simmered borscht for busy students.', ARRAY['Hand-folded varenyky', 'Traditional borscht', 'Garlic pampushky'], 'approved', '{"identity": true, "pvd_scope": true, "kitchen_hygiene": true, "allergen_training": true, "payout_details": true}'::jsonb, 'Demo approved seller.', 4.90, 128, 84, true, true),
  ('22222222-2222-4222-8222-000000000002', '11111111-1111-4111-8111-000000000002', 'Ilze B.', 'Latvian', 'Teika', 'Brīvības gatve 244-12, Teika, Rīga (Demo)', 'Meet at the ground-floor lobby entrance. Call or show pickup code.', ARRAY['Latvian', 'English'], 'Retired schoolteacher sharing classic Latvian home cooking — hearty grey peas, crisp potato pancakes, and summer cold beet soup.', ARRAY['Pelēkie zirņi', 'Kartupeļu pankūkas', 'Aukstā zupa'], 'approved', '{"identity": true, "pvd_scope": true, "kitchen_hygiene": true, "allergen_training": true, "payout_details": true}'::jsonb, 'Demo approved seller.', 4.80, 94, 62, true, true),
  ('22222222-2222-4222-8222-000000000003', '11111111-1111-4111-8111-000000000003', 'Giulia R.', 'Italian', 'Centrs', 'Blaumaņa iela 18-5, Centrs, Rīga (Demo)', 'Courtyard staircase B, 2nd floor. Show your 4-digit pickup code.', ARRAY['Italian', 'English'], 'Bologna-style home cooking and fresh hand-rolled pasta in the heart of Riga. Slow-cooked sauces made with patience.', ARRAY['Lasagne al ragù', 'Fresh egg pasta', 'Pasta e fagioli'], 'approved', '{"identity": true, "pvd_scope": true, "kitchen_hygiene": true, "allergen_training": true, "payout_details": true}'::jsonb, 'Demo approved seller.', 4.90, 61, 71, true, true),
  ('22222222-2222-4222-8222-000000000004', '11111111-1111-4111-8111-000000000004', 'Nino G.', 'Georgian', 'Grīziņkalns', 'Tallinas iela 76-3, Grīziņkalns, Rīga (Demo)', 'Entrance from Tallinas iela courtyard.', ARRAY['Georgian', 'Russian', 'English'], 'Bringing Georgian supra hospitality to Riga with cheesy Adjaruli khachapuri, spiced walnut lobio, and handmade khinkali.', ARRAY['Khachapuri Adjaruli', 'Lobio & mchadi', 'Khinkali'], 'submitted', '{"identity": true, "pvd_scope": false, "kitchen_hygiene": true, "allergen_training": false, "payout_details": true}'::jsonb, 'Pending admin verification of PVD scope & allergen training.', 4.70, 37, 29, true, true),
  ('22222222-2222-4222-8222-000000000005', '11111111-1111-4111-8111-000000000005', 'Priya S.', 'Indian', 'Purvciems', 'Dzelzavas iela 51-19, Purvciems, Rīga (Demo)', 'Main entrance near the pharmacy. Please show pickup code.', ARRAY['Hindi', 'English'], 'Wholesome plant-based and family Indian dishes cooked fresh daily with roasted whole spices and fragrant basmati rice.', ARRAY['Chana masala', 'Dal tadka', 'Paneer butter masala'], 'approved', '{"identity": true, "pvd_scope": true, "kitchen_hygiene": true, "allergen_training": true, "payout_details": true}'::jsonb, 'Demo approved seller.', 4.90, 112, 95, true, true),
  ('22222222-2222-4222-8222-000000000006', '11111111-1111-4111-8111-000000000006', 'Kemal A.', 'Turkish', 'Ķengarags', 'Maskavas iela 260-4, Ķengarags, Rīga (Demo)', 'Ground floor door facing the park.', ARRAY['Turkish', 'English'], 'Aegean student cooking — comforting red lentil soup, olive-oil stuffed aubergines, and warm homemade bread.', ARRAY['Mercimek çorbası', 'İmam bayıldı', 'Aegean mezze'], 'submitted', '{"identity": true, "pvd_scope": false, "kitchen_hygiene": false, "allergen_training": false, "payout_details": false}'::jsonb, 'New cook application awaiting admin review.', 4.60, 23, 18, true, true);

  -- Re-seed 15 meals
  INSERT INTO public.meals (
    id, cook_id, title, cuisine, description, portion_size, ingredients,
    allergens_json, allergen_notes, cross_contact_unknown, dietary_tags,
    storage_notes, reheating_notes, price_cents, stock, prep_date, cutoff_at,
    pickup_enabled, delivery_enabled, slots_json, status
  ) VALUES
  ('33333333-3333-4333-8333-000000000001', '22222222-2222-4222-8222-000000000001', 'Varenyky with potato & fried onion', 'Ukrainian', 'Hand-rolled Ukrainian dumplings filled with creamy mashed potato, topped with sweet caramelised onions and served with cool sour cream.', '12 dumplings (~380g)', ARRAY['wheat flour', 'potato', 'onion', 'sunflower oil', 'butter', 'sour cream', 'salt', 'black pepper'], '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains wheat (gluten) and dairy (butter, sour cream).', false, ARRAY['Vegetarian'], 'Refrigerate at 2–4°C and consume within 24 hours.', 'Pan-fry gently in butter for 4–5 minutes or steam until piping hot (75°C+).', 600, 7, ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date, now() + interval '20 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 17:30–18:30', 'available', true), jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:30–19:30', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000002', '22222222-2222-4222-8222-000000000001', 'Borscht with garlic pampushky', 'Ukrainian', 'Rich ruby-red beetroot soup slow-simmered with cabbage, potato, and dill, paired with two fluffy garlic-herb pampushky rolls.', '500ml soup + 2 rolls', ARRAY['beetroot', 'cabbage', 'potato', 'carrot', 'celery', 'tomato paste', 'wheat flour', 'garlic', 'butter', 'sour cream', 'dill'], '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": true, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains gluten (pampushky), milk (butter, sour cream), and celery.', false, ARRAY['Vegetarian'], 'Keep refrigerated at 2–4°C. Best within 48 hours.', 'Heat soup in a saucepan until simmering; warm pampushky in oven for 3 minutes.', 650, 5, ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date, now() + interval '20 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:00–19:00', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000003', '22222222-2222-4222-8222-000000000002', 'Pelēkie zirņi ar speķi (grey peas with speck)', 'Latvian', 'Traditional Latvian comfort dish of slow-cooked large grey peas with smoky crispy bacon, sautéed onions, and a side of kefir.', '400g + 200ml kefir', ARRAY['Latvian grey peas', 'smoked pork speck', 'onion', 'kefir (milk)', 'black pepper', 'salt'], '{"gluten": false, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains milk (kefir).', false, ARRAY['High-protein'], 'Refrigerate at 2–4°C; consume within 24 hours.', 'Warm peas and speck in a pan or microwave for 2–3 minutes; serve kefir cold.', 550, 8, ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date, now() + interval '22 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 17:00–18:30', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000004', '22222222-2222-4222-8222-000000000002', 'Kartupeļu pankūkas with sour cream', 'Latvian', 'Golden, crispy grated potato pancakes seasoned with onion and served with thick Latvian sour cream.', '4 pancakes (~320g)', ARRAY['potato', 'eggs', 'wheat flour', 'onion', 'sunflower oil', 'sour cream (milk)', 'salt'], '{"gluten": true, "crustaceans": false, "eggs": true, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains eggs, gluten (wheat flour), and milk (sour cream).', false, ARRAY['Vegetarian'], 'Refrigerate at 2–4°C.', 'Crisp in a dry skillet or 190°C oven for 5 minutes.', 500, 6, ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date, now() + interval '22 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:00–19:30', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000005', '22222222-2222-4222-8222-000000000002', 'Aukstā zupa (cold pink beet soup)', 'Latvian', 'Refreshing vibrant pink kefir and pickled beet soup with cucumber, fresh dill, spring onion, and hard-boiled egg.', '500ml bowl', ARRAY['kefir (milk)', 'pickled beetroot', 'cucumber', 'eggs', 'dill', 'spring onion'], '{"gluten": false, "crustaceans": false, "eggs": true, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains milk (kefir) and eggs.', false, ARRAY['Vegetarian'], 'Keep chilled at 2–4°C. Do not freeze.', 'Serve cold directly from the fridge.', 500, 4, ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date, now() + interval '36 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 12:30–14:00', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000006', '22222222-2222-4222-8222-000000000003', 'Lasagne al ragù', 'Italian', 'Layers of fresh egg pasta, slow-simmered Bolognese beef and pork ragù, creamy béchamel, and aged Parmigiano Reggiano.', '420g tray', ARRAY['egg pasta (wheat flour, eggs)', 'beef', 'pork', 'tomato', 'béchamel (milk, butter, wheat flour)', 'Parmigiano Reggiano (milk)', 'celery', 'carrot', 'onion'], '{"gluten": true, "crustaceans": false, "eggs": true, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": true, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains gluten, eggs, milk, and celery.', false, ARRAY['High-protein'], 'Keep refrigerated at 2–4°C; consume within 48 hours.', 'Bake covered at 180°C for 15–18 minutes until bubbling.', 850, 3, ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date, now() + interval '18 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:30–20:00', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000007', '22222222-2222-4222-8222-000000000003', 'Pasta e fagioli', 'Italian', 'Hearty Tuscan-style pasta and borlotti bean stew with rosemary, olive oil, tomato, and soffritto.', '450g bowl', ARRAY['ditalini pasta (wheat flour)', 'borlotti beans', 'tomato', 'celery', 'carrot', 'onion', 'olive oil', 'rosemary', 'garlic'], '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": true, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains gluten (wheat pasta) and celery.', false, ARRAY['Vegan', 'Plant-based'], 'Refrigerate at 2–4°C.', 'Simmer gently on stovetop for 5 minutes with a splash of water.', 600, 6, ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date, now() + interval '18 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:00–19:30', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000008', '22222222-2222-4222-8222-000000000004', 'Khachapuri Adjaruli', 'Georgian', 'Boat-shaped Georgian bread baked with melted sulguni & imeruli cheeses, finished with butter and a runny egg yolk.', '1 whole boat (~400g)', ARRAY['wheat flour', 'sulguni cheese (milk)', 'imeruli cheese (milk)', 'butter (milk)', 'eggs', 'yeast', 'salt'], '{"gluten": true, "crustaceans": false, "eggs": true, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains gluten, milk, and eggs.', false, ARRAY['Vegetarian'], 'Best enjoyed warm; refrigerate leftovers up to 24h.', 'Reheat in oven at 180°C for 5–6 minutes.', 700, 4, ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date, now() + interval '40 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 18:00–19:30', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000009', '22222222-2222-4222-8222-000000000004', 'Lobio with mchadi cornbread', 'Georgian', 'Slow-simmered red kidney beans with Georgian spices, crushed walnuts, fresh coriander, and crispy pan-baked mchadi cornbread.', '380g stew + 2 mchadi', ARRAY['red kidney beans', 'walnuts (nuts)', 'cornmeal', 'coriander', 'garlic', 'khmeli suneli', 'onion'], '{"gluten": false, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": true, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains tree nuts (walnuts).', false, ARRAY['Vegan', 'Plant-based'], 'Refrigerate at 2–4°C; consume within 48 hours.', 'Warm lobio on stovetop; toast mchadi in dry pan for 2 minutes.', 600, 5, ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date, now() + interval '40 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 18:00–19:30', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000010', '22222222-2222-4222-8222-000000000004', 'Khinkali (6 pcs)', 'Georgian', 'Juicy hand-pleated Georgian dumplings filled with spiced beef & pork broth and fresh herbs.', '6 large dumplings (~450g)', ARRAY['wheat flour', 'beef', 'pork', 'onion', 'coriander', 'black pepper', 'cumin', 'salt'], '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains gluten (wheat flour).', false, ARRAY['High-protein'], 'Keep refrigerated; consume same day.', 'Steam gently for 5 minutes so broth stays inside.', 800, 0, ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date, now() + interval '40 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 19:00–20:00', 'available', false)), 'published'),
  ('33333333-3333-4333-8333-000000000011', '22222222-2222-4222-8222-000000000005', 'Chana masala with basmati', 'Indian', 'Aromatic North Indian chickpea curry simmered in tomato, ginger, garlic, and roasted garam masala, served with fluffy basmati rice.', '450g bowl', ARRAY['chickpeas', 'tomato', 'onion', 'ginger', 'garlic', 'garam masala', 'basmati rice', 'coriander', 'sunflower oil'], '{"gluten": false, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'No EU-14 allergens declared in ingredients; prepared in a home kitchen where milk, nuts, and gluten may be present (cross-contact unknown).', true, ARRAY['Vegan', 'Plant-based'], 'Refrigerate at 2–4°C; consume within 48 hours.', 'Heat thoroughly in microwave or saucepan for 3–4 minutes.', 550, 9, ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date, now() + interval '21 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 17:30–19:00', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000012', '22222222-2222-4222-8222-000000000005', 'Dal tadka & jeera rice', 'Indian', 'Velvety yellow lentils tempered with cumin seeds, garlic, and turmeric, paired with fragrant cumin-scented basmati rice.', '450g bowl', ARRAY['yellow lentils', 'basmati rice', 'cumin seeds', 'turmeric', 'garlic', 'tomato', 'onion', 'sunflower oil'], '{"gluten": false, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'No EU-14 allergens declared in ingredients; home kitchen cross-contact unknown.', true, ARRAY['Vegan', 'Plant-based'], 'Refrigerate at 2–4°C; consume within 48 hours.', 'Warm in saucepan or microwave until piping hot.', 500, 10, ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date, now() + interval '21 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 17:30–19:00', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000013', '22222222-2222-4222-8222-000000000005', 'Paneer butter masala & naan', 'Indian', 'Soft paneer cubes in a silky tomato-cashew-butter gravy with fenugreek, served with two warm skillet-baked naan breads.', '350g curry + 2 naan', ARRAY['paneer (milk)', 'butter (milk)', 'cream (milk)', 'cashews (nuts)', 'tomato', 'wheat flour', 'yogurt (milk)', 'spices'], '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": true, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains milk, tree nuts (cashews), and gluten (naan).', false, ARRAY['Vegetarian'], 'Refrigerate at 2–4°C.', 'Heat curry gently; warm naan on a dry skillet for 1 minute per side.', 900, 3, ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date, now() + interval '21 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:30–20:00', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000014', '22222222-2222-4222-8222-000000000006', 'Mercimek çorbası (red lentil soup)', 'Turkish', 'Silky Turkish red lentil soup with sweet paprika oil, fresh lemon wedge, and crusty homemade bread.', '500ml soup + bread', ARRAY['red lentils', 'carrot', 'potato', 'onion', 'olive oil', 'sweet paprika', 'lemon', 'wheat bread (gluten)'], '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'Contains gluten (accompanying bread).', false, ARRAY['Vegan', 'Plant-based'], 'Refrigerate at 2–4°C.', 'Simmer soup for 3–4 minutes; squeeze fresh lemon before serving.', 500, 8, ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date, now() + interval '42 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 17:30–19:00', 'available', true)), 'published'),
  ('33333333-3333-4333-8333-000000000015', '22222222-2222-4222-8222-000000000006', 'İmam bayıldı (stuffed aubergine)', 'Turkish', 'Whole roasted aubergine braised in olive oil and stuffed with sweet caramelised onions, garlic, tomatoes, and parsley.', '2 stuffed halves (~380g)', ARRAY['aubergine', 'onion', 'tomato', 'garlic', 'olive oil', 'parsley', 'salt', 'black pepper'], '{"gluten": false, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb, 'No EU-14 allergens declared in ingredients; home kitchen cross-contact unknown.', true, ARRAY['Vegan', 'Plant-based'], 'Refrigerate at 2–4°C.', 'Serve at room temperature or warm gently in oven for 8 minutes.', 700, 4, ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date, now() + interval '42 hours', true, true, jsonb_build_array(jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 18:00–19:30', 'available', true)), 'published');

  -- Re-seed 6 community events
  INSERT INTO public.community_events (
    id, title, event_type, host_name, cook_id, area, venue_label, starts_at,
    price_cents, capacity, seats_remaining, dietary_info, description, is_demo
  ) VALUES
  ('44444444-4444-4444-8444-000000000001', 'Ukrainian Sunday table', 'Reverse Restaurant', 'Olena K.', '22222222-2222-4222-8222-000000000001', 'Āgenskalns', 'Āgenskalns Neighbourhood Hall (Demo)', now() + interval '4 days', 1200, 10, 6, 'Vegetarian options available; contains gluten & dairy.', 'A cosy shared Sunday dinner with borscht, varenyky, and stories from Olena''s family kitchen.', true),
  ('44444444-4444-4444-8444-000000000002', 'Erasmus winter supra', 'International Dinner', 'Nino G.', '22222222-2222-4222-8222-000000000004', 'Centrs', 'Student Commons Centrs (Demo)', now() + interval '6 days', 1500, 24, 15, 'Includes vegetarian lobio; contains gluten, dairy & walnuts.', 'Georgian-style shared feast welcoming international & Erasmus+ students in Riga.', true),
  ('44444444-4444-4444-8444-000000000003', 'Fold your own varenyky & khinkali', 'Hands-on Workshop', 'Olena K. & Nino G.', '22222222-2222-4222-8222-000000000001', 'Āgenskalns', 'KiND Community Kitchen Lab (Demo)', now() + interval '9 days', 1000, 12, 8, 'Contains wheat gluten & dairy.', 'Learn traditional dumpling folding techniques side-by-side and take home a box of your handmade dumplings.', true),
  ('44444444-4444-4444-8444-000000000004', 'Swap a recipe from home', 'Cultural Recipe Exchange', 'Ilze B.', '22222222-2222-4222-8222-000000000002', 'Teika', 'Teika Library Lounge (Demo)', now() + interval '11 days', 0, 30, 22, 'Tea & light Latvian snacks provided.', 'Bring a favourite family recipe card, swap stories with neighbours, and taste classic Latvian treats.', true),
  ('44444444-4444-4444-8444-000000000005', 'Spice & careers: Indian dinner meetup', 'Student Networking', 'Priya S.', '22222222-2222-4222-8222-000000000005', 'Ķīpsala', 'Ķīpsala Student Hub (Demo)', now() + interval '13 days', 800, 14, 9, '100% plant-based / vegan menu.', 'Informal student & young-professional dinner over chana masala, dal tadka, and career conversations.', true),
  ('44444444-4444-4444-8444-000000000006', 'Meet the KiND cooks', 'Cook Meetup', 'KiND Community Team', NULL, 'Centrs', 'Centrs Co-working Atrium (Demo)', now() + interval '16 days', 0, 60, 44, 'Light refreshments; allergen cards displayed.', 'Open community evening to meet Riga''s home cooks, ask about food safety & PVD standards, and taste sample bites.', true);

  -- Re-seed sample completed order, review & 320-point ledger
  INSERT INTO public.orders (
    id, order_ref, customer_id, cook_id, fulfilment_mode, slot_label,
    delivery_address, delivery_zone, order_notes, promo_code, eco_packaging,
    food_subtotal_cents, discount_cents, service_fee_cents, delivery_fee_cents,
    customer_total_cents, commission_cents, cook_earnings_cents, fee_rule_version,
    status, pickup_code, courier_status, idempotency_key, created_at, updated_at
  ) VALUES (
    '55555555-5555-4555-8555-000000000001', 'KIND-DEMO-0001',
    '00000000-0000-4000-8000-000000000001', '22222222-2222-4222-8222-000000000001',
    'pickup', 'Completed Demo Slot 18:00–19:00', NULL, NULL,
    'Extra dill if possible, thank you!', NULL, false,
    600, 0, 80, 0, 680, 90, 510, 'v1', 'completed', '4821', NULL, 'demo-seed-order-0001',
    now() - interval '2 days', now() - interval '2 days'
  );

  INSERT INTO public.order_items (id, order_id, meal_id, meal_title, unit_price_cents, quantity, line_total_cents)
  VALUES ('66666666-6666-4666-8666-000000000001', '55555555-5555-4555-8555-000000000001', '33333333-3333-4333-8333-000000000001', 'Varenyky with potato & fried onion', 600, 1, 600);

  INSERT INTO public.order_events (order_id, from_status, to_status, actor_id, actor_role, reason, batch_ref, created_at)
  VALUES
    ('55555555-5555-4555-8555-000000000001', NULL, 'pending_cook_acceptance', '00000000-0000-4000-8000-000000000001', 'customer', 'Demo seed checkout', 'BATCH-DEMO-0001', now() - interval '2 days'),
    ('55555555-5555-4555-8555-000000000001', 'pending_cook_acceptance', 'accepted', '11111111-1111-4111-8111-000000000001', 'cook', 'Accepted by Olena', 'BATCH-DEMO-0001', now() - interval '2 days' + interval '10 minutes'),
    ('55555555-5555-4555-8555-000000000001', 'accepted', 'ready', '11111111-1111-4111-8111-000000000001', 'cook', 'Packed & labelled', 'BATCH-DEMO-0001', now() - interval '2 days' + interval '45 minutes'),
    ('55555555-5555-4555-8555-000000000001', 'ready', 'completed', '11111111-1111-4111-8111-000000000001', 'cook', 'Pickup handover confirmed', 'BATCH-DEMO-0001', now() - interval '2 days' + interval '1 hour');

  INSERT INTO public.ledger_entries (entry_type, order_id, cook_id, amount_cents, description)
  VALUES
    ('food_gmv', '55555555-5555-4555-8555-000000000001', '22222222-2222-4222-8222-000000000001', 600, 'Food GMV for KIND-DEMO-0001'),
    ('commission', '55555555-5555-4555-8555-000000000001', '22222222-2222-4222-8222-000000000001', 90, 'KiND 15% commission for KIND-DEMO-0001'),
    ('cook_payable', '55555555-5555-4555-8555-000000000001', '22222222-2222-4222-8222-000000000001', 510, 'Cook net earnings (85%) for KIND-DEMO-0001'),
    ('service_fee', '55555555-5555-4555-8555-000000000001', '22222222-2222-4222-8222-000000000001', 80, 'Buyer service fee for KIND-DEMO-0001'),
    ('customer_collection', '55555555-5555-4555-8555-000000000001', '22222222-2222-4222-8222-000000000001', 680, 'Mock customer payment for KIND-DEMO-0001');

  INSERT INTO public.reviews (id, order_id, customer_id, cook_id, meal_id, rating, comment, is_verified_purchase, moderation_status)
  VALUES (
    '77777777-7777-4777-8777-000000000001', '55555555-5555-4555-8555-000000000001',
    '00000000-0000-4000-8000-000000000001', '22222222-2222-4222-8222-000000000001',
    '33333333-3333-4333-8333-000000000001', 5,
    'Warm, comforting, and clearly labelled with ingredients. Pickup in Āgenskalns was super easy!',
    true, 'published'
  );

  INSERT INTO public.points_transactions (profile_id, event_id, delta_points, reason, order_id, created_at)
  VALUES
    ('00000000-0000-4000-8000-000000000001', 'demo_opening_welcome', 100, 'Welcome to KiND Riga pilot', NULL, now() - interval '7 days'),
    ('00000000-0000-4000-8000-000000000001', 'demo_opening_event_1', 50, 'Attended Meet the KiND cooks', NULL, now() - interval '5 days'),
    ('00000000-0000-4000-8000-000000000001', 'order_completed_55555555-5555-4555-8555-000000000001', 10, 'Completed order KIND-DEMO-0001', '55555555-5555-4555-8555-000000000001', now() - interval '2 days'),
    ('00000000-0000-4000-8000-000000000001', 'order_pickup_55555555-5555-4555-8555-000000000001', 15, 'Completed personal pickup for KIND-DEMO-0001', '55555555-5555-4555-8555-000000000001', now() - interval '2 days'),
    ('00000000-0000-4000-8000-000000000001', 'demo_opening_review_1', 20, 'Honest verified review for KIND-DEMO-0001', '55555555-5555-4555-8555-000000000001', now() - interval '2 days'),
    ('00000000-0000-4000-8000-000000000001', 'demo_opening_new_cook_1', 30, 'First qualifying support of a local cook', '55555555-5555-4555-8555-000000000001', now() - interval '2 days'),
    ('00000000-0000-4000-8000-000000000001', 'demo_opening_pilot_1', 95, 'Early student pilot community bonus', NULL, now() - interval '1 day');

  RETURN jsonb_build_object('status', 'ok', 'message', 'Demo data reset to deterministic baseline');
END;
$$;
