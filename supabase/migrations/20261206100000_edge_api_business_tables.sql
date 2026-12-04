CREATE TABLE IF NOT EXISTS public.vehicles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reg_no VARCHAR(50) NOT NULL UNIQUE,
    type VARCHAR(50) NOT NULL,
    capacity_kg INTEGER NOT NULL CHECK (capacity_kg > 0),
    status VARCHAR(30) NOT NULL DEFAULT 'available',
    default_driver_id UUID REFERENCES public.users(id) ON DELETE SET NULL,
    doc_expiry DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.app_releases (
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

ALTER TABLE public.vehicles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.app_releases ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON TABLE public.vehicles, public.app_releases FROM anon, authenticated;
GRANT ALL ON TABLE public.vehicles, public.app_releases TO service_role;

CREATE INDEX IF NOT EXISTS idx_vehicles_status ON public.vehicles(status);
ALTER TABLE public.app_releases ADD COLUMN IF NOT EXISTS is_halted BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX IF NOT EXISTS idx_app_releases_latest
    ON public.app_releases(flavor, version_code DESC)
    WHERE is_halted = FALSE;
