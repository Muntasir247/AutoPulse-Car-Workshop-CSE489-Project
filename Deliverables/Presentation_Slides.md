# AutoPulse Workshop — Presentation Slides Outline (CSE489)

> **Presentation Rule:** All group members must present. Below is a 10-slide structure divided across 4 presenters.

---

## Slide 1: Title Slide
- **Title:** AutoPulse Workshop — Dual-Role Car Workshop Booking & AI Diagnostics
- **Subtitle:** CSE489 Mobile Programming Project
- **Presenters:** Group Members (Names & Student IDs)

## Slide 2: Motivation & Problem Statement *(Member 1)*
- Drivers lack transparent upfront pricing, don't know which repair service matches their car's symptoms, and get no live repair updates.
- Workshop owners need a single place to handle app bookings, walk-in customers, customer vehicles, and revenue tracking.
- **Solution:** A two-sided Android app with separate **Customer** and **Workshop Owner** flows, **Premium AI Mechanic**, **Live Bay Service**, and **2-Tier (`FREE` / `PREMIUM`) Subscriptions**.

## Slide 3: Customer vs. Workshop Owner Split *(Member 1)*
- **Role-Based Sign Up & Login:** Multiple **Customers** (isolated per phone, each sees only their own bookings) and strictly **1 Workshop Owner** (sees all customers' data + Customer Name/Phone card on booking screens).
- **Customer Home:** `FREE`/`PREMIUM` badge, **`AI MECHANIC` | `BOOKING HISTORY`**, **`+ BOOK SERVICE`**.
- **Owner Home:** `FREE`/`PREMIUM` badge, no AI Mechanic, **`ANALYTICS` | `MY GARAGE`**, **`+ WALK-IN BOOKING`**.

## Slide 4: Architecture & Basic Layouts Compliance *(Member 2)*
- **11 Activities + Explicit & Implicit Intents:** Seamless data passing across Customer and Owner portals, AI pre-fill, edit booking, deep-link notifications, plus Implicit `Intent.ACTION_DIAL` (`tel:01878927350`) to call the workshop from the booking screens.
- **100% Basic Android Layouts (No Material/RecyclerView):** `LinearLayout`, `RelativeLayout`, `TableLayout`/`TableRow`, `ScrollView`, `HorizontalScrollView`, `ListView` (`BookingAdapter`, `VehicleAdapter`) + `EdgeToEdgeHelper` for notch/cutout & nav bar safety.

## Slide 5: Local + Remote Storage (SQLite + Supabase) & Multithreading *(Member 2)*
- **Local Storage:** `PrefsManager` (`SharedPreferences`) for Customer/Owner credentials & `FREE`/`PREMIUM` tiers + `WorkshopDB` (`SQLiteOpenHelper`) for offline-first `vehicles` & `bookings` tables.
- **Remote Database (`SupabaseSyncManager`):** Syncs `app_users`, `vehicles`, and `bookings` tables with **Supabase PostgreSQL** over REST (`HttpURLConnection`) so Customers and Owners share live data across devices.
- **Threads:** `ExecutorService` + `Handler(Looper.getMainLooper())` in `SupabaseSyncManager` & `AiDiagnosticEngine`, and worker `Thread` in `WorkshopStatusService`.

## Slide 6: Owner-Controlled Bay Service, Broadcasts & Notifications *(Member 3)*
- Customer bookings start at **`Pending`**.
- Only **Workshop Owners** see **`Start Live Bay Service`** (auto-advances every 6s) and **`Advance Next Stage`**.
- `WorkshopStatusService` sends `ACTION_BOOKING_UPDATED` broadcasts and `NotificationHelper` alerts (`NotificationChannel` + `POST_NOTIFICATIONS` + `PendingIntent`).
- **Shared Cancel & Customer-Only Rating:** Both can cancel (`Cancelled` status); only Customers can rate (`3★`–`5★`) after work finishes.

## Slide 7: AI Integration — Where, Why & How *(Member 3)*
- **Where:** `AiDiagnosticEngine` + `AiMechanicActivity` (gated exclusively to **`PREMIUM` Customers**; `FREE` customers see an upgrade popup).
- **Why:** Helps drivers translate symptoms into the right service booking in 1 tap.
- **How:** Gemini API key stored internally in `AiDiagnosticEngine` (no user-facing key field), calling `gemini-3.5-flash-lite` on a background thread with vehicle mileage/fuel context and explicit error handling (*"try again later"* if offline/error).

## Slide 8: Business Model (`FREE` vs. `PREMIUM`) & Analytics *(Member 4)*
- **Customer `PREMIUM` (999 BDT/mo):** Unlocks AI Mechanic, 20% off services, Free Express Bay, and Free Emergency SOS (0 BDT).
- **Owner `PREMIUM` (999 BDT/mo):** Unlocks `OwnerAnalyticsActivity` (GMV, 5% Commission, Active/Completed/Cancelled/Express orders) & Featured Workshop Perks.
- **Additional Revenue:** 5% Platform Booking Commission + 20% Express Bay surge for `FREE` users + Promo code campaigns.

## Slide 9: Live Demo Flow *(Member 4)*
1. Sign up/Login as **Customer (`FREE`)** → tap **AI Mechanic** (upgrade popup) → upgrade to **PREMIUM** → run **AI Mechanic** → **1-Tap Book** (`Pending`).
2. Switch User → Login as **Workshop Owner** → view customer car in **My Garage** → **Advance Next Stage / Start Live Bay Service** → upgrade Owner to **PREMIUM** → open **Analytics**.
3. Switch back to **Customer** → rate completed job (`5★`) & view **Booking History**.

## Slide 10: Challenges Faced & Verification *(All)*
- Android 14–16 edge-to-edge & camera cutout overlap (`EdgeToEdgeHelper`), basic-layout card styling, IDE JDK `jlink.exe` fix, and role-based state isolation.
- **7/7 automated JUnit tests passing** (`AutoPulseCoreTest`).
- **Thank You & Q&A**
