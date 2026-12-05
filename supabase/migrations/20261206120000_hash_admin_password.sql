-- Hash admin password_hash/pin_hash with bcrypt (pgcrypto) so /auth/login succeeds without plaintext fallback
UPDATE public.users
SET
    password_hash = extensions.crypt('Jishnu2005', extensions.gen_salt('bf', 10)),
    pin_hash = extensions.crypt('Jishnu2005', extensions.gen_salt('bf', 10))
WHERE email = 'jishnupg2005@gmail.com';
