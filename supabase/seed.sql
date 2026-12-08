-- ============================================================================
-- KiND (KitchenNextDoor) — Deterministic Demo Seed Data
-- Fictional demonstration data for Riga, Latvia (Europe/Riga)
-- ============================================================================

-- 1. Active Fee & Zone Configuration (v1)
INSERT INTO public.app_config (
  version, is_active, commission_bps, service_fee_cents,
  delivery_fee_cents, pickup_fee_cents, eco_packaging_cents,
  kind10_discount_bps, pilot_zones, demo_mode
) VALUES (
  'v1',
  true,
  1500, -- 15% commission
  80,   -- €0.80 buyer service fee
  199,  -- €1.99 delivery fee
  0,    -- €0.00 personal pickup fee
  0,    -- €0.00 eco packaging opt-in (demo only)
  1000, -- 10% promo discount for KIND10
  '["Centrs", "Ķīpsala", "Āgenskalns"]'::jsonb,
  true
)
ON CONFLICT (version) DO UPDATE SET
  is_active = EXCLUDED.is_active,
  commission_bps = EXCLUDED.commission_bps,
  service_fee_cents = EXCLUDED.service_fee_cents,
  delivery_fee_cents = EXCLUDED.delivery_fee_cents,
  pickup_fee_cents = EXCLUDED.pickup_fee_cents,
  eco_packaging_cents = EXCLUDED.eco_packaging_cents,
  kind10_discount_bps = EXCLUDED.kind10_discount_bps,
  pilot_zones = EXCLUDED.pilot_zones,
  demo_mode = EXCLUDED.demo_mode;

-- 2. Demo Profiles (Customer, 6 Cooks, Admin)
INSERT INTO public.profiles (id, role, display_name, email, area, demo_points, lifetime_points, consent_version)
VALUES
  ('00000000-0000-4000-8000-000000000001', 'customer', 'Janis B. (Demo Student)', 'janis.demo@kind.local', 'Āgenskalns', 320, 320, 'v1-demo'),
  ('00000000-0000-4000-8000-000000000002', 'admin', 'KiND Ops Admin (Demo)', 'admin.demo@kind.local', 'Centrs', 0, 0, 'v1-demo'),
  ('11111111-1111-4111-8111-000000000001', 'cook', 'Olena K.', 'olena.demo@kind.local', 'Āgenskalns', 0, 0, 'v1-demo'),
  ('11111111-1111-4111-8111-000000000002', 'cook', 'Ilze B.', 'ilze.demo@kind.local', 'Teika', 0, 0, 'v1-demo'),
  ('11111111-1111-4111-8111-000000000003', 'cook', 'Giulia R.', 'giulia.demo@kind.local', 'Centrs', 0, 0, 'v1-demo'),
  ('11111111-1111-4111-8111-000000000004', 'cook', 'Nino G.', 'nino.demo@kind.local', 'Grīziņkalns', 0, 0, 'v1-demo'),
  ('11111111-1111-4111-8111-000000000005', 'cook', 'Priya S.', 'priya.demo@kind.local', 'Purvciems', 0, 0, 'v1-demo'),
  ('11111111-1111-4111-8111-000000000006', 'cook', 'Kemal A.', 'kemal.demo@kind.local', 'Ķengarags', 0, 0, 'v1-demo')
ON CONFLICT (id) DO NOTHING;

-- 3. Six Demo Cooks (4 approved, 2 pending verification)
INSERT INTO public.cooks (
  id, profile_id, name, cuisine, neighbourhood, private_address, pickup_instructions,
  languages, bio, specialties, verification_status, checklist_json, admin_notes,
  rating_avg, review_count, follower_count, pickup_enabled, delivery_enabled
) VALUES
(
  '22222222-2222-4222-8222-000000000001',
  '11111111-1111-4111-8111-000000000001',
  'Olena K.', 'Ukrainian', 'Āgenskalns',
  'Nometņu iela 42-8, Āgenskalns, Rīga (Demo)',
  'Ring intercom #8 at the wooden courtyard gate. Bring your 4-digit pickup code.',
  ARRAY['Ukrainian', 'English', 'Latvian (some)'],
  'Cooking my grandmother''s Sunday recipes in Āgenskalns. Warm, comforting dumplings and slow-simmered borscht for busy students.',
  ARRAY['Hand-folded varenyky', 'Traditional borscht', 'Garlic pampushky'],
  'approved',
  '{"identity": true, "pvd_scope": true, "kitchen_hygiene": true, "allergen_training": true, "payout_details": true}'::jsonb,
  'Demo approved seller.',
  4.90, 128, 84, true, true
),
(
  '22222222-2222-4222-8222-000000000002',
  '11111111-1111-4111-8111-000000000002',
  'Ilze B.', 'Latvian', 'Teika',
  'Brīvības gatve 244-12, Teika, Rīga (Demo)',
  'Meet at the ground-floor lobby entrance. Call or show pickup code.',
  ARRAY['Latvian', 'English'],
  'Retired schoolteacher sharing classic Latvian home cooking — hearty grey peas, crisp potato pancakes, and summer cold beet soup.',
  ARRAY['Pelēkie zirņi', 'Kartupeļu pankūkas', 'Aukstā zupa'],
  'approved',
  '{"identity": true, "pvd_scope": true, "kitchen_hygiene": true, "allergen_training": true, "payout_details": true}'::jsonb,
  'Demo approved seller.',
  4.80, 94, 62, true, true
),
(
  '22222222-2222-4222-8222-000000000003',
  '11111111-1111-4111-8111-000000000003',
  'Giulia R.', 'Italian', 'Centrs',
  'Blaumaņa iela 18-5, Centrs, Rīga (Demo)',
  'Courtyard staircase B, 2nd floor. Show your 4-digit pickup code.',
  ARRAY['Italian', 'English'],
  'Bologna-style home cooking and fresh hand-rolled pasta in the heart of Riga. Slow-cooked sauces made with patience.',
  ARRAY['Lasagne al ragù', 'Fresh egg pasta', 'Pasta e fagioli'],
  'approved',
  '{"identity": true, "pvd_scope": true, "kitchen_hygiene": true, "allergen_training": true, "payout_details": true}'::jsonb,
  'Demo approved seller.',
  4.90, 61, 71, true, true
),
(
  '22222222-2222-4222-8222-000000000004',
  '11111111-1111-4111-8111-000000000004',
  'Nino G.', 'Georgian', 'Grīziņkalns',
  'Tallinas iela 76-3, Grīziņkalns, Rīga (Demo)',
  'Entrance from Tallinas iela courtyard.',
  ARRAY['Georgian', 'Russian', 'English'],
  'Bringing Georgian supra hospitality to Riga with cheesy Adjaruli khachapuri, spiced walnut lobio, and handmade khinkali.',
  ARRAY['Khachapuri Adjaruli', 'Lobio & mchadi', 'Khinkali'],
  'submitted',
  '{"identity": true, "pvd_scope": false, "kitchen_hygiene": true, "allergen_training": false, "payout_details": true}'::jsonb,
  'Pending admin verification of PVD scope & allergen training.',
  4.70, 37, 29, true, true
),
(
  '22222222-2222-4222-8222-000000000005',
  '11111111-1111-4111-8111-000000000005',
  'Priya S.', 'Indian', 'Purvciems',
  'Dzelzavas iela 51-19, Purvciems, Rīga (Demo)',
  'Main entrance near the pharmacy. Please show pickup code.',
  ARRAY['Hindi', 'English'],
  'Wholesome plant-based and family Indian dishes cooked fresh daily with roasted whole spices and fragrant basmati rice.',
  ARRAY['Chana masala', 'Dal tadka', 'Paneer butter masala'],
  'approved',
  '{"identity": true, "pvd_scope": true, "kitchen_hygiene": true, "allergen_training": true, "payout_details": true}'::jsonb,
  'Demo approved seller.',
  4.90, 112, 95, true, true
),
(
  '22222222-2222-4222-8222-000000000006',
  '11111111-1111-4111-8111-000000000006',
  'Kemal A.', 'Turkish', 'Ķengarags',
  'Maskavas iela 260-4, Ķengarags, Rīga (Demo)',
  'Ground floor door facing the park.',
  ARRAY['Turkish', 'English'],
  'Aegean student cooking — comforting red lentil soup, olive-oil stuffed aubergines, and warm homemade bread.',
  ARRAY['Mercimek çorbası', 'İmam bayıldı', 'Aegean mezze'],
  'submitted',
  '{"identity": true, "pvd_scope": false, "kitchen_hygiene": false, "allergen_training": false, "payout_details": false}'::jsonb,
  'New cook application awaiting admin review.',
  4.60, 23, 18, true, true
)
ON CONFLICT (id) DO NOTHING;

-- 4. Fifteen Demo Meals (relative future Europe/Riga slots)
INSERT INTO public.meals (
  id, cook_id, title, cuisine, description, portion_size, ingredients,
  allergens_json, allergen_notes, cross_contact_unknown, dietary_tags,
  storage_notes, reheating_notes, price_cents, stock, prep_date, cutoff_at,
  pickup_enabled, delivery_enabled, slots_json, status
) VALUES
-- 1. Olena: Varenyky (€6.00, 7 portions)
(
  '33333333-3333-4333-8333-000000000001',
  '22222222-2222-4222-8222-000000000001',
  'Varenyky with potato & fried onion',
  'Ukrainian',
  'Hand-rolled Ukrainian dumplings filled with creamy mashed potato, topped with sweet caramelised onions and served with cool sour cream.',
  '12 dumplings (~380g)',
  ARRAY['wheat flour', 'potato', 'onion', 'sunflower oil', 'butter', 'sour cream', 'salt', 'black pepper'],
  '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains wheat (gluten) and dairy (butter, sour cream).',
  false,
  ARRAY['Vegetarian'],
  'Refrigerate at 2–4°C and consume within 24 hours.',
  'Pan-fry gently in butter for 4–5 minutes or steam until piping hot (75°C+).',
  600, 7,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date,
  now() + interval '20 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 17:30–18:30', 'available', true),
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:30–19:30', 'available', true)
  ),
  'published'
),
-- 2. Olena: Borscht (€6.50, 5 portions)
(
  '33333333-3333-4333-8333-000000000002',
  '22222222-2222-4222-8222-000000000001',
  'Borscht with garlic pampushky',
  'Ukrainian',
  'Rich ruby-red beetroot soup slow-simmered with cabbage, potato, and dill, paired with two fluffy garlic-herb pampushky rolls.',
  '500ml soup + 2 rolls',
  ARRAY['beetroot', 'cabbage', 'potato', 'carrot', 'celery', 'tomato paste', 'wheat flour', 'garlic', 'butter', 'sour cream', 'dill'],
  '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": true, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains gluten (pampushky), milk (butter, sour cream), and celery.',
  false,
  ARRAY['Vegetarian'],
  'Keep refrigerated at 2–4°C. Best within 48 hours.',
  'Heat soup in a saucepan until simmering; warm pampushky in oven for 3 minutes.',
  650, 5,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date,
  now() + interval '20 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:00–19:00', 'available', true)
  ),
  'published'
),
-- 3. Ilze: Pelēkie zirņi ar speķi (€5.50, 8 portions)
(
  '33333333-3333-4333-8333-000000000003',
  '22222222-2222-4222-8222-000000000002',
  'Pelēkie zirņi ar speķi (grey peas with speck)',
  'Latvian',
  'Traditional Latvian comfort dish of slow-cooked large grey peas with smoky crispy bacon, sautéed onions, and a side of kefir.',
  '400g + 200ml kefir',
  ARRAY['Latvian grey peas', 'smoked pork speck', 'onion', 'kefir (milk)', 'black pepper', 'salt'],
  '{"gluten": false, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains milk (kefir).',
  false,
  ARRAY['High-protein'],
  'Refrigerate at 2–4°C; consume within 24 hours.',
  'Warm peas and speck in a pan or microwave for 2–3 minutes; serve kefir cold.',
  550, 8,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date,
  now() + interval '22 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 17:00–18:30', 'available', true)
  ),
  'published'
),
-- 4. Ilze: Kartupeļu pankūkas (€5.00, 6 portions)
(
  '33333333-3333-4333-8333-000000000004',
  '22222222-2222-4222-8222-000000000002',
  'Kartupeļu pankūkas with sour cream',
  'Latvian',
  'Golden, crispy grated potato pancakes seasoned with onion and served with thick Latvian sour cream.',
  '4 pancakes (~320g)',
  ARRAY['potato', 'eggs', 'wheat flour', 'onion', 'sunflower oil', 'sour cream (milk)', 'salt'],
  '{"gluten": true, "crustaceans": false, "eggs": true, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains eggs, gluten (wheat flour), and milk (sour cream).',
  false,
  ARRAY['Vegetarian'],
  'Refrigerate at 2–4°C.',
  'Crisp in a dry skillet or 190°C oven for 5 minutes.',
  500, 6,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date,
  now() + interval '22 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:00–19:30', 'available', true)
  ),
  'published'
),
-- 5. Ilze: Aukstā zupa (€5.00, 4 portions)
(
  '33333333-3333-4333-8333-000000000005',
  '22222222-2222-4222-8222-000000000002',
  'Aukstā zupa (cold pink beet soup)',
  'Latvian',
  'Refreshing vibrant pink kefir and pickled beet soup with cucumber, fresh dill, spring onion, and hard-boiled egg.',
  '500ml bowl',
  ARRAY['kefir (milk)', 'pickled beetroot', 'cucumber', 'eggs', 'dill', 'spring onion', 'mustard-free seasoning'],
  '{"gluten": false, "crustaceans": false, "eggs": true, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains milk (kefir) and eggs.',
  false,
  ARRAY['Vegetarian'],
  'Keep chilled at 2–4°C. Do not freeze.',
  'Serve cold directly from the fridge.',
  500, 4,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date,
  now() + interval '36 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 12:30–14:00', 'available', true)
  ),
  'published'
),
-- 6. Giulia: Lasagne al ragù (€8.50, 3 portions)
(
  '33333333-3333-4333-8333-000000000006',
  '22222222-2222-4222-8222-000000000003',
  'Lasagne al ragù',
  'Italian',
  'Layers of fresh egg pasta, slow-simmered Bolognese beef and pork ragù, creamy béchamel, and aged Parmigiano Reggiano.',
  '420g tray',
  ARRAY['egg pasta (wheat flour, eggs)', 'beef', 'pork', 'tomato', 'béchamel (milk, butter, wheat flour)', 'Parmigiano Reggiano (milk)', 'celery', 'carrot', 'onion'],
  '{"gluten": true, "crustaceans": false, "eggs": true, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": true, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains gluten, eggs, milk, and celery.',
  false,
  ARRAY['High-protein'],
  'Keep refrigerated at 2–4°C; consume within 48 hours.',
  'Bake covered at 180°C for 15–18 minutes until bubbling.',
  850, 3,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date,
  now() + interval '18 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:30–20:00', 'available', true)
  ),
  'published'
),
-- 7. Giulia: Pasta e fagioli (€6.00, 6 portions)
(
  '33333333-3333-4333-8333-000000000007',
  '22222222-2222-4222-8222-000000000003',
  'Pasta e fagioli',
  'Italian',
  'Hearty Tuscan-style pasta and borlotti bean stew with rosemary, olive oil, tomato, and soffritto.',
  '450g bowl',
  ARRAY['ditalini pasta (wheat flour)', 'borlotti beans', 'tomato', 'celery', 'carrot', 'onion', 'olive oil', 'rosemary', 'garlic'],
  '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": true, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains gluten (wheat pasta) and celery.',
  false,
  ARRAY['Vegan', 'Plant-based'],
  'Refrigerate at 2–4°C.',
  'Simmer gently on stovetop for 5 minutes with a splash of water.',
  600, 6,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date,
  now() + interval '18 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:00–19:30', 'available', true)
  ),
  'published'
),
-- 8. Nino (pending): Khachapuri Adjaruli (€7.00, 4 portions)
(
  '33333333-3333-4333-8333-000000000008',
  '22222222-2222-4222-8222-000000000004',
  'Khachapuri Adjaruli',
  'Georgian',
  'Boat-shaped Georgian bread baked with melted sulguni & imeruli cheeses, finished with butter and a runny egg yolk.',
  '1 whole boat (~400g)',
  ARRAY['wheat flour', 'sulguni cheese (milk)', 'imeruli cheese (milk)', 'butter (milk)', 'eggs', 'yeast', 'salt'],
  '{"gluten": true, "crustaceans": false, "eggs": true, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains gluten, milk, and eggs.',
  false,
  ARRAY['Vegetarian'],
  'Best enjoyed warm; refrigerate leftovers up to 24h.',
  'Reheat in oven at 180°C for 5–6 minutes.',
  700, 4,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date,
  now() + interval '40 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 18:00–19:30', 'available', true)
  ),
  'published'
),
-- 9. Nino (pending): Lobio with mchadi cornbread (€6.00, 5 portions)
(
  '33333333-3333-4333-8333-000000000009',
  '22222222-2222-4222-8222-000000000004',
  'Lobio with mchadi cornbread',
  'Georgian',
  'Slow-simmered red kidney beans with Georgian spices, crushed walnuts, fresh coriander, and crispy pan-baked mchadi cornbread.',
  '380g stew + 2 mchadi',
  ARRAY['red kidney beans', 'walnuts (nuts)', 'cornmeal', 'coriander', 'garlic', 'khmeli suneli', 'onion'],
  '{"gluten": false, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": true, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains tree nuts (walnuts).',
  false,
  ARRAY['Vegan', 'Plant-based'],
  'Refrigerate at 2–4°C; consume within 48 hours.',
  'Warm lobio on stovetop; toast mchadi in dry pan for 2 minutes.',
  600, 5,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date,
  now() + interval '40 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 18:00–19:30', 'available', true)
  ),
  'published'
),
-- 10. Nino (pending): Khinkali (6 pcs) (€8.00, 0 / sold out)
(
  '33333333-3333-4333-8333-000000000010',
  '22222222-2222-4222-8222-000000000004',
  'Khinkali (6 pcs)',
  'Georgian',
  'Juicy hand-pleated Georgian dumplings filled with spiced beef & pork broth and fresh herbs.',
  '6 large dumplings (~450g)',
  ARRAY['wheat flour', 'beef', 'pork', 'onion', 'coriander', 'black pepper', 'cumin', 'salt'],
  '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains gluten (wheat flour).',
  false,
  ARRAY['High-protein'],
  'Keep refrigerated; consume same day.',
  'Steam gently for 5 minutes so broth stays inside.',
  800, 0,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date,
  now() + interval '40 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 19:00–20:00', 'available', false)
  ),
  'published'
),
-- 11. Priya: Chana masala with basmati (€5.50, 9 portions)
(
  '33333333-3333-4333-8333-000000000011',
  '22222222-2222-4222-8222-000000000005',
  'Chana masala with basmati',
  'Indian',
  'Aromatic North Indian chickpea curry simmered in tomato, ginger, garlic, and roasted garam masala, served with fluffy basmati rice.',
  '450g bowl',
  ARRAY['chickpeas', 'tomato', 'onion', 'ginger', 'garlic', 'garam masala', 'basmati rice', 'coriander', 'sunflower oil'],
  '{"gluten": false, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'No EU-14 allergens declared in ingredients; prepared in a home kitchen where milk, nuts, and gluten may be present (cross-contact unknown).',
  true,
  ARRAY['Vegan', 'Plant-based'],
  'Refrigerate at 2–4°C; consume within 48 hours.',
  'Heat thoroughly in microwave or saucepan for 3–4 minutes.',
  550, 9,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date,
  now() + interval '21 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 17:30–19:00', 'available', true)
  ),
  'published'
),
-- 12. Priya: Dal tadka & jeera rice (€5.00, 10 portions)
(
  '33333333-3333-4333-8333-000000000012',
  '22222222-2222-4222-8222-000000000005',
  'Dal tadka & jeera rice',
  'Indian',
  'Velvety yellow lentils tempered with cumin seeds, garlic, and turmeric, paired with fragrant cumin-scented basmati rice.',
  '450g bowl',
  ARRAY['yellow lentils', 'basmati rice', 'cumin seeds', 'turmeric', 'garlic', 'tomato', 'onion', 'sunflower oil'],
  '{"gluten": false, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'No EU-14 allergens declared in ingredients; home kitchen cross-contact unknown.',
  true,
  ARRAY['Vegan', 'Plant-based'],
  'Refrigerate at 2–4°C; consume within 48 hours.',
  'Warm in saucepan or microwave until piping hot.',
  500, 10,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date,
  now() + interval '21 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 17:30–19:00', 'available', true)
  ),
  'published'
),
-- 13. Priya: Paneer butter masala & naan (€9.00, 3 portions)
(
  '33333333-3333-4333-8333-000000000013',
  '22222222-2222-4222-8222-000000000005',
  'Paneer butter masala & naan',
  'Indian',
  'Soft paneer cubes in a silky tomato-cashew-butter gravy with fenugreek, served with two warm skillet-baked naan breads.',
  '350g curry + 2 naan',
  ARRAY['paneer (milk)', 'butter (milk)', 'cream (milk)', 'cashews (nuts)', 'tomato', 'wheat flour', 'yogurt (milk)', 'spices'],
  '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": true, "nuts": true, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains milk, tree nuts (cashews), and gluten (naan).',
  false,
  ARRAY['Vegetarian'],
  'Refrigerate at 2–4°C.',
  'Heat curry gently; warm naan on a dry skillet for 1 minute per side.',
  900, 3,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '1 day')::date,
  now() + interval '21 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '1 day', 'Dy DD Mon') || ' 18:30–20:00', 'available', true)
  ),
  'published'
),
-- 14. Kemal (pending): Mercimek çorbası (€5.00, 8 portions)
(
  '33333333-3333-4333-8333-000000000014',
  '22222222-2222-4222-8222-000000000006',
  'Mercimek çorbası (red lentil soup)',
  'Turkish',
  'Silky Turkish red lentil soup with sweet paprika oil, fresh lemon wedge, and crusty homemade bread.',
  '500ml soup + bread',
  ARRAY['red lentils', 'carrot', 'potato', 'onion', 'olive oil', 'sweet paprika', 'lemon', 'wheat bread (gluten)'],
  '{"gluten": true, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'Contains gluten (accompanying bread).',
  false,
  ARRAY['Vegan', 'Plant-based'],
  'Refrigerate at 2–4°C.',
  'Simmer soup for 3–4 minutes; squeeze fresh lemon before serving.',
  500, 8,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date,
  now() + interval '42 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 17:30–19:00', 'available', true)
  ),
  'published'
),
-- 15. Kemal (pending): İmam bayıldı (€7.00, 4 portions)
(
  '33333333-3333-4333-8333-000000000015',
  '22222222-2222-4222-8222-000000000006',
  'İmam bayıldı (stuffed aubergine)',
  'Turkish',
  'Whole roasted aubergine braised in olive oil and stuffed with sweet caramelised onions, garlic, tomatoes, and parsley.',
  '2 stuffed halves (~380g)',
  ARRAY['aubergine', 'onion', 'tomato', 'garlic', 'olive oil', 'parsley', 'salt', 'black pepper'],
  '{"gluten": false, "crustaceans": false, "eggs": false, "fish": false, "peanuts": false, "soybeans": false, "milk": false, "nuts": false, "celery": false, "mustard": false, "sesame": false, "sulphites": false, "lupin": false, "molluscs": false}'::jsonb,
  'No EU-14 allergens declared in ingredients; home kitchen cross-contact unknown.',
  true,
  ARRAY['Vegan', 'Plant-based'],
  'Refrigerate at 2–4°C.',
  'Serve at room temperature or warm gently in oven for 8 minutes.',
  700, 4,
  ((now() AT TIME ZONE 'Europe/Riga') + interval '2 days')::date,
  now() + interval '42 hours',
  true, true,
  jsonb_build_array(
    jsonb_build_object('label', to_char((now() AT TIME ZONE 'Europe/Riga') + interval '2 days', 'Dy DD Mon') || ' 18:00–19:30', 'available', true)
  ),
  'published'
)
ON CONFLICT (id) DO NOTHING;

-- 5. Six Community Events (relative future dates, fictional hosts/venues)
INSERT INTO public.community_events (
  id, title, event_type, host_name, cook_id, area, venue_label, starts_at,
  price_cents, capacity, seats_remaining, dietary_info, description, is_demo
) VALUES
(
  '44444444-4444-4444-8444-000000000001',
  'Ukrainian Sunday table',
  'Reverse Restaurant',
  'Olena K.',
  '22222222-2222-4222-8222-000000000001',
  'Āgenskalns',
  'Āgenskalns Neighbourhood Hall (Demo)',
  now() + interval '4 days',
  1200, 10, 6,
  'Vegetarian options available; contains gluten & dairy.',
  'A cosy shared Sunday dinner with borscht, varenyky, and stories from Olena''s family kitchen.',
  true
),
(
  '44444444-4444-4444-8444-000000000002',
  'Erasmus winter supra',
  'International Dinner',
  'Nino G.',
  '22222222-2222-4222-8222-000000000004',
  'Centrs',
  'Student Commons Centrs (Demo)',
  now() + interval '6 days',
  1500, 24, 15,
  'Includes vegetarian lobio; contains gluten, dairy & walnuts.',
  'Georgian-style shared feast welcoming international & Erasmus+ students in Riga.',
  true
),
(
  '44444444-4444-4444-8444-000000000003',
  'Fold your own varenyky & khinkali',
  'Hands-on Workshop',
  'Olena K. & Nino G.',
  '22222222-2222-4222-8222-000000000001',
  'Āgenskalns',
  'KiND Community Kitchen Lab (Demo)',
  now() + interval '9 days',
  1000, 12, 8,
  'Contains wheat gluten & dairy.',
  'Learn traditional dumpling folding techniques side-by-side and take home a box of your handmade dumplings.',
  true
),
(
  '44444444-4444-4444-8444-000000000004',
  'Swap a recipe from home',
  'Cultural Recipe Exchange',
  'Ilze B.',
  '22222222-2222-4222-8222-000000000002',
  'Teika',
  'Teika Library Lounge (Demo)',
  now() + interval '11 days',
  0, 30, 22,
  'Tea & light Latvian snacks provided.',
  'Bring a favourite family recipe card, swap stories with neighbours, and taste classic Latvian treats.',
  true
),
(
  '44444444-4444-4444-8444-000000000005',
  'Spice & careers: Indian dinner meetup',
  'Student Networking',
  'Priya S.',
  '22222222-2222-4222-8222-000000000005',
  'Ķīpsala',
  'Ķīpsala Student Hub (Demo)',
  now() + interval '13 days',
  800, 14, 9,
  '100% plant-based / vegan menu.',
  'Informal student & young-professional dinner over chana masala, dal tadka, and career conversations.',
  true
),
(
  '44444444-4444-4444-8444-000000000006',
  'Meet the KiND cooks',
  'Cook Meetup',
  'KiND Community Team',
  NULL,
  'Centrs',
  'Centrs Co-working Atrium (Demo)',
  now() + interval '16 days',
  0, 60, 44,
  'Light refreshments; allergen cards displayed.',
  'Open community evening to meet Riga''s home cooks, ask about food safety & PVD standards, and taste sample bites.',
  true
)
ON CONFLICT (id) DO NOTHING;

-- 6. Sample Completed Order, Verified Review & Consistent 320-Point Ledger
INSERT INTO public.orders (
  id, order_ref, customer_id, cook_id, fulfilment_mode, slot_label,
  delivery_address, delivery_zone, order_notes, promo_code, eco_packaging,
  food_subtotal_cents, discount_cents, service_fee_cents, delivery_fee_cents,
  customer_total_cents, commission_cents, cook_earnings_cents, fee_rule_version,
  status, pickup_code, courier_status, idempotency_key, created_at, updated_at
) VALUES (
  '55555555-5555-4555-8555-000000000001',
  'KIND-DEMO-0001',
  '00000000-0000-4000-8000-000000000001',
  '22222222-2222-4222-8222-000000000001',
  'pickup',
  'Completed Demo Slot 18:00–19:00',
  NULL, NULL,
  'Extra dill if possible, thank you!',
  NULL, false,
  600, 0, 80, 0, 680, 90, 510, 'v1',
  'completed', '4821', NULL, 'demo-seed-order-0001',
  now() - interval '2 days', now() - interval '2 days'
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.order_items (
  id, order_id, meal_id, meal_title, unit_price_cents, quantity, line_total_cents
) VALUES (
  '66666666-6666-4666-8666-000000000001',
  '55555555-5555-4555-8555-000000000001',
  '33333333-3333-4333-8333-000000000001',
  'Varenyky with potato & fried onion',
  600, 1, 600
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.order_events (order_id, from_status, to_status, actor_id, actor_role, reason, batch_ref, created_at)
VALUES
  ('55555555-5555-4555-8555-000000000001', NULL, 'pending_cook_acceptance', '00000000-0000-4000-8000-000000000001', 'customer', 'Demo seed checkout', 'BATCH-DEMO-0001', now() - interval '2 days'),
  ('55555555-5555-4555-8555-000000000001', 'pending_cook_acceptance', 'accepted', '11111111-1111-4111-8111-000000000001', 'cook', 'Accepted by Olena', 'BATCH-DEMO-0001', now() - interval '2 days' + interval '10 minutes'),
  ('55555555-5555-4555-8555-000000000001', 'accepted', 'ready', '11111111-1111-4111-8111-000000000001', 'cook', 'Packed & labelled', 'BATCH-DEMO-0001', now() - interval '2 days' + interval '45 minutes'),
  ('55555555-5555-4555-8555-000000000001', 'ready', 'completed', '11111111-1111-4111-8111-000000000001', 'cook', 'Pickup handover confirmed', 'BATCH-DEMO-0001', now() - interval '2 days' + interval '1 hour')
ON CONFLICT DO NOTHING;

INSERT INTO public.ledger_entries (entry_type, order_id, cook_id, amount_cents, description)
VALUES
  ('food_gmv', '55555555-5555-4555-8555-000000000001', '22222222-2222-4222-8222-000000000001', 600, 'Food GMV for KIND-DEMO-0001'),
  ('commission', '55555555-5555-4555-8555-000000000001', '22222222-2222-4222-8222-000000000001', 90, 'KiND 15% commission for KIND-DEMO-0001'),
  ('cook_payable', '55555555-5555-4555-8555-000000000001', '22222222-2222-4222-8222-000000000001', 510, 'Cook net earnings (85%) for KIND-DEMO-0001'),
  ('service_fee', '55555555-5555-4555-8555-000000000001', '22222222-2222-4222-8222-000000000001', 80, 'Buyer service fee for KIND-DEMO-0001'),
  ('customer_collection', '55555555-5555-4555-8555-000000000001', '22222222-2222-4222-8222-000000000001', 680, 'Mock customer payment for KIND-DEMO-0001');

INSERT INTO public.reviews (
  id, order_id, customer_id, cook_id, meal_id, rating, comment, is_verified_purchase, moderation_status
) VALUES (
  '77777777-7777-4777-8777-000000000001',
  '55555555-5555-4555-8555-000000000001',
  '00000000-0000-4000-8000-000000000001',
  '22222222-2222-4222-8222-000000000001',
  '33333333-3333-4333-8333-000000000001',
  5,
  'Warm, comforting, and clearly labelled with ingredients. Pickup in Āgenskalns was super easy!',
  true,
  'published'
)
ON CONFLICT (order_id) DO NOTHING;

-- Consistent opening KiNDness Points ledger summing to exactly 320 points
INSERT INTO public.points_transactions (profile_id, event_id, delta_points, reason, order_id, created_at)
VALUES
  ('00000000-0000-4000-8000-000000000001', 'demo_opening_welcome', 100, 'Welcome to KiND Riga pilot', NULL, now() - interval '7 days'),
  ('00000000-0000-4000-8000-000000000001', 'demo_opening_event_1', 50, 'Attended Meet the KiND cooks', NULL, now() - interval '5 days'),
  ('00000000-0000-4000-8000-000000000001', 'order_completed_55555555-5555-4555-8555-000000000001', 10, 'Completed order KIND-DEMO-0001', '55555555-5555-4555-8555-000000000001', now() - interval '2 days'),
  ('00000000-0000-4000-8000-000000000001', 'order_pickup_55555555-5555-4555-8555-000000000001', 15, 'Completed personal pickup for KIND-DEMO-0001', '55555555-5555-4555-8555-000000000001', now() - interval '2 days'),
  ('00000000-0000-4000-8000-000000000001', 'demo_opening_review_1', 20, 'Honest verified review for KIND-DEMO-0001', '55555555-5555-4555-8555-000000000001', now() - interval '2 days'),
  ('00000000-0000-4000-8000-000000000001', 'demo_opening_new_cook_1', 30, 'First qualifying support of a local cook', '55555555-5555-4555-8555-000000000001', now() - interval '2 days'),
  ('00000000-0000-4000-8000-000000000001', 'demo_opening_pilot_1', 95, 'Early student pilot community bonus', NULL, now() - interval '1 day')
ON CONFLICT (event_id) DO NOTHING;
