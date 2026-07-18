-- Policy Service Schema
-- Roles table
CREATE TABLE IF NOT EXISTS roles (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at  TIMESTAMP DEFAULT now()
);

-- Permissions table
CREATE TABLE IF NOT EXISTS permissions (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255),
    resource    VARCHAR(100),
    action      VARCHAR(50),
    created_at  TIMESTAMP DEFAULT now()
);

-- Role-Permission join table
CREATE TABLE IF NOT EXISTS role_permissions (
    role_id       UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- User-Role assignment table
CREATE TABLE IF NOT EXISTS user_roles (
    user_id     UUID NOT NULL,
    role_id     UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    assigned_at TIMESTAMP DEFAULT now(),
    PRIMARY KEY (user_id, role_id)
);

-- Indexes
CREATE INDEX IF NOT EXISTS idx_user_roles_user_id        ON user_roles(user_id);
CREATE INDEX IF NOT EXISTS idx_role_permissions_role_id  ON role_permissions(role_id);

-- ----------------------------------------------------------------
-- Seed data
-- ----------------------------------------------------------------
INSERT INTO roles (name, description) VALUES
    ('ROLE_USER',      'Standard user'),
    ('ROLE_ADMIN',     'Administrator'),
    ('ROLE_MODERATOR', 'Content moderator')
ON CONFLICT (name) DO NOTHING;

INSERT INTO permissions (name, resource, action, description) VALUES
    ('user:read',    'user',   'read',   'Read user profiles'),
    ('user:write',   'user',   'write',  'Update user profiles'),
    ('user:delete',  'user',   'delete', 'Delete users'),
    ('policy:read',  'policy', 'read',   'Read policies'),
    ('policy:admin', 'policy', 'admin',  'Manage policies'),
    ('audit:read',   'audit',  'read',   'Read audit logs')
ON CONFLICT (name) DO NOTHING;

-- Assign permissions to ROLE_USER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_USER'
  AND p.name IN ('user:read', 'policy:read')
ON CONFLICT DO NOTHING;

-- Assign permissions to ROLE_MODERATOR
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_MODERATOR'
  AND p.name IN ('user:read', 'user:write', 'policy:read', 'audit:read')
ON CONFLICT DO NOTHING;

-- Assign all permissions to ROLE_ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_ADMIN'
ON CONFLICT DO NOTHING;
