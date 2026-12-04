const store = require("../store");

const adminRoles = ["admin", "dispatcher", "super_admin"];
const isAdmin = (user) => adminRoles.includes(user.role);

function driverRoutes(router) {
  /**
   * GET /api/drivers
   * Query: ?status=...&availability=...
   * Returns: [ { user_id, name, phone, vehicle_plate, license_no, status, availability, ... } ]
   */
  router.get("/drivers", async (req, res) => {
    try {
      if (!isAdmin(req.user)) return res.status(403).json({ error: "Forbidden" });
      const { status, availability } = req.query || {};
      const drivers = await store.listDrivers({ status, availability });

      return res.status(200).json({
        success: true,
        count: drivers.length,
        drivers,
      });
    } catch (err) {
      console.error("[Drivers API] List error:", err);
      return res.status(500).json({ error: "Internal Server Error", message: err.message });
    }
  });

  /**
   * GET /api/drivers/:id
   */
  router.get("/drivers/:id", async (req, res) => {
    try {
      const { id } = req.params;
      const drivers = await store.listDrivers();
      const driver = drivers.find((d) => d.user_id === id || d.phone === id);

      if (!driver) {
        return res.status(404).json({ error: "Not Found", message: `Driver ${id} not found` });
      }
      if (!isAdmin(req.user) && (req.user.role !== "driver" || driver.user_id !== req.user.id)) {
        return res.status(404).json({ error: "Not Found", message: "Driver not found" });
      }

      return res.status(200).json({ success: true, driver });
    } catch (err) {
      console.error("[Drivers API] Get error:", err);
      return res.status(500).json({ error: "Internal Server Error", message: err.message });
    }
  });
}

module.exports = driverRoutes;
