const store = require("../store");

function hubsRoutes(router) {
  // GET /api/hubs
  router.get("/hubs", async (req, res) => {
    try {
      const hubs = await store.getHubs();
      res.json({ success: true, hubs });
    } catch (err) {
      res.status(500).json({ error: err.message });
    }
  });

  // POST /api/hubs
  router.post("/hubs", async (req, res) => {
    try {
      const { name, name_ml, code, state, lat, lng, address } = req.body || {};
      if (!name || !code) {
        return res.status(400).json({ error: "Name and code are required" });
      }
      const newHub = await store.createHub({
        name,
        name_ml: name_ml || "",
        code: code.toUpperCase(),
        state: state || "Kerala",
        lat: parseFloat(lat) || 10.0,
        lng: parseFloat(lng) || 76.0,
        address: address || `${name} Logistics Terminal`,
        is_active: true,
      });
      res.status(201).json({ success: true, hub: newHub });
    } catch (err) {
      res.status(500).json({ error: err.message });
    }
  });

  // PUT /api/hubs/:id
  router.put("/hubs/:id", async (req, res) => {
    try {
      const { id } = req.params;
      const updated = await store.updateHub(id, req.body);
      res.json({ success: true, hub: updated });
    } catch (err) {
      res.status(500).json({ error: err.message });
    }
  });

  // DELETE /api/hubs/:id
  router.delete("/hubs/:id", async (req, res) => {
    try {
      const { id } = req.params;
      await store.deleteHub(id);
      res.json({ success: true, message: "Hub deactivated" });
    } catch (err) {
      res.status(500).json({ error: err.message });
    }
  });
}

module.exports = hubsRoutes;
