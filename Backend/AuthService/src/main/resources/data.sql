-- Seed the 4 fixed roles on every startup.
-- INSERT IGNORE ensures no duplicates if the row already exists.
-- These match the RoleName enum exactly.
-- IDs are explicit: SUBSCRIBER=1, ADMIN=2, SUPPORT=3, OPS=4

INSERT IGNORE INTO roles (id, name, deleted, created_at, created_by)
VALUES (1, 'SUBSCRIBER', false, NOW(), 'SYSTEM');

INSERT IGNORE INTO roles (id, name, deleted, created_at, created_by)
VALUES (2, 'ADMIN', false, NOW(), 'SYSTEM');

INSERT IGNORE INTO roles (id, name, deleted, created_at, created_by)
VALUES (3, 'SUPPORT', false, NOW(), 'SYSTEM');

INSERT IGNORE INTO roles (id, name, deleted, created_at, created_by)
VALUES (4, 'OPS', false, NOW(), 'SYSTEM');

-- Seed Admin user
-- Password: Admin@123 (BCrypt hash)
INSERT IGNORE INTO users (username, email, first_name, last_name, password, status, deleted, created_at, created_by)
VALUES ('admin', 'admin@sbs.com', 'System', 'Admin',
        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
        'ACTIVE', false, NOW(), 'SYSTEM');

-- Assign ADMIN + SUBSCRIBER roles to admin user
-- (uses subqueries so it works regardless of auto-generated IDs)
INSERT IGNORE INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.username = 'admin' AND r.name = 'ADMIN';

INSERT IGNORE INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE u.username = 'admin' AND r.name = 'SUBSCRIBER';

-- Seed Subscriber profile for admin
INSERT IGNORE INTO subscribers (user_id, currency, timezone, deleted, created_at, created_by)
SELECT id, 'USD', 'UTC', false, NOW(), 'SYSTEM'
FROM users WHERE username = 'admin'
AND id NOT IN (SELECT user_id FROM subscribers);
