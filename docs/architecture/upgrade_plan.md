# SmartFleet (Vahan) — Unified Enterprise Upgrade & Production-Readiness Plan

**Version:** 2.0 (Consolidated)  
**Review Date:** 2026-12-04  
**Repository:** `https://github.com/JishnuPG-tech/SmartFleeet`  
**Governing Skill:** [SKILL.md](../../.agents/skills/smartfleet-enterprise/SKILL.md)  
**Status:** Release blocked pending P0 containment, canonical architecture sign-off, and evidence-based verification.

---

## 1. Executive Decision & Shipped APK Baseline
**Do not distribute the current build as a production fleet-management system until all P0 items are closed and Release Gates A–D pass.**

### Shipped APK Baseline (Inspected Locally)
- **Package ID:** `com.aistudio.smartfleet.vhnklx` (`namespace = "com.example"`)
- **Version:** `versionCode = 24`, `versionName = "1.0.23"`, `minSdk = 24`, `targetSdk = 34`
- **Signing:** Signed with Android Debug certificate (`debugConfig`)
- **Checksums:** Checked-in APK SHA-256 (`B89DE80E2D4205909C18DF2EE850E647224745F6CCDA9EBB287B45BBB5D104A4`) vs `version.json` mismatch — must be generated from CI on the exact release artifact.
- **Permissions:** Requests `REQUEST_INSTALL_PACKAGES`, `ACCESS_FINE_LOCATION`, `CAMERA`, `POST_NOTIFICATIONS`.

---

## 2. Repository Inventory & ADR-001 Architecture Decision
| Area | Observed Responsibility | Decision / Target State |
|---|---|---|
| `android/` | Kotlin + Jetpack Compose, Room, Retrofit, GPS, notifications, OTA | **Canonical Android APK** |
| `apps/console/` | Vite/React dispatch & owner console | **Canonical Web Console** |
| `mobile/` | Expo/React Native prototype with local demo state & success-shaped fallbacks | **Retire / Archive as prototype** |
| `web/` | Vite React interactive simulator | **Retire / Archive as demo** |
| `backend/app/` | FastAPI + SQLAlchemy API | **Select or retire via ADR-001** |
| `backend/server.js`, `backend/src/` | Node/Express API with memory fallback | **Select or retire via ADR-001** |
| `supabase/functions/api/index.ts` | Deno Edge Function using Supabase service role | **Recommended canonical API only if hardened & unified** |
| `supabase/schema.sql`, `backend/supabase_*.sql` | Overlapping SQL schemas & seed data | **Consolidate into one migration history** |
| Root & `backend/app/uploads/apks/`, `backend/smartfleet.jks` | Tracked APKs & private keystore | **Remove from Git; rotate keystore** |

---

## 3. Consolidated Findings & Remediation Matrix

### P0 — Critical / Release Blockers
| ID | Area | Flaw Found | Remediation & Acceptance Criteria |
|---|---|---|---|
| **F-01 / SF-03** | Secrets & Supply Chain | `backend/.env.example` contains a Supabase `service_role` JWT; `android/.env.example` had live anon key. | Rotate exposed keys immediately in Supabase; replace `.env.example` with placeholders; enable GitHub secret scanning + Gitleaks. |
| **F-02 / SF-03** | Signing Keystore | `backend/smartfleet.jks` committed to public Git. | Verify what it signs; rotate/reset upload key; remove from Git; store replacement in protected CI secrets. |
| **F-03** | Node API Authz | `backend/server.js` mounts `shipments.js`, `drivers.js`, `hubs.js`, `/api/audit-logs` without mandatory auth middleware. | Disable/block public Node API or enforce JWT + RBAC + ownership checks on every route; negative tests must return `401`/`403`. |
| **F-04** | FastAPI Auth Defaults | Hard-coded fallback JWT secret in `config.py`; default admin credentials, universal PINs, fuzzy phone lookup, and debug OTP in `auth.py`. | Fail startup without strong env secrets; remove universal PINs and debug OTPs; normalize exact phone identity. |
| **F-05** | Fixed OTP & Unprotected POD | `pod.py` accepts fixed OTPs (`5824`, `1234`) without auth; `shipments.js` exposes POD without auth/OTP validation. | Generate CSPRNG per-shipment OTPs server-side; hash + expire + rate-limit (max 5 attempts); enforce transactional state machine. |
| **F-06** | Unprotected Updater | `updater.py` `POST /app/publish-update` has no visible admin auth. | Disable public publishing; move to restricted CI release pipeline with artifact signature & provenance checks. |
| **F-07 / SF-04** | Unverified OTA | `OtaUpdateManager.kt` downloads APKs across redirects without SHA-256 or signer certificate verification. | Prefer Managed Google Play / MDM (`RestrictionsManager` + `app_restrictions.xml`); if private OTA is kept, verify HTTPS, host allowlist, SHA-256, and signer fingerprint. |
| **F-08** | Telemetry & Trips Authz | `telemetry.py` and `trips.py` lack visible actor/assignment checks. | Require verified JWT + active trip assignment or admin role; validate lat/lng, speed, and timestamp freshness. |
| **F-09** | Fail-Open Client | `mobile/src/services/api.ts` returns fake trips, hard-coded OTP acceptance, and `true` on POD failure. | Remove all success-shaped fallbacks; surface typed errors or durable pending-sync state; retire `mobile/` from production. |
| **F-10 / SF-01** | Plaintext PINs & Seeds | `SmartFleetRepository.kt` saved entered password into `pinHash`; `SmartFleetDatabase.kt` & `schema.sql` seed demo credentials. | Remove all plaintext passwords & demo seeds from production; use `CredentialHasher` (`PBKDF2WithHmacSHA256` + `MessageDigest.isEqual`) & `AndroidKeyStore` (`AES/GCM/NoPadding`). |
| **SF-02** | Discarded JWTs | `SmartFleetViewModel.login()` discarded `accessToken` and sent `SUPABASE_ANON_KEY` as Bearer. | Persist encrypted JWTs in `KeystoreSessionVault`; attach via `AuthHeaderInterceptor`; invalidate session on `401`. |
| **SF-05** | WebView Injection | `SmartFleetMapView` interpolated domain strings into a JS-enabled WebView. | Replace with native Jetpack Compose Canvas/vector map (`CorridorTelemetryMap`) with validated external Google Maps handoff. |
| **F-12** | Schema & RLS | Competing SQL schemas; broad `USING (true)` policies; direct PostgREST calls from Android. | Consolidate to one migration history; enable RLS per command/role/tenant; test with `anon`, `Driver A`, `Driver B`, `Dispatcher`, `Admin`. |

### P1 / P2 — High & Medium Reliability, Build & UX
| ID | Area | Flaw Found | Remediation & Acceptance Criteria |
|---|---|---|---|
| **F-11** | Memory Fallback | `backend/src/store.js` silently falls back to `memoryStore` on DB failure. | Fail closed in production; return retryable structured errors. |
| **F-13** | Broad CORS | Wildcard/reflected CORS with credentials in FastAPI/Node/Edge. | Enumerate exact production/staging origins per request. |
| **F-14** | Public Uploads | `/uploads` mounted publicly; unvalidated POD uploads. | Move POD to private bucket with expiring signed URLs, size/MIME/signature checks, and no inline untrusted SVG. |
| **F-15 / SF-10** | Release Build & Play Target | `debugConfig` on release, `isMinifyEnabled = false`, `lint.abortOnError = false`, `targetSdk = 34`. | Use protected release keystore, enable R8 (`isMinifyEnabled = true`, `isShrinkResources = true`), enforce release lint, target API 36+ for Play (required Aug 31, 2026). |
| **F-16 / SF-08,09** | Permissions & Crash Hygiene | Cold-launch permission prompts; `UncaughtExceptionHandler` swallows default handler. | Request permissions just-in-time with rationale; check `ContextCompat.checkSelfPermission()`; delegate uncaught exceptions cleanly. |
| **F-17 / SF-12** | Room Migrations & Outbox | Empty Room migrations (`version = 4`, `exportSchema = false`); no durable outbox. | Enable `exportSchema = true`, write tested migrations, and add `SyncOutboxEntity` for offline mutations. |
| **SF-06,07** | Backup & TLS | `android:allowBackup="true"`; no `network_security_config.xml`. | Set `allowBackup="false"`, tighten `backup_rules.xml`, and enforce `cleartextTrafficPermitted="false"` + system CAs. |
| **SF-11,13,14** | Error Swallowing & Coupling | Silent `runCatching` blocks; loose UI validation; God `ViewModel`. | Seal `ApiResult<T>`, add `DomainValidators` & `ShipmentStateMachine`, and abstract `FleetRemoteDataSource` (enabling zero-UI-change Firebase migration). |
| **F-18..F-23** | Tests, Seeding, Drift & Artifacts | Smoke tests only; startup seeding; preview URLs; 360 MB repo with tracked APKs. | Build CI + authz matrix tests; remove startup seeding; use env-configured prod URLs; move APKs to GitHub Releases. |

---

## 4. Phased Implementation Roadmap
1. **Phase 0 — Containment & Incident Review (P0):** Rotate exposed Supabase keys & `smartfleet.jks`; disable unauthenticated routes/updater; freeze debug-signed APK distribution.
2. **Phase 1 — Canonical Baseline & ADR-001 (P0/P1):** Sign off on `android/` + `apps/console/` + one canonical API + one PostgreSQL schema + distribution channel.
3. **Phase 2 — Security Foundation & Data Model (P0/P1):** Enforce JWT/RBAC/RLS, CSPRNG OTPs, private POD storage, fail-fast config, and consolidated migrations.
4. **Phase 3 — Business Workflows & Offline Sync (P1):** Prove Registration → Approval → Dispatch → Tracking → OTP/POD → Earnings end-to-end with `SyncOutboxEntity` & idempotency.
5. **Phase 4 — Android Architecture, Accessibility & Reliability (P1/P2):** Clean MVVM + `FleetRemoteDataSource`, `KeystoreSessionVault`, Room migrations, JIT permissions, WCAG 2.2 AA / Malayalam UX.
6. **Phase 5 — CI, Supply Chain & Release (P1):** Clean CI builds, R8, lint gates, API 36 target, protected signing, SBOM, and immutable release artifacts.
7. **Phase 6 — Production Operations & Pilot (P1/P2):** Staging/prod isolation, redacted observability, backup/restore drills, load tests, and field pilot.

---

## 5. Release Gates & Sign-Off Record
A release is **blocked** unless all 4 gates pass:
- **Gate A (Security Containment):** Exposed secrets rotated; keystore repaired; no default/hardcoded creds or OTP bypasses; RLS & API auth matrix passing.
- **Gate B (Functional Correctness):** Dispatch/status/POD/earnings E2E passing; offline outbox & conflict resolution proven; zero success-shaped fallbacks.
- **Gate C (Android & Release Integrity):** Target SDK compliant; production signing (never `debugConfig`); R8/lint/device tests pass; exact APK SHA-256 & signer recorded.
- **Gate D (Operations & Privacy):** Monitoring, backups/restore, rollback, privacy notice/retention (DPDP), and owner sign-off complete.
