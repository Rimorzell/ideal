-- V3__seed_admin.sql
-- Seed default admin user
-- Password: admin123 (BCrypt hash)
-- IMPORTANT: Change this password immediately in production!

INSERT INTO users (id, username, password_hash, role, enabled, failed_login_attempts)
VALUES (
    'a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11',
    'admin',
    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZRGdjGj/n3.rsM7KhBrxQxHnWgW.a',
    'ADMIN',
    TRUE,
    0
);
