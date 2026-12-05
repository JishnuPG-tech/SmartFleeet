-- ==============================================================================
-- SmartFleet Supabase PostgreSQL Schema
-- Matches Android Room Database Entity Models (ShipmentEntity, LocationPingEntity, ProofOfDeliveryEntity)
-- ==============================================================================

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ------------------------------------------------------------------------------
-- 1. Users Table (Auth & Profiles)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role VARCHAR(50) NOT NULL DEFAULT 'driver', -- 'super_admin', 'dispatcher', 'driver'
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(20) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE,
    pin_hash VARCHAR(255),
    status VARCHAR(50) NOT NULL DEFAULT 'active', -- 'pending_verification', 'active', 'inactive', 'suspended'
    plate VARCHAR(50),
    license VARCHAR(50),
    language VARCHAR(10) DEFAULT 'en',
    theme VARCHAR(20) DEFAULT 'indigo',
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- ------------------------------------------------------------------------------
-- 2. Drivers Table (Driver Compliance & Live Telemetry State)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS drivers (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    vehicle_plate VARCHAR(50),
    license_no VARCHAR(50),
    status VARCHAR(50) DEFAULT 'pending_verification', -- 'pending_verification', 'active', 'inactive'
    availability VARCHAR(50) DEFAULT 'available', -- 'available', 'on_trip', 'offline'
    current_lat DOUBLE PRECISION,
    current_lng DOUBLE PRECISION,
    speed_kmh REAL DEFAULT 0.0,
    last_seen_at TIMESTAMPTZ DEFAULT NOW(),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- ------------------------------------------------------------------------------
-- 3. Shipments Table (Matches Android ShipmentEntity)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS shipments (
    id VARCHAR(100) PRIMARY KEY,
    origin TEXT NOT NULL,
    destination TEXT NOT NULL,
    goods_type VARCHAR(100) NOT NULL DEFAULT 'General Freight',
    weight_tons NUMERIC(10, 2) NOT NULL DEFAULT 0.0,
    distance_km NUMERIC(10, 2) NOT NULL DEFAULT 0.0,
    status VARCHAR(50) NOT NULL DEFAULT 'created', -- 'created', 'assigned', 'accepted', 'loading', 'transit', 'arriving', 'delivered', 'cancelled', 'rejected'
    reporting_time TIMESTAMPTZ,
    pickup_address TEXT,
    drop_address TEXT,
    assigned_driver_id UUID REFERENCES users(id) ON DELETE SET NULL,
    assigned_driver_name VARCHAR(255),
    assigned_driver_phone VARCHAR(20),
    assigned_vehicle_reg VARCHAR(50),
    recipient_phone VARCHAR(20),
    current_milestone VARCHAR(50) NOT NULL DEFAULT 'created',
    is_offline_queued BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- ------------------------------------------------------------------------------
-- 4. Location Pings Table (Matches Android LocationPingEntity)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS location_pings (
    id BIGSERIAL PRIMARY KEY,
    local_id BIGINT,
    shipment_id VARCHAR(100) REFERENCES shipments(id) ON DELETE CASCADE,
    driver_id UUID REFERENCES users(id) ON DELETE CASCADE,
    lat DOUBLE PRECISION NOT NULL,
    lng DOUBLE PRECISION NOT NULL,
    speed_kmh REAL DEFAULT 0.0,
    bearing REAL DEFAULT 0.0,
    accuracy REAL DEFAULT 0.0,
    recorded_at TIMESTAMPTZ DEFAULT NOW(),
    is_synced BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- ------------------------------------------------------------------------------
-- 5. Proof of Delivery Table (Matches Android ProofOfDeliveryEntity)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS proof_of_delivery (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    shipment_id VARCHAR(100) UNIQUE NOT NULL REFERENCES shipments(id) ON DELETE CASCADE,
    receiver_name VARCHAR(255) NOT NULL,
    receiver_otp VARCHAR(20),
    photo_urls TEXT[] DEFAULT ARRAY[]::TEXT[],
    signature_url TEXT,
    lat DOUBLE PRECISION,
    lng DOUBLE PRECISION,
    delivered_at TIMESTAMPTZ DEFAULT NOW(),
    is_synced BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- ------------------------------------------------------------------------------
-- 6. Notifications Table (Dispatch Alerts & Status Pushes)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    shipment_id VARCHAR(100) REFERENCES shipments(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(50) DEFAULT 'dispatch',
    read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- ------------------------------------------------------------------------------
-- 7. Device Tokens Table (FCM Push Notifications)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS device_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    installation_id VARCHAR(128) NOT NULL,
    token TEXT NOT NULL,
    platform VARCHAR(20) NOT NULL DEFAULT 'android',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    revoked_at TIMESTAMPTZ,
    UNIQUE (user_id, installation_id)
);

-- -------------------------------------------------------------------------------
-- 8. Vehicles (Fleet Registry)
-- -------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS vehicles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reg_no VARCHAR(50) NOT NULL UNIQUE,
    type VARCHAR(50) NOT NULL,
    capacity_kg INTEGER NOT NULL CHECK (capacity_kg > 0),
    status VARCHAR(30) NOT NULL DEFAULT 'available',
    default_driver_id UUID REFERENCES users(id) ON DELETE SET NULL,
    doc_expiry DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- -------------------------------------------------------------------------------
-- 9. App Releases (Admin release governance and client update checks)
-- -------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS app_releases (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    flavor VARCHAR(20) NOT NULL CHECK (flavor IN ('direct', 'play')),
    version_code INTEGER NOT NULL CHECK (version_code > 0),
    version_name VARCHAR(50) NOT NULL,
    min_supported_version_code INTEGER NOT NULL DEFAULT 1
        CHECK (min_supported_version_code > 0),
    apk_url TEXT NOT NULL CHECK (apk_url ~ '^https://'),
    sha256_checksum CHAR(64) NOT NULL CHECK (sha256_checksum ~ '^[0-9a-fA-F]{64}$'),
    file_size_bytes BIGINT NOT NULL CHECK (file_size_bytes > 0),
    release_notes_en TEXT NOT NULL DEFAULT '',
    release_notes_ml TEXT NOT NULL DEFAULT '',
    rollout_percentage SMALLINT NOT NULL DEFAULT 100
        CHECK (rollout_percentage BETWEEN 0 AND 100),
    is_halted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (flavor, version_code)
);

-- ------------------------------------------------------------------------------
-- 10. Audit Logs Table (Immutable Enterprise Security & System Event Log)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id UUID REFERENCES users(id) ON DELETE SET NULL,
    actor_role VARCHAR(50),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id VARCHAR(100),
    diff_json JSONB,
    ip_address VARCHAR(45),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ------------------------------------------------------------------------------
-- Enable RLS without client-facing policies. Trusted server functions use
-- service_role; anon/authenticated clients must not access these tables.
-- ------------------------------------------------------------------------------
ALTER TABLE users ENABLE ROW LEVEL SECURITY;
ALTER TABLE drivers ENABLE ROW LEVEL SECURITY;
ALTER TABLE shipments ENABLE ROW LEVEL SECURITY;
ALTER TABLE location_pings ENABLE ROW LEVEL SECURITY;
ALTER TABLE proof_of_delivery ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE device_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE vehicles ENABLE ROW LEVEL SECURITY;
ALTER TABLE app_releases ENABLE ROW LEVEL SECURITY;

REVOKE ALL ON TABLE users, drivers, shipments, location_pings,
    proof_of_delivery, notifications, device_tokens FROM anon, authenticated;
REVOKE ALL ON TABLE vehicles, app_releases FROM anon, authenticated;

-- ------------------------------------------------------------------------------
-- Indexes for High Performance Queries
-- ------------------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_users_phone ON users(phone);
CREATE INDEX IF NOT EXISTS idx_drivers_status ON drivers(status, availability);
CREATE INDEX IF NOT EXISTS idx_shipments_status ON shipments(status);
CREATE INDEX IF NOT EXISTS idx_shipments_driver ON shipments(assigned_driver_id);
CREATE INDEX IF NOT EXISTS idx_location_pings_shipment ON location_pings(shipment_id, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_notifications_user ON notifications(user_id, read, created_at DESC);

-- ------------------------------------------------------------------------------
-- Seed Initial Demo / Test Data
-- ------------------------------------------------------------------------------
INSERT INTO users (id, role, name, phone, email, pin_hash, status)
VALUES (
    'a0000000-0000-0000-0000-000000000001',
    'dispatcher',
    'Fleet Control Dispatcher',
    '9999999999',
    'dispatcher@smartfleet.io',
    NULL,
    'active'
) ON CONFLICT (phone) DO NOTHING;

INSERT INTO users (id, role, name, phone, email, pin_hash, status, plate, license)
VALUES (
    'b0000000-0000-0000-0000-000000000001',
    'driver',
    'Rahul Nair',
    '9876543210',
    'rahul.driver@smartfleet.io',
    NULL,
    'active',
    'KL-07-CD-5678',
    'DL-KL07-202200192'
) ON CONFLICT (phone) DO NOTHING;
UPDATE users
SET pin_hash = NULL
WHERE phone IN ('9999999999', '9876543210', '9876543211')
  AND pin_hash IN ('1234', '5678');

INSERT INTO drivers (user_id, name, phone, vehicle_plate, license_no, status, availability, current_lat, current_lng)
VALUES (
    'b0000000-0000-0000-0000-000000000001',
    'Rahul Nair',
    '9876543210',
    'KL-07-CD-5678',
    'DL-KL07-202200192',
    'active',
    'available',
    9.9816,
    76.2999
) ON CONFLICT (user_id) DO NOTHING;

INSERT INTO users (id, role, name, phone, email, pin_hash, status, plate, license)
VALUES (
    'b0000000-0000-0000-0000-000000000002',
    'driver',
    'Anand Kumar',
    '9876543211',
    'anand.driver@smartfleet.io',
    NULL,
    'active',
    'KL-01-AB-1234',
    'DL-KL01-202100881'
) ON CONFLICT (phone) DO NOTHING;

INSERT INTO drivers (user_id, name, phone, vehicle_plate, license_no, status, availability, current_lat, current_lng)
VALUES (
    'b0000000-0000-0000-0000-000000000002',
    'Anand Kumar',
    '9876543211',
    'KL-01-AB-1234',
    'DL-KL01-202100881',
    'active',
    'available',
    8.5241,
    76.9366
) ON CONFLICT (user_id) DO NOTHING;

INSERT INTO shipments (
    id, origin, destination, goods_type, weight_tons, distance_km, status,
    pickup_address, drop_address, assigned_driver_id, assigned_driver_name,
    assigned_driver_phone, assigned_vehicle_reg, current_milestone
) VALUES 
(
    'SHP-2026-001',
    'Cochin Marine Terminal',
    'Bangalore Whitefield Logistics Hub',
    'Container Electronics & Components',
    18.5,
    542.0,
    'assigned',
    'Wharf Road, Willingdon Island, Kochi, Kerala 682003',
    'EPIP Zone, Whitefield, Bengaluru, Karnataka 560066',
    'b0000000-0000-0000-0000-000000000001',
    'Rahul Nair',
    '9876543210',
    'KL-07-CD-5678',
    'assigned'
),
(
    'SHP-2026-002',
    'Chennai Port Terminal',
    'Coimbatore Industrial Area',
    'Automotive Machinery Parts',
    22.0,
    508.0,
    'created',
    'Rajaji Salai, Chennai Port, Chennai, Tamil Nadu 600001',
    'Peelamedu, Coimbatore, Tamil Nadu 641004',
    NULL,
    NULL,
    NULL,
    NULL,
    'created'
),
(
    'SHP-2026-003',
    'Trivandrum Central Depot',
    'Kozhikode Distribution Center',
    'FMCG Packaged Goods',
    12.4,
    395.0,
    'transit',
    'Thampanoor, Thiruvananthapuram, Kerala 695001',
    'Mavoor Road, Kozhikode, Kerala 673004',
    'b0000000-0000-0000-0000-000000000002',
    'Anand Kumar',
    '9876543211',
    'KL-01-AB-1234',
    'transit'
) ON CONFLICT (id) DO NOTHING;
