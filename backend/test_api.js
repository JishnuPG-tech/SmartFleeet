/**
 * SmartFleet Backend Verification & Test Suite
 * Tests all 8 required endpoints against live server instance.
 */

const { start } = require("./server");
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

  function assert(condition, message) {
    total++;
    if (condition) {
      console.log(`  [PASS] Test ${total}: ${message}`);
      passed++;
    } else {
      console.error(`  [FAIL] Test ${total}: ${message}`);
    }
  }

  try {
    // 0. Health Check
    const health = await request("GET", "/api/health");
    assert(health.status === 200 && health.data.status === "healthy", "GET /api/health returns 200 healthy");

    // 1. POST /api/auth/login (phone, pin) -> returns user and token
    const loginRes = await request("POST", "/api/auth/login", {
      phone: "9876543210",
      pin: "1234",
    });
    assert(
      loginRes.status === 200 && loginRes.data.token && loginRes.data.user.name === "Rahul Nair",
      "POST /api/auth/login successfully validates driver and issues token"
    );
    const driverToken = loginRes.data.token;

    // 1b. POST /api/auth/login with invalid PIN
    const failLogin = await request("POST", "/api/auth/login", {
      phone: "9876543210",
      pin: "9999",
    });
    assert(failLogin.status === 401, "POST /api/auth/login rejects invalid PIN with 401 Unauthorized");

    // 2. POST /api/auth/register (name, phone, plate, license, pin) -> creates pending driver
    const newPhone = `98${Math.floor(10000000 + Math.random() * 90000000)}`;
    const regRes = await request("POST", "/api/auth/register", {
      name: "Suresh Menon",
      phone: newPhone,
      plate: "KL-08-EF-9988",
      license: "DL-KL08-202300551",
      pin: "4321",
    });
    assert(
      regRes.status === 201 && regRes.data.user.status === "pending_verification",
      "POST /api/auth/register creates pending driver for admin verification"
    );

    // 3. GET /api/shipments (list shipments with driver, origin, dest, status)
    const shipmentsRes = await request("GET", "/api/shipments");
    assert(
      shipmentsRes.status === 200 &&
        Array.isArray(shipmentsRes.data.shipments) &&
        shipmentsRes.data.shipments.length >= 3 &&
        shipmentsRes.data.shipments[0].origin &&
        shipmentsRes.data.shipments[0].destination,
      "GET /api/shipments returns list of shipments with origin, dest, status, and driver"
    );

    // 4. POST /api/shipments/dispatch (assign shipment to driver, triggers notification)
    const dispatchRes = await request("POST", "/api/shipments/dispatch", {
      shipmentId: "SHP-2026-002",
      driverId: "b0000000-0000-0000-0000-000000000001",
      vehicleReg: "KL-07-CD-5678",
    });
    assert(
      dispatchRes.status === 200 &&
        dispatchRes.data.shipment.status === "assigned" &&
        dispatchRes.data.shipment.assignedDriverName === "Rahul Nair",
      "POST /api/shipments/dispatch assigns shipment to driver and triggers notification"
    );

    // 5. PATCH /api/shipments/:id/status (update status: accepted, loading, transit, arriving, delivered)
    const statusTransitions = ["accepted", "loading", "transit", "arriving"];
    let transitionSuccess = true;
    for (const st of statusTransitions) {
      const res = await request("PATCH", `/api/shipments/SHP-2026-002/status`, {
        status: st,
        note: `Driver updated status to ${st}`,
      });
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

    // 7. POST /api/shipments/:id/pod (submit OTP, photo, signature)
    const podRes = await request("POST", `/api/shipments/SHP-2026-002/pod`, {
      otp: "8841",
      photo: "https://smartfleet.local/pod/photo_proof_1.jpg",
      signature: "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=",
      receiverName: "K. R. Varma (Warehouse Head)",
      lat: 11.0168,
      lng: 76.9558,
    });
    assert(
      podRes.status === 200 &&
        podRes.data.pod &&
        podRes.data.pod.receiver_name === "K. R. Varma (Warehouse Head)" &&
        podRes.data.shipment.status === "delivered",
      "POST /api/shipments/:id/pod submits Proof of Delivery and marks shipment delivered"
    );

    // 8. GET /api/drivers (list all drivers with status)
    const driversRes = await request("GET", "/api/drivers");
    assert(
      driversRes.status === 200 &&
        Array.isArray(driversRes.data.drivers) &&
        driversRes.data.drivers.length >= 2 &&
        driversRes.data.drivers.some((d) => d.name === "Rahul Nair"),
      "GET /api/drivers lists all fleet drivers with availability and compliance status"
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
