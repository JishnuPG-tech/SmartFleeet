-- Migration: Device tokens for FCM push notifications & uniqueness constraints
-- Date: 2026-12-04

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

CREATE INDEX IF NOT EXISTS idx_device_tokens_user_active
    ON device_tokens (user_id)
    WHERE revoked_at IS NULL;

-- Enforce uniqueness on non-empty driver phone, vehicle_plate, and license_no
CREATE UNIQUE INDEX IF NOT EXISTS idx_drivers_phone_unique
    ON drivers (phone);

CREATE UNIQUE INDEX IF NOT EXISTS idx_drivers_plate_unique
    ON drivers (vehicle_plate)
    WHERE vehicle_plate IS NOT NULL AND vehicle_plate <> '';

CREATE UNIQUE INDEX IF NOT EXISTS idx_drivers_license_unique
    ON drivers (license_no)
    WHERE license_no IS NOT NULL AND license_no <> '';
