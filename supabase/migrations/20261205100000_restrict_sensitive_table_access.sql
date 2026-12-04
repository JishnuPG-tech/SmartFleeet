DO $$
DECLARE
    table_name TEXT;
    policy_name TEXT;
BEGIN
    FOREACH table_name IN ARRAY ARRAY[
        'users', 'drivers', 'shipments', 'location_pings',
        'proof_of_delivery', 'notifications', 'device_tokens',
        'trucks', 'trips', 'telemetry_logs', 'operational_alerts'
    ]
    LOOP
        IF to_regclass(format('public.%I', table_name)) IS NOT NULL THEN
            FOR policy_name IN
                SELECT policyname
                FROM pg_policies
                WHERE schemaname = 'public' AND tablename = table_name
            LOOP
                EXECUTE format(
                    'DROP POLICY %I ON public.%I',
                    policy_name,
                    table_name
                );
            END LOOP;

            EXECUTE format(
                'ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY',
                table_name
            );
            EXECUTE format(
                'REVOKE ALL ON TABLE public.%I FROM anon, authenticated',
                table_name
            );
        END IF;
    END LOOP;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN
        FOREACH table_name IN ARRAY ARRAY[
            'users', 'drivers', 'shipments', 'location_pings',
            'proof_of_delivery', 'notifications', 'device_tokens',
            'trucks', 'trips', 'telemetry_logs', 'operational_alerts'
        ]
        LOOP
            IF to_regclass(format('public.%I', table_name)) IS NOT NULL THEN
                EXECUTE format(
                    'GRANT ALL ON TABLE public.%I TO service_role',
                    table_name
                );
            END IF;
        END LOOP;
    END IF;
END;
$$;

ALTER TABLE IF EXISTS public.shipments
    ADD COLUMN IF NOT EXISTS recipient_phone VARCHAR(20);
ALTER TABLE IF EXISTS public.trips
    ADD COLUMN IF NOT EXISTS recipient_phone VARCHAR(20);

DO $$
BEGIN
    IF to_regclass('public.proof_of_delivery') IS NOT NULL THEN
        IF EXISTS (
            SELECT 1 FROM information_schema.columns
            WHERE table_schema = 'public'
              AND table_name = 'proof_of_delivery'
              AND column_name = 'receiver_otp'
        ) THEN
            EXECUTE 'UPDATE public.proof_of_delivery SET receiver_otp = NULL WHERE receiver_otp IS NOT NULL';
        END IF;
        IF EXISTS (
            SELECT 1 FROM information_schema.columns
            WHERE table_schema = 'public'
              AND table_name = 'proof_of_delivery'
              AND column_name = 'otp_code'
        ) THEN
            EXECUTE 'UPDATE public.proof_of_delivery SET otp_code = ''VERIFIED'' WHERE otp_code IS DISTINCT FROM ''VERIFIED''';
        END IF;
    END IF;

    IF to_regclass('public.users') IS NOT NULL THEN
        IF EXISTS (
            SELECT 1 FROM information_schema.columns
            WHERE table_schema = 'public'
              AND table_name = 'users'
              AND column_name = 'pin_hash'
        ) THEN
            EXECUTE 'UPDATE public.users SET pin_hash = NULL WHERE phone IN (''9999999999'', ''9876543210'', ''9876543211'') AND pin_hash IN (''1234'', ''5678'')';
        END IF;
        IF EXISTS (
            SELECT 1 FROM information_schema.columns
            WHERE table_schema = 'public'
              AND table_name = 'users'
              AND column_name = 'hashed_password'
        ) THEN
            EXECUTE 'UPDATE public.users SET hashed_password = NULL WHERE phone IN (''+91 98950 00000'', ''+91 94471 23456'', ''+91 98462 34567'', ''+91 97453 45678'')';
        END IF;
    END IF;
END;
$$;
