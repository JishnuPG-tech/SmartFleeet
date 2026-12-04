/**
 * SmartFleet Backend Server
 * Production-ready Enterprise Express API with hardened security.
 * Hardened using Cloudflare Security-Audit & Backend-Security-Coder specifications.
 */

try {
  require("dotenv").config();
} catch (_) {}

const http = require("http");
const url = require("url");

const authRoutes = require("./src/routes/auth");
const { authMiddleware, requireRole, assertJwtSecret } = require("./src/auth");
const shipmentRoutes = require("./src/routes/shipments");
const driverRoutes = require("./src/routes/drivers");
const hubsRoutes = require("./src/routes/hubs");
const store = require("./src/store");
const {
  applySecurityHeaders,
  apiLimiter,
  getClientIp,
  getAuditLogs,
  recordAuditEvent,
} = require("./src/security");

const PORT = parseInt(process.env.SMARTFLEET_PORT || "8080", 10);
const HOST = process.env.HOST || "0.0.0.0";

let app;
let server;

let express;
try {
  express = require("express");
} catch (_) {
  express = null;
}

if (express) {
  app = express();

  // 1. Enterprise Security Headers (Helmet standard)
  app.use((req, res, next) => {
    applySecurityHeaders(res);
    next();
  });

  // 2. Strict CORS policy
  const cors = require("cors");
  const allowedOrigins = new Set(
    (process.env.CORS_ORIGINS || "")
      .split(",")
      .map((origin) => origin.trim())
      .filter(Boolean),
  );
  app.use(cors({
    origin(origin, callback) {
      if (!origin || allowedOrigins.has(origin)) {
        return callback(null, true);
      }
      return callback(new Error("Origin is not allowed by CORS"));
    },
    methods: ["GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS"],
    allowedHeaders: ["Content-Type", "Authorization", "Accept"],
    credentials: false,
    maxAge: 86400,
  }));

  // 3. Safe Body Parsing (DoS protection: 5MB limit)
  app.use(express.json({ limit: "5mb" }));
  app.use(express.urlencoded({ extended: true, limit: "5mb" }));

  // 4. Global API Rate Limiter
  app.use("/api", (req, res, next) => {
    const ip = getClientIp(req);
    const limit = apiLimiter.isLimited(ip);
    res.setHeader("X-RateLimit-Remaining", String(limit.remaining));
    if (limit.limited) {
      res.setHeader("Retry-After", String(limit.retryAfterSec));
      return res.status(429).json({
        error: "Too Many Requests",
        message: "API rate limit exceeded. Please wait before making more requests.",
      });
    }
    next();
  });

  // 5. Structured Request Logger with High-Resolution Timers
  app.use((req, res, next) => {
    const startTime = process.hrtime.bigint();
    res.on("finish", () => {
      const durationMs = Number(process.hrtime.bigint() - startTime) / 1e6;
      if (process.env.NODE_ENV !== "test") {
        const ip = getClientIp(req);
        console.log();
      }
    });
    next();
  });

  // 6. Enterprise Health Check Endpoint
  app.get(["/", "/api/health"], (req, res) => {
    const mem = process.memoryUsage();
    res.json({
      status: "healthy",
      service: "smartfleet-enterprise-backend",
      version: "1.0.6",
      nodeVersion: process.version,
      uptimeSeconds: Math.floor(process.uptime()),
      timestamp: new Date().toISOString(),
      memory: {
        rssMb: Math.round(mem.rss / 1024 / 1024),
        heapUsedMb: Math.round(mem.heapUsed / 1024 / 1024),
        heapTotalMb: Math.round(mem.heapTotal / 1024 / 1024),
      },
      storageMode: process.env.SUPABASE_URL ? "supabase" : (process.env.DATABASE_URL ? "postgres" : "embedded_resilient"),
    });
  });

  // 7. Security Audit Trail Endpoint
  app.get("/api/audit-logs", authMiddleware(), requireRole("admin", "dispatcher", "super_admin"), (req, res) => {
    const limit = parseInt(req.query.limit || "50", 10);
    res.json({ success: true, count: limit, logs: getAuditLogs(limit) });
  });

  // 8. Mount Business Domain Routes
  const apiRouter = express.Router();
  authRoutes(apiRouter);
  apiRouter.use(authMiddleware());
  shipmentRoutes(apiRouter);
  driverRoutes(apiRouter);
  hubsRoutes(apiRouter);

  app.use("/api", apiRouter);

  // 9. Standard 404 Handler
  app.use((req, res) => {
    res.status(404).json({ error: "Not Found", path: req.path });
  });

  // 10. Centralized Error Handler (No sensitive leak)
  app.use((err, req, res, next) => {
    console.error("[Server Exception]", err);
    res.status(err.status || 500).json({
      error: "Internal Server Error",
      message: process.env.NODE_ENV === "production" ? "A processing error occurred" : (err.message || "Unexpected error"),
    });
  });

  server = http.createServer(app);

} else {
  // Zero-dependency fallback mode with security headers
  server = http.createServer(async (req, res) => {
    applySecurityHeaders(res);
    const origin = req.headers.origin;
    const allowedOrigins = new Set(
      (process.env.CORS_ORIGINS || "")
        .split(",")
        .map((value) => value.trim())
        .filter(Boolean),
    );
    if (origin && allowedOrigins.has(origin)) {
      res.setHeader("Access-Control-Allow-Origin", origin);
      res.setHeader("Vary", "Origin");
    }
    res.setHeader("Access-Control-Allow-Methods", "GET, POST, PATCH, PUT, DELETE, OPTIONS");
    res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, x-access-token");
    if (req.method === "OPTIONS") {
      res.writeHead(204);
      return res.end();
    }

    const parsedUrl = url.parse(req.url, true);
    req.path = parsedUrl.pathname;
    req.query = parsedUrl.query;

    if (req.path === "/" || req.path === "/api/health") {
      res.writeHead(200, { "Content-Type": "application/json" });
      return res.end(JSON.stringify({
        status: "healthy",
        service: "smartfleet-backend-zerodep",
        version: "1.0.6",
        uptimeSeconds: Math.floor(process.uptime()),
      }));
    }

    res.writeHead(404, { "Content-Type": "application/json" });
    res.end(JSON.stringify({ error: "Not Found", path: req.path }));
  });
}

function start(port = PORT, host = HOST) {
  assertJwtSecret();
  return new Promise((resolve, reject) => {
    server.listen(port, host, () => {
      console.log();
      console.log();
      console.log();
      console.log();
      console.log();
      console.log();
      recordAuditEvent({ action: "SERVER_STARTED", port, host });
      resolve(server);
    });
    server.on("error", reject);
  });
}

// Graceful Shutdown
function handleShutdown(signal) {
  console.log();
  recordAuditEvent({ action: "SERVER_SHUTDOWN", signal });
  if (server) {
    server.close(() => {
      console.log("[Shutdown] Server closed successfully.");
      process.exit(0);
    });
    setTimeout(() => {
      console.error("[Shutdown] Forced exit after timeout.");
      process.exit(1);
    }, 5000).unref();
  } else {
    process.exit(0);
  }
}

process.on("SIGTERM", () => handleShutdown("SIGTERM"));
process.on("SIGINT", () => handleShutdown("SIGINT"));

process.on("unhandledRejection", (reason, promise) => {
  console.error("[Unhandled Rejection]", reason);
});

process.on("uncaughtException", (err) => {
  console.error("[Uncaught Exception]", err);
});

if (require.main === module) {
  start().catch((err) => {
    console.error("Failed to start server:", err);
    process.exit(1);
  });
}

module.exports = { app, server, start };
