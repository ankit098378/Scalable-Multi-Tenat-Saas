# Scalable Multi-Tenant B2B SaaS — Java Full-Stack Starter

A production-oriented starter for a **multi-tenant B2B SaaS** platform with a
**Spring Boot 3 / Java 21** backend and a **React + Vite + TypeScript** SPA frontend.

The defining feature: **tenant isolation is enforced at the PostgreSQL database
level with Row-Level Security (RLS)**, not just in application code — so even a bug
in the app can never leak one tenant's data to another.

---

## ✨ Features

| Area | What's included |
| --- | --- |
| **Multi-tenancy** | Pooled schema + per-request tenant context + PostgreSQL RLS (`SET LOCAL app.current_tenant_id`) |
| **Auth** | JWT (human users) **and** hashed API keys (machine-to-machine) |
| **RBAC** | Role-based permissions enforced with `@PreAuthorize("@perm.can('...')")` |
| **Tenant resolution** | `x-tenant-id` header or default membership; verified against `tenant_memberships` |
| **Rate limiting** | Tiered (Free/Pro/Enterprise) per-tenant limits via Redis, with in-memory fallback |
| **Audit logging** | Append-only, tenant-scoped, REQUIRES_NEW transaction |
| **Billing model** | `subscriptions` + `entitlements`-style plan tiers (Stripe-ready) |
| **API docs** | Auto-generated Swagger UI at `/swagger-ui.html` |
| **Frontend** | Login, register, tenant switching, Projects CRUD, Members, API Keys |

---

## 🧱 Tech Stack

**Backend**
- Java 21, Spring Boot 3.3, Spring Security, Spring Data JPA / Hibernate 6
- PostgreSQL 16 with **Row-Level Security**, Flyway migrations
- Redis 7 (rate limiting), JWT (jjwt), Springdoc OpenAPI, Lombok, Maven

**Frontend**
- React 18, Vite 5, TypeScript, React Router 6, Axios

```
                ┌──────────────┐
   Browser ───▶ │  React SPA   │  (Vite :5173 / nginx :3000)
                └──────┬───────┘
                       │  REST + JWT / x-api-key + x-tenant-id
                ┌──────▼───────┐
                │ Spring Boot  │  Fastify-style stateless API
                │   (Java 21)  │  auth filter → tenant interceptor → rate limit → controllers
                └──┬────────┬──┘
                   │        │
            ┌──────▼──┐  ┌──▼─────────┐
            │  Redis  │  │ PostgreSQL │  RLS guarantees tenant isolation
            └─────────┘  └────────────┘
```

---

## 📁 Project Structure

```
b2b-saas-java/
├── docker-compose.yml          # postgres + redis + backend + frontend
├── docker/postgres/            # creates the non-superuser app role (saas_app)
├── backend/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/main/
│       ├── java/com/saas/
│       │   ├── SaasApplication.java
│       │   ├── config/         # Security, CORS, OpenAPI, properties, seed
│       │   ├── domain/         # JPA entities + enums
│       │   ├── repository/     # Spring Data JPA
│       │   ├── dto/            # request/response records
│       │   ├── service/        # business logic
│       │   ├── controller/     # REST controllers
│       │   ├── security/       # JWT, API keys, RBAC (PermissionService)
│       │   ├── tenancy/        # TenantContext, TenantInterceptor, TenantRlsAspect
│       │   ├── ratelimit/      # Redis rate limiter + interceptor
│       │   └── exception/      # global error handling
│       └── resources/
│           ├── application.yml / application-dev.yml
│           └── db/migration/   # V1 schema, V2 RLS policies, V3 grants
└── frontend/
    ├── package.json
    ├── Dockerfile / nginx.conf
    └── src/                    # React app (api, context, components, pages)
```

---

## 🚀 Quick Start (Docker)

```bash
cd b2b-saas-java
docker compose up --build
```

Then open:

| URL | What |
| --- | --- |
| http://localhost:3000 | **React UI** |
| http://localhost:8080/swagger-ui.html | API docs |
| http://localhost:8080/api/v1/health | Health check |

### Demo accounts (seeded automatically)

All use password **`password123`**:

| Email | Role | Can do |
| --- | --- | --- |
| `owner@acme.dev` | OWNER | everything |
| `admin@acme.dev` | ADMIN | manage projects, members, API keys |
| `member@acme.dev` | MEMBER | create/edit projects only |
| `guest@acme.dev` | GUEST | read projects only |

> Log in as `guest@acme.dev` and try to create a project — the backend returns **403**.
> That's RBAC working end-to-end.

---

## 🛠️ Manual / Dev run

**Prerequisites:** JDK 21, Maven, Node 20+, Docker (for Postgres + Redis).

```bash
# 1. Start Postgres + Redis (creates the saas_app role on first run)
docker compose up -d postgres redis

# 2. Backend
cd backend
cp ../.env.example .env       # or export the vars
./mvnw spring-boot:run        # or: mvn spring-boot:run

# 3. Frontend
cd ../frontend
cp .env.example .env
npm install
npm run dev                   # http://localhost:5173
```

---

## 🔑 How multi-tenancy & RLS work

Every request flows through three layers:

1. **`AuthenticationFilter`** — validates the JWT (or API key) and sets the principal.
2. **`TenantInterceptor`** — resolves the target tenant from the `x-tenant-id` header
   (or the user's default membership), verifies the user is an active member, loads
   their role and subscription tier, and stores it in `TenantContext` (ThreadLocal).
3. **`TenantRlsAspect`** — before **any** repository call, runs
   `SET LOCAL app.current_tenant_id = '<tenant>'` on the transaction's connection.

PostgreSQL then enforces isolation at the data layer:

```sql
CREATE POLICY tenant_isolation ON projects
    AS RESTRICTIVE
    USING      (tenant_id = current_tenant_id())
    WITH CHECK (tenant_id = current_tenant_id());
```

**Important security detail:** the app connects as a **non-superuser** role
(`saas_app`), because PostgreSQL superusers bypass RLS. Flyway runs migrations as
the `postgres` superuser (owner) and grants the app role limited privileges.

> `SET LOCAL` is transaction-scoped, so it is safe with PgBouncer transaction
> pooling — the setting is cleared when the transaction commits.

---

## 🛡️ RBAC permission matrix

| Permission | OWNER | ADMIN | MEMBER | BILLING_ADMIN | GUEST |
| --- | :---: | :---: | :---: | :---: | :---: |
| `tenant:delete` | ✅ | | | | |
| `tenant:update` / `tenant:read` | ✅ | ✅ | | ✅ | |
| `member:invite` / `member:remove` | ✅ | ✅ | | | |
| `api_key:create` / `api_key:revoke` | ✅ | ✅ | | | |
| `billing:manage` | ✅ | | | ✅ | |
| `resource:create/update/delete` | ✅ | ✅ | ✅ | | |
| `resource:read` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `audit:read` | ✅ | ✅ | | ✅ | |

---

## 📡 API reference (selected)

All under `/api/v1`. Authenticated requests need `Authorization: Bearer <jwt>`
and `x-tenant-id: <uuid>` (omittable if using the default tenant).

| Method | Path | Permission | Notes |
| --- | --- | --- | --- |
| POST | `/auth/register` | public | creates user + tenant + subscription |
| POST | `/auth/login` | public | returns JWT + tenant list |
| GET | `/auth/me` | authenticated | current user + tenants |
| GET | `/tenants/current` | tenant member | current tenant |
| POST | `/tenants` | authenticated | create another tenant |
| GET/POST | `/projects` | `resource:read` / `resource:create` | tenant-scoped |
| GET/POST/PATCH/DELETE | `/memberships` | `tenant:read` / `member:*` | tenant members |
| GET/POST/DELETE | `/api-keys` | `api_key:create` / `api_key:revoke` | key shown **once** |
| GET | `/audit-logs` | `audit:read` | paginated audit trail |

### Calling with an API key (machine access)

```bash
curl -H "x-api-key: ak_live_...." \
     http://localhost:8080/api/v1/projects
```

---

## ⚙️ Rate limits (per tenant, per minute)

Configurable via env / `application.yml`:

| Tier | Requests/min |
| --- | --- |
| FREE | 100 |
| PRO | 1,000 |
| ENTERPRISE | 10,000 |

Exceeding the limit returns **HTTP 429**.

---

## 🔒 Production hardening checklist

- [ ] Replace `JWT_SECRET` and DB passwords with secrets (Vault / AWS SM).
- [ ] Add refresh tokens + token rotation.
- [ ] Wire real Stripe webhooks → `subscriptions` / `entitlements`.
- [ ] Add read replicas + PgBouncer (transaction mode) for connection pooling.
- [ ] Run API behind a WAF / API gateway; add request timeouts.
- [ ] Centralised structured logging + tracing (`tenant_id`, `request_id`).
- [ ] Run as non-root container images; restrict DB role privileges further.
- [ ] Add automated tests (the project is wired for JUnit + Vitest).

---

## 📄 License

MIT — provided as an educational/production starter.
