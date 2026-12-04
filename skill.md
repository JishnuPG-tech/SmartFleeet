# SmartFleet Enterprise Engineering Skill

Version: 1.0  
Reviewed: 2026-12-04  
Scope: SmartFleeet repository, Android release, fleet operations, APIs, database, web console, OTA, and delivery governance.

## 1. Mission

Turn SmartFleet (Vahan) from a multi-prototype codebase into a dependable fleet-operations product that a real transport business can use safely. Treat security, correctness, recoverability, clear operational behavior, accessibility, and maintainability as release requirements. Visual polish is important, but it does not compensate for false delivery confirmations, exposed driver data, insecure administration, or an untrusted release pipeline.

This file is the mandatory engineering playbook for human engineers and coding agents. Use it before audits, bug fixes, refactors, feature work, or releases. It is not a security certification. All controls need evidence from code review, automated tests, deployment configuration, and production-like validation.

## 2. Repository facts and current engineering position

The public `JishnuPG-tech/SmartFleeet` repository currently contains several overlapping implementations:

- `android/`: Kotlin and Jetpack Compose Android application, Room database, Retrofit networking, GPS/location code, notification handling, and a custom APK updater.
- `mobile/`: React Native / Expo application with a second state store and API client.
- `apps/console/`: Vite/React dispatch console with Supabase-related data access.
- `web/`: a separate web prototype with its own store and domain models.
- `backend/app/`: FastAPI, SQLAlchemy, JWT authentication, trip/POD/telemetry endpoints, and an APK updater.
- `backend/server.js` and `backend/src/`: a second Node/Express API and a separate storage/auth implementation.
- `supabase/functions/api/index.ts`: a third API implementation using the Supabase service role.
- `supabase/schema.sql`, `backend/supabase_schema.sql`, and `backend/supabase_setup.sql`: overlapping schemas and seed logic.
- Tracked APKs, historical APK copies, and `backend/smartfleet.jks`.

This duplication is a major release and data-integrity risk. The default policy is to retain one supported Android product, one canonical business API, one migration-managed database schema, and one clearly owned web console. Archive or mark prototypes as non-production once the owner confirms that they are not supported. Do not allow an AI agent to “fix” one implementation while other clients continue using a conflicting API.

## 3. Non-negotiable rules

1. Never deploy while any P0 release blocker remains open.
2. Never commit credentials, private signing keys, production customer data, PINs, passwords, access tokens, private URLs, or real personal information. Example files contain placeholders only.
3. Treat any service-role credential and signing key exposed in a public repository as compromised until revoked or replaced. Rotation comes before history cleanup.
4. All authorization belongs on the trusted server and/or database policy layer. A hidden button, client-side role check, locally stored role, phone number, or guessed object ID is not authorization.
5. Every API that reads or changes business data must authenticate as appropriate and enforce object-level and function-level permissions. Deny by default.
6. A business mutation is successful only when the authoritative server confirms it or when a documented durable offline queue records it as pending. A timeout, empty response, mock object, or local UI change must never be presented as confirmed delivery, dispatch, payment, approval, or synchronization.
7. Never use fixed/default administrator passwords, universal PINs, fixed receiver OTPs, plaintext credential comparisons, or fallback JWT secrets.
8. Production is never allowed to silently switch to an in-memory/demo store when the database is unreachable. Fail clearly, alert operators, and preserve the user's pending operation without claiming it was saved.
9. Do not weaken validation, RLS, TLS, tests, lint, signing, or release gates to make a build pass. Fix the root cause and record evidence.
10. Never make broad, irreversible database migrations or delete user data without backups, reviewed migration scripts, a rollback plan, and explicit approval.
11. Do not claim a bug is fixed unless a regression test fails before the fix and passes afterwards, where practical. Distinguish inspected code from tested behavior.
12. Every screen, button, shortcut, menu item, notification, and settings control must perform its stated action, show a loading state, and report success/failure truthfully.
13. Keep credentials, location, driving records, proof-of-delivery images/signatures, recipient details, and audit events private by default.
14. Do not put experimental voice AI, OCR, predicted routes, speed enforcement, or paid third-party integrations on the critical delivery path until safety, cost, privacy, and failure behavior have been reviewed.
15. Prefer small, reviewable, test-backed changes on branches. Never rewrite architecture and business logic in one unreviewable AI-generated patch.

## 4. Required workflow for every task

### 4.1 Establish evidence first

- Read the root README, existing architecture docs, this skill, and the relevant feature specifications.
- List exact source files, API routes, data models, database policies, clients, and tests involved.
- Trace a real user action from UI to ViewModel/store, repository, HTTP/API, server authorization, transaction, database, response, and UI result.
- Search all clients and backend implementations for duplicate behavior and hard-coded data.
- Record findings with severity, source path, concrete evidence, effect, and proof needed to close the issue.
- Mark each statement as verified static finding, dynamic finding, or hypothesis awaiting a test.
- Do not assume the existence of production monitoring, backups, RLS policies, or successful deployment based on documentation alone.

### 4.2 Create and review the change

- Write the smallest coherent patch that resolves the underlying cause.
- Add unit tests, API integration tests, database-policy tests, and UI or device tests appropriate to the change.
- Test the negative cases: missing credentials, expired session, wrong role, another driver's resource ID, malformed body, duplicate requests, offline state, server error, and stale client state.
- Run formatting, lint, static analysis, dependency checks, unit tests, integration tests, and build checks that apply to the changed modules.
- Use a PR description with problem, threat/impact, implementation, test evidence, migration/backfill notes, operational effect, and rollback.
- Never paste secrets, tokens, real driver details, or sensitive test output into issues, logs, or PRs.

### 4.3 Report honestly

Every engineering report must separate:
- Confirmed defects.
- Potential vulnerabilities needing verification.
- Fixes actually committed.
- Tests actually executed and results.
- Manual tests or external checks not performed.
- Residual risks and release blockers.

Do not state “production-ready,” “secure,” “bug-free,” “fully tested,” or “10/10” as an unsupported claim. The release owner makes the final go/no-go decision against the evidence gates in `upgrade_plan.md`.

## 5. Security remediation policy

### 5.1 Secrets and supply chain

- Rotate leaked database/service-role keys, JWT signing secrets, administrator credentials, OTP/provider secrets, and any release key that may have been exposed.
- Never use a Supabase `service_role` key from the Android app, browser, or example configuration. It bypasses Row Level Security (RLS). Keep it in managed server secrets only.
- Replace every committed private keystore with a new key after determining its real signing role and distribution implications. If Play App Signing is used, follow the official upload-key reset process. Direct-distribution certificate changes require a planned app-update/migration strategy.
- Remove private keys and unnecessary binary release artifacts from the current tree. Decide whether history rewriting is needed after rotation and consult GitHub's sensitive-data remediation guidance. Coordinate old clones and forks.
- Add GitHub secret scanning/push protection where available and a local/CI scanner such as Gitleaks. Test the scanner against a deliberately fake canary credential.
- Pin or lock dependency versions, review advisories and licenses, generate an SBOM, build from a clean checkout, and store release artifacts with checksums and provenance.
- Never execute downloaded code, OTA installers, workflow scripts, or third-party tools without reviewing their origin and trust boundary.

### 5.2 Authentication and authorization

- Prefer an established identity provider and secure session management. If business constraints require custom phone/PIN auth, use a reviewed protocol with server-side password hashing, strict rate limits, challenge/lockout controls, session expiry, revocation, and audited recovery.
- Store only strong password/PIN verifiers server-side. Use a password-hashing algorithm appropriate to secrets, not one fast SHA-256 operation with a shared hard-coded salt.
- Keep access tokens in Android Keystore-backed secure storage (for example, encrypted storage backed by Android Keystore). Do not persist a raw password or PIN in Room, DataStore, SharedPreferences, logs, analytics, or state snapshots.
- Validate JWT signature, expected algorithm, expiry, required claims, issuer, audience, subject, and session revocation policy. Missing `exp` must not result in an accepted token.
- Use deny-by-default role and object policies. Check both the user's role and the resource's tenant/owner/assignment for every request, including websocket subscriptions, file downloads, support tools, audit logs, release publishing, driver approval, and emergency override.
- Keep public receiver tracking separate from authenticated operations. Use short-lived scoped tokens with minimal fields, expiry, revocation, and no guessable record IDs.
- Prevent user enumeration from login, account lookup, phone/plate/license availability checks, registration, or error messages. Apply rate limiting by account and device as well as network, with a distributed limiter for multi-instance deployment.
- Audit and alert on login failures, role changes, driver approval/rejection, reassignments, OTP attempts, OTP overrides, POD completion, account/session revocation, and releases.

### 5.3 Database and API

- Use one migration history and one authoritative schema. Define constraints for unique phone, license, plate, status enumerations, and foreign keys. Use transactions for related changes.
- Enable RLS for every exposed table and write separate `SELECT`, `INSERT`, `UPDATE`, and `DELETE` policies. Write automated tests proving both allowed and forbidden access. Policies must scope data to the authenticated tenant and/or assigned user, not simply `USING (true)`.
- Do not rely on client-supplied `user_id`, `driver_id`, role, tenant ID, phone, or object ownership. Derive identity from the verified session and confirm the requested resource is accessible.
- Use schema validation at the API boundary, allowlists for enum states, sensible maximum request/file sizes, pagination, query limits, timeouts, idempotency keys, and consistent error response shapes.
- Use parameterized SQL/query builders. Do not return raw database, stack trace, provider, or configuration errors to clients.
- Store timestamps in UTC, represent money in integer minor units or exact decimal types, and validate coordinate/speed/bearing ranges.
- Make shipment/trip status transitions a server-enforced state machine. Reject illegal transitions, stale versions, duplicate actions, reassignment conflicts, cross-trip PODs, and delivery completion without valid OTP plus required evidence.
- Treat audit events as durable records with actor, action, target, result, timestamp, request/correlation ID, and redacted before/after state. Append-only intent is not a guarantee of immutability; enforce permissions and backup/retention controls.
- Do not return `SELECT *` for user or sensitive tables. Return only fields needed by the caller.
- Store POD files in a private bucket or private object store. Use short-lived signed URLs, strict object authorization, upload size/type/signature checks, generated filenames, malware scanning where suitable, and no inline rendering of untrusted SVG.

### 5.4 Location and driver privacy

- Ask for precise/background location only when the active workflow needs it. Explain purpose, timing, retention, and who can view it. Provide clear off-duty/stop-sharing behavior.
- Do not track an off-duty driver. Stop or pause tracking on trip completion/cancellation and when permission is withdrawn.
- Record only the minimum needed location data; implement retention, deletion/anonymization, access logging, and user/business request handling.
- Never use location or safety data for hidden surveillance, deceptive employee scoring, or decisions without documented policy and human review.
- Do not expose location pings or route history to unauthenticated customers or unrelated drivers.
- Review the Digital Personal Data Protection Act and Rules with a qualified India privacy/legal professional. Map applicability and the phased enforcement dates to the actual release timeline instead of assuming every provision takes effect on the same date.

## 6. Canonical architecture policy

The intended production shape is:

```text
Kotlin + Jetpack Compose UI
        ↓ unidirectional UI state
ViewModels / StateFlow
        ↓
Domain use cases (only where logic is shared/complex)
        ↓
Repositories
  ├─ Room local source and durable sync outbox
  └─ one canonical authenticated API
        ↓
PostgreSQL with migrations and RLS
  ├─ private POD object storage
  ├─ durable audit and operational events
  └─ authorized realtime subscriptions
```

- Keep Compose UI free of network, persistence, and business-rule code.
- Expose screen state through immutable UI state and collect flows lifecycle-aware. Use repositories as the data-layer boundary.
- Keep the server authoritative for dispatch, assignment, status, OTP verification, POD, driver availability, earnings, administrative approval, and release publishing.
- Use Room for resilient local display and explicitly queued offline actions, not to grant authority or finalize critical actions independently.
- Synchronize with a durable outbox: unique operation ID, actor/session, entity, expected version, payload, create time, retry count, and status. Use server idempotency and conflict responses. Do not silently overwrite newer server data.
- Choose one backend implementation through a documented Architecture Decision Record. Current choices overlap between Supabase Edge Functions, Node/Express, and FastAPI. Default recommendation is Supabase Auth + secured Edge Functions + PostgreSQL RLS + private Storage only if the team can migrate all clients and workflows consistently. Otherwise select a single supported FastAPI or Node API and treat Supabase as database/storage. Do not keep all three authoritative.
- Pick one schema/migration source, one API contract and one release authority. Delete or decommission duplicate endpoints only after inventory, client migration, compatibility window, backup, and sign-off.
- Version APIs deliberately and document request/response schemas, authentication, permissions, idempotency, status transitions, error codes, and deprecation.
- Separate dev, staging, and production projects, credentials, data, URLs, and release signing. Production must not seed demonstration data on startup.

## 7. SmartFleet business workflows that must be real

### Driver app

- Secure sign-in, logout, session expiration, approval state, account recovery, and revoked-session handling.
- Show the driver's own active assignment and historical trips. Enforce the one-active-trip rule on the server, not only in the UI.
- Accept/decline an assignment with a durable event and conflict-safe server update.
- Move through approved states such as assigned, accepted, loading, in transit, arriving, delivered, failed, or cancelled. Define the exact allowed transition graph and actor for each transition.
- Display navigation as navigation, not a substitute for fleet tracking or legal/safety direction. Show stale GPS state and never imply real-time tracking when the device is offline.
- Capture POD with a server-generated per-delivery OTP, attempt limits, cooldown, receiver name, timestamp, location where justified, photo, and signature. No hard-coded OTP or client-only bypass.
- Show delivery as complete only after server confirmation, or clearly label it as pending sync with a retry/resolve action.
- Show earnings/bata from server-authoritative trip/payment records and explain pending, approved, paid, and disputed states.
- Support Malayalam and English without truncation or untranslated critical status. Use readable type, large touch controls, high contrast, screen-reader labels, and night/day driver use testing.

### Dispatcher and owner console

- Overview, dispatch creation, driver approval, driver/vehicle availability, assignment/reassignment, trip directory/detail, alerts, operational audit, and reports must be backed by the canonical API.
- Enforce separate permissions for owner/admin, dispatcher, supervisor, and driver as the business requires. A driver cannot call administrative endpoints.
- Assignment must reserve driver and truck atomically and reject a second active assignment.
- Sensitive changes require a reason where needed and produce durable audit events.
- Show data age, sync state, last location time, and source of each key metric. Make mock/demo values impossible to confuse with live fleet data.
- Audit views are private and paginated, with redaction. They do not expose tokens, PINs, full sensitive payloads, or another organization's data.

## 8. Android engineering standards

- Follow current Android architecture guidance: layered UI/data responsibilities, repositories, unidirectional data flow, ViewModel state, immutable UI models, lifecycle-aware collection, and testable business rules.
- Replace placeholder namespace/application identity before release. Keep debug and release variants isolated. Load no credentials from tracked fallback files.
- Release builds must use an approved non-debug signer from protected CI secrets or managed Play signing. Never use `debugConfig` for a production build.
- Raise `targetSdk` to the API level currently required by the intended distribution channel and test behavior changes. As checked on 2026-12-04, Google Play requires Android 16 / API 36 or higher for new apps and updates from 2026-08-31, except stated platform categories and permanently private organization-only apps.
- Turn release lint and static checks into failures. Enable R8 in stages with regression tests and preserved mapping files. Do not blindly enable aggressive shrinker rules without verifying Retrofit/Moshi/Room reflection/codegen paths.
- Remove fatal-exception handlers that swallow the process's default crash behavior. Use crash reporting only after privacy review and with sensitive fields redacted.
- Request permissions just-in-time, when the user enters a relevant workflow. Explain why. Avoid asking for camera, notification, and location at first launch without context.
- Keep cleartext traffic disabled and use standard TLS validation. Consider certificate pinning only with a documented rotation strategy and backup key; do not create an update outage by pinning one leaf certificate.
- Use Room migrations that preserve data. Export schemas and test each upgrade from every supported prior database version. Empty migrations that merely preserve tables need evidence that the schema change is actually safe.
- Enforce maximum upload sizes and lifecycle cancellation. Avoid synchronous heavy work on the main thread. Add process-death, orientation, background/resume, Doze, low-storage, and permission-denial tests.
- Use Android Macrobenchmark/Perfetto for critical launch and navigation paths when instrumentation is available; use Baseline Profiles only after measuring. Optimize for the actual supported driver devices.
- Design for accessibility before visual decoration: semantic labels, touch target size, contrast, scalable text, Malayalam font coverage, no color-only status, keyboard/accessibility navigation, and concise error recovery.
- Use skeletons only during real loading. Empty, offline, stale, permission-denied, pending-sync, error, and success are distinct states. Never animate a fake success.

## 9. Product design and interaction quality

- Keep a restrained, consistent visual system with tokens for color, typography, spacing, radius, elevation, borders, and motion. Use light surfaces and near-black dark surfaces, with a high-visibility accent, only after contrast checks.
- Prioritize the driver's next action, trip status, destination, help/call, navigation, and POD. Keep primary tasks visible without unnecessary scroll or decorative data cards.
- Use native-feeling navigation, concise labels, grouped settings, predictable back behavior, confirmation on destructive actions, and bottom sheets only when they reduce task friction.
- Every destructive or irreversible action needs a clear target, consequence, and safe cancel path. Dispatch, reassign, cancel, approve, reject, release, and OTP override require confirmation/reason according to policy.
- Prevent duplicate taps while a mutation is in flight. Make retry safe with idempotency. Present stale data and pending sync visibly.
- Do not use generic decorative charts, fake activity, placeholder badges, misleading online markers, random metrics, or copied design patterns that conflict with driver workflows.
- Validate designs with real drivers, including older and Malayalam-first users, and dispatchers. Observe task completion, error rate, recovery time, and comprehension, not only visual preference.
- Keep work-in-progress and prototype features clearly excluded from production navigation and builds.

## 10. API, data, and transaction standards

- Define a versioned, documented API contract and typed DTOs. Do not mix incompatible field naming/status models across clients without a documented adapter.
- Require TLS, authentication, authorization, request validation, resource limits, structured error codes, rate limits, request IDs, timeouts, and observability.
- Use database constraints for invariants and transactions for assignment, trip transitions, delivery, and driver/truck availability changes.
- Use optimistic concurrency (version/ETag or expected state) for dispatch and trip edits. Return a typed conflict rather than silently overwriting data.
- Use idempotency keys for dispatch, OTP verification, POD completion, uploads, status transitions and release publishing. Store the result and reject replay with mismatched request bodies.
- Define retry rules and use exponential backoff with jitter for transient errors. Never retry a non-idempotent mutation blindly.
- Keep money in exact decimal/minor-unit forms. Define currency and rounding policy.
- Location input must validate latitude/longitude, accuracy, recorded time, realistic speed/bearing, active assignment, and freshness. Server-derived trip progress must not rely on a single distance-from-origin calculation that can jump, move backward incorrectly, or cross unrelated routes.
- Separate liveness and readiness health checks. Do not return sensitive environment, internal stack traces, database URLs, secrets, or detailed internals from public health endpoints.

## 11. Reliability and operations

- Use distinct dev/staging/production environments and least-privilege credentials.
- Define logs, metrics, traces, and alerts. Include request/correlation IDs, route name, outcome, latency, dependency health, and redacted actor reference.
- Never log OTP, PIN, password, full bearer tokens, service-role keys, signed file URLs, raw POD image data, or unredacted location trails.
- Use durable external storage for audit events and rate-limit counters in horizontally scaled systems.
- Schedule and test automated encrypted backups, restore, and point-in-time recovery where supported. Write down RPO/RTO goals and test them.
- Use a rollout with pilot users, staged deployment, monitoring, rollback/kill switch, and release owner. Emergency update publishing is a privileged production action.
- Maintain incident playbooks for credential leak, malicious release, data exposure, lost device, bad migration, database outage, notification outage, and location sync failure.
- Track third-party service availability, costs, limits, ownership, data processing, keys, and fallback behavior. Do not silently make a paid service mandatory for basic trip completion.

## 12. Quality model and definition of done

A change is done only when all relevant items pass:

- Requirements: acceptance criteria and failure behavior written.
- Correctness: happy path, invalid transition, duplicate, concurrent request, unauthorized actor, and stale/offline cases tested.
- Security: access control and data exposure assessed, no new secrets, input/output validation present, logs redacted.
- Data: schema migration reviewed, constraints and backfill tested, rollback/restore plan recorded.
- UX: loading, empty, error, permission denial, offline, pending sync, conflict, and success state implemented; accessibility and Malayalam text checked when relevant.
- Tests: unit, API, database/RLS, integration, UI/device, regression and relevant load tests pass.
- Build: reproducible clean build, dependency audit, lint, static analysis, release minification, artifact scan, signature verification.
- Operations: metrics/alerts, support guidance, release notes, and rollback or kill switch prepared.
- Documentation: endpoint and schema docs, architecture records, privacy implications, and operator instructions updated.
- Review: another engineer reviews security-sensitive and business-critical changes.

## 13. Research standards and source of truth

Re-check external standards and distribution requirements before each release. This skill was researched on 2026-12-04. Use official sources first:

- Android architecture recommendations: https://developer.android.com/topic/architecture/recommendations
- Android architecture overview: https://developer.android.com/topic/architecture
- Google Play target API requirements: https://developer.android.com/google/play/requirements/target-sdk
- Android network security configuration: https://developer.android.com/privacy-and-security/security-config
- Android R8/optimization adoption: https://developer.android.com/topic/performance/app-optimization/adopt-optimizations-incrementally
- Android test guidance: https://developer.android.com/studio/test/test-in-android-studio
- OWASP Mobile Application Security Verification Standard (MASVS), weaknesses (MASWE), and testing guide (MASTG): https://owasp.org/projects/mobile-application-security and https://mas.owasp.org/MASVS/02-Frontispiece/
- OWASP API Security Top 10: https://devguide.owasp.org/en/07-training-education/07-api-top-ten/
- OWASP Application Security Verification Standard (ASVS): https://asvs.owasp.org/
- Supabase RLS and service-role key guidance: https://supabase.com/docs/guides/database/postgres/row-level-security and https://supabase.com/docs/guides/getting-started/the-supabase-way-to-build
- GitHub sensitive-data remediation: https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/removing-sensitive-data-from-a-repository
- NIST Secure Software Development Framework SP 800-218: https://csrc.nist.gov/pubs/sp/800/218/final
- India MeitY DPDP Act/Rules and enforcement timeline: https://www.meity.gov.in/documents/act-and-policies/digital-personal-data-protection-rules-2025-gDOxUjMtQWa

Do not treat a framework, standard, skill file, or checklist as proof that SmartFleet complies. Build evidence for this exact deployment and business context.

## 14. Agent behavior contract

When acting as an AI coding agent:

- First read this skill and the task-relevant architecture docs. Read the actual code and inspect all callers before editing.
- Do not invent missing files, API behavior, test results, deployment details, release versions, or vulnerabilities. Cite exact paths and reproduction evidence.
- Prefer autonomous investigation over asking the user to repeat facts available in the repository. Ask only for business decisions that cannot be inferred safely, such as signing-key custody, required distribution channel, retention policy, or final status-state definitions.
- Never make silent product, database, or security policy changes. Flag unresolved business decisions and keep safe defaults.
- Make fixes in small patches with tests. Do not downgrade test coverage or delete failing tests to get a green build.
- If a secret appears in source, stop copying it, report the location without reproducing the value, rotate/revoke it through the authorized owner, and remove it from future commits.
- If a severe vulnerability is found, recommend disabling the exposed route/feature or blocking release before continuing feature work.
- End with files changed, commands executed, test results, items not tested, residual risks, and explicit release status.

