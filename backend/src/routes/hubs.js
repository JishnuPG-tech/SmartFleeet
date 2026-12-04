const store = require("../store");
const { sanitizeInput, recordAuditEvent, apiLimiter, getClientIp } = require("../security");
const { requireRole } = require("../auth");

const adminOnly = requireRole("admin", "dispatcher", "super_admin");

function hubsRoutes(router) {
  // GET /api/hubs
  router.get("/hubs", async (req, res) => {
    try {
      const hubs = await store.getHubs();
      res.json({ success: true, count: hubs.length, hubs });
    } catch (err) {
      console.error("[Hubs API] Error listing hubs:", err);
      res.status(500).json({ error: "Internal Server Error", message: "Failed to retrieve fleet hubs" });
    }
  });

  // POST /api/hubs (Create new hub/location)
  router.post("/hubs", adminOnly, async (req, res) => {
    try {
      const sanitized = sanitizeInput(req.body) || {};
      const { name, name_ml, code, state, lat, lng, address } = sanitized;

      if (!name || !code) {
        return res.status(400).json({ error: "Bad Request", message: "Hub name and short code are required" });
      }

      const cleanCode = String(code).trim().toUpperCase();
      if (!/^[A-Z0-9]{2,6}$/.test(cleanCode)) {
        return res.status(400).json({
          error: "Bad Request",
          message: "Hub short code must be 2 to 6 uppercase alphanumeric characters (e.g. DEL, ASM, COK, PKD)",
        });
      }

      const parsedLat = parseFloat(lat);
      const parsedLng = parseFloat(lng);
      if (isNaN(parsedLat) || parsedLat < -90 || parsedLat > 90) {
        return res.status(400).json({ error: "Bad Request", message: "Valid latitude between -90 and 90 is required" });
      }
      if (isNaN(parsedLng) || parsedLng < -180 || parsedLng > 180) {
        return res.status(400).json({ error: "Bad Request", message: "Valid longitude between -180 and 180 is required" });
      }

      const newHub = await store.createHub({
        name: String(name).trim(),
        name_ml: name_ml ? String(name_ml).trim() : "",
        code: cleanCode,
        state: state ? String(state).trim() : "Kerala",
        lat: parsedLat,
        lng: parsedLng,
        address: address ? String(address).trim() : (String(name).trim() + " Logistics Terminal"),
        is_active: true,
      });

      recordAuditEvent({ action: "HUB_CREATED", actor: getClientIp(req), code: cleanCode, name });

      res.status(201).json({ success: true, hub: newHub });
    } catch (err) {
      console.error("[Hubs API] Error creating hub:", err);
      res.status(500).json({ error: "Internal Server Error", message: "Failed to create hub location" });
    }
  });

  // PUT /api/hubs/:id
  router.put("/hubs/:id", adminOnly, async (req, res) => {
    try {
      const { id } = req.params;
      const sanitized = sanitizeInput(req.body) || {};
      const updated = await store.updateHub(id, sanitized);
      recordAuditEvent({ action: "HUB_UPDATED", actor: getClientIp(req), id });
      res.json({ success: true, hub: updated });
    } catch (err) {
      console.error("[Hubs API] Error updating hub:", err);
      res.status(500).json({ error: "Internal Server Error", message: "Failed to update hub" });
    }
  });

  // DELETE /api/hubs/:id
  router.delete("/hubs/:id", adminOnly, async (req, res) => {
    try {
      const { id } = req.params;
      await store.deleteHub(id);
      recordAuditEvent({ action: "HUB_DEACTIVATED", actor: getClientIp(req), id });
      res.json({ success: true, message: "Hub deactivated successfully" });
    } catch (err) {
      console.error("[Hubs API] Error deactivating hub:", err);
      res.status(500).json({ error: "Internal Server Error", message: "Failed to deactivate hub" });
    }
  });
}

module.exports = hubsRoutes;
