-- =====================================================================
-- V4: Tenant invitations (kept GLOBAL / no RLS so the accept endpoint,
-- which runs without tenant context, can look up by token hash).
-- New tables created by postgres are auto-granted to saas_app via the
-- ALTER DEFAULT PRIVILEGES in V3, but we grant explicitly to be safe.
-- =====================================================================

CREATE TABLE tenant_invitations (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id   UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    email       TEXT NOT NULL,
    role        TEXT NOT NULL DEFAULT 'MEMBER',
    token_hash  TEXT NOT NULL UNIQUE,
    status      TEXT NOT NULL DEFAULT 'pending',
    invited_by  UUID REFERENCES users(id),
    expires_at  TIMESTAMPTZ NOT NULL,
    accepted_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_invitations_tenant ON tenant_invitations(tenant_id);
CREATE INDEX idx_invitations_email  ON tenant_invitations(email);

GRANT SELECT, INSERT, UPDATE, DELETE ON tenant_invitations TO saas_app;
