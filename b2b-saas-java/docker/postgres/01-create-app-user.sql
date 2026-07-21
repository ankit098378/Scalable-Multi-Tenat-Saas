-- Runs once on first database initialisation (mounted via docker-entrypoint-initdb.d).
-- Creates a NON-superuser application role so Postgres Row-Level Security is enforced.
CREATE USER saas_app WITH PASSWORD 'saas_password';
