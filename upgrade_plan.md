# SmartFleet Enterprise Upgrade Plan

Version: 1.0  
Review date: 2026-12-04  
Repository: https://github.com/JishnuPG-tech/SmartFleeet  
Branch for this documentation: `docs/enterprise-hardening-2026-12-04`  
Status: Release blocked pending P0 containment and evidence-based verification.

## 1. Executive decision

Do not distribute the current build as a production fleet-management system until the P0 items in this plan are closed and the release gates pass.

The static source review found high-risk security and data-integrity defects in multiple code paths. The most urgent findings are:

1. A service-role Supabase credential appears in the tracked `backend/.env.example`. Treat it as a compromised privileged credential and rotate it immediately.
2. A signing-keystore file, `backend/smartfleet.jks`, is committed to the public repository. Determine whether it matches any released APK certificate. Treat it as compromised until proven otherwise.
3. Multiple Node, FastAPI, and Supabase Edge API routes allow sensitive reads or mutations without sufficient authentication and authorization.
4. Default credentials and universal PIN/OTP bypasses exist in the FastAPI and client implementations.
5. The FastAPI updater accepts release publication without visible authentication or role enforcement. The Android custom updater does not enforce the advertised checksum/signature checks before install.
6. The React Native API client treats some network failures as successful OTP verification and POD submission. That can falsely show delivery completion.
7. The project has three overlapping backend choices, multiple inconsistent SQL schemas, and three mobile/web client implementations. Their fields, state models, authentication behaviors, endpoints, and fallback logic differ.
8. The native Android release configuration uses a debug signing configuration, disables R8 shrinking, disables release lint failures, and targets API 34. Google Play's target API policy as checked on 2026-12-04 requires API 36 for new apps and updates from 2026-08-31, with specified exceptions.
9. Current test files are not sufficient to prove the critical workflows secure. The Node API tests actually expect several privileged operations to work without a token.

This is a source-based review, not a penetration-test certificate. I could inspect the GitHub repository tree and source. The attempted local clone could not complete because the runtime could not resolve GitHub's host. I have not run Gradle, the backend test suites, an Android device/emulator, live endpoint tests, SAST/DAST, or a production deployment. Findings below are therefore labeled as source-confirmed where directly visible and as verification tasks where runtime proof is needed.

## 2. Scope and approach

This plan covers the supported Android APK, driver/admin workflows, backend contracts, database/RLS, authentication, POD, location/telemetry, OTA, web console, CI/release automation, operational security, privacy, accessibility, and performance.

Review method:
- Inspected the complete recursive GitHub tree for `main` and sampled the relevant Android, Node, FastAPI, Supabase Edge Function, SQL, React Native, web-console, and documentation files.
- Followed high-risk paths from UI/client through API handlers and persistence behavior where source was available.
- Cross-referenced recommendations with official Android, OWASP, Supabase, GitHub, NIST, and Indian DPDP information.
- Did not probe deployed systems or use any disclosed credential.
- Did not claim the planned changes are implemented. This document records remediation work to perform.

## 3. Repository inventory and architecture problem

The inspected tree contained 408 entries, including 294 files, with roughly 360.7 MB of tracked file content in the current tree. This excludes Git history and runtime storage.

| Area | Purpose seen in source | Decision needed |
|---|---|---|
| `android/` | Kotlin + Compose, Room, Retrofit, GPS, notifications, OTA | Recommended canonical Android APK |
| `mobile/` | React Native / Expo app, separate store and API client | Confirm support or archive as prototype |
| `apps/console/` | Vite/React dispatch and owner console | Retain as the single supported web console if required |
| `web/` | Another web UI, mock data/store and different domain types | Confirm role; archive if replaced |
| `backend/app/` | FastAPI, SQLAlchemy, SQLite/Postgres URLs, JWT, trips/POD/telemetry/updater | Select or retire through architecture decision |
| `backend/server.js`, `backend/src/` | Node/Express routes and custom storage/auth | Select or retire through architecture decision |
| `supabase/functions/api/index.ts` | Custom Edge Function API using service-role access | Recommended only if rebuilt and made the one canonical API |
| `supabase/schema.sql` and backend SQL files | Different table/column/status designs and seed records | Consolidate to one migration history |
| Root and backend APK files | Multiple historical/release APKs in source tree | Remove generated artifacts from source and use release artifacts |
| `backend/smartfleet.jks` | Tracked signing-keystore artifact | Treat as compromised until key/certificate analysis |

### Required architecture decision

Before broad implementation, write an Architecture Decision Record (ADR) answering: which exact Android app is supported, which API is authoritative, which schema is authoritative, where POD files live, what is the distribution channel, and who owns signing keys.

Default proposal:
- Native Kotlin + Jetpack Compose app as the supported driver Android app.
- One web dispatch console, if the business needs it.
- One canonical authenticated API and one migration-controlled PostgreSQL schema.
- PostgreSQL RLS for row-level enforcement, private object storage for POD, and durable operational audit events.
- A single secure identity/session system. Prefer a managed identity provider rather than the repository's custom parallel JWT implementations.
- Room for local cache and durable offline outbox, not an alternate authority for dispatch or delivery completion.

The present integration makes Supabase Auth + secured Edge Functions + PostgreSQL RLS + private Storage a reasonable default to evaluate. It is not automatically approved: test that it can implement all workflows and operational requirements. If the team selects FastAPI or Node instead, document the reason and migrate all clients consistently. Do not keep three APIs authoritative.

## 4. Severity definitions

- **P0 Critical / release blocker:** exposed privileged secret, authentication bypass, unauthenticated high-impact mutation, forged delivery, untrusted release publication, or cross-user data disclosure. Contain first.
- **P1 High:** correctness or security weakness likely to cause business loss, inconsistent data, major privacy exposure, or unrecoverable release failure.
- **P2 Medium:** reliability, maintainability, performance, accessibility, or monitoring gap requiring resolution before stable rollout or with a documented exception.
- **P3 Improvement:** desirable improvement that is not necessary to the first safe production release.

A vulnerability closes only after the fix is deployed to the intended environment and a regression test proves both the allowed case and the forbidden case.

## 5. Findings register

### F-01. Privileged service-role credential in tracked configuration
Severity: P0  
Evidence: `backend/.env.example` contains a JWT-shaped value that decodes to a Supabase `service_role` claim under `SUPABASE_KEY`. The value is intentionally not reproduced here. The file is publicly readable.  
Impact: Potential database/storage access beyond intended RLS restrictions, data extraction or tampering, depending on the credential's validity, project state, grants, and current secret configuration.  
Remediation:
1. Revoke/rotate the exposed service-role key through the authorized Supabase project owner immediately. Do not wait for a code change.
2. Rotate any dependent deployment secrets. Review Supabase/auth/database/storage logs and investigate access from the time the key was first exposed.
3. Replace the example with placeholders only, and ensure runtime secrets are configured in server-side secret storage.
4. Search all current files, branches, tags, commits, releases, logs, workflow artifacts, and deployments for the credential or related secrets.
5. Configure secret scanning and push protection. Decide on Git history cleanup after rotation, following GitHub guidance and coordinating forks/clones.
6. Add an automated regression check ensuring the Android and browser bundles do not contain service-role or signing material.
Acceptance: Old key no longer authenticates; production and staging use different new secrets; repository examples contain no live credential; search and logs reviewed; secret scanning blocks a fake canary commit.

### F-02. Signing keystore committed publicly
Severity: P0  
Evidence: `backend/smartfleet.jks` appears in the repository tree. Multiple APK release files are tracked. The actual signer relationship must be established by checking the APK certificate against the keystore certificate, without exporting or publishing private-key material.  
Impact: If the key signs production updates, an attacker who obtains it may produce an APK that appears to be a legitimate update. Key exposure can also compromise release provenance.  
Remediation:
1. Identify whether this keystore is the debug key, upload key, or direct-distribution signing key.
2. Compare only public signing-certificate fingerprints of the keystore and every distributed APK. Keep passwords/key material in protected CI secrets.
3. If it is an upload key for Play App Signing, follow Google's upload-key reset process. If direct-distribution signing is used, assess whether a signer change will block updates and prepare an app migration plan.
4. Generate/store replacement key material under controlled ownership. Never place a replacement key in Git.
5. Remove the private keystore from the current tree. Rotate first. Perform history cleanup only with a coordinated plan.
Acceptance: Only the authorized signing path can release builds; production release is not signed with Android debug credentials; old private key is disabled where platform allows; signer identity and continuity are documented.

### F-03. Node API routes lack authentication and authorization
Severity: P0  
Evidence: `backend/server.js` mounts `backend/src/routes/shipments.js`, `drivers.js`, and `hubs.js` without a visible global auth middleware. The route files show unauthenticated shipment listing/detail, dispatch, status mutation, telemetry, POD, driver listing/detail, hub create/update/delete. `/api/audit-logs` also has no visible auth guard. Some handlers accept `req.user` only if present, rather than requiring it.  
Impact: Unauthorized callers may read PII, assign shipments, alter operational status, forge location points, create/modify hubs, submit POD, or read audit logs. This maps to OWASP API risks for broken authentication, object-level authorization, function-level authorization, and security misconfiguration.  
Remediation:
- Disable the public Node API or block high-risk routes at the gateway until protected.
- Add mandatory auth middleware to every protected route and role-specific authorization per handler.
- Derive actor/tenant from verified token claims, then check record ownership and active assignment.
- Require privileged role plus step-up confirmation for admin overrides, release publishing, user management, and audit access.
- Return 401 for missing/invalid sessions, 403 for wrong role, and 404 or a consistent non-enumerating response when an object is outside the caller's scope.
- Rework `backend/test_api.js` to verify anonymous callers receive 401/403. Keep separately scoped public endpoints only where explicitly required.
Acceptance: unauthenticated/underprivileged test cases fail closed for every protected route; Driver A cannot read or mutate Driver B's trip; only authorized dispatcher/admin can dispatch/reassign; audit data remains private.

### F-04. FastAPI authentication defaults and universal credential bypasses
Severity: P0  
Evidence: `backend/app/core/config.py` has a hard-coded fallback JWT secret. `backend/app/api/v1/auth.py` defaults the administrator username and password if environment values are missing, accepts several universal driver PIN/password values, and contains fuzzy phone lookup. `/driver-otp-request` returns an OTP debug value in its response. The registration flow creates an active account path without a consistent approval gate.  
Impact: Known or guessed credentials can grant unauthorized driver/admin access. Weak phone matching can select the wrong account. Returning OTP in the API response defeats OTP delivery as proof of control of a phone. Default secret enables token forgery if deployed without configuration.  
Remediation:
- Fail application startup in production unless strong non-default JWT/admin identity configuration is present.
- Remove universal PIN/password paths. Do not migrate demo credentials into production.
- Remove debug OTP fields. Send OTP only through a trusted provider and store a hashed, expiring, attempt-limited challenge server-side.
- Replace fuzzy phone matching with normalized exact identity mapping plus uniqueness constraints.
- Enforce inactive/suspended/pending states in every login and token refresh path.
- Require approval according to business policy, and prevent an unapproved driver from receiving an operational session.
- Use one tested auth design across all APIs, not parallel ad hoc JWT handling.
Acceptance: every default/bypass credential test fails; missing secrets prevent production startup; OTP never appears in the API response/logs; duplicate/ambiguous phone identity is rejected.

### F-05. Delivery OTP uses fixed values and POD endpoints are unprotected
Severity: P0  
Evidence: `backend/app/api/v1/pod.py` accepts fixed values such as `5824` and `1234` for OTP verification and POD completion. The visible verify, complete, and get-POD handlers do not require an authenticated assigned driver or authorized dispatcher. `backend/src/routes/shipments.js` exposes POD without a visible auth guard or OTP-validation rule in the route.  
Impact: A person with network access may mark shipments delivered, attach arbitrary evidence, or obtain POD details. The driver could receive credit for cargo that was never delivered.  
Remediation:
- Generate cryptographically random per-shipment OTPs only on the server. Never store them in general client-visible shipment DTOs, seed files, logs, or static constants.
- Send OTP using an approved delivery channel. Store a keyed/strong hash, expiry, attempt count, cooldown and verified timestamp; rate-limit by shipment and recipient/channel.
- Enforce state machine, assigned driver, shipment status, role, ownership, and OTP verification inside a single transaction.
- Require photo/signature evidence as policy dictates. Validate uploads and store them privately.
- Make delivery/POD idempotent. Reject cross-shipment replay, already-delivered records, duplicate PODs, expired OTPs, and client-side override attempts.
- Admin override requires a privileged role, reason, additional confirmation, and durable audit event.
Acceptance: every fixed OTP is rejected; a valid OTP for another shipment is rejected; anonymous/non-assigned driver requests fail; duplicate completion cannot double-count a trip; only server-confirmed result changes UI to delivered.

### F-06. Release publishing endpoint can accept arbitrary builds without visible authorization
Severity: P0  
Evidence: `backend/app/api/v1/updater.py` exposes `POST /app/publish-update` with file upload or external URL inputs and no visible `Depends(get_current_user)` or admin guard. It modifies the active version/update metadata.  
Impact: An unauthenticated caller could potentially publish or point clients at a malicious APK.  
Remediation:
- Disable public publishing immediately, or protect it with authenticated release-manager authorization before further use.
- Move release publishing to a restricted CI/release process, not a general API.
- Verify artifact signature/certificate, package name/application ID, versionCode monotonicity, minimum supported version, content type, size limits, checksum, provenance, and signer identity before publication.
- Allow only approved release artifact storage locations and immutable identifiers. Reject arbitrary remote URL input or enforce strict host and artifact verification.
- Add dual approval or equivalent human review for production and mandatory updates.
- Keep a rollback/kill switch that prevents a bad release from spreading.
Acceptance: anonymous and non-release-manager publication attempts fail; release cannot point to arbitrary unapproved hosts; deployed APK matches an approved CI artifact and signer; version rollbacks require a documented emergency path.

### F-07. OTA updater fails to verify the downloaded APK
Severity: P0  
Evidence: `android/app/src/main/java/com/example/ota/OtaUpdateManager.kt` downloads the URL received from remote metadata, follows redirects, writes the APK, and launches the installation intent. The visible download path does not validate the final URL host/scheme, cap total bytes, enforce a signed manifest, verify the expected SHA-256, or compare the APK signer certificate before install. It can reuse a cached APK based mainly on file size. The release notes mention SHA-256 validation, but the inspected code does not implement it.  
Impact: A compromised metadata endpoint, redirect, file host, or existing local artifact may supply a malicious or stale APK.  
Remediation:
- Prefer managed Google Play/enterprise MDM. If a custom updater is required, treat it as a security-critical subsystem with a separate threat model and explicit release owner.
- Require HTTPS on every hop and enforce a host allowlist after redirects.
- Download to a temporary file, stream under a strict size cap, check response status and content type, calculate SHA-256 and compare with a separately trusted signed manifest.
- Verify Android package name, versionCode, and signing certificate fingerprint. A checksum delivered from the same compromised mutable source is not sufficient by itself.
- Reject downgrade/rollback except through a signed emergency policy. Do not install a cached package unless its signature and current signed metadata pass again.
- Test bad certificate, wrong checksum, oversized file, truncated response, HTML response, redirected host, stale APK and interrupted download.
Acceptance: all invalid/tampered artifacts are rejected before installation; successful update is the expected package signed by the approved signer; rollback is controlled and auditable.

### F-08. Telemetry and trip APIs lack visible actor/assignment checks
Severity: P0  
Evidence: `backend/app/api/v1/telemetry.py` updates a truck's current location and logs telemetry from request fields without visible auth dependency. `backend/app/api/v1/trips.py` shows list/create/status/fail handlers without visible auth dependency in the inspected source excerpt.  
Impact: Forged coordinates, speed, trip progress, trip creation, trip status, and resource assignments can mislead dispatch, audit or safety decisions.  
Remediation:
- Require verified device/user identity. Require that the caller is assigned to the active trip or holds the permitted admin role.
- Verify each trip and truck relationship server-side, not from request body alone.
- Validate lat/lng, timestamp freshness, speed, accuracy, heading and maximum batch size. Reject stale/future/out-of-range telemetry.
- Derive distance/progress server-side with route-aware smoothing. Do not let client-selected trip IDs update unrelated truck rows.
- Apply rate limits and batch limits; retain telemetry according to defined privacy policy.
Acceptance: fabricated cross-trip and anonymous telemetry fails; invalid coordinates/speeds and excessive batches fail; stale position is labelled stale; only authorized users can query trip history.

### F-09. React Native client reports success when network calls fail
Severity: P0  
Evidence: `mobile/src/services/api.ts` returns a fabricated trip when `getDriverTrips` fails, accepts a hard-coded OTP fallback when verification fails, and returns `true` from `submitPOD` on fetch exceptions.  
Impact: UI may show a fake active job or falsely confirm delivery when server verification/POD write never occurred.  
Remediation:
- Remove success-shaped fallback values. Return typed errors or explicit pending-sync state.
- A delivery can only become confirmed when authoritative backend state confirms it. If offline POD capture is required, store it as a clearly pending, encrypted, durable queue entry and require server validation before final completion.
- Keep demo fixtures behind a build flavor and never package them in production navigation.
- Either migrate this app to the canonical API with full security tests or formally retire it.
Acceptance: disconnecting the device cannot produce a confirmed delivery; API failure shows an honest error/pending state; demo data never appears in a production build.

### F-10. Client/server PIN handling and seeded identities are unsafe
Severity: P0  
Evidence: `mobile/src/services/store.ts` contains seeded users/PINs and keeps `User.pin` as plaintext client state. `android/app/src/main/java/com/example/data/local/Entities.kt` has a constant-salt SHA-256 PIN helper and a local entity field called `pinHash`. `SmartFleetDatabase.kt` seeds demo identities with a value that is not a real password hash. `SmartFleetRepository.kt` maps a successful login response into a Room `UserEntity` whose `pinHash` is assigned the entered password string. `supabase/schema.sql` includes demo rows with PIN-like values stored directly in `pin_hash`. `backend/src/store.js` has in-memory demo identities and direct secret matching.
Impact: A local database or bundle inspection can expose credential material. Demo accounts may become production access. Offline auth can grant local identity without a server session.
Remediation:
- Delete production-seeded identities and clear demo credentials from production datasets. Rotate known credentials.
- Do not save the entered password/PIN in the local user entity. Store a minimal user profile and session token only. Use a platform-secure token store backed by Android Keystore.
- Do not treat a local hash as server authentication. Use server-side password/PIN hashing and secure authentication. A fast hash with a static salt is not a password-hashing scheme.
- Keep fixture data in test-only fixtures and a debug-only build flavor.
Acceptance: extracted APK/database contains no reusable password/PIN or real demo identity; offline login cannot grant privileged authority; server rejects old demo credentials.

### F-11. Data access silently falls back to volatile memory
Severity: P1  
Evidence: `backend/src/store.js` can fall back to `memoryStore` when Supabase operations fail. Several operations update fallback memory and suppress database errors. The health response reports an embedded fallback mode.  
Impact: A successful-looking operation may vanish on restart or diverge from the authoritative database. Some reads can return stale demonstration records after a real database outage.  
Remediation:
- Separate development/test in-memory stores from production adapters by configuration and build/deployment mode.
- Fail closed when the production database is unavailable. Return a retryable structured error, preserve operation idempotency, and alert operators.
- Treat partially successful multi-record writes as a transaction failure or compensate deterministically.
- Add readiness checks and tests for DB outage, partial failure, timeouts, retries and restart.
Acceptance: production cannot start in memory mode; database outage never reports a durable success; all mutations are transactionally consistent.

### F-12. Supabase schema/RLS policies do not provide verified tenant/user isolation
Severity: P0 until verified  
Evidence: `backend/supabase_schema.sql` and `supabase/schema.sql` define different entities and columns. The backend schema contains policies described as “Service role full access” with broad `USING (true)` clauses. The client schema seeds PIN-like plaintext values and does not show a complete per-role policy set in the inspected file. `android/app/src/main/java/com/example/data/remote/SmartFleetApi.kt` directly queries users and shipments and mutates several tables with REST calls. `supabase/functions/api/index.ts` uses service-role access.
Impact: Correctness depends on which schema is installed and the exact role policies/grants. A bad policy may expose all users or shipments. The service role bypasses RLS, so application authorization must remain enforced server-side.
Remediation:
- Choose one schema and migration history; produce a clean staging database from scratch and migrate real data with rollback.
- Enable RLS for every table exposed through Supabase APIs. Write explicit policies for each command, role and tenant/assigned driver.
- Test with anon, Driver A, Driver B, dispatcher, owner, and server-service contexts. Include insert/update/delete and column-level access.
- Restrict grants and return explicit selected columns, not `select=*`.
- Remove plaintext seed credentials and make demo seeding local/test-only.
- Use transactions for paired user/driver rows and shipment/truck/driver assignment.
Acceptance: RLS tests prove no cross-company, cross-driver, unauthorized column, or anonymous access. Fresh migration is repeatable and matches Android/API contracts.

### F-13. CORS and API security defaults are too broad
Severity: P1  
Evidence: `backend/app/main.py` sets wildcard CORS origins, methods, and headers while enabling credentials. `backend/server.js` reflects any origin and enables credentials; the fallback responds with wildcard CORS. `supabase/functions/api/index.ts` accepts all `.vercel.app` subdomains by suffix and calculates static CORS headers before receiving the request.  
Impact: Browser-origin trust is broader than necessary and behavior may vary between deployment modes. CORS is not authentication, and broad CORS does not prevent non-browser requests.  
Remediation:
- Enumerate the exact production and staging origins. Compare normalized origin host/scheme/port, do not wildcard all hosting subdomains.
- Compute response CORS headers per request after exact allowlist validation.
- Keep API authentication/authorization independent of CORS.
- Use HTTPS at the proxy, correct trusted-proxy configuration and IP rate limits. Do not trust arbitrary `X-Forwarded-For` values.
- Configure appropriate security headers at the correct HTTP surface; do not assume web headers secure a mobile API.
Acceptance: valid origins function; untrusted origins are rejected; credentialed CORS is not wildcarded; auth remains effective from direct clients.

### F-14. Public uploads and unvalidated file content
Severity: P1  
Evidence: `backend/app/main.py` mounts the whole upload directory publicly at `/uploads`. POD handlers accept uploaded photo and signature content. The inspected path does not establish a complete size, MIME, content-signature, ownership, private-storage, or SVG-sanitization policy.  
Impact: Photos, signatures, recipient data or APK assets may be exposed. Oversized files may exhaust storage. Untrusted SVG rendered inline can introduce active content in a web context.  
Remediation:
- Put POD evidence in a private storage bucket with object-level policies and expiring signed URLs.
- Restrict uploads by byte size, accepted formats and file signature; generate names server-side; enforce per-user quotas; strip metadata when appropriate; scan content where suitable.
- Store signatures in a safe raster or sanitized representation rather than serving raw user SVG inline.
- Separate public release artifacts from private POD content. Test access via anonymous and unrelated authenticated requests.
Acceptance: no private POD object is public by default; invalid/oversized uploads are rejected; an unauthorized user cannot view a photo or signature.

### F-15. Release build and Play target configuration are not ready
Severity: P1 / release blocker for Play channel  
Evidence: `android/app/build.gradle.kts` defines `release` signing but assigns `debugConfig` to release, sets `isMinifyEnabled = false`, and has `lint.checkReleaseBuilds = false` plus `abortOnError = false`. `targetSdk = 34`; namespace is `com.example` and application ID is AI Studio-style. The Android README asks developers to manually remove the debug signing assignment, which does not make the committed configuration safe.  
Impact: Release signature/update integrity, build quality enforcement, app identity and Google Play submission are at risk.  
Remediation:
- Pick distribution: managed/private Play, public Play, or controlled direct install. The policy exception for a permanently private organization-only app must be evaluated only if it truly applies.
- For Play submissions, update target SDK to the level currently required. The official policy checked 2026-12-04 says new apps and updates require API 36+ from 2026-08-31, subject to stated exceptions.
- Assign the protected release signing config only in release builds. Keep debug signing confined to debug builds.
- Replace application ID/namespace through a release identity plan. Avoid changing application ID after users adopt the current one without an upgrade plan.
- Turn lint/static-analysis and release checks into CI failures. Enable R8 incrementally and preserve deobfuscation mapping securely.
- Build on a clean checkout with signing material from protected CI secrets; validate APK package, signer, version, permissions, manifest, dependency report and hash.
Acceptance: clean deterministic release build passes mandatory gates, signed with approved release identity; no production debug signer; target distribution requirements met; app update path tested on real devices.

### F-16. Permission prompts and crash handling need production behavior
Severity: P2  
Evidence: `android/app/src/main/java/com/example/MainActivity.kt` requests location and notifications on initial launch and installs an uncaught exception handler that logs the exception but does not delegate to the previous/default handler.  
Impact: Users may deny permissions before understanding the need. Crash handling may suppress expected platform crash behavior and makes failures harder to diagnose.  
Remediation:
- Request location when starting tracking, notifications when explaining operational alerts, and camera when capturing POD.
- Provide graceful permission denial and Settings recovery. Start/stop tracking according to active trip and business policy.
- Remove the blanket exception handler or delegate correctly after privacy-safe crash reporting is installed.
- Test permission denial, revocation, process restart, background/resume, low battery and no-network behavior.
Acceptance: each permission request has a clear reason, and app failure reporting is correct without logging secrets or sensitive trip details.

### F-17. Room migrations are empty and schema export is disabled
Severity: P1  
Evidence: `android/app/src/main/java/com/example/data/local/SmartFleetDatabase.kt` uses Room database version 4 with empty migration bodies and `exportSchema = false`.  
Impact: Empty migrations can be safe for some changes, but without exported historical schemas and upgrade tests there is no reliable evidence that existing installed user databases preserve data across updates.  
Remediation:
- Enable schema export and commit schema snapshots.
- Review actual historical entity schemas; implement explicit migration SQL for every schema change.
- Test upgrade paths from every supported prior version and test rollback/recovery strategy.
- Back up or reconstruct queued offline operations before destructive changes.
Acceptance: migration test suite validates existing records and outbox entries across each supported upgrade path, with no destructive fallback.

### F-18. Tests accept unauthenticated critical actions and cover too little
Severity: P1  
Evidence: `backend/test_api.js` tests dispatch, shipment status, POD, listing and driver reads without authentication. Native Android unit/instrumented files are examples rather than a full workflow suite; no CI workflows were present in the inspected tree. Python test files exist but their execution and pass status are unknown.  
Impact: The current tests can certify an insecure API behavior as “passing,” and regression failures may reach users.  
Remediation:
- Replace permissive unauthenticated tests with authorization matrix tests. Build test fixtures for owner, dispatcher, Driver A, Driver B, pending driver, suspended driver and anonymous caller.
- Create tests for trip state machine, concurrent dispatch, OTP reuse/expiry, POD replay, invalid uploads, idempotency, offline sync, database outage and restart.
- Set up CI for Kotlin/Gradle, Node, Python, SQL/RLS policy tests, web typecheck/lint/build, secret scanning, dependency review and artifact inspection.
- Store test results as release evidence; block merge and release on failures.
Acceptance: critical API workflows have positive and negative integration tests; CI runs on every pull request; green CI proves only the tested commit.

### F-19. Database seeding and demo data are mixed with runtime configuration
Severity: P1  
Evidence: `backend/app/main.py` runs `seed_data()` at app startup and prints/swallow exceptions. Several client stores and database files seed identities, shipment records and status data.  
Impact: Production may contain fake users, credentials, trips or reports. Startup behavior may mutate production unexpectedly.  
Remediation:
- Separate migration, one-time development fixture and production bootstrap.
- Do not auto-seed demo data on production startup.
- Run initial admin creation through a secure one-time setup workflow and disable it afterwards.
- Verify data migration and perform an owner-approved cleanup with backup. Never indiscriminately delete potentially real rows.
Acceptance: production setup creates no demo identity or shipment; repeated starts are idempotent and do not mutate business records.

### F-20. Prototype fallback and console behavior may claim a live backend that is not authoritative
Severity: P1  
Evidence: `mobile/src/services/api.ts`, `mobile/src/services/store.ts`, and `web/src/services/store.ts` contain local/demo state or fallback data. `apps/console` and `web` have separate data mappers and status concepts. Some console functions optimistically mutate UI state and push changes asynchronously.  
Impact: Screens can show local changes that the server rejected, data may not persist on refresh, and users may mistake sample metrics for real fleet data.  
Remediation:
- Use a single canonical typed API contract and generated/validated client models.
- Distinguish optimistic state from server-confirmed state. Revert or mark pending after rejection. Show conflict/error, not silent success.
- Tag development fixtures and mock mode visibly and enforce them only in debug/test configuration.
- Archive any duplicate console once the supported route is chosen.
Acceptance: data remains consistent after reload/login on a different device; API rejection is visible; production never loads fake fallback shipments/users.

### F-21. Node audit logs and rate limits are volatile/local and proxy trust is weak
Severity: P1  
Evidence: `backend/src/security.js` keeps audit events and rate-limit counters in memory. `getClientIp` trusts the first `X-Forwarded-For` value. `backend/server.js` allows a zero-dependency fallback that exposes health but not the main routes if Express is missing.  
Impact: Audit history disappears on restart and diverges across instances. IP rate limiting can be spoofed if proxy trust is not configured. A missing dependency can cause the app to start in an inert mode instead of failing deployment.  
Remediation:
- Persist audit events to a durable, access-controlled table or log sink.
- Use a distributed rate limiter for multi-instance production; configure trusted proxies by deployment topology.
- Fail startup when required runtime dependencies or database configuration are missing. Restrict fallback mode to local tests.
- Add readiness checks for database, auth provider and storage dependencies.
Acceptance: restart does not erase required audit history; limiter cannot be bypassed with a caller-supplied header; production is not reported ready with broken routes.

### F-22. Hard-coded external API URLs, inconsistent contracts, and deployment drift
Severity: P1  
Evidence: client code includes a hosted Hugging Face preview URL for API requests and the FastAPI updater references that host for APK downloads. Native code also calls Supabase Edge Functions and direct PostgREST. Node routes document a third API shape. SQL schemas define different trips/shipments, credentials, and columns.  
Impact: APIs may be unavailable, preview-host behavior may change, and clients may send requests to incompatible systems. Environment promotion can accidentally point production clients to development data.  
Remediation:
- Put public non-secret base URLs in explicit build/environment configuration per variant.
- Use only production-controlled domains for production clients and signed releases.
- Establish one OpenAPI/typed contract and contract tests.
- Add compatibility/migration tests for the canonical schema and remove obsolete URL paths only after clients are migrated.
Acceptance: production build contains only approved URLs, no development/preview endpoints; integration tests confirm contract parity for each supported client.

### F-23. Heavy release artifacts are tracked in the source repository
Severity: P2  
Evidence: Root APK, a matching APK under `android/release-apk/`, multiple old versions under `backend/app/uploads/apks/`, and temporary/sig files are tracked. The repository tree is approximately 360.7 MB.  
Impact: Slow clones, accidental distribution of stale APKs, difficulty proving which binary was approved, and greater cleanup burden. Keystore/secret exposure adds an incident concern.  
Remediation:
- Keep source, signed artifacts and private uploads separate. Store approved release APKs as immutable GitHub release artifacts or an approved artifact store.
- Remove generated APKs and temporary artifacts from the current source tree. Preserve checksums, signer fingerprints and release metadata in a release manifest.
- Apply Git LFS only if there is a justified need to version binary source assets; it is not a substitute for release artifact management.
Acceptance: source clone size is reasonable; each public release links to a specific approved build and signature metadata; obsolete binaries are not selected by updater logic.

## 6. Remediation phases

Do the phases in order. P0 containment and architecture decisions can proceed in parallel only where they do not require a risky shared change.

### Phase 0. Containment and incident review
Priority: P0, immediate. Owner: repository owner, backend/security lead, release owner.

Tasks:
- [ ] Revoke/rotate exposed Supabase service-role credential and any other credential found by a full secret scan.
- [ ] Check the leaked credential's usage history and review database, auth, storage, function, and deployment logs for unauthorized changes.
- [ ] Identify what `backend/smartfleet.jks` signs. Rotate/reset it if production trust was exposed.
- [ ] Temporarily disable or gateway-block unauthenticated mutation endpoints, OTP/POD bypasses, open audit logs, and release publishing.
- [ ] Stop the React Native fallback behavior that reports OTP/POD success on network failure, or remove that app from production distribution.
- [ ] Remove default admin/driver credentials and known test accounts from all live environments. Rotate any live matching account credentials.
- [ ] Freeze production releases and communicate the release hold to the business owner.
- [ ] Capture safe evidence and preserve audit logs before changes. Do not copy the leaked credential into this plan or issues.
- [ ] Add a short incident record with exposure period, affected systems, access review, rotation status, decisions, and follow-up owners.

Exit gate: no exposed active privileged credential remains; signing risk understood and mitigated; critical unauthenticated actions are blocked; business accepts incident handling; release hold remains until later gates pass.

### Phase 1. Canonical baseline and product decisions
Priority: P0/P1. Owner: tech lead + business owner.

Tasks:
- [ ] Inventory every deployed URL, domain, function, process, environment, Supabase project, database and storage bucket.
- [ ] Identify the exact APK installed on current test/business devices. Capture application ID, versionCode, versionName, signing certificate fingerprint, targetSdk, permission set and SHA-256.
- [ ] Write ADR-001 selecting supported Android client, web console, API implementation, authentication system and deployment topology.
- [ ] Write a canonical domain model and state-machine table for shipments/trips, users, drivers, trucks, POD, telemetry, alerts, notifications, earnings and audit.
- [ ] Define who can perform each operation and what evidence marks delivery/payment as complete.
- [ ] Identify which database currently holds business records. Back it up before designing a migration.
- [ ] Document expected distribution: public Play, managed/private Play, MDM or controlled direct APK. Record app identity/signing continuity.
- [ ] Define data classification, retention, backup, RPO/RTO, location permissions, support and incident ownership.
- [ ] Mark unsupported prototypes clearly and stop adding features to them.

Exit gate: signed-off ADR, data-flow diagram, permission matrix, state machine, distribution model and migration strategy exist. No production data is deleted.

### Phase 2. Security foundation and data model
Priority: P0/P1. Owner: backend/security lead + database owner.

Tasks:
- [ ] Replace fallback secrets with fail-fast configuration validation.
- [ ] Choose one identity system and remove universal/default credentials, plaintext comparisons, fixed OTPs and debug OTP responses.
- [ ] Add secure sessions, expiry, revocation and protected recovery. Remove fake refresh-token behavior.
- [ ] Add mandatory authentication and role/object checks to each route, websocket, audit log, storage object and release endpoint.
- [ ] Consolidate SQL into migrations and ensure unique constraints, foreign keys, state constraints, indexes and transaction boundaries.
- [ ] Enable RLS and grants; create a tested policy for each table/operation. Verify anon, driver A, driver B, dispatcher, owner and service contexts.
- [ ] Add organization/tenant isolation if the product will serve more than one business. Do not add a `tenant_id` column without also updating every policy, query, index, migration and test.
- [ ] Protect POD and other uploads with private storage, signed URLs, validation and per-user authorization.
- [ ] Add strict request validation, resource limits, pagination, rate limiting, idempotency and structured error handling.
- [ ] Stop production memory-store fallback and auto-seeding.
- [ ] Persist an audit trail for sensitive business actions. Remove secrets and personal data from logs.
- [ ] Rebuild route/API tests so unauthenticated reads/mutations fail by default.

Exit gate: automated security matrix shows no anonymous mutations, no cross-driver/cross-tenant access, no fixed credentials, and no exposed private file. Database migration and restore have been tested in staging.

### Phase 3. Business correctness and operational workflows
Priority: P1. Owner: product/domain lead + backend + Android.

Implement and prove the critical end-to-end journeys:
1. Driver registration → pending state → authorized admin review → activation or rejection.
2. Secure login → session persistence/revocation → correct role-specific home screen.
3. Dispatch → atomic truck/driver reservation → notification → accept/decline → conflict-safe reassignment.
4. Active trip → authorized location updates → stale/offline signaling → driver/dispatcher view.
5. POD → per-shipment OTP delivery → rate-limited server verification → photo/signature upload → durable delivery transaction.
6. Trip completion → driver/truck availability release → earnings/bata calculation → audit event.
7. Offline trip updates → durable outbox → retry/idempotency → server conflict resolution → confirmed/pending/error states.
8. Alerts/help/emergency calls → receiver/dispatcher receives actionable information → delivery receipt and fallback.
9. Admin reports/roster/settings → current data only → pagination and access policy.
10. Version update/release → privileged publication → artifact verification → controlled rollout and rollback.

Tasks:
- [ ] Make all status transitions a documented state machine. Implement server validation and transaction tests.
- [ ] Use stable unique IDs, idempotency keys, expected versions and structured error codes.
- [ ] Never count a trip as delivered or paid from a client-side state change alone.
- [ ] Eliminate every success-shaped API fallback and hardcoded operational state.
- [ ] Make every displayed metric traceable to an authoritative query and timestamp.
- [ ] Add audit reason and stronger confirmation for manual override, reassignment, cancellation and payment correction.
- [ ] Define behavior for duplicate taps, late requests, concurrent dispatch, lost network, expired session and reinstall.
- [ ] Add a reconciliation screen/operational tool for stuck or failed offline queue items.

Exit gate: every critical workflow passes positive, negative, offline, duplicate and concurrent tests in a staging environment with two driver accounts and an admin account.

### Phase 4. Native Android architecture, accessibility and reliability
Priority: P1/P2. Owner: Android lead + design/accessibility reviewer.

Tasks:
- [ ] Refactor toward UI → ViewModel/StateFlow → repository → Room/API. Move business rules out of composables and UI state.
- [ ] Remove the stored raw credential from `SmartFleetRepository.kt`. Redesign user/session storage so only non-secret profile fields and secure session material persist.
- [ ] Use a durable sync outbox with visible per-operation states. Preserve queued operations through process death, reboot, database migration and network changes.
- [ ] Add schema export and tested Room migrations from each supported database version.
- [ ] Request location, camera and notification permission in context, with denial/retry paths.
- [ ] Verify trip tracking starts and stops with explicit policy, active trip, permissions and lifecycle.
- [ ] Handle HTTP 401/403/409/413/429/5xx and timeout separately. Never swallow an exception into fake data.
- [ ] Make onboarding, login, active trip, dispatch, POD, earnings, settings, empty/error states and offline state production complete.
- [ ] Validate Malayalam and English, scalable font, touch targets, contrast, TalkBack semantics, focus order, status labels and night use with real drivers.
- [ ] Establish measured startup/render/network performance baselines on supported low-to-mid-range Android devices.
- [ ] Remove or correctly implement the uncaught exception override.
- [ ] Keep visual design restrained, consistent, role-specific and quick to operate. Do not add decorative or simulated features to fill space.

Exit gate: no critical workflow depends on mock data; accessibility review passes for critical tasks; migration and lifecycle tests pass; no crash/ANR blocker remains in the pilot test matrix.

### Phase 5. Build, CI, dependency and release supply chain
Priority: P1. Owner: DevOps/release engineer + Android lead.

Tasks:
- [ ] Add CI workflows for native Android, Node if retained, FastAPI if retained, Supabase functions, database policy tests, React console and secret scanning.
- [ ] Build from a clean checkout with pinned toolchains and locked dependencies.
- [ ] Enable required lint/static analysis and unit/integration tests as merge blockers.
- [ ] Run dependency vulnerability and license review, generate SBOM and record the build's commit SHA.
- [ ] Decide correct application ID/namespace and preserve installation/update compatibility.
- [ ] Update targetSdk based on selected distribution policy. For public Google Play release, current policy requires API 36+ for new app submissions and updates as of the review date.
- [ ] Use protected signing material in CI/managed signing. Release never uses `debugConfig`.
- [ ] Enable R8 in staged rollout and verify Retrofit, Moshi, Room, OTA and crash-reporting behavior in the minified build.
- [ ] Build and test the exact release artifact, not a debug APK. Verify package name, version code, permissions, signer, hash, size, dependency list and embedded URLs.
- [ ] Move APKs and POD data out of Git source. Attach approved immutable build artifacts to releases with release notes and verification instructions.
- [ ] Configure secret scanning, push protection, least-privilege GitHub Actions permissions, required branch checks and review rules.
- [ ] Add a signed release manifest and provenance. Disable arbitrary external download URL publishing.
- [ ] Implement kill switch/rollback instructions and test upgrade from the currently distributed build.

Exit gate: green CI for the exact release commit; approved signer; repeatable build; target distribution rules met; verified artifact and rollback tested.

### Phase 6. Production operations and controlled pilot
Priority: P1/P2. Owner: business operations + release owner.

Tasks:
- [ ] Create staging and production environments with isolated credentials, users and data.
- [ ] Add readiness/liveness checks and monitoring for API latency/errors, auth failures, DB health, sync backlog, stale GPS, POD failures, queue latency and release adoption.
- [ ] Add privacy-safe crash reporting. Redact tokens, PINs, OTPs, recipient details and precise location trails from logs.
- [ ] Configure backups, alerting, incident contact list, restore drills and rollback ownership.
- [ ] Run a security assessment aligned to OWASP MASVS/MASTG for Android and OWASP API Security Top 10/ASVS for APIs.
- [ ] Run load tests for expected fleet size, telemetry rate, concurrent dispatch and media uploads. Establish actual expected operating scale with the business.
- [ ] Run field pilot with a small set of real drivers and a dispatcher; test low connectivity, battery restrictions, GPS loss, denied permissions and interrupted POD.
- [ ] Train operators on assignment, exception handling, override policy, privacy and support.
- [ ] Obtain business owner acceptance, data processing/privacy review and support readiness before full release.
- [ ] Roll out gradually, monitor metrics, maintain a rollback window and capture pilot defects in a tracked backlog.

Exit gate: pilot acceptance signed; P0/P1 issues closed or explicitly accepted by authorized owner; backups/restore and rollback proven; operational metrics are healthy during the agreed pilot window.

## 7. Critical functional acceptance tests

These are minimum tests, not an exhaustive test list.

| Area | Required passing tests |
|---|---|
| Authentication | Valid active driver/admin succeeds; wrong credential, pending, suspended, revoked or expired session fails; repeated failures rate-limited; default PINs fail |
| Authorization | Anonymous protected request gets 401; wrong role gets 403; Driver A cannot read/change Driver B's trip, POD, truck or telemetry |
| Dispatch | Concurrent attempts for one driver/truck cannot create two active assignments; dispatch conflict returns typed 409; assignment history/audit persists |
| State machine | Only defined transitions are accepted; out-of-order transition, wrong actor, duplicate and stale version are rejected |
| Location | Invalid coordinate/speed/timestamp rejected; unassigned driver cannot update truck; no hidden tracking when off duty; stale state is visible |
| POD | Correct unexpired OTP succeeds once; fixed/reused/expired/wrong-shipment OTP fails; attempt limit/cooldown works; failed upload never completes delivery |
| Offline | Request timeout never displays confirmed success; queued mutation survives restart; sync retry is idempotent; conflict prompts an actionable resolution |
| Data persistence | Server mutation survives refresh, re-login and second device; production data does not silently move to memory store |
| Privacy | Private POD cannot be accessed anonymously or by unrelated user; location history and audit logs are role-scoped; request logs redact secrets |
| OTA/release | Unauthorized release publishing fails; wrong hash/signer/package/version/host/redirect is rejected; valid signed release updates safely |
| Database | Migration from an empty DB and every supported old schema succeeds; constraints prevent duplicate phones/licenses/plates and invalid references |
| UI/Accessibility | Critical tasks work with TalkBack, larger text, Malayalam, permission denial, dark/light theme, process recreation and poor connectivity |

## 8. Test tooling and CI baseline

Use the tool versions compatible with the chosen dependency lockfiles. Confirm exact command names against the project files during implementation.

Suggested checks:
- Android: `./gradlew clean test lint assembleDebug`, dedicated `connectedAndroidTest` on emulator/device, release assemble, signing and manifest inspection. Do not call these passed until actually executed in CI.
- Node: lockfile install, unit/integration tests, lint/type/static checks, dependency audit, and tests against a disposable test database.
- Python/FastAPI: locked install, `pytest`, lint/type checks, dependency audit, and API integration tests against a disposable DB.
- Supabase: local migration reset, schema checks, edge-function tests, RLS/GRANT tests for each test role, and API contract tests.
- Web: install from lockfile, TypeScript check, lint, unit tests, production build and dependency review.
- Secret/security: Gitleaks or equivalent, secret scanning, dependency review, SBOM generation, static analysis, DAST against staging, Android manifest/apk scan, and manual threat review.
- Release: artifact digest and signer fingerprint, version/application ID check, no debug key, no known secrets, no preview URLs, install/upgrade on supported devices, and rollback.
- Operations: database restore drill, outage/retry test, rate-limit multi-instance test, alert-delivery test and pilot monitoring.

CI must fail on P0 secret findings, failing tests, schema-policy violations, unexpected release URL, unsigned/incorrectly signed artifact, lint errors, or release package mismatch. A green CI badge is evidence only for the checks in that workflow.

## 9. Product performance and service-level targets

Collect a baseline before choosing final numbers with the business owner. Proposed initial pilot targets:

- No known P0 vulnerability and no unauthenticated privileged mutation.
- 100% of critical workflows have positive and negative automated tests.
- At least 99.5% crash-free sessions during a sufficiently large pilot, with explicit sample-size and time-window caveats.
- Interactive API requests aim for p95 below 500 ms excluding external provider latency, media upload, and long-running reports; refine from load results.
- Critical screen first usable state should be measured on the lowest supported fleet device. Agree a target after baseline and avoid blocking release on an unmeasured figure.
- On each screen, visible data freshness and sync status must be accurate.
- GPS frequency, battery cost, data usage and retention must follow a documented operating policy. Do not assume five-second telemetry is always necessary.
- Any loss of network or backend must preserve the truth of status: pending is not delivered, upload started is not POD saved, and local display is not a server confirmation.

Track latency percentiles, error rate, crash/ANR rate, sync backlog age, telemetry freshness, failed/duplicate POD, authentication denials, release installation/rollback and support incidents.

## 10. Privacy, ethics and business governance

- Produce a data inventory for driver identity, phone number, license/vehicle data, exact location, trip history, recipient name/phone, POD photos/signatures, earnings and audit logs.
- For each field, define purpose, owner, roles allowed to access it, storage location, retention, deletion/anonymization, export procedure and incident response.
- Provide concise notice and a lawful basis/consent approach where required. Explain tracking only during defined operational periods; do not collect hidden off-duty location.
- Make user-visible error messages respectful and actionable. Avoid blaming a driver for weak network, GPS errors or an API outage.
- Do not build automated disciplinary decisions from GPS, voice or route heuristics without a documented policy, validation and human review.
- Use AI voice/OCR only as assistive input. Require driver confirmation for safety-critical changes; do not treat uncertain recognition as proof of delivery, driver intent or compliance.
- Keep human overrides for genuine operational exceptions, with least privilege, rationale and audit trail.
- Review Indian DPDP Act/Rules applicability and phased enforcement timeline with legal counsel. Document who is Data Fiduciary/processor for the specific business arrangement and who handles data-principal requests. Do not treat this technical plan as legal advice.
- Define support hours, incident escalation, service limitations, maintenance window, backup and restoration commitments in the business agreement.

## 11. Release gates and sign-off record

A release is blocked unless all gates below are met.

### Gate A: Security containment
- [ ] Exposed secrets rotated and audited.
- [ ] Keystore impact assessed and release signing path repaired.
- [ ] No hard-coded/default credentials, OTP bypass, anonymous mutation, or open private data path.
- [ ] RLS and API auth matrix passing.

### Gate B: Functional correctness
- [ ] Dispatch/status/POD/earnings workflows pass end-to-end.
- [ ] Offline/outbox/retry conflict behavior proven.
- [ ] No success-shaped fallbacks or mock data in production.
- [ ] Data persistence and idempotency proven.

### Gate C: Android and release integrity
- [ ] Target SDK and distribution policy compliant.
- [ ] Correct application ID and update path documented.
- [ ] Signed release build uses approved certificate, never debug signing.
- [ ] R8/lint/build/device tests pass.
- [ ] OTA is secured or disabled in favor of managed distribution.
- [ ] Exact APK hash/signature/package/version recorded.

### Gate D: Operations and privacy
- [ ] Monitoring, alerts, backup and restore proven.
- [ ] Pilot users and support staff trained.
- [ ] Privacy notice, retention, access and incident process approved.
- [ ] Runbook and rollback tested.
- [ ] Owner signs acceptance and remaining-risk list.

Sign-off record to complete at release:
- Release tag/commit:
- APK SHA-256:
- Package name / versionCode / versionName:
- Signing certificate fingerprint:
- CI run:
- Security test report:
- Pilot window and metrics:
- Backup/restore evidence:
- Known limitations:
- Approved residual risks and approver:
- Go/no-go decision:

## 12. First work queue

Do these in order. Keep each change in a reviewable pull request.

1. Credential incident: rotate service-role key, assess keystore, review logs.
2. Block unsafe APIs and disable updater publication until authorization is enforced.
3. Remove fixed OTP and credential bypasses, including any client fail-open behavior.
4. Inventory all running endpoints and choose canonical API/schema/client.
5. Write authorization matrix and state machine, then create fail-closed regression tests.
6. Secure RLS and private POD storage; migrate data in staging.
7. Repair business transactions and durable offline sync.
8. Implement complete Android workflows and error states.
9. Add CI, protected release signing, target API update, R8/lint and artifact checks.
10. Run staging security assessment and field pilot, then consider release.

## 13. Sources and standards

External references reviewed on 2026-12-04. Re-check them when implementing and before release.

- Android architecture: https://developer.android.com/topic/architecture/recommendations
- Android target SDK policy: https://developer.android.com/google/play/requirements/target-sdk
- Android network security: https://developer.android.com/privacy-and-security/security-config
- Android tests: https://developer.android.com/studio/test/test-in-android-studio
- R8 rollout guidance: https://developer.android.com/topic/performance/app-optimization/adopt-optimizations-incrementally
- OWASP MASVS / MASWE / MASTG: https://owasp.org/projects/mobile-application-security and https://mas.owasp.org/MASVS/02-Frontispiece/
- OWASP API Security Top 10: https://devguide.owasp.org/en/07-training-education/07-api-top-ten/
- OWASP ASVS: https://asvs.owasp.org/
- Supabase RLS: https://supabase.com/docs/guides/database/postgres/row-level-security
- Supabase service-role and RLS guidance: https://supabase.com/docs/guides/getting-started/the-supabase-way-to-build
- GitHub sensitive data removal: https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/removing-sensitive-data-from-a-repository
- NIST SSDF SP 800-218: https://csrc.nist.gov/pubs/sp/800/218/final
- MeitY DPDP Rules and enforcement timeline: https://www.meity.gov.in/documents/act-and-policies/digital-personal-data-protection-rules-2025-gDOxUjMtQWa

This plan is an actionable remediation backlog, not a claim that the software has been fixed. Complete the work with evidence, not assumptions.
