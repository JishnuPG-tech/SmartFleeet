const { createToken, verifyPin } = require("../auth");
const store = require("../store");
const { authLimiter, getClientIp, safeCompare, sanitizeInput, recordAuditEvent } = require("../security");

function authRoutes(router) {
  /**
   * POST /api/auth/login
   * Body: { phone, email, pin, password }
   * Returns: { user, token }
   */
  router.post("/auth/login", async (req, res) => {
    const ip = getClientIp(req);
    const limitCheck = authLimiter.isLimited(ip);
    if (limitCheck.limited) {
      recordAuditEvent({ action: "LOGIN_RATE_LIMITED", actor: ip, status: "BLOCKED" });
      res.setHeader("Retry-After", String(limitCheck.retryAfterSec));
      return res.status(429).json({
        error: "Too Many Requests",
        message: "Too many authentication attempts from this IP. Please wait " + limitCheck.retryAfterSec + " seconds before trying again.",
      });
    }

    try {
      const sanitized = sanitizeInput(req.body) || {};
      const { phone, email, pin, password } = sanitized;
      const cred = (email || phone || "").trim();
      const secret = (password || pin || "").trim();

      if (!cred || !secret) {
        return res.status(400).json({
          error: "Bad Request",
          message: "Both username (email/phone) and password are required",
        });
      }

      // Input length guard
      if (cred.length > 100 || secret.length > 100) {
        return res.status(400).json({ error: "Bad Request", message: "Invalid credential length" });
      }

      const user = cred.includes("@")
        ? await store.findUserByEmail(cred)
        : await store.findUserByPhone(cred);

      if (!user) {
        recordAuditEvent({ action: "LOGIN_FAILED", actor: cred, ip, status: "USER_NOT_FOUND" });
        return res.status(401).json({
          error: "Unauthorized",
          message: "Account not registered. Please check credentials or contact fleet dispatch.",
        });
      }

      // Timing-safe secret verification
      const isPlainMatch = safeCompare(secret, user.pin_hash || "");
      const isBcryptMatch = verifyPin ? verifyPin(secret, user.pin_hash || "") : false;
      const isValid = isPlainMatch || isBcryptMatch;

      if (!isValid) {
        recordAuditEvent({ action: "LOGIN_FAILED", actor: cred, ip, status: "INVALID_SECRET" });
        return res.status(401).json({
          error: "Unauthorized",
          message: "Invalid credentials. Please check your password or 4-digit PIN.",
        });
      }

      // Check account status
      if (user.status === "pending_verification") {
        recordAuditEvent({ action: "LOGIN_BLOCKED", actor: cred, ip, status: "PENDING_VERIFICATION" });
        return res.status(403).json({
          error: "Forbidden",
          message: "Account is pending verification by Fleet Admin. Please wait for dispatch approval.",
          status: "pending_verification",
        });
      }

      const tokenPayload = {
        id: user.id,
        phone: user.phone,
        role: user.role,
        name: user.name,
      };

      const token = createToken(tokenPayload);

      recordAuditEvent({ action: "LOGIN_SUCCESS", actor: cred, ip, status: "SUCCESS", role: user.role });

      return res.status(200).json({
        success: true,
        user: {
          id: user.id,
          name: user.name,
          phone: user.phone,
          role: user.role,
          status: user.status,
          plate: user.plate,
          license: user.license,
        },
        token,
      });
    } catch (err) {
      console.error("[Auth API] Login error:", err);
      return res.status(500).json({ error: "Internal Server Error", message: "Authentication processing failed" });
    }
  });

  /**
   * POST /api/auth/register
   * Body: { name, phone, plate, license, pin }
   * Returns: { success: true, message, user }
   */
  router.post("/auth/register", async (req, res) => {
    const ip = getClientIp(req);
    const limitCheck = authLimiter.isLimited(ip);
    if (limitCheck.limited) {
      return res.status(429).json({
        error: "Too Many Requests",
        message: "Registration rate limit exceeded. Please wait " + limitCheck.retryAfterSec + " seconds.",
      });
    }

    try {
      const sanitized = sanitizeInput(req.body) || {};
      const { name, phone, plate, license, pin } = sanitized;

      if (!name || !phone || !pin) {
        return res.status(400).json({
          error: "Bad Request",
          message: "Name, phone, and PIN are required for registration",
        });
      }

      // Strict validation schemas
      const cleanPhone = String(phone).replace(/\D/g, "");
      if (cleanPhone.length < 10 || cleanPhone.length > 13) {
        return res.status(400).json({ error: "Bad Request", message: "Valid 10-digit phone number is required" });
      }

      if (name.length < 2 || name.length > 60) {
        return res.status(400).json({ error: "Bad Request", message: "Name must be between 2 and 60 characters" });
      }

      const existing = await store.findUserByPhone(cleanPhone);
      if (existing) {
        return res.status(409).json({
          error: "Conflict",
          message: "A driver account with this phone number is already registered.",
        });
      }

      const newUser = await store.createUser({
        name: name.trim(),
        phone: cleanPhone,
        plate: (plate || "").trim().toUpperCase(),
        license: (license || "").trim().toUpperCase(),
        pin: pin.trim(),
        role: "driver",
        status: "pending_verification",
      });

      recordAuditEvent({ action: "DRIVER_REGISTERED", actor: cleanPhone, ip, status: "PENDING" });

      return res.status(201).json({
        success: true,
        message: "Driver registration submitted. Fleet Admin verification pending.",
        user: {
          id: newUser.id,
          name: newUser.name,
          phone: newUser.phone,
          plate: newUser.plate,
          license: newUser.license,
          status: newUser.status,
        },
      });
    } catch (err) {
      console.error("[Auth API] Register error:", err);
      return res.status(500).json({ error: "Internal Server Error", message: "Registration processing failed" });
    }
  });
}

module.exports = authRoutes;
