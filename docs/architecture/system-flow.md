# SmartFleet Canonical System Flow

## 1. Canonical Architecture
- **Android Client (`android/`):** Kotlin + Jetpack Compose (`com.aistudio.smartfleet.vhnklx`) with Room local cache (`schemas/` exported) and Retrofit/OkHttp (`SmartFleetEdgeApi`).
- **Web Console (`apps/console/`):** Vite + React dispatch & owner console.
- **Canonical Backend (`supabase/functions/api/index.ts`):** Deno Edge Function on Supabase (`mmxpbgslpxjojylkppbq`) enforcing JWT + RBAC (`requireAdmin()`), normalized 10-digit phone/plate/license uniqueness, and transactional state transitions.
- **Database & Storage:** Supabase PostgreSQL with RLS, `device_tokens`, `notifications`, and private POD storage.

## 2. Authentication & Session Path
1. Driver/Admin authenticates via `POST /auth/driver/login` or `POST /auth/login`.
2. Edge Function verifies `bcrypt` hash and account `status` (`active` required for full driver access; `pending_verification` restricted to review screen).
3. Server issues signed HS256 JWT (`exp` enforced). Client attaches `Authorization: Bearer <jwt>` on protected calls.

## 3. Event & Notification Flow
1. Authenticated mutation commits business state + `notifications` inbox row in PostgreSQL.
2. Trusted Edge Function resolves target recipients (`admin`/`dispatcher` or assigned `driver`) and their active `device_tokens`.
3. Server dispatches minimal FCM HTTP v1 wake payload (`event_id`, `event_type`, `entity_id`).
4. Android `FirebaseMessagingService` deduplicates by `event_id`, displays system-tray notification with deep-link `PendingIntent`, and refreshes authoritative state from the backend on open/resume.
