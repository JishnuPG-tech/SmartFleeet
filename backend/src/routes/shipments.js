const store = require("../store");
const { requireRole } = require("../auth");
const { startVerification, checkVerification } = require("../twilio-verify");

const adminRoles = ["admin", "dispatcher", "super_admin"];
const isAdmin = (user) => adminRoles.includes(user.role);

function shipmentRoutes(router) {
  /**
   * GET /api/shipments
   * Query: ?status=...&driverId=...
   * Returns: [ { id, origin, destination, goodsType, weightTons, distanceKm, status, driver, ... } ]
   */
  router.get("/shipments", async (req, res) => {
    try {
      const { status, driverId, driver_id } = req.query || {};
      if (!isAdmin(req.user) && req.user.role !== "driver") {
        return res.status(403).json({ error: "Forbidden" });
      }
      if (req.user.role === "driver" && (driverId || driver_id) && (driverId || driver_id) !== req.user.id) {
        return res.status(403).json({ error: "Cannot list another driver's shipments" });
      }
      const shipments = await store.listShipments({
        status,
        driverId: req.user.role === "driver" ? req.user.id : (driverId || driver_id),
      });

      return res.status(200).json({
        success: true,
        count: shipments.length,
        shipments,
      });
    } catch (err) {
      console.error("[Shipments API] List error:", err);
      return res.status(500).json({ error: "Internal Server Error", message: err.message });
    }
  });

  /**
   * GET /api/shipments/:id
   */
  router.get("/shipments/:id", async (req, res) => {
    try {
      const { id } = req.params;
      const shipment = await store.findShipmentById(id);
      if (!shipment) {
        return res.status(404).json({ error: "Not Found", message: `Shipment ${id} does not exist` });
      }
      if (!isAdmin(req.user) && (req.user.role !== "driver" || shipment.assignedDriverId !== req.user.id)) {
        return res.status(404).json({ error: "Not Found", message: "Shipment not found" });
      }
      return res.status(200).json({ success: true, shipment });
    } catch (err) {
      console.error("[Shipments API] Get error:", err);
      return res.status(500).json({ error: "Internal Server Error", message: err.message });
    }
  });

  /**
   * POST /api/shipments/dispatch
   * Body: { shipmentId, driverId, vehicleReg }
   * Assigns shipment to driver, updates status to assigned, triggers notification
   */
  router.post("/shipments/dispatch", requireRole(...adminRoles), async (req, res) => {
    try {
      const { shipmentId, shipment_id, driverId, driver_id, vehicleReg, vehicle_reg } = req.body || {};
      const targetShipmentId = shipmentId || shipment_id;
      const targetDriverId = driverId || driver_id;
      const targetVehicleReg = vehicleReg || vehicle_reg;

      if (!targetShipmentId || !targetDriverId) {
        return res.status(400).json({
          error: "Bad Request",
          message: "Both shipmentId and driverId are required for dispatch assignment",
        });
      }

      const result = await store.dispatchShipment(targetShipmentId, targetDriverId, targetVehicleReg);

      return res.status(200).json({
        success: true,
        message: `Shipment ${targetShipmentId} successfully dispatched to driver`,
        shipment: result.shipment || result,
        notification: result.notification || null,
      });
    } catch (err) {
      console.error("[Shipments API] Dispatch error:", err);
      return res.status(400).json({ error: "Bad Request", message: err.message });
    }
  });

  /**
   * PATCH /api/shipments/:id/status
   * Body: { status, note }
   * Status can be: accepted, loading, transit, arriving, delivered, etc.
   */
  router.patch("/shipments/:id/status", async (req, res) => {
    try {
      const { id } = req.params;
      const { status, note } = req.body || {};
      const current = await store.findShipmentById(id);
      if (!current) return res.status(404).json({ error: "Not Found" });
      if (!isAdmin(req.user) && (req.user.role !== "driver" || current.assignedDriverId !== req.user.id)) {
        return res.status(404).json({ error: "Not Found" });
      }

      if (!status) {
        return res.status(400).json({
          error: "Bad Request",
          message: "Status field is required (accepted, loading, transit, arriving, delivered)",
        });
      }
      if (status === "delivered") {
        return res.status(409).json({ error: "Delivery must be completed through proof of delivery" });
      }
      if (req.user.role === "driver" && !["accepted", "loading", "transit", "arriving", "failed"].includes(status)) {
        return res.status(403).json({ error: "Driver cannot set this shipment status" });
      }

      const updated = await store.updateShipmentStatus(id, status, note);

      return res.status(200).json({
        success: true,
        message: `Shipment ${id} status transitioned to ${status}`,
        shipment: updated,
      });
    } catch (err) {
      console.error("[Shipments API] Update status error:", err);
      return res.status(400).json({ error: "Bad Request", message: err.message });
    }
  });

  /**
   * POST /api/shipments/:id/telemetry
   * Body: { lat, lng, speed, bearing?, accuracy?, timestamp? } OR { pings: [...] }
   */
  router.post("/shipments/:id/telemetry", async (req, res) => {
    try {
      const { id } = req.params;
      const body = req.body || {};
      const shipment = await store.findShipmentById(id);
      if (!shipment) return res.status(404).json({ error: "Not Found" });
      if (req.user.role !== "driver" || shipment.assignedDriverId !== req.user.id) {
        return res.status(403).json({ error: "Only the assigned driver may submit telemetry" });
      }

      if (Array.isArray(body.pings)) {
        if (body.pings.length === 0 || body.pings.length > 100) {
          return res.status(400).json({ error: "Telemetry batch must contain between 1 and 100 points" });
        }
        const recorded = [];
        for (const p of body.pings) {
          const rec = await store.recordTelemetry(id, {
            ...p,
            driverId: req.user.id,
          });
          recorded.push(rec);
        }
        return res.status(200).json({
          success: true,
          count: recorded.length,
          pings: recorded,
        });
      }

      const { lat, lng, speed, speedKmh, speed_kmh, bearing, accuracy, timestamp } = body;
      if (lat == null || lng == null) {
        return res.status(400).json({
          error: "Bad Request",
          message: "lat and lng are required for telemetry recording",
        });
      }

      const ping = await store.recordTelemetry(id, {
        lat,
        lng,
        speed: speed != null ? speed : (speedKmh != null ? speedKmh : speed_kmh),
        bearing,
        accuracy,
        timestamp,
        driverId: req.user.id,
      });

      return res.status(200).json({
        success: true,
        message: "Telemetry point recorded",
        telemetry: ping,
      });
    } catch (err) {
      console.error("[Shipments API] Telemetry error:", err);
      return res.status(500).json({ error: "Internal Server Error", message: err.message });
    }
  });

  /**
   * POST /api/shipments/:id/pod/request-otp
   */
  router.post("/shipments/:id/pod/request-otp", async (req, res) => {
    try {
      const shipment = await store.findShipmentById(req.params.id);
      if (!shipment) return res.status(404).json({ error: "Not Found" });
      if (req.user.role !== "driver" || shipment.assignedDriverId !== req.user.id) {
        return res.status(403).json({ error: "Only the assigned driver may request delivery verification" });
      }
      if (!shipment.recipientPhone) {
        return res.status(409).json({ error: "No recipient phone is registered for this shipment" });
      }
      await startVerification(shipment.recipientPhone);
      return res.status(202).json({ status: "accepted", message: "Delivery verification code sent to the registered recipient" });
    } catch (err) {
      return res.status(err.statusCode || 502).json({ error: "OTP delivery failed", message: err.message });
    }
  });

  /**
   * POST /api/shipments/:id/pod
   * Body: { otp, photo, photos, signature, receiverName, lat?, lng? }
   */
  router.post("/shipments/:id/pod", async (req, res) => {
    try {
      const { id } = req.params;
      const { otp, photo, photos, signature, receiverName, receiver_name, lat, lng } = req.body || {};
      const shipment = await store.findShipmentById(id);
      if (!shipment) return res.status(404).json({ error: "Not Found" });
      if (req.user.role !== "driver" || shipment.assignedDriverId !== req.user.id) {
        return res.status(403).json({ error: "Only the assigned driver may submit delivery proof" });
      }
      if (!otp || !shipment.recipientPhone || !await checkVerification(shipment.recipientPhone, String(otp))) {
        return res.status(400).json({ error: "Invalid or expired delivery OTP" });
      }

      const result = await store.submitPod(id, {
        photo,
        photos,
        signature,
        receiverName: receiverName || receiver_name || "Consignee Received",
        lat,
        lng,
      });

      return res.status(200).json({
        success: true,
        message: `Proof of Delivery submitted for shipment ${id}`,
        pod: result.pod,
        shipment: result.shipment,
      });
    } catch (err) {
      console.error("[Shipments API] POD error:", err);
      return res.status(err.statusCode || 500).json({ error: "Internal Server Error", message: err.message });
    }
  });
}

module.exports = shipmentRoutes;
