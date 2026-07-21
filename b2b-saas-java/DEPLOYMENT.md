# 🚀 Deployment Guide

This guide covers how to take the **Acme SaaS** stack from `docker compose up`
(local) to a real production deployment.

The system has **four** runtime pieces:

| Piece | What | Typical host |
| --- | --- | --- |
| **Frontend** | Static React build (nginx) | CDN / static host |
| **Backend** | Spring Boot container | Container platform |
| **PostgreSQL** | Primary DB (RLS) | Managed Postgres |
| **Redis** | Rate limits / cache | Managed Redis |

> The backend is **stateless** — you can run N replicas behind a load balancer.
> Flyway runs migrations automatically on startup, so deploy one replica first
> (or use a migration job) to avoid concurrent migration races.

---

## 1. Prerequisites checklist

- [ ] Real `JWT_SECRET` (≥ 32 random chars)
- [ ] Strong, unique `DB_APP_PASSWORD`
- [ ] `CORS_ORIGINS` set to your real frontend domain
- [ ] `FRONTEND_URL` set to your real frontend domain
- [ ] Stripe keys (if billing enabled) — see §5
- [ ] SMTP credentials (if real emails) — see §6
- [ ] HTTPS in front of everything

---

## 2. Option A — Single VPS with Docker Compose (simplest)

Good for MVP / small scale. Put a reverse proxy (Caddy / Traefik / Nginx) in
front for HTTPS.

```bash
git clone <your-repo> && cd b2b-saas-java
cp .env.example .env        # fill in real secrets
docker compose -f docker-compose.yml up -d --build
```

Then front it with Caddy for automatic TLS:

```caddyfile
api.yourdomain.com {
    reverse_proxy localhost:8080
}
yourdomain.com {
    reverse_proxy localhost:3000
}
```

**Limits:** single host, no HA. Fine until you outgrow it.

---

## 3. Option B — Managed cloud (recommended for production)

Split the services across managed products for reliability and scaling.

### Frontend (static)
Build once, ship to a static host. `nginx.conf` already proxies `/api` to the
backend via the `backend` service name — for a separate host, set
`VITE_API_URL=https://api.yourdomain.com/api/v1` at build time instead.

| Host | Command |
| --- | --- |
| Vercel / Netlify / Cloudflare Pages | `npm run build` → upload `frontend/dist` |
| AWS S3 + CloudFront | `aws s3 sync frontend/dist s3://bucket` |

### Backend (container)
Push the image and run on a container platform (stateless → easy autoscaling):

- **AWS ECS Fargate** / **Google Cloud Run** / **Azure Container Apps**
- **Fly.io** / **Render** / **Railway**
- **Kubernetes** (Deployment + Service + HPA)

```bash
cd backend
docker build -t your-registry/b2b-saas-backend:latest .
docker push your-registry/b2b-saas-backend:latest
```

Configure the platform with the environment variables from `.env.example`.

### Database & Redis (managed)
- **Postgres:** AWS RDS / Aurora, Google Cloud SQL, Supabase, Neon, or Crunchy Bridge
- **Redis:** ElastiCache / Memorystore, or **Upstash** (serverless)

Create the **non-superuser app role** (required so RLS enforces isolation):

```sql
-- connect to your managed DB as the admin/superuser
CREATE USER saas_app WITH PASSWORD 'change-me';
```
Then Flyway's `V3__grants.sql` grants it privileges on startup.

---

## 4. CI/CD example (GitHub Actions)

```yaml
# .github/workflows/deploy.yml
name: deploy
on: { push: { branches: [main] } }
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Build & push backend image
        run: |
          cd backend
          echo "${{ secrets.DOCKER_PASS }}" | docker login -u ${{ secrets.DOCKER_USER }} --password-stdin
          docker build -t ${{ secrets.REGISTRY }}/b2b-saas-backend:${{ github.sha }} .
          docker push ${{ secrets.REGISTRY }}/b2b-saas-backend:${{ github.sha }}
      - name: Build frontend
        run: |
          cd frontend
          npm ci
          VITE_API_URL=${{ secrets.API_URL }} npm run build
      - name: Deploy frontend to static host
        run: npx netlify deploy --prod --dir=frontend/dist
```

---

## 5. Enabling Stripe billing

1. Create products + recurring prices in the Stripe dashboard (Free/Pro/Enterprise).
2. Set the env vars:
   ```
   STRIPE_SECRET_KEY=sk_live_...
   STRIPE_WEBHOOK_SECRET=whsec_...
   STRIPE_PRICE_PRO=price_...
   STRIPE_PRICE_ENTERPRISE=price_...
   ```
3. Register a webhook endpoint for `https://api.yourdomain.com/api/v1/billing/webhook`
   listening to `checkout.session.completed`, `customer.subscription.updated`,
   `customer.subscription.deleted`.
4. For local testing use the Stripe CLI:
   ```bash
   stripe listen --forward-to localhost:8080/api/v1/billing/webhook
   ```

> Leave the keys empty in dev and the Billing page clearly reports
> "Stripe is not configured" — nothing else breaks.

---

## 6. Enabling real email (invitations)

Set SMTP creds (any provider: Resend, SendGrid, Amazon SES, Mailgun):

```
MAIL_HOST=smtp.resend.com
MAIL_PORT=587
MAIL_USERNAME=resend
MAIL_PASSWORD=re_xxx
MAIL_FROM=team@yourdomain.com
MAIL_SIMULATE=false
```

With `MAIL_SIMULATE=true` (default), invitation links are returned in the API
response and logged, so you can test the full invite→accept flow without SMTP.

---

## 7. Domains, TLS & the RLS constraint

- Serve both frontend and API over **HTTPS** (Caddy/Traefik/Cloudflare give free certs).
- **RLS requires the DB app role to be non-superuser.** Never point the app at the
  Postgres superuser, or RLS is silently bypassed. The starter is built around the
  `saas_app` role — keep it.
- Point the app at a **PgBouncer** (transaction mode) for high concurrency;
  `SET LOCAL` is transaction-scoped so it is pool-safe.

---

## 8. Scaling notes

- **Horizontal:** backend scales by adding replicas behind a load balancer.
- **Reads:** add Postgres read replicas; route `GET`-heavy reads there.
- **Background work:** run `@Async` workers / a Redis queue (BullMQ-style) for
  emails, webhooks, usage aggregation so request threads stay free.
- **Observability:** ship structured logs (include `tenant_id`, `request_id`)
  to Datadog/Grafana; the audit log gives a tenant-scoped activity trail.
