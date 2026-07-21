-- =====================================================================
-- V3: Grant the runtime application role (saas_app) access to objects.
-- The app connects as a NON-superuser role so that Row-Level Security
-- actually enforces isolation (superusers bypass RLS).
-- =====================================================================

GRANT USAGE ON SCHEMA public TO saas_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO saas_app;
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA public TO saas_app;

-- Cover any tables created by future migrations
ALTER DEFAULT PRIVILEGES IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO saas_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA public
    GRANT EXECUTE ON FUNCTIONS TO saas_app;
