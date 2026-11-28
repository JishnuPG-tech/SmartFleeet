/**
 * SmartFleet Authentication & Security Utilities
 * Zero external cryptographic dependencies - uses Node.js standard "crypto" module
 */
const crypto = require("crypto");

const JWT_SECRET = process.env.JWT_SECRET || "smartfleet-production-secret-key-2026";

function base64UrlEncode(str) {
  return Buffer.from(str)
    .toString("base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");
}

function base64UrlDecode(str) {
  let base64 = str.replace(/-/g, "+").replace(/_/g, "/");
  while (base64.length % 4) {
    base64 += "=";
  }
  return Buffer.from(base64, "base64").toString("utf8");
}

/**
 * Sign payload and generate standard JWT (HMAC-SHA256)
 */
function createToken(payload, expiresInSeconds = 7 * 24 * 3600) {
  const header = { alg: "HS256", typ: "JWT" };
  const now = Math.floor(Date.now() / 1000);
  const fullPayload = {
    ...payload,
    iat: now,
    exp: now + expiresInSeconds,
  };

  const encodedHeader = base64UrlEncode(JSON.stringify(header));
  const encodedPayload = base64UrlEncode(JSON.stringify(fullPayload));

  const signature = crypto
    .createHmac("sha256", JWT_SECRET)
    .update(`${encodedHeader}.${encodedPayload}`)
    .digest("base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");

  return `${encodedHeader}.${encodedPayload}.${signature}`;
}

/**
 * Verify and decode JWT
 */
function verifyToken(token) {
  if (!token || typeof token !== "string") return null;
  const parts = token.split(".");
  if (parts.length !== 3) return null;

  const [encodedHeader, encodedPayload, signature] = parts;

  const expectedSignature = crypto
    .createHmac("sha256", JWT_SECRET)
    .update(`${encodedHeader}.${encodedPayload}`)
    .digest("base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");

  // Constant-time comparison
  const sigBuffer = Buffer.from(signature);
  const expBuffer = Buffer.from(expectedSignature);
  if (sigBuffer.length !== expBuffer.length || !crypto.timingSafeEqual(sigBuffer, expBuffer)) {
    return null;
  }

  try {
    const payload = JSON.parse(base64UrlDecode(encodedPayload));
    const now = Math.floor(Date.now() / 1000);
    if (payload.exp && payload.exp < now) {
      return null; // Expired
    }
    return payload;
  } catch (err) {
    return null;
  }
}

/**
 * Hash PIN using SHA-256 with salt
 */
function hashPin(pin, salt = "smartfleet_salt") {
  return crypto.createHash("sha256").update(`${salt}:${pin}`).digest("hex");
}

/**
 * Verify PIN against stored hash or plaintext PIN
 */
function verifyPin(inputPin, storedHash) {
  if (!inputPin || !storedHash) return false;
  if (inputPin === storedHash) return true; // Direct match (for demo seeds)
  const hashed = hashPin(inputPin);
  return hashed === storedHash;
}

/**
 * Express Authentication Middleware (Optional or Enforced)
 */
function authMiddleware(required = true) {
  return (req, res, next) => {
    const authHeader = req.headers["authorization"] || req.headers["x-access-token"];
    let token = null;

    if (authHeader && authHeader.startsWith("Bearer ")) {
      token = authHeader.substring(7).trim();
    } else if (typeof authHeader === "string") {
      token = authHeader.trim();
    }

    if (!token) {
      if (required) {
        return res.status(401).json({ error: "Unauthorized: Missing authentication token" });
      }
      return next();
    }

    const decoded = verifyToken(token);
    if (!decoded) {
      if (required) {
        return res.status(401).json({ error: "Unauthorized: Invalid or expired token" });
      }
      return next();
    }

    req.user = decoded;
    next();
  };
}

module.exports = {
  createToken,
  verifyToken,
  hashPin,
  verifyPin,
  authMiddleware,
};
