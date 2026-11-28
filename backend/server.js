/**
 * SmartFleet Backend Server
 * Production-ready Express API with dual-mode zero-dependency fallback.
 * Works seamlessly with Supabase, PostgreSQL, or embedded transactional storage.
 */

// Load environment variables if dotenv is available
try {
  require("dotenv").config();
} catch (_) {}

const http = require("http");
const url = require("url");

const authRoutes = require("./src/routes/auth");
const shipmentRoutes = require("./src/routes/shipments");
const driverRoutes = require("./src/routes/drivers");
const hubsRoutes = require("./src/routes/hubs");
const store = require("./src/store");

const PORT = parseInt(process.env.PORT || "3000", 10);
const HOST = process.env.HOST || "0.0.0.0";

let app;
let server;

// Check if express is available
let express;
try {
  express = require("express");
} catch (_) {
  express = null;
}

if (express) {
  // ---------------------------------------------------------------------------
  // Standard Express Mode
  // ---------------------------------------------------------------------------
  app = express();

  // Enable CORS
  try {
    const cors = require("cors");
    app.use(cors({ origin: "*", methods: ["GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS"] }));
  } catch (_) {
    app.use((req, res, next) => {
      res.setHeader("Access-Control-Allow-Origin", "*");
      res.setHeader("Access-Control-Allow-Methods", "GET, POST, PATCH, PUT, DELETE, OPTIONS");
      res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, x-access-token");
      if (req.method === "OPTIONS") return res.sendStatus(204);
      next();
    });
  }

  // Parse JSON bodies
  app.use(express.json({ limit: "10mb" }));
  app.use(express.urlencoded({ extended: true }));

  // Request logger
  app.use((req, res, next) => {
    const start = Date.now();
    res.on("finish", () => {
      const duration = Date.now() - start;
      if (process.env.NODE_ENV !== "test") {
        console.log(`[HTTP] ${req.method} ${req.originalUrl} -> ${res.statusCode} (${duration}ms)`);
      }
    });
    next();
  });

  // Health check
  app.get(["/", "/api/health"], (req, res) => {
    res.json({
      status: "healthy",
      service: "smartfleet-backend-node",
      version: "1.0.0",
      nodeVersion: process.version,
      uptimeSeconds: Math.floor(process.uptime()),
      timestamp: new Date().toISOString(),
      storageMode: process.env.SUPABASE_URL ? "supabase" : (process.env.DATABASE_URL ? "postgres" : "embedded_resilient"),
    });
  });

  // API Router
  const apiRouter = express.Router();
  authRoutes(apiRouter);
  shipmentRoutes(apiRouter);
  driverRoutes(apiRouter);
  hubsRoutes(apiRouter);

  // Mount API router at /api
  app.use("/api", apiRouter);

  // 404 handler
  app.use((req, res) => {
    res.status(404).json({ error: "Not Found", path: req.path });
  });

  // Error handler
  app.use((err, req, res, next) => {
    console.error("[Server Error]", err);
    res.status(err.status || 500).json({
      error: "Internal Server Error",
      message: err.message || "An unexpected error occurred",
    });
  });

  server = http.createServer(app);

} else {
  // ---------------------------------------------------------------------------
  // Zero-Dependency Fallback Mode (Runs with pure Node.js standard library)
  // ---------------------------------------------------------------------------
  console.log("[SmartFleet] Running in zero-dependency native Node HTTP mode");

  const routes = [];
  function addRoute(method, pathPattern, handler) {
    const regexStr = "^" + pathPattern.replace(/:([a-zA-Z0-9_]+)/g, "(?<$1>[^/]+)") + "$";
    routes.push({ method: method.toUpperCase(), regex: new RegExp(regexStr), handler });
  }

  const routerAdapter = {
    get: (path, handler) => addRoute("GET", `/api${path}`, handler),
    post: (path, handler) => addRoute("POST", `/api${path}`, handler),
    patch: (path, handler) => addRoute("PATCH", `/api${path}`, handler),
  };

  authRoutes(routerAdapter);
  shipmentRoutes(routerAdapter);
  driverRoutes(routerAdapter);
  hubsRoutes(routerAdapter);

  server = http.createServer(async (req, res) => {
    // CORS
    res.setHeader("Access-Control-Allow-Origin", "*");
    res.setHeader("Access-Control-Allow-Methods", "GET, POST, PATCH, PUT, DELETE, OPTIONS");
    res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, x-access-token");
    if (req.method === "OPTIONS") {
      res.writeHead(204);
      return res.end();
    }

    const parsedUrl = url.parse(req.url, true);
    req.path = parsedUrl.pathname;
    req.query = parsedUrl.query;

    // Health
    if (req.path === "/" || req.path === "/api/health") {
      res.writeHead(200, { "Content-Type": "application/json" });
      return res.end(JSON.stringify({
        status: "healthy",
        service: "smartfleet-backend-node-zerodep",
        version: "1.0.0",
        nodeVersion: process.version,
        uptimeSeconds: Math.floor(process.uptime()),
        timestamp: new Date().toISOString(),
      }));
    }

    // Read body
    let bodyData = "";
    req.on("data", (chunk) => { bodyData += chunk; });
    req.on("end", async () => {
      try {
        req.body = bodyData ? JSON.parse(bodyData) : {};
      } catch (_) {
        req.body = {};
      }

      // Express-like response helpers
      res.status = (code) => {
        res.statusCode = code;
        return res;
      };
      res.json = (data) => {
        res.setHeader("Content-Type", "application/json");
        res.end(JSON.stringify(data));
      };

      // Match route
      let matched = false;
      for (const r of routes) {
        if (r.method === req.method) {
          const m = r.regex.exec(req.path);
          if (m) {
            matched = true;
            req.params = m.groups || {};
            try {
              await r.handler(req, res);
            } catch (err) {
              console.error("[Route Error]", err);
              res.status(500).json({ error: "Internal Server Error", message: err.message });
            }
            break;
          }
        }
      }

      if (!matched) {
        res.status(404).json({ error: "Not Found", path: req.path });
      }
    });
  });
}

// Start server function
function start(port = PORT, host = HOST) {
  return new Promise((resolve, reject) => {
    server.listen(port, host, () => {
      console.log(`================================================================`);
      console.log(`  SmartFleet Node.js Backend Server running`);
      console.log(`  Mode: ${express ? "Express 4.x" : "Native Zero-Dependency"}`);
      console.log(`  Node Engine: ${process.version}`);
      console.log(`  Local Address: http://${host === "0.0.0.0" ? "localhost" : host}:${port}`);
      console.log(`  Health Check:  http://${host === "0.0.0.0" ? "localhost" : host}:${port}/api/health`);
      console.log(`================================================================`);
      resolve(server);
    });
    server.on("error", reject);
  });
}

// If run directly from CLI
if (require.main === module) {
  start().catch((err) => {
    console.error("Failed to start server:", err);
    process.exit(1);
  });
}

module.exports = { app, server, start };
