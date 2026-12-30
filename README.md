# API Monitor

An automated API monitoring and incident alerting tool, in the spirit of UptimeRobot. Add the URL of an API, and the service checks it on a schedule, records status and latency, draws uptime graphs, opens an incident after 3 consecutive failures, and alerts you by email and webhook.

**Live demo:** _coming soon_ (use the **Try the demo** button, no signup needed)

![Dashboard](docs/screenshots/dashboard.png)
![Monitor detail](docs/screenshots/detail.png)

## Why this project exists

Knowing your API is down before your users tell you is a real operational need. This project is a small, complete version of that product, built to show backend and full-stack skills end to end:

- background scheduling that is safe to run on several instances
- time-series data, aggregated in SQL
- an incident state machine with alert de-duplication
- authentication, per-user data isolation and SSRF protection
- a React dashboard with accessible charts
- tests against real PostgreSQL and Redis, and CI

## Features

- Checks any HTTP(S) endpoint on a per-monitor interval (down to 30 s) for status code and latency
- Uptime percentage, average and p95 latency, and a latency chart over 24 h, 7 d or 30 d
- Incident log: an incident opens after **3 failed checks in a row** and closes on the first success
- Email and webhook alerts on both DOWN and RECOVERED
- Redis-backed alert cooldown, so a flapping endpoint cannot spam you
- Register and log in, or use the one-click **Demo Guest Login** (temporary account with limits)
- Light and dark theme, and a data table under every chart for accessibility

## Architecture

```mermaid
flowchart LR
    U[Browser<br/>React SPA] -->|REST + JWT| API[Spring Boot API]
    API -->|JPA / SQL| PG[(PostgreSQL)]
    API -->|cooldown + rate limit| R[(Redis)]
    S[Scheduler<br/>virtual threads] -->|claims due monitors| PG
    S -->|HTTP GET, no redirects| T[Monitored endpoints]
    S -->|results| PG
    S -->|3 failures in a row| I[Incident service]
    I -->|AFTER_COMMIT event| A[Alert service]
    A -->|check cooldown| R
    A -->|SMTP| M[Email]
    A -->|POST| W[Webhook]
```

### How a check works

1. Every 5 seconds the scheduler asks the database for active monitors whose `next_check_at` is due. The claim happens in one transaction that also pushes `next_check_at` forward, so a monitor is claimed **only once**, even with several app instances.
2. Each due monitor is checked on its own virtual thread: an HTTP GET with a 5 s connect timeout and a 10 s total timeout. Status 200-399 is a success. Redirects are never followed.
3. The result (status, latency, success, error) is stored in `check_results`.
4. The incident service reads the last 3 results. If all failed and no incident is open, it opens one. If the latest succeeded and an incident is open, it closes it. A partial unique index guarantees at most one open incident per monitor.
5. Opening or closing publishes an event. The alert service handles it **after the transaction commits**, so you are never alerted about something that was rolled back.
6. Before sending, the alert service sets a Redis key (`SET NX EX`, 15 min). If the key already exists, the DOWN alert is skipped. A paired marker makes sure a RECOVERED alert is only sent if a DOWN alert was.

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Web, Spring Data JPA, Spring Security (OAuth2 resource server, JWT), Spring Mail, Actuator |
| Concurrency | Virtual threads, `@Scheduled` |
| Database | PostgreSQL 17, Flyway migrations, `JdbcClient` for analytics SQL |
| Cache / rate limiting | Redis 7 |
| Frontend | React 19, TypeScript (strict), Vite, React Router, Recharts |
| Tests | JUnit 5, MockMvc, Testcontainers (real PostgreSQL and Redis) |
| CI | GitHub Actions: backend tests, frontend lint and build, Docker image build |
| Local dev | Docker Compose (PostgreSQL, Redis, Mailpit for catching emails) |
| Deployment | Docker image for the backend; planned: Render + Neon + Upstash + Vercel |

## Database and caching rationale

**Why PostgreSQL?** The data is relational (users own monitors, monitors have results and incidents) and the interesting queries are aggregations. PostgreSQL does them in one query: uptime with `FILTER`, p95 latency with `percentile_cont`, and chart buckets with `date_bin`. It also provides the partial unique index that enforces one open incident per monitor, and `SKIP LOCKED`-style safe claiming for the scheduler. Schema changes are versioned with Flyway, and Hibernate only validates (`ddl-auto: validate`).

**Why Redis, and only for this?** Redis holds short-lived, high-churn state that does not belong in the main database: the alert cooldown and the guest-login rate limit (10 per IP per hour). Atomic `SET NX EX` makes both race-free and self-expiring. Redis is not a source of truth: if it is unavailable the app **fails open** (alerts still send, guest login still works) rather than going down.

**Why not cache the stats?** The stats endpoint reads indexed time-range data and returns a few dozen buckets. At this scale a cache would add invalidation complexity for little gain.

## Security

- Passwords hashed with BCrypt; stateless JWT sessions (HS256); CSRF disabled because no cookies are used.
- **SSRF protection:** monitor and webhook URLs that resolve to private, loopback, link-local or reserved addresses are rejected, validated again at request time, and redirects are never followed.
- **No IDOR:** every monitor, result, incident and stats lookup is scoped to the owner, and returns 404 (not 403) for someone else's data.
- **Guest accounts:** max 3 monitors, check interval of at least 60 s, no alert targets, 2 h token, rate-limited creation, expired guests cleaned up automatically.
- The JWT secret must be at least 32 characters, with no default in production.

## API overview

| Method | Path | Notes |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | Returns a JWT |
| POST | `/api/auth/guest` | Demo account, rate limited |
| GET / POST | `/api/monitors` | List / create |
| GET / PUT / DELETE | `/api/monitors/{id}` | Owner only |
| GET | `/api/monitors/{id}/results` | Latest check results |
| GET | `/api/monitors/{id}/incidents` | Incident log |
| GET | `/api/monitors/{id}/stats?range=24h\|7d\|30d` | Uptime, latency, chart buckets |
| GET | `/actuator/health` | Health check |

## Run it locally

**Requirements:** Java 21, Maven, Node 20+, Docker.

```powershell
# 1. Databases and a fake mail server (Mailpit UI: http://localhost:8025)
docker compose up -d

# 2. Backend (http://localhost:8080)
cd backend
$env:SPRING_MAIL_HOST = "localhost"
$env:SPRING_MAIL_PORT = "1025"
mvn spring-boot:run

# 3. Frontend (http://localhost:5173), in a new terminal
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 and click **Try the demo**.

To see an incident: create an account, add a monitor for `https://example.com/does-not-exist` with a 30 s interval and your email as the alert address. After about 90 seconds an incident opens and a `[DOWN]` email appears in Mailpit.

## Configuration

| Variable | Purpose | Default (dev) |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | PostgreSQL connection | local Docker values |
| `REDIS_URL` | Redis connection | `redis://localhost:6379` |
| `JWT_SECRET` | JWT signing key, 32+ chars (required in production) | dev-only value |
| `CORS_ORIGINS` | Allowed frontend origin(s) (required in production) | `http://localhost:5173` |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT` | SMTP server | none (email skipped) |
| `PORT` | HTTP port | `8080` |
| `DB_POOL_SIZE` | Connection pool size | `5` |
| `VITE_API_URL` (frontend) | Backend base URL | `http://localhost:8080` |

## Tests and CI

```powershell
cd backend
mvn verify      # unit tests + integration tests (needs Docker for Testcontainers)
```

Integration tests run against real PostgreSQL and Redis and cover: single-claim scheduling, incident open/close after 3 failures, alert cooldown and recovery pairing, auth, cross-user isolation, guest limits and rate limiting, SSRF rejection, stats, and CORS.

GitHub Actions runs three jobs on every push: backend (`mvn verify`), frontend (`npm ci`, lint, build) and Docker (image build).

## Project structure

```
api-monitor/
├── backend/            Spring Boot app (monitor, check, incident, alert, auth, stats)
│   └── src/main/resources/db/migration/   Flyway migrations
├── frontend/           React + TypeScript SPA
├── docker-compose.yml  PostgreSQL, Redis, Mailpit
└── .github/workflows/  CI
```

## Known limitations and roadmap

- Only failures open incidents; slow-response incidents are not implemented yet.
- SMS alerts are not implemented (email and webhook only).
- Free hosting tiers sleep when idle, so the first request to the live demo can take up to a minute; the UI shows a notice while it wakes.