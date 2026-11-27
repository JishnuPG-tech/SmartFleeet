# SmartFleet (Vahan) — Native Android APK

Rebuild **SmartFleet (വാഹൻ - Vahan)** as a native Kotlin and Jetpack Compose Android APK combining both Driver and Fleet Admin workflows, real Android hardware integrations (CameraX POD capture, touch signature pad, and live GPS tracking), the exact warm sage-teal bilingual (English/Malayalam) Large Text interface, and an offline-first sync layer built for your Next.js + Supabase backend.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> **Confirmed Choices from Our Interview**
> - **Roles in One APK**: Both **Driver** and **Admin** roles are included inside a single APK, routed automatically after Phone + PIN login (plus driver self-registration and admin approval).
> - **Native Android Hardware**: Real **CameraX** camera capture for Proof of Delivery (POD) photos, a native **touch-drawn signature pad** exporting SVG/PNG proofs, and real **Android GPS (`FusedLocationProviderClient`)** tracking during active trips.
> - **Visual Identity & Accessibility**: Exact **Vahan** warm stone-and-sage-teal palette, **English / മലയാളം (Malayalam)** instant language toggle, Dark Mode, and **Large Text Mode** with 56dp+ elderly-friendly touch targets.
> - **Backend & Database Target**: Designed to connect to your **Next.js API** and **Supabase PostgreSQL/Storage** schema (`users`, `drivers`, `trucks`, `trips`, `proof_of_delivery`, `telemetry_logs`, `operational_alerts`).

> [!WARNING]
> **Hosting Clarification for Next.js + Supabase**
> This AI Studio workspace compiles and packages the **Android APK** only—it cannot host a live Next.js server process. Also note that **Supabase** natively hosts your PostgreSQL database, PostgREST API, Storage buckets, and Edge Functions, whereas a **Next.js** server is typically deployed separately (for example on Vercel) and talks to Supabase.
>
> **Recommended Approach**: The Android APK will ship with a dual-mode Retrofit sync client configured through the **AI Studio Secrets panel** (`.env.example`):
> 1. If `NEXTJS_API_URL` is configured, all auth, trip, dispatch, driver, telemetry, and POD requests route through your Next.js API routes.
> 2. If only `SUPABASE_URL` and `SUPABASE_ANON_KEY` are configured, the app syncs directly with Supabase PostgREST tables matching your existing `supabase_setup.sql` schema.
> 3. Until you enter your live keys—or whenever a lorry loses signal on Kerala highways—an **offline-first Room database** seeded with your Kerala demo fleet keeps every screen, dispatch, and POD flow 100% functional and queues updates for sync.

---

## 1. Overview & Core Concept

- **What It Does**: SmartFleet (Vahan) is a commercial lorry dispatch, live telematics, and delivery verification app tailored for Kerala freight corridors (NH-66 hubs including Kochi, Kozhikode, Thrissur, Kannur, Palakkad, Kollam, and Thiruvananthapuram).
- **Target Audience**:
  - **Commercial Lorry Drivers**: Often working in bright outdoor glare or moving cabs, needing unmistakable large controls, Malayalam/English labels, one-tap trip progression, and fast Proof of Delivery handover.
  - **Fleet Dispatchers / Admins**: Managing live loads, assigning drivers in under 30 seconds, approving new drivers, monitoring delays/alerts, and overriding locked delivery OTPs when needed.
- **Key Value**: Replaces fragile mobile-web wrappers with a responsive, highway-resilient native Android APK that accesses device GPS and camera reliably while preserving the exact calm, high-contrast Vahan aesthetic.

---

## 2. User Experience & Visual Design

### Key User Flows

1. **Launch, Onboarding & Role Routing**:
   - Animated Vahan splash screen → Bilingual welcome/onboarding (with instant `English / മലയാളം` toggle) → Phone + 4-digit PIN sign-in.
   - New drivers can self-register (Name, Phone, Vehicle Plate, License Number, 4-digit PIN) and land on a **Pending Approval** screen with status check until an Admin approves them.
   - Demo quick-fill chips for Driver (`9847012345` / `1234`), Pending Driver (`9744045678` / `1234`), and Admin (`9446000001` / `1234`) allow instant testing of every role.

2. **Driver Experience (3-Tab Bottom Bar + Settings)**:
   - **My Trip**: Segmented view of *New Jobs*, *Active Trip*, and *History*. Drivers accept or decline (with structured reason modal) assigned loads, then step through `Accepted → Loading → In Transit → Arriving → Deliver`.
   - **Live GPS Telemetry**: Starting a trip requests foreground location permission (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`), displays live coordinates, speed, and calculated corridor progress along the route, and posts periodic pings to the backend/telemetry log.
   - **3-Step Proof of Delivery (POD) Wizard**:
     - *Step 1 — Receiver OTP*: 6-digit consignee OTP verification with shake feedback on error and 5-attempt lockout protection.
     - *Step 2 — Cargo Photo*: Live **CameraX** preview with shutter button, thumbnail confirmation, and retake option (zero broad storage permissions).
     - *Step 3 — Consignee Signature*: Native Compose touch-drawing pad with smooth strokes, clear button, and SVG path serialization. Submitting marks the trip `delivered`, updates Bata earnings, and queues/uploads the POD payload.
   - **Earnings (Bata)**: Monthly allowance summary in `₹`, completed trips, total highway km, pending payout tile, and per-trip ledger.
   - **Driver Profile & Settings**: Edit name/vehicle/license, switch `English ↔ മലയാളം`, toggle **Large Text Mode** (scales typography ~1.18x across the entire app), Light/Dark/System theme, Offline Mode toggle, and Sign Out.

3. **Admin Experience (4-Tab Bottom Bar + Alerts & Settings)**:
   - **Shipments Monitor**: KPI strip (*Active*, *Waiting*, *Delayed*, *Delivered*), status filter chips, search bar (trip code, city, driver), and operational alert banners. Tapping a shipment opens the full **Shipment Detail** with live event timeline, GPS coordinates, *Reassign Driver*, *Cancel Shipment* (with reason), and *Admin OTP Override* (unlocks or completes delivery with audit reason).
   - **Dispatch (New Load)**: Fast 30-second dispatch form with Kerala hub selectors (Origin & Destination with auto-calculated highway distance), cargo title, tonnage, receiver name & phone, available driver picker, special notes, and auto-generated 6-digit receiver OTP.
   - **Drivers Roster**: View all drivers with live status chips (*Available*, *On Trip*, *Pending Approval*, *Blocked*), one-tap **Approve** for pending drivers, and **Block / Unblock** controls.
   - **Admin Profile & Settings**: Edit company name, hub location, manager name & phone, plus shared language, theme, and Large Text controls.

### Visual Identity & Theme

- **Aesthetic Direction**: Warm, tactile, calm utility designed specifically for outdoor readability and elderly-friendly ergonomics—never sterile white or harsh neon.
- **Color Palette & Tokens** (Mapped into Material 3 `ColorScheme` + custom Vahan semantic tokens):
  - *Light Mode*: Warm Stone Canvas (`#F4F1EB`), Warm Ivory Surface (`#FAF9F6`), Elevated Card (`#FFFFFF`), Deep Charcoal Ink (`#242522`), Muted Slate Secondary (`#777971`), Sage-Teal Brand Primary (`#477A72`) & Soft Tint (`#DCE9E5`), Warm Divider (`#E8E5DE`).
  - *Dark Mode*: Deep Warm Obsidian (`#141412`), Dark Stone Surface (`#1F1E1B`), Elevated Card (`#282723`), Warm Off-White Ink (`#F5F2EB`), Muted Sage Brand (`#5A948B`) & Soft Tint (`#223531`).
  - *Status Accents*: Waiting Amber (`#8A5E17` / `#FBBF24`), Running Cobalt (`#2563EB` / `#60A5FA`), Delivered Forest (`#35744A` / `#4ADE80`), Problem & SOS Terracotta (`#B85E50` / `#EF4444`).
- **Typography & Hierarchy**: Bundled local Google Fonts (**Plus Jakarta Sans** for clean geometric Latin headings/metrics and **Noto Sans Malayalam** for crisp native Malayalam script rendering—zero runtime font downloads). Dynamic **Large Text Mode** scales `sp` values smoothly across all cards and controls.
- **Component Styling & Ergonomics**: Rounded 16–20dp grouped cards, 1dp subtle hairline borders, minimum **56dp** primary button height, edge-to-edge safe insets (`WindowInsets.safeDrawing` & `navigationBars`), spring-animated status transitions, and adaptive layouts (`NavigationRail` and constrained content width on tablets/foldables).

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1: Offline-First Room Cache + Dual Next.js / Supabase Sync Layer**
  - *Chosen Approach*: Store users, drivers, shipments, timeline events, POD proofs, and telemetry pings in a local Room database exposed via Kotlin `Flow`, while a dedicated Sync Repository calls your Next.js API (or Supabase REST API) and queues offline writes.
  - *Why*: Kerala highways frequently drop cellular coverage; drivers must never lose a captured POD photo or get blocked from advancing a trip. It also ensures the APK works immediately in preview before backend secrets are added.
  - *Alternatives Considered*: Online-only Retrofit calls (fails without live server credentials and breaks in highway dead zones); Firebase Firestore (explicitly ruled out in favor of your Supabase stack).

- **Decision 2: Native CameraX + Compose Canvas Signature Pad**
  - *Chosen Approach*: Embed CameraX directly inside Step 2 of the POD wizard and build a custom Compose `Canvas` signature capture pad in Step 3 that serializes drawn paths to compact SVG strings matching `proof_of_delivery.signature_svg`.
  - *Why*: Avoids switching out to external camera apps that can kill app state on low-RAM budget Android devices, requires zero broad storage permissions (`READ_MEDIA_IMAGES` is not needed), and outputs the exact SVG format your Supabase table expects.
  - *Alternatives Considered*: Third-party signature libraries (unnecessary dependency bloat); Gallery picker only (does not guarantee live dockside capture).

- **Decision 3: Foreground-Only GPS Telemetry During Active Trips**
  - *Chosen Approach*: Request `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` only when the driver starts an active trip, streaming coordinates through `FusedLocationProviderClient` with a visible "Live Location Sharing Active" banner.
  - *Why*: Complies strictly with Google Play's location policy (avoids high-scrutiny `ACCESS_BACKGROUND_LOCATION` rejection unless explicitly needed) while providing accurate real-time coordinates, speed, and heading telemetry.
  - *Alternatives Considered*: Always-on background location service (excessive battery drain and strict Play Store review barriers).

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### Architecture & Component Diagram

```text
┌───────────────────────────────────────────────────────────────────────────┐
│                      Jetpack Compose UI (Material 3)                      │
│  ┌──────────────┐   ┌───────────────────────┐   ┌──────────────────────┐  │
│  │ Auth & Setup │   │     Driver Shell      │   │     Admin Shell      │  │
│  │ • Splash     │   │ • My Trip + GPS Live  │   │ • Shipments Monitor  │  │
│  │ • Onboarding │   │ • 3-Step POD Wizard   │   │ • Shipment Detail    │  │
│  │ • Login/Reg  │   │   (OTP/CameraX/Sign)  │   │ • Dispatch New Load  │  │
│  │ • Waiting    │   │ • Bata Earnings       │   │ • Drivers Roster     │  │
│  └──────┬───────┘   │ • Profile & Settings  │   │ • Profile & Settings │  │
│         │           └───────────┬───────────┘   └──────────┬───────────┘  │
└─────────┼───────────────────────┼──────────────────────────┼──────────────┘
          │                       │                          │
          ▼                       ▼                          ▼
┌───────────────────────────────────────────────────────────────────────────┐
│                 State & Localization Layer (MVVM + Flow)                  │
│  • AuthViewModel / DriverViewModel / AdminViewModel / SettingsViewModel   │
│  • Bilingual Resource Provider (EN / ML) + LargeText & Theme Preferences  │
│  • Native Hardware Controllers (LocationTracker, CameraX, SignaturePad)   │
└────────────────────────┬──────────────────────────┬───────────────────────┘
                         │                          │
                         ▼                          ▼
┌───────────────────────────────────┐   ┌───────────────────────────────────┐
│     Local Offline-First Store     │   │    Remote Sync Layer (Retrofit)   │
│  • Room Database (KSP)            │◄─►│  • Next.js API Client             │
│    users, shipments, events,      │   │    (/api/auth, /api/trips,        │
│    pod_records, telemetry, alerts │   │     /api/pod, /api/telemetry)     │
│  • DataStore Preferences          │   │  • Supabase PostgREST Fallback    │
│    (lang, theme, largeText,       │   │    (users, trips, trucks,         │
│     session, offlineMode)         │   │     proof_of_delivery, alerts)    │
└───────────────────────────────────┘   └─────────────────┬─────────────────┘
                                                          │
                                                          ▼
                                        ┌───────────────────────────────────┐
                                        │  Next.js Backend + Supabase Cloud │
                                        │  (Configured via Secrets Panel)   │
                                        └───────────────────────────────────┘
```

### Data Model & State

- **Users & Drivers**: `id`, `role` (`admin` | `driver`), `name`, `phone`, `pinHash`, `vehiclePlate`, `licenseNumber`, `company`, `hub`, `status` (`active` | `pending` | `available` | `on_trip` | `blocked`), `online`.
- **Shipments / Trips**: `id`, `code` (`SH-1042` / `TRIP-9821`), `originCity`, `destCity`, `originLat/Lng`, `destLat/Lng`, `cargoTitle`, `weightTons`, `receiverName`, `receiverPhone`, `notes`, `driverId`, `truckPlate`, `status` (`assigned` → `accepted` → `loading` → `transit` → `arriving` → `delivered` | `declined` | `cancelled`), `progress`, `otp`, `otpAttempts`, `otpLocked`, `allowanceAmount`, `isPaid`, `lastLat/Lng`.
- **Shipment Events**: Ordered audit timeline per trip (`assigned`, `accepted`, `loading`, `transit`, `arriving`, `delivered`, `declined`, `reassigned`, `cancelled`, `override`) with timestamps.
- **Proof of Delivery (POD)**: `tripId`, `otpCode`, `verifiedAt`, `localPhotoUri` / `remotePhotoUrl`, `signatureSvg`, `recipientName`, `syncPending`.
- **Telemetry & Alerts**: `truckPlate`, `tripId`, `latitude`, `longitude`, `speedKmh`, `heading`, `recordedAt`; operational alerts with `severity`, `title`, `description`, `isResolved`.

### Interactive Component & State Mapping

- **Login & Registration**: Validates 10-digit phone and 4-digit PIN, hashes/verifies against local cache or Next.js `/api/auth/login`, routes pending drivers to the Waiting screen and active users to their role shell.
- **Trip Lifecycle Actions**: Every transition button (`Accept`, `Decline`, `Mark Loading`, `Start Trip`, `Arriving`, `Complete POD`) updates Room atomically, appends a timeline event, toggles GPS tracking on `transit`, and triggers an asynchronous sync call.
- **POD 3-Step Flow**: Validates OTP locally and remotely (incrementing `otpAttempts` and locking at 5 failed tries), captures a JPEG via CameraX into app-private cache storage (`FileProvider`-safe, no external storage permission), captures non-empty touch strokes into an SVG path, and commits the POD record.
- **Admin Dispatch & Overrides**: Dispatch form validates all required fields, calculates Kerala corridor distance, generates a 6-digit OTP, creates the shipment, and marks the driver `on_trip`. Admin Detail actions (`Reassign`, `Cancel`, `OTP Override`) open confirmation/reason dialogs before mutating state and syncing.
- **Settings & Accessibility**: Toggling Language (`EN / മലയാളം`), Theme (`Light / Dark / System`), or Large Text persists immediately to DataStore and recomposes all screens seamlessly without losing navigation state.

### Security & Policy Safeguards

- **Secrets & Credential Handling**: `NEXTJS_API_URL`, `SUPABASE_URL`, and `SUPABASE_ANON_KEY` are declared as uncommented placeholders in `.env.example` and injected via `BuildConfig` from the AI Studio Secrets panel—never hardcoded in Kotlin source or logged in HTTP interceptors.
- **Input Validation & Parameterized Queries**: All Room queries use compile-time parameterized SQL, phone/PIN/OTP inputs are strictly validated, and delivery OTP verification enforces a 5-attempt lockout before requiring an audited Admin override.
- **Least-Privilege Play Policy Compliance**: Declares only `INTERNET`, `CAMERA`, `ACCESS_COARSE_LOCATION`, and `ACCESS_FINE_LOCATION` (requested cleanly at runtime with rationale dialogs); avoids prohibited broad storage permissions (`READ_MEDIA_IMAGES`) and unnecessary background location permissions.
