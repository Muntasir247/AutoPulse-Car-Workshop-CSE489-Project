# CSE489 Mobile Programming — Project Report
## Project Title: **AutoPulse Workshop** (Dual-Role Car Workshop Booking & AI Diagnostics App)

---

## a) Overview / Introduction

**AutoPulse Workshop** is an Android mobile application built in Java for **CSE489 (Mobile Programming)** that modernizes car workshop operations by providing **separate, dedicated flows for Customers (Car Owners) and Workshop Owners** inside one unified app.

While every group in the course develops a Car Workshop Booking App, **AutoPulse Workshop** differentiates itself through:
1. **Dual-Role Architecture (Single Workshop Owner vs. Multiple Customers):** Enforces a single Workshop Owner account (who sees all customers' bookings, vehicles, revenue analytics, and a Customer Name/Phone card on booking screens), while multiple Customers can register independently and see only their own bookings and history.
2. **Premium AI Mechanic (`AiDiagnosticEngine` + `AiMechanicActivity`):** Uses an internally stored Gemini API key on a background thread (with clean error handling if offline/unavailable) so `PREMIUM` customers can describe symptoms and convert AI recommendations into a pre-filled booking in 1 tap.
3. **Owner-Controlled Live Bay Tracking (`WorkshopStatusService`):** Customers submit bookings at `Pending`, and only the **Workshop Owner** starts or advances live bay stages (`Pending` → `Diagnostic` → `In Service Bay` → `Quality Check` → `Completed`), firing real-time broadcasts and notifications.
4. **2-Tier Monetization (`FREE` vs. `PREMIUM` — 999 BDT/mo) + Owner Revenue Analytics (`OwnerAnalyticsActivity`):** `PREMIUM` unlocks AI Mechanic, 20% discount, Free Express Bay, and Free SOS for Customers, and unlocks Revenue & Commission Analytics + Featured Workshop Perks for Owners.
5. **Strict Adherence to Basic Android Layouts:** Built exclusively with `LinearLayout`, `RelativeLayout`, `TableLayout`/`TableRow`, `ScrollView`, `HorizontalScrollView`, and `ListView`—with zero Material UI layouts, `RecyclerView`, or `ConstraintLayout`.

### Motivation Behind the Project
- Car owners often face unclear repair pricing, long workshop queues, and zero visibility after dropping off their vehicle.
- Workshop owners also need an organized way to track incoming app bookings alongside walk-in customers, monitor customer vehicles, and measure revenue.
- Separating Customer and Owner experiences—while storing everything reliably in both **local SQLite** and **Supabase remote PostgreSQL**—creates a realistic, practical, and demo-safe two-sided workshop platform.

### Challenges Faced During Development
1. **Screen Overlap on Modern Android Phones (`EdgeToEdgeHelper`):** Targeting Android 16 (`targetSdk = 36`) enforces edge-to-edge rendering, which initially caused the top status bar and bottom navigation bar to cover the header and action buttons, and later clipped header text under the camera cutout on API 34. We solved this by creating `EdgeToEdgeHelper` with `EdgeToEdge.enable(...)` and a dedicated navy status-bar spacer view.
2. **Rich UI Using Only Basic Layouts:** Course rules prohibited `RecyclerView`, `CardView`, `ConstraintLayout`, and Material layouts. We crafted custom XML `<shape>` drawables (`bg_card.xml`, `bg_card_navy.xml`, `bg_btn_primary.xml`) on standard `LinearLayout`, `TableLayout`, and `ListView` adapters.
3. **Separating Customer & Owner Workflows Cleanly:** Ensuring role-specific permissions (Owner-only bay advancement, Owner-only customer garage/walk-in/analytics, Customer-only post-completion ratings, shared booking cancellation) and keeping separate saved credentials per role on the same device.
4. **IDE / Gradle Toolchain Conflicts & JVM Unit Testing:** Resolved a `jlink.exe` IDE JRE mismatch via `gradle.properties`/`gradlew.bat`, and moved `Handler(Looper.getMainLooper())` out of static initialization in `AiDiagnosticEngine` so all 7 JVM unit tests pass cleanly.

---

## b) Benefit / Usability

- **For Customers:**
  - **AI Mechanic (`PREMIUM`):** Describe car symptoms or tap quick presets to get diagnostic insights, urgency, cost estimate, and 1-tap booking.
  - **Transparent Pricing & Perks:** Clear upfront bill breakdown; `PREMIUM` (`999 BDT/mo`) grants 20% off, Free Express Priority Bay, and Free Emergency SOS dispatch.
  - **Booking History & Ratings:** Dedicated `BookingHistoryActivity` for past `Completed` and `Cancelled` orders, digital invoice view, plus post-service `3★`–`5★` ratings once work is finished.
- **For Workshop Owners:**
  - **All Customer Vehicles (`My Garage`):** Automatically tracks every customer car registered via bookings or walk-ins.
  - **Walk-In Booking & Live Bay Control:** Add walk-in customers and advance vehicles step by step (`Start Live Bay Service` or `Advance Next Stage`).
  - **Revenue Analytics (`PREMIUM`):** View Total GMV, 5% Platform Commission, Express Bay orders, and Featured Workshop status in `OwnerAnalyticsActivity`.

---

## c) Implementation Details (CSE489 Core Requirements & Architecture)

| Guideline Area | Status | Implementation in `edu.ewubd.autopulse` |
|---|---|---|
| **1. Activity + Intent + Basic Layouts** | Mandatory (RED) | 11 Activities (`MainActivity`, `SignUpActivity`, `LoginActivity`, `HomeActivity`, `BookingActivity`, `BookingDetailActivity`, `BookingHistoryActivity`, `GarageActivity`, `AiMechanicActivity`, `OwnerAnalyticsActivity`, `BusinessPlanActivity`). Explicit `Intent` extras across screens + Implicit `Intent` (`Intent.ACTION_DIAL` to `tel:01878927350`) to call the workshop from booking screens. 100% basic layouts (`LinearLayout`, `RelativeLayout`, `TableLayout`, `ScrollView`, `HorizontalScrollView`, `ListView`). |
| **2. Storage (Local + Remote)** | Mandatory (RED) | **Local:** `PrefsManager` (`SharedPreferences` `"AutoPulsePrefs"`) storing separate Customer/Owner credentials, active role, and `FREE`/`PREMIUM` tier; `WorkshopDB` (`SQLiteOpenHelper` `"AutoPulseWorkshop.db"`) with `vehicles` and `bookings` tables using parameterized queries.<br>**Remote:** `SupabaseSyncManager` syncing `app_users`, `vehicles`, and `bookings` tables to **Supabase PostgreSQL** via REST (`HttpURLConnection`) with offline-first SQLite caching. |
| **3. Threads** | Mandatory (RED) | `ExecutorService` + `Handler(Looper.getMainLooper())` in `SupabaseSyncManager` and `AiDiagnosticEngine`, plus worker `Thread` in `WorkshopStatusService`. |
| **4. Service** | Included | `WorkshopStatusService` (Owner-triggered) advances an active booking every 6 seconds on a background `Thread`, updates SQLite & Supabase, sends broadcasts, and fires notifications. |
| **5. Broadcasting** | Included | Custom app broadcast `edu.ewubd.autopulse.ACTION_BOOKING_UPDATED` updating `HomeActivity` & `BookingDetailActivity` live; `NetworkChangeReceiver` checking connectivity before AI API calls. |
| **6. Notification** | Mandatory (RED) | `NotificationHelper` creates `NotificationChannel` (API 26+), checks `POST_NOTIFICATIONS` (API 33+), and opens `BookingDetailActivity` via `PendingIntent`. |
| **7. Business Model** | Mandatory (RED) | `PricingEngine`, `BusinessPlanActivity`, and `OwnerAnalyticsActivity` (`FREE` vs. `PREMIUM` 999 BDT/mo for both roles + 5% platform fee + Express surge + promos). |
| **8. AI Integration** | Included + Deliverable #6 | `AiDiagnosticEngine` + `AiMechanicActivity` (internal backend Gemini API key, error handling, gated to `PREMIUM` customers). |

### Verification Results
- **Unit Tests (`AutoPulseCoreTest` via `./gradlew testDebugUnitTest`):** 7 tests executed, 7 passed, 0 failed, 0 skipped (covering `FREE` standard/promo/Express/SOS pricing, `PREMIUM` Express waiver & 20% discount, `PREMIUM` free 0 BDT SOS, AI brake/AC classification, and booking stage progression).
- **APK Build (`./gradlew assembleDebug`):** Built cleanly (`app/build/outputs/apk/debug/app-debug.apk`).

---

## d) Business Model (How the App Earns Revenue)

1. **2-Tier Subscriptions (`FREE` vs. `PREMIUM` — 999 BDT/month):**
   - **Customer `PREMIUM` (999 BDT/mo):** Unlocks AI Mechanic, 20% off services, Free Express Priority Bay, and Free Emergency SOS Dispatch.
   - **Owner `PREMIUM` (999 BDT/mo):** Unlocks Workshop Revenue Analytics (`OwnerAnalyticsActivity`) and Featured Workshop Listing perks.
2. **5% Platform Booking Commission:** Itemized 5% fee on standard/express bookings tracked in `WorkshopDB.getRevenueStats()`.
3. **Express Priority Bay Surge (+20%):** Charged to `FREE` customers skipping standard queues (waived for `PREMIUM`).
4. **Retention Tools:** Promo codes (`FIRST20`, `AUTOPRO15`, `FREETOW`).

---

## e) Contribution of Each Member

*(Update member names/IDs to match your group roster before submission)*

| Member | Assigned Responsibility |
|---|---|
| **Member 1** | Role-Based `SignUpActivity`, `LoginActivity`, `PrefsManager`, `EdgeToEdgeHelper`, Basic XML Layout & Drawable Design, Marketing Video |
| **Member 2** | `WorkshopDB` (SQLite schema, history queries, analytics), `SupabaseSyncManager` (Supabase remote database sync), `GarageActivity`, `BookingHistoryActivity`, `BookingAdapter` & `VehicleAdapter` |
| **Member 3** | `HomeActivity` (Customer/Owner split), `BookingActivity` (Customer + Walk-In), `BookingDetailActivity`, `WorkshopStatusService`, `NotificationHelper` |
| **Member 4** | `AiDiagnosticEngine` & `AiMechanicActivity` (Gemini AI integration + error handling), `PricingEngine`, `BusinessPlanActivity`, `OwnerAnalyticsActivity`, `AutoPulseCoreTest`, Slides & Report |

---

## 6. AI Usage Description (Where, Why, and How AI Was Used)

### A. AI Inside the Application (Product Feature)
- **Where:** `AiDiagnosticEngine.java` and `AiMechanicActivity.java` (unlocked for `PREMIUM` customers), passing results to `BookingActivity.java`.
- **Why:** Non-technical drivers struggle to map noises or warning lights to the right workshop service package.
- **How:**
  - The Gemini API key is stored securely inside `AiDiagnosticEngine` (removed from user-facing settings).
  - When a `PREMIUM` customer runs a scan, `AiDiagnosticEngine` sends the car's mileage, fuel type, and symptom text to Gemini (`gemini-3.5-flash-lite`) on a background `ExecutorService` thread, combines the explanation with service/urgency matching, and pre-fills `BookingActivity` in 1 tap.
  - Includes explicit error handling: if offline or the API returns an error/no response, the UI shows *"No response from AI service right now. Please try again later."*

### B. AI During Software Development
- **Where:** Role-split architecture design, UI layout styling within basic-layout constraints, edge-to-edge inset debugging, unit test writing (`AutoPulseCoreTest`), and report preparation.
- **Why:** Accelerated development while verifying Android API compatibility, pricing edge cases, and build toolchain configuration.
- **How:** Iterated on code and verified every change with Gradle builds, automated JUnit tests, and visual emulator checks.
