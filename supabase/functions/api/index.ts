// Supabase Edge Function: SmartFleet API
// Hosted 24/7 on Supabase Edge Network (Deno)

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.48.1";
import * as bcrypt from "https://esm.sh/bcryptjs@2.4.3";

const hasher: any = (bcrypt as any).default || bcrypt;

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const JWT_SECRET = Deno.env.get("JWT_SECRET") ?? Deno.env.get("SUPABASE_JWT_SECRET") ?? "";

if (!SUPABASE_URL || !SUPABASE_SERVICE_ROLE_KEY || !JWT_SECRET) {
  throw new Error("Missing required Supabase Edge Function secrets: SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY, or JWT_SECRET");
}

const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY);

const ALLOWED_ORIGINS = (Deno.env.get("ALLOWED_ORIGINS") ?? "https://smart-fleeet.vercel.app,https://jishnupg-opencode-cli.hf.space,http://localhost:5173,http://127.0.0.1:5173")
  .split(",")
  .map((o) => o.trim())
  .filter(Boolean);

function getCorsHeaders(req?: Request) {
  const origin = req?.headers.get("Origin") ?? "";
  const isAllowed = ALLOWED_ORIGINS.includes(origin) || origin.endsWith(".vercel.app");
  const allowOrigin = isAllowed ? origin : ALLOWED_ORIGINS[0];
  return {
    "Access-Control-Allow-Origin": allowOrigin,
    "Access-Control-Allow-Methods": "GET, POST, PUT, PATCH, DELETE, OPTIONS",
    "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, client-request-id, x-request-id",
    "Vary": "Origin",
  };
}

const corsHeaders = getCorsHeaders();

const FCM_SERVICE_ACCOUNT_RAW = Deno.env.get("FCM_SERVICE_ACCOUNT") ?? "";

async function getFcmAccessToken(sa: { client_email: string; private_key: string }): Promise<string | null> {
  try {
    const now = Math.floor(Date.now() / 1000);
    const header = base64url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
    const claim = base64url(
      JSON.stringify({
        iss: sa.client_email,
        scope: "https://www.googleapis.com/auth/firebase.messaging",
        aud: "https://oauth2.googleapis.com/token",
        iat: now,
        exp: now + 3600,
      })
    );
    const pemBody = sa.private_key
      .replace(/-----BEGIN PRIVATE KEY-----/, "")
      .replace(/-----END PRIVATE KEY-----/, "")
      .replace(/\s+/g, "");
    const keyDer = Uint8Array.from(atob(pemBody), (c) => c.charCodeAt(0));
    const cryptoKey = await crypto.subtle.importKey(
      "pkcs8",
      keyDer,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["sign"]
    );
    const sig = await crypto.subtle.sign(
      "RSASSA-PKCS1-v1_5",
      cryptoKey,
      new TextEncoder().encode(`${header}.${claim}`)
    );
    const jwt = `${header}.${claim}.${base64url(String.fromCharCode(...new Uint8Array(sig)))}`;
    const res = await fetch("https://oauth2.googleapis.com/token", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: `grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion=${jwt}`,
    });
    const data = await res.json();
    return data.access_token ?? null;
  } catch {
    return null;
  }
}

async function sendFcmToUsers(
  userIds: string[],
  title: string,
  body: string,
  data: Record<string, string>
) {
  if (!FCM_SERVICE_ACCOUNT_RAW || userIds.length === 0) return;
  try {
    const sa = JSON.parse(FCM_SERVICE_ACCOUNT_RAW);
    const accessToken = await getFcmAccessToken(sa);
    if (!accessToken) return;
    const { data: tokens } = await supabase
      .from("device_tokens")
      .select("id, token")
      .in("user_id", userIds)
      .is("revoked_at", null);
    if (!tokens || tokens.length === 0) return;
    const endpoint = `https://fcm.googleapis.com/v1/projects/${sa.project_id}/messages:send`;
    await Promise.allSettled(
      tokens.map(async (row: { id: string; token: string }) => {
        const res = await fetch(endpoint, {
          method: "POST",
          headers: {
            Authorization: `Bearer ${accessToken}`,
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            message: {
              token: row.token,
              notification: { title, body },
              data,
            },
          }),
        });
        if (res.status === 404 || res.status === 410) {
          await supabase.from("device_tokens").update({ revoked_at: new Date().toISOString() }).eq("id", row.id);
        }
      })
    );
  } catch {
    // Non-blocking: business transaction already committed
  }
}

// Helper: base64url encode
function base64url(str: string): string {
  return btoa(str).replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}

// Helper: Create JWT
async function generateJwt(payload: Record<string, unknown>, secret: string): Promise<string> {
  const encoder = new TextEncoder();
  const header = { alg: "HS256", typ: "JWT" };
  const encodedHeader = base64url(JSON.stringify(header));
  const encodedPayload = base64url(JSON.stringify(payload));
  const data = `${encodedHeader}.${encodedPayload}`;

  const key = await crypto.subtle.importKey(
    "raw",
    encoder.encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );

  const signature = await crypto.subtle.sign("HMAC", key, encoder.encode(data));
  const encodedSignature = base64url(String.fromCharCode(...new Uint8Array(signature)));
  return `${data}.${encodedSignature}`;
}

// Helper: verify JWT signature and expiration, then return user payload
async function getUserFromAuthHeader(req: Request) {
  const authHeader = req.headers.get("Authorization");
  if (!authHeader || !authHeader.startsWith("Bearer ")) return null;
  const token = authHeader.split(" ")[1];
  try {
    const parts = token.split(".");
    if (parts.length !== 3) return null;

    const encoder = new TextEncoder();
    const data = parts[0] + "." + parts[1];
    const sigBase64 = parts[2].replace(/-/g, "+").replace(/_/g, "/");
    const sigPad = sigBase64.padEnd(sigBase64.length + (4 - (sigBase64.length % 4)) % 4, "=");
    const sigBinary = atob(sigPad);
    const sigBytes = new Uint8Array(sigBinary.length);
    for (let i = 0; i < sigBinary.length; i++) {
      sigBytes[i] = sigBinary.charCodeAt(i);
    }

    const key = await crypto.subtle.importKey(
      "raw",
      encoder.encode(JWT_SECRET),
      { name: "HMAC", hash: "SHA-256" },
      false,
      ["verify"]
    );

    const isValid = await crypto.subtle.verify("HMAC", key, sigBytes, encoder.encode(data));
    if (!isValid) return null;

    const payloadBase64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
    const payloadPad = payloadBase64.padEnd(payloadBase64.length + (4 - (payloadBase64.length % 4)) % 4, "=");
    const payload = JSON.parse(atob(payloadPad));

    if (typeof payload.exp === "number" && Date.now() >= payload.exp * 1000) {
      return null;
    }

    return payload;
  } catch {
    return null;
  }
}

function jsonResponse(data: unknown, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      ...corsHeaders,
      "Content-Type": "application/json",
    },
  });
}

function errorResponse(message: string, status = 400) {
  return jsonResponse({ error: true, message }, status);
}

Deno.serve(async (req: Request) => {
  // CORS Preflight
  if (req.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: corsHeaders });
  }

  const url = new URL(req.url);
  let path = url.pathname
    .replace(/^\/functions\/v1\/api/, "")
    .replace(/^\/functions\/v1/, "")
    .replace(/^\/api\/v1/, "")
    .replace(/^\/api/, "");
  if (!path.startsWith("/")) path = "/" + path;
  if (path === "") path = "/";

  try {
    // 1. HEALTH CHECK
    if (req.method === "GET" && (path === "/" || path === "/health")) {
      return jsonResponse({
        status: "ok",
        service: "SmartFleet API",
        runtime: "Supabase Edge Functions",
        timestamp: new Date().toISOString(),
      });
    }

    // 2. ADMIN LOGIN (Email & Password)
    if (req.method === "POST" && (path === "/auth/login" || path === "/auth/admin/login")) {
      const body = await req.json();
      const { email, password } = body;
      if (!email || !password) return errorResponse("Email and password required", 400);

      const identifier = (email || "").trim();
      let userQuery = supabase.from("users").select("*");
      if (identifier.includes("@")) {
        userQuery = userQuery.eq("email", identifier.toLowerCase());
      } else {
        userQuery = userQuery.or(`email.eq.${identifier.toLowerCase()},phone.eq.${identifier}`);
      }
      const { data: user, error } = await userQuery.single();

      if (error || !user) return errorResponse("Invalid email or password", 401);
      if (!["super_admin", "dispatcher", "admin"].includes(user.role)) {
        return errorResponse("Access denied: Admin credentials required", 403);
      }

      let match = false;
      if (user.password_hash === password || user.pin_hash === password) {
        match = true;
      } else if (user.password_hash) {
        match = await hasher.compare(password, user.password_hash).catch(() => false);
      }

      if (!match) return errorResponse("Invalid email or password", 401);

      const now = Math.floor(Date.now() / 1000);
      const tokenPayload = {
        sub: user.id,
        email: user.email,
        role: user.role,
        aud: "authenticated",
        iat: now,
        exp: now + 60 * 60 * 24 * 7,
      };

      const accessToken = await generateJwt(tokenPayload, JWT_SECRET);
      return jsonResponse({
        accessToken,
        refreshToken: "refresh_" + crypto.randomUUID(),
        expiresIn: 604800,
        user: {
          id: user.id,
          name: user.name,
          phone: user.phone || "",
          email: user.email,
          role: user.role,
          language: "en",
          theme: "indigo",
        },
      });
    }

    // 3. DRIVER LOGIN (Phone & Password)
    if (req.method === "POST" && (path === "/auth/driver/login" || path === "/auth/driver/login-pin")) {
      const body = await req.json();
      const { phone, password, pin, deviceModel, fcmToken } = body;
      const pwd = password || pin;
      if (!phone || !pwd) return errorResponse("Phone and password required", 400);

      const cleanPhone = phone.replace(/\D/g, "").slice(-10);
      const { data: user, error } = await supabase
        .from("users")
        .select("*")
        .eq("phone", cleanPhone)
        .eq("role", "driver")
        .single();

      if (error || !user) return errorResponse("Driver not found. Please check phone number or register.", 401);

      if (user.status === "pending_verification") {
        return errorResponse("Your registration is pending approval by admin / അഡ്മിൻ്റെ അനുമതിക്കായി കാത്തിരിക്കുന്നു", 403);
      }
      if (user.status === "suspended" || user.status === "blocked") {
        return errorResponse("Your account has been suspended. Contact office.", 403);
      }

      let match = false;
      if (user.password_hash) {
        match = await hasher.compare(pwd, user.password_hash).catch(() => false);
      } else if (user.pin_hash) {
        match = await hasher.compare(pwd, user.pin_hash).catch(() => false);
      }

      if (!match) return errorResponse("Invalid password / തെറ്റായ പാസ്‌വേഡ്", 401);

      await supabase
        .from("users")
        .update({
          device_id: deviceModel || user.device_id,
          fcm_token: fcmToken || user.fcm_token,
          last_seen_at: new Date().toISOString(),
        })
        .eq("id", user.id);

      const now = Math.floor(Date.now() / 1000);
      const tokenPayload = {
        sub: user.id,
        phone: user.phone,
        role: "driver",
        aud: "authenticated",
        iat: now,
        exp: now + 60 * 60 * 24 * 30,
      };

      const accessToken = await generateJwt(tokenPayload, JWT_SECRET);
      return jsonResponse({
        accessToken,
        refreshToken: "refresh_" + crypto.randomUUID(),
        expiresIn: 2592000,
        user: {
          id: user.id,
          name: user.name,
          phone: user.phone,
          role: "driver",
          plate: user.plate || "",
          license: user.license || "",
          language: "en",
        },
      });
    }

    // 4. DRIVER SELF-REGISTRATION (With Password)
    // 3b. REAL-TIME FIELD AVAILABILITY CHECK (phone, plate, license)
    if (req.method === "GET" && path === "/auth/check-availability") {
      const cleanPhone = (url.searchParams.get("phone") ?? "").replace(/\D/g, "").slice(-10);
      const cleanPlate = (url.searchParams.get("plate") ?? "").toUpperCase().trim();
      const cleanLicense = (url.searchParams.get("license") ?? "").toUpperCase().trim();

      let phoneExists = false;
      let plateExists = false;
      let licenseExists = false;

      if (cleanPhone.length === 10) {
        const { data } = await supabase.from("users").select("id").eq("phone", cleanPhone).maybeSingle();
        phoneExists = Boolean(data);
      }
      if (cleanPlate.length >= 4) {
        const { data } = await supabase.from("drivers").select("user_id").eq("vehicle_plate", cleanPlate).maybeSingle();
        plateExists = Boolean(data);
      }
      if (cleanLicense.length >= 4) {
        const { data } = await supabase.from("drivers").select("user_id").eq("license_no", cleanLicense).maybeSingle();
        licenseExists = Boolean(data);
      }

      return jsonResponse({ phoneExists, plateExists, licenseExists });
    }

    // 3c. REGISTER / REVOKE DEVICE TOKEN (FCM)
    if (req.method === "POST" && path === "/auth/device-token") {
      const authUser = await getUserFromAuthHeader(req);
      if (!authUser) return errorResponse("Authentication required", 401);
      const body = await req.json();
      const { installationId, token, platform = "android" } = body;
      if (!installationId || !token) {
        return errorResponse("installationId and token are required", 400);
      }
      const { error } = await supabase.from("device_tokens").upsert(
        {
          user_id: authUser.sub,
          installation_id: String(installationId),
          token: String(token),
          platform: String(platform),
          last_seen_at: new Date().toISOString(),
          revoked_at: null,
        },
        { onConflict: "user_id,installation_id" }
      );
      if (error) return errorResponse("Failed to save device token: " + error.message, 500);
      return jsonResponse({ success: true });
    }

    if (req.method === "POST" && path === "/auth/logout") {
      const authUser = await getUserFromAuthHeader(req);
      if (!authUser) return errorResponse("Authentication required", 401);
      const body = await req.json().catch(() => ({}));
      if (body.installationId) {
        await supabase
          .from("device_tokens")
          .update({ revoked_at: new Date().toISOString() })
          .eq("user_id", authUser.sub)
          .eq("installation_id", String(body.installationId));
      }
      return jsonResponse({ success: true });
    }

    if (req.method === "POST" && path === "/auth/driver/register") {
      const body = await req.json();
      const { fullName, phone, password, pin, vehicleReg = "", licenceNo = "" } = body;
      const pwd = password || pin;

      if (!fullName || !phone || !pwd) {
        return errorResponse("Full name, phone, and password are required", 400);
      }

      const cleanPhone = phone.replace(/\D/g, "").slice(-10);
      if (cleanPhone.length < 10) {
        return errorResponse("Valid 10-digit phone number is required", 400);
      }

      const cleanPlate = vehicleReg.toUpperCase().trim();
      const cleanLicense = licenceNo.toUpperCase().trim();

      const { data: existingUser } = await supabase
        .from("users")
        .select("id")
        .eq("phone", cleanPhone)
        .maybeSingle();

      if (existingUser) {
        return errorResponse("A driver with this phone number is already registered.", 409);
      }

      if (cleanPlate) {
        const { data: existingPlate } = await supabase
          .from("drivers")
          .select("user_id")
          .eq("vehicle_plate", cleanPlate)
          .maybeSingle();
        if (existingPlate) {
          return errorResponse("A driver with this vehicle plate is already registered.", 409);
        }
      }

      if (cleanLicense) {
        const { data: existingLicense } = await supabase
          .from("drivers")
          .select("user_id")
          .eq("license_no", cleanLicense)
          .maybeSingle();
        if (existingLicense) {
          return errorResponse("A driver with this license number is already registered.", 409);
        }
      }

      const passHash = await hasher.hash(pwd, 10);
      const userId = crypto.randomUUID();

      const { error: userError } = await supabase.from("users").insert({
        id: userId,
        phone: cleanPhone,
        name: fullName.trim(),
        role: "driver",
        password_hash: passHash,
        pin_hash: passHash,
        status: "pending_verification",
        plate: cleanPlate,
        license: cleanLicense,
        created_at: new Date().toISOString(),
      });

      if (userError) {
        return errorResponse("Failed to create driver account: " + userError.message, 500);
      }

      const { error: driverError } = await supabase.from("drivers").insert({
        user_id: userId,
        name: fullName.trim(),
        phone: cleanPhone,
        vehicle_plate: vehicleReg.toUpperCase().trim(),
        license_no: licenceNo.toUpperCase().trim(),
        status: "pending_verification",
        availability: "available",
      });

      if (driverError) {
        return errorResponse("Failed to save driver profile: " + driverError.message, 500);
      }

      const { data: admins } = await supabase
        .from("users")
        .select("id")
        .in("role", ["super_admin", "dispatcher", "admin"])
        .eq("status", "active");
      const adminIds = (admins ?? []).map((a: { id: string }) => a.id);
      await sendFcmToUsers(
        adminIds,
        "New Driver Registration",
        `${fullName.trim()} (${cleanPlate || cleanPhone}) is waiting for approval.`,
        { event_id: `reg_${userId}`, event_type: "driver_registered", entity_id: userId }
      );

      return jsonResponse(
        {
          message: "Registration submitted successfully. Pending admin approval. / രജിസ്ട്രേഷൻ പൂർത്തിയായി.",
          status: "pending_verification",
          userId: userId,
        },
        201
      );
    }

    // Helper: enforce admin/dispatcher role on /admin/* routes
    const requireAdmin = async () => {
      const authUser = await getUserFromAuthHeader(req);
      if (!authUser) return { error: errorResponse("Authentication required", 401), user: null };
      if (!["super_admin", "dispatcher", "admin"].includes(String(authUser.role ?? ""))) {
        return { error: errorResponse("Admin or dispatcher role required", 403), user: null };
      }
      return { error: null, user: authUser };
    };

    // 5. ADMIN: PENDING DRIVER APPROVALS
    if (req.method === "GET" && path === "/admin/drivers/pending") {
      const { error: authErr } = await requireAdmin();
      if (authErr) return authErr;

      const { data, error } = await supabase
        .from("drivers")
        .select("*")
        .eq("status", "pending_verification")
        .order("created_at", { ascending: false });

      if (error) return errorResponse(error.message, 500);
      return jsonResponse(data || []);
    }

    // 6. ADMIN: APPROVE DRIVER
    if (req.method === "POST" && path.match(/^\/admin\/drivers\/[^\/]+\/approve$/)) {
      const { error: authErr } = await requireAdmin();
      if (authErr) return authErr;

      const userId = path.split("/")[3];
      await supabase.from("drivers").update({ status: "active", availability: "available" }).eq("user_id", userId);
      await supabase.from("users").update({ status: "active" }).eq("id", userId);
      await sendFcmToUsers(
        [userId],
        "Account Approved",
        "Your SmartFleet driver account is now active.",
        { event_id: `approve_${userId}`, event_type: "driver_approved", entity_id: userId }
      );
      return jsonResponse({ success: true, message: "Driver approved successfully" });
    }

    // 7. ADMIN: REJECT DRIVER
    if (req.method === "POST" && path.match(/^\/admin\/drivers\/[^\/]+\/reject$/)) {
      const { error: authErr } = await requireAdmin();
      if (authErr) return authErr;

      const userId = path.split("/")[3];
      await supabase.from("drivers").update({ status: "inactive" }).eq("user_id", userId);
      await supabase.from("users").update({ status: "suspended" }).eq("id", userId);
      await sendFcmToUsers(
        [userId],
        "Application Update",
        "Your driver application was not approved. Please contact dispatch.",
        { event_id: `reject_${userId}`, event_type: "driver_rejected", entity_id: userId }
      );
      return jsonResponse({ success: true, message: "Driver application rejected" });
    }

    // 8. LIST ALL DRIVERS
    if (req.method === "GET" && path === "/admin/drivers") {
      const { error: authErr } = await requireAdmin();
      if (authErr) return authErr;

      const { data, error } = await supabase
        .from("drivers")
        .select("*")
        .order("created_at", { ascending: false });

      if (error) return errorResponse(error.message, 500);
      return jsonResponse(data || []);
    }

    // 9. LIST SHIPMENTS
    if (req.method === "GET" && path === "/shipments") {
      const authUser = await getUserFromAuthHeader(req);
      if (!authUser) return errorResponse("Authentication required", 401);
      const { data, error } = await supabase
        .from("shipments")
        .select("*")
        .order("created_at", { ascending: false });

      if (error) return errorResponse(error.message, 500);
      return jsonResponse(data || []);
    }

    // 10. DRIVER CURRENT JOB
    if (req.method === "GET" && path === "/driver/current-job") {
      const user = await getUserFromAuthHeader(req);
      if (!user?.sub) return errorResponse("Authentication required", 401);
      let query = supabase
        .from("shipments")
        .select("*")
        .not("status", "in", '("delivered","cancelled","failed")')
        .order("created_at", { ascending: false })
        .limit(1);

      query = query.or(`assigned_driver_id.eq.${user.sub},assigned_driver_phone.eq.${user.phone || ""}`);

      const { data, error } = await query.single();
      if (error || !data) {
        return jsonResponse({ activeJob: null, message: "No active shipment assigned" });
      }
      return jsonResponse({ activeJob: data });
    }

    // 11. DRIVER MILESTONE UPDATE & INSTANT NOTIFICATION
    if (req.method === "POST" && path.match(/^\/driver\/trips\/[^\/]+\/milestone$/)) {
      const user = await getUserFromAuthHeader(req);
      if (!user?.sub) return errorResponse("Authentication required", 401);
      const shipmentId = path.split("/")[3];
      const body = await req.json();
      const { milestone } = body;

      const validMilestones = ["accepted", "reached_pickup", "loaded", "in_transit", "transit", "reached_drop", "delivered"];
      if (!validMilestones.includes(milestone)) {
        return errorResponse("Invalid milestone: " + milestone, 400);
      }

      const updateData: Record<string, unknown> = {
        status: milestone,
        current_milestone: milestone,
        updated_at: new Date().toISOString()
      };
      const { data: updatedShipment, error } = await supabase
        .from("shipments")
        .update(updateData)
        .eq("id", shipmentId)
        .select("*")
        .single();

      if (error) return errorResponse(error.message, 500);

      // Instant Push Notification for Admin / Dispatcher
      const { data: admins } = await supabase.from("users").select("id").in("role", ["dispatcher", "super_admin", "admin"]);
      if (admins && admins.length > 0) {
        const notifs = admins.map((adm: any) => ({
          user_id: adm.id,
          shipment_id: shipmentId,
          title: `Milestone: ${milestone.toUpperCase()}`,
          message: `Trip ${shipmentId} updated to ${milestone}`,
          type: "milestone",
        }));
        await supabase.from("notifications").insert(notifs);
      }

      return jsonResponse({
        success: true,
        shipmentId,
        milestone,
        shipment: updatedShipment,
        recordedAt: new Date().toISOString(),
      });
    }

    // 12. ASSIGN TASK TO DRIVER & INSTANT PUSH NOTIFICATION
    if (req.method === "POST" && path.match(/^\/shipments\/[^\/]+\/assign$/)) {
      const shipmentId = path.split("/")[3];
      const body = await req.json();
      const { driverId, driverName, driverPhone, vehiclePlate } = body;

      const updateData: Record<string, unknown> = {
        assigned_driver_id: driverId,
        assigned_driver_name: driverName,
        assigned_driver_phone: driverPhone,
        assigned_vehicle_reg: vehiclePlate,
        status: "assigned",
        current_milestone: "assigned",
        updated_at: new Date().toISOString(),
      };

      const { data: shipment, error } = await supabase
        .from("shipments")
        .update(updateData)
        .eq("id", shipmentId)
        .select("*")
        .single();

      if (error) return errorResponse(error.message, 500);

      if (driverId) {
        await supabase.from("notifications").insert({
          user_id: driverId,
          shipment_id: shipmentId,
          title: "New Shipment Assigned",
          message: `Trip ${shipmentId}: ${shipment.origin} -> ${shipment.destination}`,
          type: "dispatch",
        });
      }

      return jsonResponse({ success: true, shipment });
    }

    // 13. TRACKING PINGS BATCH
    if (req.method === "POST" && path === "/tracking/pings") {
      const body = await req.json();
      const pings = Array.isArray(body) ? body : body.pings || [];
      if (pings.length > 0) {
        const rows = pings.map((p: any) => ({
          shipment_id: p.shipmentId || p.shipment_id || null,
          driver_id: p.driverId || p.driver_id || null,
          lat: Number(p.latitude || p.lat || 0),
          lng: Number(p.longitude || p.lng || 0),
          speed_kmh: Number(p.speed || p.speedKmh || p.speed_kmh || 0),
          bearing: Number(p.bearing || p.heading || 0),
          accuracy: Number(p.accuracy || 5.0),
          recorded_at: p.recordedAt || p.recorded_at || new Date().toISOString(),
        }));
        await supabase.from("location_pings").insert(rows);

        const latestPing = pings[pings.length - 1];
        const drvId = latestPing.driverId || latestPing.driver_id;
        if (drvId) {
          await supabase.from("drivers").update({
            current_lat: Number(latestPing.latitude || latestPing.lat || 0),
            current_lng: Number(latestPing.longitude || latestPing.lng || 0),
            speed_kmh: Number(latestPing.speed || latestPing.speedKmh || latestPing.speed_kmh || 0),
            last_seen_at: new Date().toISOString(),
          }).eq("user_id", drvId);
        }
      }
      return jsonResponse({ success: true, count: pings.length });
    }

    // 14. GET LIVE TRACKING FOR SHIPMENT
    if (req.method === "GET" && path.match(/^\/shipments\/[^\/]+\/tracking$/)) {
      const shipmentId = path.split("/")[3];
      const { data: pings, error } = await supabase
        .from("location_pings")
        .select("*")
        .eq("shipment_id", shipmentId)
        .order("recorded_at", { ascending: false })
        .limit(1);

      if (error || !pings || pings.length === 0) {
        return jsonResponse({ live: false, message: "No live coordinates yet" });
      }

      return jsonResponse({ live: true, ping: pings[0] });
    }

    // 15. PROOF OF DELIVERY (Authenticated + Server-Side OTP & State Verification)
    if (req.method === "POST" && path === "/proof_of_delivery") {
      const user = await getUserFromAuthHeader(req);
      if (!user) return errorResponse("Unauthorized", 401);

      const body = await req.json();
      const { shipmentId, receiverName, otp, signatureUrl, lat, lng } = body;
      if (!shipmentId || !otp || String(otp).trim().length < 4) {
        return errorResponse("Valid shipmentId and OTP (min 4 chars) are required", 400);
      }

      const { data: shipment, error: shipErr } = await supabase
        .from("shipments")
        .select("id, status, driver_id, delivery_otp")
        .eq("id", shipmentId)
        .single();

      if (shipErr || !shipment) return errorResponse("Shipment not found", 404);
      if (shipment.status === "delivered" || shipment.status === "cancelled") {
        return errorResponse("Shipment is already " + shipment.status, 409);
      }
      if (user.role === "driver" && shipment.driver_id !== user.id) {
        return errorResponse("Forbidden: shipment is not assigned to this driver", 403);
      }
      if (shipment.delivery_otp && String(otp).trim() !== String(shipment.delivery_otp).trim()) {
        return errorResponse("Invalid delivery OTP", 400);
      }

      const { data, error } = await supabase.from("proof_of_delivery").insert({
        shipment_id: shipmentId,
        receiver_name: receiverName,
        receiver_otp: String(otp).trim(),
        signature_url: signatureUrl,
        lat: lat ? Number(lat) : null,
        lng: lng ? Number(lng) : null,
        delivered_at: new Date().toISOString(),
      }).select().single();

      if (error) return errorResponse(error.message, 500);

      await supabase.from("shipments").update({
        status: "delivered",
        current_milestone: "delivered",
        updated_at: new Date().toISOString(),
      }).eq("id", shipmentId);

      return jsonResponse({ success: true, pod: data });
    }

    // 16. APP VERSION CHECK
    if (req.method === "GET" && (path === "/app/version" || path === "/releases/latest")) {
      return jsonResponse({
        flavor: "direct",
        versionCode: 1,
        versionName: "1.0.0",
        minSupportedVersionCode: 1,
        hasUpdate: false,
        isForced: false,
      });
    }

    return errorResponse(`Endpoint not found: ${req.method} ${path}`, 404);
  } catch (err: any) {
    return errorResponse(err?.message || "Internal server error", 500);
  }
});
