-- Ensure PostgREST roles (anon, authenticated) have schema/table/column privileges
-- while RLS and column grants keep private_address, admin_notes, and checklist_json protected.

GRANT USAGE ON SCHEMA public TO anon, authenticated;

GRANT SELECT ON
  public.public_cooks,
  public.meals,
  public.community_events,
  public.reviews,
  public.app_config
TO anon, authenticated;

GRANT SELECT (id, profile_id, verification_status) ON public.cooks TO anon;

GRANT SELECT, INSERT, UPDATE, DELETE ON
  public.profiles,
  public.cooks,
  public.orders,
  public.order_items,
  public.order_events,
  public.ledger_entries,
  public.points_transactions,
  public.event_reservations,
  public.safety_cases,
  public.meal_favourites,
  public.cook_follows
TO authenticated;

CREATE OR REPLACE FUNCTION public.is_cook_discoverable(p_cook_id uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT EXISTS (
    SELECT 1 FROM public.cooks
    WHERE id = p_cook_id
      AND verification_status IN ('approved', 'submitted', 'under_review')
  );
$$;

DROP POLICY IF EXISTS meals_public_read ON public.meals;
CREATE POLICY meals_public_read
  ON public.meals FOR SELECT
  USING (
    status = 'published'
    AND public.is_cook_discoverable(cook_id)
  );
