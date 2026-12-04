# SmartFleet Enterprise Production-Readiness Plan

**Status:** Assessment and plan; implementation has not started  
**Assessment date:** 2026-12-04  
**Scope:** Android APK and its source, mobile/web clients, dispatch console,
backend/API implementations, Supabase schemas/functions, build/release
configuration, and product operations.

## Executive assessment

SmartFleet is **not ready for production business deployment**. This assessment
is based on the checked-in source and release artifact, not a penetration test
of a live environment. The repository contains multiple prototypes and several
competing client, API, and database implementations, with inconsistent
workflows and security models. A polished UI or new feature work cannot solve
those system-of-record and trust-boundary problems.

The inventory covers the tracked project areas and representative entrypoints,
build files, core workflows, schemas, tests, and the shipped APK. It is not a
line-by-line audit of all source files, a live-system assessment, or proof that
all vulnerabilities have been found.

The immediate objective is to establish one supported Android product, one
authoritative backend/API, one schema and role model, and a repeatable secure
release path. Then secure and test core dispatch, driver, location, OTP, and
proof-of-delivery workflows before adding roadmap features such as geofencing,
AI/voice, MQTT, PostGIS, or predictive analytics.

This is a plan, not a guarantee that every vulnerability has been identified.
The attempted security-review agent failed before executing because its
requested model was unsupported, so no complete source security review or
findings report is available. Runtime testing against a controlled deployment,
dependency analysis, and business/legal validation also remain separate work.

## 1. Repository and product map

The repository contains 294 tracked files at the assessment baseline.

| Area | Observed responsibility | Production-readiness implication |
|---|---|---|
| [`android/`](../android/) | Jetpack Compose application, Room cache, Retrofit clients, GPS, OTA update code | This is the source that matches the checked-in APK metadata. Current source declares target SDK 34 and a debug release signing configuration. |
| [`mobile/`](../mobile/) | Expo Router / React Native driver and admin screens | Separate demo-oriented client; local store contains sample users, PINs, shipments and client-side workflow logic. Its API client targets a separate preview endpoint and has success-shaped fallbacks. |
| [`web/`](../web/) | Vite React interactive fleet/driver/admin simulator | Demonstration UI with in-memory state, simulated motion, notifications and receiver SMS; not an authoritative live operations console. |
| [`apps/console/`](../apps/console/) | Vite React dispatch console, fleet/release/team features | Uses local/mock data, direct Supabase access and API fallbacks. Client-side route guards do not replace backend authorization. |
| [`backend/app/`](../backend/app/) | FastAPI + SQLAlchemy API, WebSockets, POD uploads, updater | Separate service with its own trip/driver/truck model, seed data, auth and endpoint set. |
| [`backend/server.js`](../backend/server.js) and [`backend/src/`](../backend/src/) | Node HTTP/Express-style API and storage adapters | Another service with memory/Supabase/Postgres modes and endpoint contracts that differ from FastAPI and the Android app. |
| [`supabase/functions/api/`](../supabase/functions/api/) | Deno Edge Function using Supabase service-role access and custom JWT handling | A third backend/API surface, with different auth and route behavior from the other servers. |
| [`backend/supabase_schema.sql`](../backend/supabase_schema.sql), [`backend/supabase_setup.sql`](../backend/supabase_setup.sql), [`supabase/schema.sql`](../supabase/schema.sql) | Competing SQL definitions and seed data | Must be reconciled into one migration history and an explicit production data model. |
| [`docs/architecture/backend_api.md`](architecture/backend_api.md) | Node/Supabase endpoint and schema description | Does not describe all three backend implementations or the separate Expo preview API. |
| [`FUTURE_UPGRADES.md`](../FUTURE_UPGRADES.md) | Long-range architecture and feature proposals | Treat as an aspirational roadmap, not evidence that the features, controls, or metrics already exist. |
| [`health_check.md`](../health_check.md) | Claimed latency, throughput and coverage results | The repository does not include reproducible test artifacts for these claims; do not use them as a production SLO or acceptance result. |

The expected `docs/enterprise_guidelines.md` was not present in the working
tree when checked; the project-level guidelines are consolidated in the new
[`SmartFleet enterprise skill`](../.agents/skills/smartfleet-enterprise/SKILL.md).

### Observed integration and behavior gaps

- The native Android app combines Room/local seed data, direct Supabase
  PostgREST calls, and Edge Function authentication/admin calls. It polls
  remote data and notifications rather than using a single documented contract.
- Android, Expo, web demo, console, Node, FastAPI, and Edge Function use
  different names for trips/shipments, different status vocabularies, and
  different payload shapes. API documentation and implemented behavior are
  not a single source of truth.
- The Expo and web clients include mock/fallback behavior that can make a
  failed network operation appear successful or continue with synthetic data.
  Keep these demonstrators separate from production builds and credentials.
- Android's local database seed code includes sample identities and a sample
  trip/OTP; the Android repository and server-side code also contain demo/test
  authentication and delivery paths. Production and test data must be
  unmistakably separated.
- The Android repository uses several silent `runCatching` paths for remote
  sync and provider setup. Error visibility, retry ownership, and durable
  sync-state semantics need explicit design.
- Android tests are template/example tests. The Node and Python test files
  are endpoint smoke scripts, not a comprehensive contract, authorization,
  migration, offline, release, or accessibility suite. No GitHub Actions
  workflow files were found in `.github/workflows/`.
- The existing docs use “production-grade” and “enterprise” language, but
  their claims are not a substitute for verified controls, release evidence,
  privacy review, or tested operations.

## 2. Shipped APK baseline and release blockers

The APK was inspected locally without executing it. Both checked-in copies
have the same SHA-256:

`B89DE80E2D4205909C18DF2EE850E647224745F6CCDA9EBB287B45BBB5D104A4`

Its package/version/min/target values match the native Android build
configuration: package `com.aistudio.smartfleet.vhnklx`, version code 24,
version name 1.0.23, min SDK 24, and target SDK 34. `apksigner` reports the
Android Debug certificate. `version.json` instead declares checksum
`d1c6e64f07a92f25d70bc8065aafa53b45eb33f24c86c8cb331c15c4317c2fe4`, which
does not match the file. The APK requests
`android.permission.REQUEST_INSTALL_PACKAGES`.

These are release blockers:

1. Establish whether the business distribution target is Google Play,
   Managed Google Play/private app, enterprise MDM, or a separately approved
   private channel. Prefer managed distribution; do not make end users
   sideload an APK as the default update process.
2. Move release signing to a controlled production key/Play App Signing or
   approved MDM signing process. Never release with the Android Debug
   certificate. Review tracked keystore material and rotate any signing
   credential that may have been exposed or used.
3. Generate release metadata from the exact built artifact in CI; verify the
   digest, package ID, version, signing lineage, provenance and rollout
   metadata before publishing. Investigate and correct the current checksum
   mismatch before using the update feed.
4. Confirm the target API against the selected channel at implementation time.
   The official Google Play requirement retrieved on 2026-12-04 states that
   new apps and updates must target Android 16 / API 36 or higher beginning
   August 31, 2026; private enterprise distribution may have different
   requirements.
5. Remove or justify `REQUEST_INSTALL_PACKAGES`, audit the camera/location
   permissions and request them only when their user-facing function is
   needed. Define backup exclusions and sensitive data handling explicitly.
6. Replace the current OTA design with the approved managed distribution
   mechanism. If private update delivery remains a business requirement,
   require signed release metadata, artifact signature verification, trusted
   transport, downgrade/rollback policy, and a server-authorized release
   workflow.

## 3. Research synthesis and relevant skill set

The full reusable, repository-specific guidance is recorded in
[`SKILL.md`](../.agents/skills/smartfleet-enterprise/SKILL.md). Relevant
installed skill families identified for future execution:

| Discipline | Skills to route to when executing |
|---|---|
| Native Android architecture, Compose and persistence | `android-dev`, `claude-android-ninja`, `android-development` (upstream WIP), `compose`, `android-data-layer`, `android-retrofit`, `datastore`, `coil-compose`, `paging`, `kotlin-coroutines`, `kotlin-flows`, `kmp-boundaries`, `kmp-ktor`, `koin`, `modularization`, `rxjava-migration`, `pdf-annotations` |
| Android build, platform behavior, UX and testing | `android-gradle-logic`, `gradle-build-performance`, `android-debugging`, `android-source-search`, `android-ux`, `android-testing`, `mobile-app-ui-design` (supplemental) |
| API, backend, database and documentation | `api-design-principles`, `api-documentation`, `openapi-spec-generation`, `fastapi-pro`, `nodejs-backend-patterns`, `nodejs-best-practices`, `database-design`, `postgres-best-practices`, `docker-expert` |
| Security assessment | `security-audit`, `security-auditor`, `web-security-testing`, `security-review` agent |
| Web/console UX and verification | `ui-a11y`, `webapp-testing`, `playwright-skill`, `react-best-practices` |
| Delivery and operations | `github`, `git-workflow-and-versioning`, `vercel-deployment`; use deployment-specific skills only after the actual hosting target is chosen |
| Research and planning | `auto-research`, `deep-research`, `writing-plans` |

The requested repository-local skills are pinned in
[`skills-lock.json`](../skills-lock.json), with source and routing notes in
[`.agents/skills/README.md`](../.agents/skills/README.md). Load only the
specialist skills that match a task. SmartFleet's approved architecture,
security/privacy/release gates, and current project conventions take
precedence over generic or version-specific skill examples. The Node.js skills
do not select Node as the canonical backend, which remains a product/architecture
decision.

Standards and primary references used:

- **OWASP MASVS and MASTG:** mobile security control groups and test
  methodology. Apply to the Android application and its local-data, network,
  authentication, platform, privacy and resilience behavior.
- **NIST SP 800-218 SSDF v1.1:** secure software development practices across
  the SDLC; use as a process baseline, not a certification.
- **Android security guidance:** secure communication, minimal permissions,
  safe inter-app/platform behavior, app integrity and data storage.
- **Google Play target API and Android app-signing guidance:** release API
  requirements, production key handling, Play App Signing and release
  distribution.
- **W3C WCAG 2.2:** testable accessibility criteria for the web/console and
  relevant mobile experiences.
- **OWASP API Security Top 10:** use as a review checklist alongside server
  authorization, tenant isolation, validation, abuse controls and workflow
  invariants.
- **India privacy/legal review:** engage qualified counsel to confirm DPDP
  applicability, current rules, customer contract obligations, retention and
  workforce/location-tracking expectations. This plan is not legal advice.

The prior web research was approved for public primary sources only. No
workspace files, credentials, or code were submitted. Findings are guidance,
not evidence that SmartFleet conforms.

## 4. Decisions required before implementation

Record and approve these decisions in a short architecture/product decision
log before broad code changes:

1. **Supported Android product:** Is the Jetpack Compose app the sole
   production client? If so, classify the Expo app and web simulator as demo
   assets or retire them. Decide whether a separate owner/admin mobile app is
   genuinely required.
2. **Canonical backend:** Select one of FastAPI, Node, or Supabase Edge
   Functions as the authoritative business API. Define whether Supabase is
   only persistence/auth/storage or a direct client data API. Do not retain
   three conflicting write paths without an explicit use case and contract.
3. **Canonical data model:** Choose shipment/trip terminology, identifiers,
   role/status enums, units, tenant/organization model, audit/event model and
   migration authority. Decide how to reconcile the SQL files and Room entities.
4. **Authentication and identity:** Define user provisioning, admin MFA,
   driver onboarding/approval, session issuance/rotation/revocation, password
   or PIN policy, recovery, account suspension, and role changes. Decide if
   Supabase Auth or the selected API owns the identity lifecycle.
5. **Customer deployment model:** Confirm public Play, private Managed Play,
   MDM, or approved private distribution; supported regions/devices; service
   availability expectations; data residency and customer SLAs.
6. **Business/privacy boundaries:** Identify organization tenants, location
   visibility and retention, POD ownership, driver notice/consent, and who
   can access driver or consignee personal data.
7. **Operational targets:** With fleet operators and customers, define
   availability, recovery objectives, location freshness, offline behavior,
   crash/ANR, latency, battery and support targets from measured baselines.
   Do not copy unverified figures from `health_check.md` or `FUTURE_UPGRADES.md`.

## 5. Phased implementation plan

Phases are ordered by dependency and risk, not calendar estimate. Owners below
are roles to assign, not named people. Work does not advance through a gate
because a phase is “done” on a schedule; it advances when its evidence is
reviewed and accepted.

### Phase 0 — Establish product truth and contain release risk (P0)

**Suggested owners:** Product/Operations lead, Android lead, Platform
architect, Security lead, Release engineer.

- Freeze the current APK/update feed while the debug signing identity and
  checksum mismatch are unresolved. Identify distribution and signing-key
  history; rotate or invalidate exposed keys as appropriate.
- Build an artifact inventory: APK SHA-256, package ID, version, SDK levels,
  manifest permissions, signing certificate, dependency inventory, build
  source/tag, and update metadata. Preserve evidence and do not install
  unverified releases.
- Choose the production client, canonical API, database/schema and
  distribution channel from the decisions above. Mark prototype/demo
  repositories and sample endpoints clearly.
- Create an environment/data classification map: local, test, staging,
  production; PII, precise location, POD images/signatures, credentials,
  telemetry, financial/allowance data; retention/access requirements.
- Create a threat model and abuse-case inventory covering driver accounts,
  dispatch/admin actions, shipment ownership, location feeds, receiver OTP,
  POD evidence, update delivery, tenant boundaries, and operations access.
- Capture a reproducible baseline for current build/test status, APIs,
  database schema, deployment and real user workflows. Do not interpret
  test/example artifacts as production proof.

**Exit gate:** Signed decision record; documented threat/data-flow model; known
release artifact and signing lineage; update channel disabled or controlled;
no production rollout from the current debug-signed APK.

### Phase 1 — Close critical security, privacy and integrity gaps (P0)

**Suggested owners:** Security lead, backend lead, Android lead, privacy/legal
reviewer, QA.

- Conduct an authorized source security review and produce a prioritized
  finding register with severity, exploit preconditions, evidence, owner,
  remediation, and regression test. Follow with authorized testing only in a
  controlled staging environment.
- Remove all default/demo accounts, credentials, static OTPs, sample personal
  data and production-included test endpoints from release builds. Audit
  repository history and rotate credentials if any signing key, secret,
  token or database credential was exposed.
- Replace custom/default auth behavior with one reviewed identity/session
  design. Require strong admin authentication (MFA where supported), secure
  revocation/expiry, server-side role and account-status enforcement, and
  secure storage of client session material.
- Add server-side record-level and tenant-level authorization to every API
  operation; validate authenticated subject, role, organization and shipment
  assignment rather than trusting IDs sent by clients. Add RLS policies where
  Supabase is used; test them with anonymous, driver, dispatcher, admin, and
  cross-tenant identities.
- Redesign OTP generation/verification: cryptographic randomness, shipment
  and recipient binding, expiry, attempt limits, server-side state, safe
  storage, rate limiting, non-disclosure in responses/logs, replay prevention,
  and an audited and permission-checked administrative override.
- Secure POD and media workflows: server authorization, strict content
  inspection and size limits, private object storage, safe file naming,
  short-lived access links, SVG sanitization/non-execution, retention/deletion,
  and auditability.
- Correct API transport and CORS policy; validate request schemas and
  coordinates; bound request size and expensive queries; apply abuse controls
  to login, availability, OTP, uploads, telemetry and admin actions; redact
  sensitive logs and return non-sensitive errors.
- Replace OTA/sideload configuration with the approved channel. If custom
  distribution is approved, verify signed metadata and APK signing certificate
  before install; validate version, package and anti-downgrade policy.
- Minimize Android permission scope, make location use transparent, implement
  correct foreground/background behavior for the selected SDK, and exclude
  auth/POD/location data from inappropriate backup and diagnostics paths.

**Exit gate:** No unresolved critical/high findings; negative authorization
tests pass for every protected resource and role; secrets and production
signing are controlled; OTP/POD and release-integrity tests pass; privacy/data
owners approve tracking and retention behavior.

### Phase 2 — Consolidate backend, API and data integrity (P0/P1)

**Suggested owners:** Platform architect, backend lead, database engineer,
Android lead.

- Select the canonical backend and retire or isolate unused Node/FastAPI/Edge
  routes. Remove local-memory or synthetic production fallback behavior.
- Publish an OpenAPI contract covering login/session lifecycle, driver
  onboarding/approval, dispatch, trips/shipments, state transitions,
  telemetry, POD, alerts, team/admin controls, health and releases.
- Normalize table/entity fields, IDs, timestamps/time zones, units, error
  shapes, enum/status names and pagination across Android, API, console and
  database. Use schema validation and generated/contract-tested clients where
  practical.
- Define the legal shipment state machine, including idempotent retries,
  duplicate commands, cancel/reassign/decline paths, valid actors, allowed
  transitions, immutable event history, version/conflict handling and audit
  events. Reject invalid transitions at the server boundary.
- Establish version-controlled forward database migrations and tested
  rollback/forward-recovery steps. Reconcile all current schema/seed files.
  Keep realistic sanitized fixtures in test-only setup, not production
  migrations.
- Implement durable offline work on Android: outbox records with stable
  idempotency keys, retry/backoff, server acknowledgement, conflict resolution,
  lifecycle-safe work scheduling, sync-state visibility and bounded local
  retention. Never show “synced” when a request failed.
- Choose telemetry sampling, batching, accuracy/freshness, device battery
  behavior, retention and access from operational requirements. Separate
  current driver location from historical location events.
- Design tenant/org boundaries now if commercial multi-tenancy is a
  requirement; apply `tenant_id` and policy constraints consistently before
  customer data is onboarded.

**Exit gate:** One contract, one write authority and one migration history;
contract tests pass; all state changes and sync retries are replay-safe;
cross-tenant tests pass; schema backup/restore and migration tests pass.

### Phase 3 — Make core Android workflows production-functional (P1)

**Suggested owners:** Android lead, backend lead, Product/Operations, QA.

- Establish release/debug variants with separate endpoints and non-production
  fixtures. Configure stable application identity, target SDK required by the
  chosen store/channel, production signing, R8/minification policy, dependency
  review, build provenance, and explicit release configuration.
- Replace ad-hoc app-level object construction with a testable dependency
  composition pattern consistent with the final codebase. Keep persistence,
  DTOs and API services behind repository boundaries; model loading/success/
  failure explicitly and surface sync errors.
- Define Room schema export and real migrations. Add tests for upgrades with
  realistic old database snapshots. Ensure destructive migration is never a
  silent production fallback.
- Implement sign-in, session persistence/revocation, onboarding, pending
  approval, driver/admin role navigation and logout against the real service.
  Clear session and sensitive local data as required after logout or account
  suspension.
- Verify dispatch, accept/decline, loading, transit, arrival, cancellation,
  reassignment, delivery, OTP, admin override, alert, profile and driver
  approval workflows end-to-end. Use server-confirmed results as authority.
- Implement location tracking with a clear active-tracking state, appropriate
  foreground notification/service behavior, permission denial/revocation
  states, freshness/accuracy handling, offline queueing and stop conditions.
  Do not collect location outside the agreed trip window.
- Make map/route output clearly indicate when position is stale, approximate,
  unavailable, or simulated. Do not present straight-line estimates as
  verified road routing or road-safety advice.
- Define crash reporting and diagnostics with redaction, consent/notice where
  required, retention, access controls and an opt-out/support process.

**Exit gate:** Core driver and dispatcher workflows pass on supported physical
devices using the production-like staging backend; offline and process-death
recovery pass; no simulation/demo data appears in release variants.

### Phase 4 — Build a meaningful test and accessibility program (P1)

**Suggested owners:** QA lead, Android lead, backend lead, accessibility
reviewer.

- Add focused unit tests for authentication/session state, status-machine
  invariants, repository error mapping, OTP edge cases, offline replay,
  conflicts, retention and role/tenant authorization.
- Add backend integration tests against disposable databases and object
  storage. Test anonymous access, unauthorized role, cross-user access,
  cross-tenant access, concurrent duplicate commands, invalid input, limits,
  and expected audit events.
- Add Android Room migration, repository, ViewModel and Compose tests, plus a
  small number of full navigation/DI/device integration tests. Add API contract
  tests for the actual Android app against the chosen backend.
- Replace mock-only “success” assertions with clear expected errors when a
  network or backend operation fails. Keep demo fixtures isolated from
  production and prevent test helpers from being published.
- Add release-build checks for manifest permissions, package ID, target SDK,
  signing certificate, embedded secrets/demo markers, APK digest, dependency
  inventory and metadata consistency.
- Establish CI checks for formatting/lint, type/build, focused tests,
  dependency/license review, secret scanning, SAST, API/schema checks and
  signed artifact provenance. Make protected branch/release approval rules
  explicit.
- Audit English and Malayalam copy, numerals, date/time/units, TalkBack
  labels/order, dynamic text, contrast, keyboard behavior (console), touch
  targets, error announcements, reduced motion and focus management.
- Perform usability sessions with drivers and dispatchers, including users
  with limited digital literacy. Test the app mounted in realistic vehicle
  conditions without encouraging unsafe interaction while driving.

**Exit gate:** Test results are repeatable in CI, critical business/security
paths have meaningful regression tests, WCAG 2.2 AA web/console issues are
resolved or explicitly tracked, and Android accessibility is validated with
assistive technology and human review.

### Phase 5 — Production operations, governance and release readiness (P1)

**Suggested owners:** SRE/DevOps, Security, Support/Operations, Product,
Privacy/Legal, Release manager.

- Define SLOs and service indicators from customer impact and measured
  staging/load baselines: API availability/latency, freshness of active
  location, successful synchronization, crash/ANR rates, battery/network
  budgets, and notification delivery. Assign alert thresholds and escalation
  owners.
- Deploy isolated development, staging and production environments with
  least-privilege service identities, managed secrets, configuration
  validation, network restrictions, managed TLS, resource limits and protected
  administrative access.
- Add structured logs/metrics/traces with correlation IDs and privacy-safe
  fields. Never log passwords/PINs, OTPs, bearer tokens, full POD artifacts or
  unnecessary exact location.
- Document support hours, incident classification, privacy/security incident
  escalation, customer communication, vulnerability disclosure, access
  request/removal, account/device revocation and release rollback.
- Set up encrypted backups, retention, restore drills, RPO/RTO and data
  deletion processes. Confirm telemetry/POD retention and evidence preservation
  with business/legal owners.
- Establish change management: ticket/requirements, peer review, security and
  privacy impact review, schema/API migration approval, staging sign-off,
  production rollout, monitoring window, rollback criteria and post-incident
  learning.
- Produce a software bill of materials (SBOM), dependency update policy,
  vulnerability response SLA, release attestations and customer-facing
  support/version policy.
- Review compliance obligations with qualified legal/security professionals.
  Do not represent a DPDP, ISO 27001, SOC 2, AIS-140, GST, WCAG, or other
  compliance/certification result without scope, evidence and appropriate
  assessment.

**Exit gate:** Release candidate has approved evidence and named operational
owners; staging restore/rollback and incident exercises pass; no unsupported
compliance claims remain in product or sales materials.

### Phase 6 — Premium experience and measured scale (P2)

**Suggested owners:** Product design, Android, Backend/Data, Operations, QA.

- Refine a coherent premium design system only after workflow correctness and
  reliability are established. Ensure every state has loading, empty, stale,
  offline, denied, retry and error feedback.
- Prioritize large clear driver controls, Malayalam/English parity, accessible
  contrast and text scaling, one-handed operation, haptics/audio that can be
  disabled, and minimal interaction while driving.
- Make dispatcher views actionable and traceable: role-specific information,
  searchable fleet data, clear telemetry age, event history, confirmation for
  destructive/admin actions, and accessible keyboard workflows.
- Profile release builds on representative low/mid-range devices and
  production-like data. Optimize startup, list/map rendering, GPS battery,
  sync data, memory, API latency and offline recovery against agreed budgets.
- Add realtime subscriptions, MapLibre/offline maps, PostGIS/geofencing,
  Timescale/time-series storage, MQTT, SMS/WhatsApp, voice AI, OCR, FASTag or
  predictive analytics only after requirements, vendors, privacy/security
  review, legal approval, operational ownership and measured benefit are
  established.

**Exit gate:** Premium UX improvements are backed by driver/dispatcher
feedback, accessibility checks, performance profiles and supportable operations;
new infrastructure has a documented cost/benefit and failure-mode review.

## 6. Enterprise operating etiquette and decision rights

- **Product/Operations:** owns workflow policy, roles, driver safety, service
  expectations and whether each feature solves a real operating need.
- **Engineering:** owns implementation quality, contracts, maintainability,
  migration safety, automated tests and honest technical status.
- **Security/Privacy:** reviews threats, data minimization, access, incident
  controls, retention and customer/regulatory obligations; has authority to
  block unsafe releases.
- **QA:** independently verifies acceptance criteria and failure paths; a
  green build alone is not functional sign-off.
- **SRE/Release:** owns reproducible builds, signing, environment separation,
  monitoring, restore/rollback and production release evidence.
- **Legal/Compliance:** confirms legal interpretation and customer-specific
  commitments; engineering must not self-certify.

For every substantial change, maintain a ticket/decision, named owner,
acceptance criteria, review, test evidence, deployment plan and rollback path.
Escalate incidents promptly; preserve evidence; limit access to affected
personal data; communicate factually; record follow-up actions without
assigning blame to drivers or individual contributors.

## 7. Definition of production-ready

Production rollout is allowed only when all of the following are true:

- A named production Android artifact is traceable to reviewed source and
  repeatable CI; its package, version, target SDK, signature, digest and
  release metadata are internally consistent and channel-compliant.
- No debug signing, default/demo credentials, fixed OTP, placeholder secret,
  open demo endpoint, unapproved package installer request or test identity is
  present in the production artifact/configuration.
- A single backend/API and schema is authoritative; all important workflows
  work against it, with server-side authorization and tenant isolation.
- Driver/admin/receiver workflows pass functional, negative authorization,
  offline, migration, duplicate/retry, accessibility and device tests.
- Location and POD data have purpose, notice, access, retention and deletion
  controls. Operational and legal owners approve the model.
- Monitoring, support, incident response, backup/restore, rollback, access
  revocation and vulnerability response are exercised and owned.
- Performance/reliability claims are based on repeatable production-like
  measurements and agreed requirements. Open risks are disclosed and accepted
  by accountable business owners.

## 8. Sources

Public primary sources retrieved on 2026-12-04:

1. [OWASP MASVS](https://mas.owasp.org/MASVS/) — mobile security control
   groups.
2. [OWASP MASTG](https://mas.owasp.org/MASTG/) — mobile verification/test
   methodology.
3. [NIST SP 800-218 SSDF v1.1](https://csrc.nist.gov/pubs/sp/800/218/final) —
   secure software development lifecycle practices.
4. [Android security best practices](https://developer.android.com/privacy-and-security/security-best-practices)
   and [Android security tips](https://developer.android.com/privacy-and-security/security-tips).
5. [Google Play target API requirements](https://developer.android.com/google/play/requirements/target-sdk)
   — check current requirements and distribution exceptions at release time.
6. [Android app signing](https://developer.android.com/studio/publish/app-signing)
   — signing keys, Play App Signing and upload keys.
7. [W3C WCAG 2.2](https://www.w3.org/TR/WCAG22/) — web content accessibility.
8. [OWASP API Security Project](https://owasp.org/www-project-api-security/)
   — API security risk taxonomy; direct page retrieval was unavailable during
   this research, so use the current official project material when conducting
   the detailed API review.
