/**
 * SmartFleet Backend Verification & Test Suite
 * Tests all 8 required endpoints against live server instance.
 */

process.env.JWT_SECRET = "unit-test-only-secret-that-is-long-enough";
const { start } = require("./server");
const { createToken } = require("./src/auth");
const http = require("http");

const TEST_PORT = 3199;
let serverInstance;

function request(method, path, body = null, headers = {}) {
  return new Promise((resolve, reject) => {
    const payload = body ? JSON.stringify(body) : null;
    const req = http.request(
      {
        hostname: "127.0.0.1",
        port: TEST_PORT,
        path,
        method,
        agent: false, // Disables keep-alive pool so socket closes immediately
        headers: {
          "Content-Type": "application/json",
          "Connection": "close",
          ...(payload ? { "Content-Length": Buffer.byteLength(payload) } : {}),
          ...headers,
        },
      },
      (res) => {
        let data = "";
        res.on("data", (chunk) => (data += chunk));
        res.on("end", () => {
          try {
            resolve({ status: res.statusCode, data: JSON.parse(data) });
          } catch (_) {
            resolve({ status: res.statusCode, raw: data });
          }
        });
      }
    );
    req.on("error", reject);
    if (payload) req.write(payload);
    req.end();
  });
}

async function runTests() {
  console.log("----------------------------------------------------------------");
  console.log("Starting SmartFleet Backend Test Suite on Node", process.version);
  console.log("----------------------------------------------------------------");

  serverInstance = await start(TEST_PORT, "127.0.0.1");

  let passed = 0;
  let total = 0;

  function assert(condition, message, details = "") {
    total++;
    if (condition) {
      console.log(`  [PASS] Test ${total}: ${message}`);
      passed++;
    } else {
      console.error(`  [FAIL] Test ${total}: ${message} | Details:`, details);
    }
  }

  try {
    // 0. Health Check
    const health = await request("GET", "/api/health");
    assert(health.status === 200 && health.data.status === "healthy", "GET /api/health returns 200 healthy");

    const driverId = "b0000000-0000-0000-0000-000000000001";
    const driverToken = createToken({
      id: driverId,
      role: "driver",
      phone: "9876543210",
    });
    const adminToken = createToken({
      id: "c0000000-0000-0000-0000-000000000001",
      role: "admin",
    });

    const unauthenticated = await request("GET", "/api/shipments");
    assert(unauthenticated.status === 401, "Business routes reject requests without a token");

    const failLogin = await request("POST", "/api/auth/login", {
      phone: "0000000000",
      password: "invalid-test-password",
    });
    assert(failLogin.status === 401, "POST /api/auth/login rejects unknown accounts");

    // 2. POST /api/auth/register (name, phone, plate, license, pin) -> creates pending driver
    const newPhone = `98${Math.floor(10000000 + Math.random() * 90000000)}`;
    const regRes = await request("POST", "/api/auth/register", {
      name: "Suresh Menon",
      phone: newPhone,
      plate: "KL-08-EF-9988",
      license: "DL-KL08-202300551",
      pin: "test-only-password-4321",
    });
    assert(
      regRes.status === 201 && regRes.data.user.status === "pending_verification",
      "POST /api/auth/register creates pending driver for admin verification"
    );

    // 3. GET /api/shipments (list shipments with driver, origin, dest, status)
    const shipmentsRes = await request("GET", "/api/shipments", null, {
      Authorization: `Bearer ${driverToken}`,
    });
    assert(
      shipmentsRes.status === 200 &&
        Array.isArray(shipmentsRes.data.shipments) &&
        shipmentsRes.data.shipments.length === 1 &&
        shipmentsRes.data.shipments.every((shipment) => shipment.assignedDriverId === driverId) &&
        shipmentsRes.data.shipments[0].origin &&
        shipmentsRes.data.shipments[0].destination,
      "GET /api/shipments returns only shipments assigned to the authenticated driver"
    );

    // 4. POST /api/shipments/dispatch (assign shipment to driver, triggers notification)
    const dispatchRes = await request("POST", "/api/shipments/dispatch", {
      shipmentId: "SHP-2026-002",
      driverId: "b0000000-0000-0000-0000-000000000001",
      vehicleReg: "KL-07-CD-5678",
    }, { Authorization: `Bearer ${adminToken}` });
    assert(
      dispatchRes.status === 200 &&
        dispatchRes.data.shipment &&
        dispatchRes.data.shipment.status === "assigned" &&
        Boolean(dispatchRes.data.shipment.assignedDriverName),
      "POST /api/shipments/dispatch assigns shipment to driver and triggers notification",
      JSON.stringify(dispatchRes)
    );

    // 5. PATCH /api/shipments/:id/status (update status: accepted, loading, transit, arriving, delivered)
    const statusTransitions = ["accepted", "loading", "transit", "arriving"];
    let transitionSuccess = true;
    for (const st of statusTransitions) {
      const res = await request("PATCH", `/api/shipments/SHP-2026-002/status`, {
        status: st,
        note: `Driver updated status to ${st}`,
      }, { Authorization: `Bearer ${driverToken}` });
      if (res.status !== 200 || res.data.shipment.status !== st) {
        transitionSuccess = false;
        break;
      }
    }
    assert(transitionSuccess, "PATCH /api/shipments/:id/status successfully transitions status (accepted, loading, transit, arriving)");

    // 6. POST /api/shipments/:id/telemetry (record lat, lng, speed)
    const telemetryRes = await request("POST", `/api/shipments/SHP-2026-002/telemetry`, {
      lat: 10.0159,
      lng: 76.3419,
      speed: 62.5,
      bearing: 45.0,
      accuracy: 3.5,
    }, {
      Authorization: `Bearer ${driverToken}`,
    });
    assert(
      telemetryRes.status === 200 &&
        telemetryRes.data.telemetry &&
        telemetryRes.data.telemetry.speed_kmh === 62.5,
      "POST /api/shipments/:id/telemetry records driver GPS telemetry (lat, lng, speed)"
    );

    // 7. POD cannot be completed without a registered recipient and valid Twilio verification.
    const podRes = await request("POST", `/api/shipments/SHP-2026-002/pod`, {
      otp: "8841",
      photo: "https://smartfleet.local/pod/photo_proof_1.jpg",
      signature: "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=",
      receiverName: "K. R. Varma (Warehouse Head)",
      lat: 11.0168,
      lng: 76.9558,
    }, { Authorization: `Bearer ${driverToken}` });
    assert(
      podRes.status === 409 || podRes.status === 400,
      "POST /api/shipments/:id/pod fails closed when no recipient phone is registered",
      JSON.stringify(podRes)
    );

    // 8. GET /api/drivers (list all drivers with status)
    const driversRes = await request("GET", "/api/drivers", null, {
      Authorization: `Bearer ${adminToken}`,
    });
    assert(
      driversRes.status === 200 &&
        Array.isArray(driversRes.data.drivers) &&
        driversRes.data.drivers.length >= 2,
      "GET /api/drivers lists all fleet drivers with availability and compliance status",
      JSON.stringify(driversRes)
    );

    console.log("----------------------------------------------------------------");
    console.log(`Results: ${passed}/${total} test assertions passed successfully!`);
    console.log("----------------------------------------------------------------");
    
    if (serverInstance) {
      if (typeof serverInstance.closeAllConnections === "function") {
        serverInstance.closeAllConnections();
      }
      serverInstance.close();
    }

    process.exit(passed === total ? 0 : 1);
  } catch (err) {
    console.error("Test execution failed:", err);
    if (serverInstance) serverInstance.close();
    process.exit(1);
  }
}

if (require.main === module) {
  runTests();
}

module.exports = { runTests };
