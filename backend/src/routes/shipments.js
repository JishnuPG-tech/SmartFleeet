const store = require("../store");

function shipmentRoutes(router) {
  /**
   * GET /api/shipments
   * Query: ?status=...&driverId=...
   * Returns: [ { id, origin, destination, goodsType, weightTons, distanceKm, status, driver, ... } ]
   */
  router.get("/shipments", async (req, res) => {
    try {
      const { status, driverId, driver_id } = req.query || {};
      const shipments = await store.listShipments({
        status,
        driverId: driverId || driver_id,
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
  router.post("/shipments/dispatch", async (req, res) => {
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

      if (!status) {
        return res.status(400).json({
          error: "Bad Request",
          message: "Status field is required (accepted, loading, transit, arriving, delivered)",
        });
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

      if (Array.isArray(body.pings)) {
        const recorded = [];
        for (const p of body.pings) {
          const rec = await store.recordTelemetry(id, {
            ...p,
            driverId: req.user ? req.user.id : null,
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
        driverId: req.user ? req.user.id : null,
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
   * POST /api/shipments/:id/pod
   * Body: { otp, photo, photos, signature, receiverName, lat?, lng? }
   */
  router.post("/shipments/:id/pod", async (req, res) => {
    try {
      const { id } = req.params;
      const { otp, photo, photos, signature, receiverName, receiver_name, lat, lng } = req.body || {};

      const result = await store.submitPod(id, {
        otp,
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
      return res.status(500).json({ error: "Internal Server Error", message: err.message });
    }
  });
}

module.exports = shipmentRoutes;
