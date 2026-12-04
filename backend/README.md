# SmartFleet Node.js Express Backend & Supabase Database Engine

Production-grade, resilient, zero-dependency compatible Node.js Express backend server and Supabase PostgreSQL schema engineered for SmartFleet Android (Jetpack Compose + Room) and Fleet Dispatch Control.

---

## 1. Directory Structure

```
/data/antigravity/smartfleet_backend_node/
├── package.json              # Express, @supabase/supabase-js, pg, cors, dotenv
├── .env.example              # Sample environment config (ports, secrets, DB strings)
├── supabase_schema.sql       # Full Supabase PostgreSQL schema matching Room DB
├── server.js                 # Dual-mode Express 4.x / Zero-Dependency native Node HTTP runner
├── test_api.js               # 10/10 End-to-end automated verification test suite
├── src/
│   ├── auth.js               # HMAC-SHA256 JWT & PIN verification (native crypto)
│   ├── store.js              # Unified storage (Supabase, Postgres PG Pool, or Embedded Memory)
│   └── routes/
│       ├── auth.js           # POST /api/auth/login, POST /api/auth/register
│       ├── shipments.js      # GET /api/shipments, POST dispatch, PATCH status, telemetry, POD
│       └── drivers.js        # GET /api/drivers, GET /api/drivers/:id
└── README.md                 # Complete API documentation & schema guide
```

`generate_backend.py` is intentionally disabled: the legacy generator overwrote
backend files with insecure defaults. Treat the version-controlled `app/` source
and reviewed migrations as authoritative.

---

## 2. API Endpoints Specification

### 1. Driver Authentication (Phone + PIN)
- **Endpoint:** `POST /api/auth/login`
- **Request Body:**
  ```json
  {
    "phone": "9876543210",
    "pin": "<provisioned credential>"
  }
  ```
- **Response (200 OK):**
  ```json
  {
    "success": true,
    "user": {
      "id": "b0000000-0000-0000-0000-000000000001",
      "name": "Rahul Nair",
      "phone": "9876543210",
      "role": "driver",
      "status": "active",
      "plate": "KL-07-CD-5678",
      "license": "DL-KL07-202200192"
    },
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
  }
  ```

### 2. Driver Self-Registration
- **Endpoint:** `POST /api/auth/register`
- **Request Body:**
  ```json
  {
    "name": "Suresh Menon",
    "phone": "9847112233",
    "plate": "KL-08-EF-9988",
    "license": "DL-KL08-202300551",
    "pin": "4321"
  }
  ```
- **Response (201 Created):**
  ```json
  {
    "success": true,
    "message": "Driver self-registration submitted. Fleet Admin verification pending.",
    "user": {
      "id": "usr-1732777200000-123",
      "name": "Suresh Menon",
      "phone": "9847112233",
      "plate": "KL-08-EF-9988",
      "license": "DL-KL08-202300551",
      "status": "pending_verification"
    }
  }
  ```

### 3. List Shipments
- **Endpoint:** `GET /api/shipments?status=assigned&driverId=b0000000-0000-0000-0000-000000000001`
- **Response (200 OK):**
  Matches Android Room `ShipmentEntity` fields directly:
  ```json
  {
    "success": true,
    "count": 1,
    "shipments": [
      {
        "id": "SHP-2026-001",
        "origin": "Cochin Marine Terminal",
        "destination": "Bangalore Whitefield Logistics Hub",
        "goodsType": "Container Electronics & Components",
        "weightTons": 18.5,
        "distanceKm": 542.0,
        "status": "assigned",
        "reportingTime": "2026-11-28T10:00:00.000Z",
        "pickupAddress": "Wharf Road, Willingdon Island, Kochi, Kerala 682003",
        "dropAddress": "EPIP Zone, Whitefield, Bengaluru, Karnataka 560066",
        "assignedDriverName": "Rahul Nair",
        "assignedDriverPhone": "9876543210",
        "assignedVehicleReg": "KL-07-CD-5678",
        "currentMilestone": "assigned",
        "isOfflineQueued": false,
        "updatedAt": 1732777200000
      }
    ]
  }
  ```

### 4. Dispatch Assignment
- **Endpoint:** `POST /api/shipments/dispatch`
- **Request Body:**
  ```json
  {
    "shipmentId": "SHP-2026-002",
    "driverId": "b0000000-0000-0000-0000-000000000001",
    "vehicleReg": "KL-07-CD-5678"
  }
  ```
- **Response (200 OK):**
  Assigns shipment to driver, updates status to `assigned`, and automatically generates a dispatch notification.

### 5. Transition Shipment Status
- **Endpoint:** `PATCH /api/shipments/:id/status`
- **Allowed Statuses:** `accepted`, `loading`, `transit`, `arriving`, `delivered`
- **Request Body:**
  ```json
  {
    "status": "transit",
    "note": "Departed Cochin terminal on highway NH-544"
  }
  ```
- **Response (200 OK):**
  ```json
  {
    "success": true,
    "message": "Shipment SHP-2026-002 status transitioned to transit",
    "shipment": { ... }
  }
  ```

### 6. Ingest GPS Telemetry
- **Endpoint:** `POST /api/shipments/:id/telemetry`
- **Headers:** `Authorization: Bearer <token>`
- **Request Body (Single or Batch):**
  ```json
  {
    "lat": 10.0159,
    "lng": 76.3419,
    "speed": 62.5,
    "bearing": 45.0,
    "accuracy": 3.5
  }
  ```
- **Response (200 OK):**
  Records GPS ping to `location_pings` table and updates driver live position.

### 7. Proof of Delivery (POD)
- **Endpoint:** `POST /api/shipments/:id/pod`
- **Request Body:**
  ```json
  {
    "otp": "8841",
    "photo": "https://storage.supabase.co/pod/photo_001.jpg",
    "signature": "data:image/png;base64,iVBORw0KGgo...",
    "receiverName": "K. R. Varma (Warehouse Head)",
    "lat": 11.0168,
    "lng": 76.9558
  }
  ```
- **Response (200 OK):**
  Records POD to `proof_of_delivery` table and transitions shipment status to `delivered`.

### 8. List Fleet Drivers
- **Endpoint:** `GET /api/drivers?availability=available`
- **Response (200 OK):**
  Lists all drivers with compliance status, current vehicle plate, and real-time availability.

---

## 3. Room Database & Supabase Schema Parity

| Android Room Entity | SQLite Table | Supabase PostgreSQL Table |
|---|---|---|
| `ShipmentEntity` | `shipments` | `shipments` |
| `LocationPingEntity` | `location_pings` | `location_pings` |
| `ProofOfDeliveryEntity` | `proof_of_delivery` | `proof_of_delivery` |
| Driver Model | N/A (Server Auth) | `users` & `drivers` |
| Push Alerts | N/A (FCM) | `notifications` |

---

## 4. Verification & Testing

To run the automated verification suite:
```bash
node test_api.js
```
All 10 test assertions execute against the live server and verify:
- Health check
- Valid & invalid PIN logins
- Pending driver registration
- Shipment listing & Room entity compatibility
- Dispatch & driver notification triggers
- State machine milestone transitions (`accepted` -> `loading` -> `transit` -> `arriving` -> `delivered`)
- Driver GPS telemetry capture
- Proof of Delivery (POD) submission
- Fleet driver directory listing
