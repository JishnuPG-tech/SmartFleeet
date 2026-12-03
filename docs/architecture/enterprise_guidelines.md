# SmartFleet (Vahan) — Enterprise Architecture & Production Guidelines

This document defines the 10/10 enterprise engineering standards for the **SmartFleet Android APK**, **Supabase Edge Function API**, and **PostgreSQL / Room Database**.

---

## 1. Android APK Standards (Kotlin + Jetpack Compose + Room)
1. **Single Source of Truth (SSOT) & Offline-First:**
   - Room DB acts as the local SSOT (`Network ⇄ Repository ⇄ Room ⇄ Flow ⇄ ViewModel ⇄ Compose UI`).
   - UI collects state via `collectAsStateWithLifecycle()`.
   - Every mutation (registration, approval, dispatch, POD) must validate against the server first or queue deterministically with server-assigned UUIDs.
2. **Fail-Fast Error Handling:**
   - Never swallow HTTP `4xx`/`5xx` responses in `runCatching` without surfacing the error to the user.
   - Parse structured JSON error payloads (`409 Conflict`, `401 Unauthorized`, `400 Bad Request`) and display clear bilingual (English/Malayalam) messages.
3. **Security & Hardening:**
   - Never store plaintext PINs or passwords in local preferences or remote tables; use bcrypt/Argon2 on the server and SHA-256 salted hashes locally.
   - Enforce `Authorization: Bearer <jwt>` on all admin/driver protected endpoints.
   - Redact `Authorization` and `apikey` headers in `HttpLoggingInterceptor`.
   - Enable R8/ProGuard obfuscation (`isMinifyEnabled = true`) for final production builds.
4. **Instant Driver ↔ Admin Sync:**
   - Admin and Driver clients must synchronize state immediately via Edge API + real-time/lifecycle-aware refresh on foregrounding and action completion.

---

## 2. Backend & Edge Function Standards (Supabase Deno Edge)
1. **Zero Plaintext Secrets:**
   - Store only bcrypt hashes (`password_hash`, `pin_hash: passHash`).
   - Require `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, and `JWT_SECRET` from environment secrets.
2. **Strict Input Validation & Duplicate Prevention:**
   - Normalize phone numbers (10-digit) and uppercase vehicle plates / license numbers.
   - Check uniqueness on `phone`, `vehicle_plate`, and `license_no` before insert, returning `409 Conflict`.
3. **Role-Based Access Control (RBAC):**
   - Enforce `requireAdmin()` (validates JWT signature, expiration, and `role in ['super_admin', 'dispatcher', 'admin']`) on all `/admin/*` endpoints.

---

## 3. Database Standards (PostgreSQL + Supabase RLS)
1. **Referential & Uniqueness Integrity:**
   - `drivers.user_id` references `users.id` with `ON DELETE CASCADE`.
   - Enforce `UNIQUE` constraints on `users(phone)` and `drivers(phone)`.
2. **Row-Level Security (RLS):**
   - Enable RLS on all tables; restrict `anon` key access so unauthenticated clients cannot read or mutate arbitrary driver/shipment records.
3. **Realtime Publication:**
   - Enable Supabase Realtime on `drivers`, `shipments`, and `users` for instant multi-device state propagation.

---

## 4. End-to-End Testing & Release Checklist
- [x] Duplicate phone / vehicle plate / license registration returns `409 Conflict` and surfaces in Android UI.
- [x] Unauthenticated `/admin/drivers/*` requests return `401 Unauthorized`.
- [x] Admin APK fetches pending drivers from `/admin/drivers/pending` and approves/rejects via authenticated Edge API.
- [ ] Release APK built (`./gradlew assembleRelease`) and verified on physical device + emulator.
