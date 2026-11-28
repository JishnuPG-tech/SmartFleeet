const { createToken, verifyPin } = require("../auth");
const store = require("../store");

function authRoutes(router) {
  /**
   * POST /api/auth/login
   * Body: { phone, pin }
   * Returns: { user, token }
   */
  router.post("/auth/login", async (req, res) => {
    try {
      const { phone, email, pin, password } = req.body || {};
      const cred = (email || phone || "").trim();
      const secret = (password || pin || "").trim();

      if (!cred || !secret) {
        return res.status(400).json({
          error: "Bad Request",
          message: "Both username (email/phone) and password are required",
        });
      }

      const user = cred.includes("@")
        ? await store.findUserByEmail(cred)
        : await store.findUserByPhone(cred);

      if (!user) {
        return res.status(401).json({
          error: "Unauthorized",
          message: "Account not registered. Please check credentials or contact fleet dispatch.",
        });
      }

      const isValid = secret === user.pin_hash || verifyPin(secret, user.pin_hash);
      if (!isValid) {
        return res.status(401).json({
          error: "Unauthorized",
          message: "Invalid PIN. Please check your 4-digit code.",
        });
      }

      // Check account status
      if (user.status === "pending_verification") {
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
      return res.status(500).json({ error: "Internal Server Error", message: err.message });
    }
  });

  /**
   * POST /api/auth/register
   * Body: { name, phone, plate, license, pin }
   * Returns: { success: true, message, user }
   */
  router.post("/auth/register", async (req, res) => {
    try {
      const { name, phone, plate, license, pin } = req.body || {};

      if (!name || !phone || !pin) {
        return res.status(400).json({
          error: "Bad Request",
          message: "Name, phone, and pin are required for registration",
        });
      }

      const existing = await store.findUserByPhone(phone);
      if (existing) {
        return res.status(409).json({
          error: "Conflict",
          message: "A driver account with this phone number is already registered.",
        });
      }

      const newUser = await store.createUser({
        name,
        phone,
        plate,
        license,
        pin,
        role: "driver",
        status: "pending_verification",
      });

      return res.status(201).json({
        success: true,
        message: "Driver self-registration submitted. Fleet Admin verification pending.",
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
      return res.status(500).json({ error: "Internal Server Error", message: err.message });
    }
  });
}

module.exports = authRoutes;
