-- =============================================================================
-- CravePulse V3 Development Seed Passwords
-- Sets working BCrypt hashes for the 4 seeded dev accounts:
--   customer@cravepulse.local / owner@cravepulse.local / delivery@cravepulse.local -> Password123
--   admin@cravepulse.local -> Admin1234
-- =============================================================================

UPDATE users
SET password_hash = '$2a$10$9StTjYVqqYMr1g6hPFzyGOgkHfd89yugwN.U8z5jpfWVQbksXK0Z2'
WHERE email IN ('customer@cravepulse.local', 'owner@cravepulse.local', 'delivery@cravepulse.local');

UPDATE users
SET password_hash = '$2a$10$LhBnWKdZi8oD7h4Np0B5YuVJHke4IRGDLPGNx3ukKtaIeYFRng.A2'
WHERE email = 'admin@cravepulse.local';
