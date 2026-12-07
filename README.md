# SmartFleet (Vahan) — Enterprise Fleet Dispatch & Logistics

**SmartFleet** is an end-to-end fleet dispatch, driver management, and Proof-of-Delivery (POD) platform built with **Kotlin + Jetpack Compose** on Android and **Supabase Edge Functions + PostgreSQL** on the backend.

---

## Architecture

| Layer | Technology | Location |
| --- | --- | --- |
| **Android App** | Kotlin, Jetpack Compose (Material 3), Room DB, Retrofit, WorkManager OTA, FCM | [`android/`](android/) |
| **Backend API** | Supabase Edge Functions (Deno / TypeScript) | [`supabase/functions/api/`](supabase/functions/api/) |
| **Database** | PostgreSQL with Row-Level Security (RLS) & migrations | [`supabase/migrations/`](supabase/migrations/) |
| **Web Console** | React + Vite Dispatch Console | [`apps/console/`](apps/console/) |
| **OTA Releases** | GitHub Releases + [`version.json`](version.json) | [Releases](https://github.com/JishnuPG-tech/SmartFleeet/releases) |

---

## Key Features

- **Admin Dispatch & Fleet Control:** Assign loads, monitor live shipment milestones (`Assigned` → `Loading` → `In Transit` → `Arriving` → `Delivered`), manage driver approvals, and review issues/cancellations.
- **Driver Mobile Workflow:** Real-time job notifications via FCM, one-tap job acceptance, milestone updates, and 3-step Proof of Delivery (Delivery OTP, Cargo Photo, Signature).
- **Offline-First Room Sync:** Local Room database with automatic pruning of deleted drivers/shipments and delivery-state guards.
- **In-App OTA Updates:** Background APK download via `WorkManager` (`OtaDownloadWorker`) with SHA-256 verification and `PackageInstaller` session installation.

---

## Quick Start

### Android Build
```bash
cd android
./gradlew :app:assembleRelease
```

### Supabase Edge Function Deploy
```bash
npx supabase@latest functions deploy api --no-verify-jwt --remote=mmxpbgslpxjojylkppbq --yes
```
