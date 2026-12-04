# SmartFleet Production-Readiness Audit

**Commit Baseline:** `81aa0a5c552ee2a258c993c6bfe2d7f85fe6d187`  
**Audit Date:** 2026-12-04  

| ID | Severity | File & Line | User-Visible Effect | Root Cause | Fix & Verification |
|---|---|---|---|---|---|
| **AUD-01** | P0 | `supabase/functions/api/index.ts` (pre-`06657c7`) | Plaintext PINs stored in `pin_hash`; unauthenticated `/admin/drivers/*` routes. | Missing `bcrypt` on `pin_hash` and missing `requireAdmin()` JWT+role guard. | Fixed in `index.ts` (`pin_hash: passHash`, `requireAdmin()`); deployed to Supabase (`mmxpbgslpxjojylkppbq`). |
| **AUD-02** | P0 | `android/.../SmartFleetRepository.kt` | Duplicate driver registration silently succeeded locally; Admin APK didn't see new drivers. | `runCatching` swallowed `409 Conflict`; `pullRemoteUsers()` only used `anon` PostgREST instead of `edgeApi.getAllDrivers()`. | Fixed `registerDriver()` to throw on `!isSuccessful`; wired `getAllDrivers()` & `approveDriver()` to `SmartFleetEdgeApi`. |
| **AUD-03** | P0 | `backend/.env.example` | Live Supabase `service_role` JWT exposed in public repo. | Committed live secret in `.env.example`. | Replaced with placeholders (`a244622`). **Owner action required:** rotate key in Supabase Dashboard. |
| **AUD-04** | P0 | `backend/smartfleet.jks`, `android/app/build.gradle.kts` | Release APK signed with `debugConfig`; `isMinifyEnabled = false`; `targetSdk = 34`. | Debug signing assigned to `release` buildType; R8 disabled. | **Pending owner action:** provision production keystore in CI secrets, enable R8, target API 36 for Play. |
| **AUD-05** | P0 | `android/app/build.gradle.kts`, `SmartFleetNotificationManager.kt` | Push notifications only fire locally on the executing device; no remote FCM delivery when app is killed/backgrounded. | `firebase-bom` commented out; no `FirebaseMessagingService` or `device_tokens` table. | Implementing FCM client + `device_tokens` migration + Edge Function sender; requires owner `google-services.json` + Firebase service account. |
| **AUD-06** | P1 | `android/.../MainActivity.kt`, `AndroidManifest.xml` | `allowBackup="true"`, no `network_security_config.xml`, crash handler swallowed default handler. | Missing manifest hardening and missing `priorHandler?.uncaughtException()`. | Fixed in `a244622` (`allowBackup="false"`, `network_security_config.xml`, `priorHandler` delegation). |
| **AUD-07** | P1 | `android/.../SmartFleetDatabase.kt`, `build.gradle.kts` | `exportSchema = false` with empty Room migrations. | No `room.schemaLocation` configured. | Enabled `exportSchema = true` and `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` (`81aa0a5`). |
