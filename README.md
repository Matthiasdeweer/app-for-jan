# KiND (KitchenNextDoor)

> **"Made with love. Shared with KiNDness."**
> A mobile-first two-sided homemade-food marketplace connecting local independent home cooks with customers in Riga, Latvia.

---

## 1. Architecture Overview

| Directory | Stack | Purpose |
|---|---|---|
| `web/` | React + Vite + Tailwind (PWA) | Customer, Cook, and Admin responsive web application & presentation demo |
| `android/` | Kotlin + Jetpack Compose | Native Android companion app sharing the same Supabase backend & business rules |
| `supabase/` | PostgreSQL 15 + RLS + RPCs | Relational persistence, row-level security, atomic checkout/state-machine RPCs, storage buckets, and deterministic seed data |

All currency amounts are stored and calculated in **integer EUR cents** (no floating-point arithmetic), and all operational dates/slots use **`Europe/Riga`** time.

---

## 2. Confirmed Business Rules & 4 Test Baskets

- **Commission:** `15%` (`1500` bps) of food subtotal, rounded half-up: `(food_subtotal_cents * 1500 + 5000) / 10000`
- **Cook Earnings:** `85%` (`food_subtotal_cents - commission_cents`) — service and delivery fees are never deducted from the cook's share
- **Buyer Service Fee:** `€0.80` (`80` cents) per order
- **Fulfilment Fee:** `€1.99` (`199` cents) for delivery; `€0.00` (`0` cents) for personal pickup
- **Promo Code (`KIND10`):** `10%` off food subtotal (configurable via `app_config`)
- **Eco Packaging:** Demo opt-in only, `€0.00` by default

| Test Basket | Food | Service Fee | Fulfilment Fee | Customer Pays | KiND Commission (15%) | Cook Earnings (85%) |
|---|---:|---:|---:|---:|---:|---:|
| **Pickup: Varenyky** | €6.00 | €0.80 | €0.00 | **€6.80** | €0.90 | €5.10 |
| **Delivery: Varenyky** | €6.00 | €0.80 | €1.99 | **€8.79** | €0.90 | €5.10 |
| **Pickup: €9.50 basket** | €9.50 | €0.80 | €0.00 | **€10.30** | €1.43 | €8.07 |
| **Delivery: €9.50 basket** | €9.50 | €0.80 | €1.99 | **€12.29** | €1.43 | €8.07 |

---

## 3. Supabase Backend Setup

### Prerequisites
- [Supabase CLI](https://supabase.com/docs/guides/cli) (`supabase`) and Docker Desktop / Engine

### Local Start & Seed
```bash
# 1. Copy environment template
cp .env.example .env

# 2. Start local Supabase stack (Postgres, Auth, Storage, Studio)
supabase start

# 3. Apply migrations (001_initial_schema.sql) and deterministic seed (seed.sql)
supabase db reset
```

### Key Database Features
- **Privacy by Design (`public_cooks` view + RLS):** `cooks.private_address`, `cooks.admin_notes`, and `cooks.checklist_json` are protected by RLS and never exposed to public/customer queries. Pickup addresses are revealed only via `get_order_pickup_details(order_id)` to the authorised buyer after cook acceptance.
- **Pending Cooks Preview:** Cooks with `verification_status = 'submitted'` (Nino G., Kemal A.) have their published meals visible in discovery as a preview, while `create_and_reserve_order(...)` blocks checkout for any non-approved cook.
- **Atomic RPCs:**
  - `create_and_reserve_order(...)`: Locks meal rows `FOR UPDATE`, validates cook approval, meal status, cutoff, slot, pilot zone (`Centrs`, `Ķīpsala`, `Āgenskalns`), and stock; calculates integer-cent fees; decrements stock; records `orders`, `order_items`, `order_events`, and `ledger_entries`; supports `idempotency_key`.
  - `transition_order_status(...)`: Validates actor role and legal state transitions; restores safe stock on `cancelled`/`rejected`/`expired` before preparation; awards `+10` completion points (`+15` additional on pickup) idempotently **only** on transition to `completed`.
  - `reserve_event_seat(...)`: Atomically decrements `seats_remaining` and records `event_reservations` (no attendance points awarded on reservation).
  - `reset_demo_data()`: Restores the deterministic 6 cooks, 15 meals, 6 community events, and 320-point customer ledger when `demo_mode = true`.

---

## 4. Web PWA Setup (`web/`)

```bash
cd web
npm install
cp ../.env.example .env.local
npm run dev       # Local dev server (http://localhost:5173)
npm run build     # Production PWA bundle
```

---

## 5. Android APK Build (`android/`)

```bash
cd android
# Ensure local.properties or environment provides KIND_SUPABASE_URL (http://10.0.2.2:54321 for emulator)
./gradlew assembleDebug
# Output APK: android/app/build/outputs/apk/debug/app-debug.apk
```

---

## 6. Demo Role Switcher & Seed Accounts

In demo mode (`VITE_DEMO_MODE=true` / `KIND_DEMO_MODE=true`), the app provides an explicit **Demo Role Switcher** (not a production auth bypass) across three fictional personas:
- **Customer:** `Janis B. (Demo Student)` — Āgenskalns, **320 opening KiNDness Points** backed by `points_transactions`
- **Cook:** `Olena K.` (approved) or `Nino G.` / `Kemal A.` (pending verification)
- **Admin:** `KiND Ops Admin (Demo)` — cook verification queue, listing moderation, order/refund ledger, safety cases

---

## 7. Demo vs. Production Gates

This repository is a **sandbox demonstration**. Payments, courier dispatch (Bolt/Wolt Drive placeholders), PVD verification documents, and notifications are simulated. Live deployment requires legal/food-safety review (PVD, VID, GDPR), real Stripe Connect / marketplace payouts, and contracted courier integration.
