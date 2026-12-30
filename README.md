# GETMYTIX 🎟️

A production-style ticket booking platform for **movies, events and concerts** — built as Java microservices with a React frontend. Users browse by city, pick seats on a real seat map, seats lock for 5 minutes while they pay, and they get a QR ticket. Admins manage the full catalogue; organizers list their own events and track sales. The platform takes a 10% commission per booking, so it is designed like a sellable marketplace, not a CRUD demo.

Built by **Leelam Yadu** — Software Engineer (Java Backend + Gen AI), Bangalore.

## Architecture

```mermaid
flowchart LR
    FE[React + TypeScript<br/>Tailwind · TanStack Query] --> GW[API Gateway<br/>Spring Cloud Gateway :8080]
    GW --> US[User Service :8081<br/>JWT auth · roles]
    GW --> CS[Catalog Service :8082<br/>events · venues · shows · seats]
    GW --> BS[Booking Service :8083<br/>seat lock · lifecycle]
    GW --> PS[Payment Service :8084<br/>idempotency · commission]
    GW --> NS[Notification Service :8085<br/>inbox · email-ready]
    BS -. booking-confirmed event .-> K[(Kafka)]
    K -.-> NS
    BS --> R[(Redis<br/>seat locks)]
    US & CS & BS & PS & NS --> PG[(PostgreSQL<br/>one DB per service)]
```

Each service owns its database and deploys independently — the core microservices rule. In the default **dev profile** every service runs standalone on H2 with in-memory seat locks and a logging event publisher, so the whole system works on a laptop with zero infrastructure. Switch profiles (`postgres`, `redis`, `kafka`) for the production topology above.

## Tech stack — and why

| Choice | Why |
|---|---|
| Java 21 + Spring Boot 3.3 | Industry-standard backend stack; records, virtual-thread-ready, LTS |
| Spring Cloud Gateway | Single entry point, routing, CORS, future rate-limiting |
| Spring Security + JWT | Stateless auth that scales across services; roles USER / ADMIN / ORGANIZER |
| PostgreSQL + Flyway | Relational integrity for bookings/money; versioned schema migrations |
| Redis seat locks (`SET NX` + TTL) | Atomic lock with auto-expiry — two users can never hold the same seat |
| Kafka events | Booking confirmation decouples notification; no lost messages on downtime |
| Resilience4j | Circuit breaker so one slow service cannot cascade-fail booking |
| React + TypeScript + Tailwind | Type-safe UI, fast styling, component reuse |
| TanStack Query + Framer Motion + Recharts | Server-state caching, animations, admin analytics charts |
| Docker Compose + GitHub Actions | One-command run; tests + build on every push |

## The interesting engineering

- **Seat locking under concurrency** — selecting seats creates a 5-minute lock (Redis `SET NX` with TTL in prod, atomic in-memory map in dev). A unique `(showId, seatLabel)` database constraint is the second line of defence, so double-booking is impossible even if the cache is flushed. A scheduled job expires stale PENDING bookings and releases seats.
- **All-or-nothing locks** — if any seat in a group is taken, the whole lock fails; users never end up with half a row.
- **Server-computed totals** — the client never dictates price; booking service recomputes from seat prices.
- **Payment idempotency** — every payment carries an idempotency key; double-clicks and network retries return the original payment instead of charging twice. Commission (10%) and organizer payout (90%) are calculated and stored at charge time.
- **Event-driven confirmation** — booking publishes `booking-confirmed` to Kafka; notification service consumes it and creates the inbox message + email. Services stay decoupled.
- **Security details** — BCrypt passwords, clients cannot self-promote to ADMIN at registration, ownership checks return 404 (not 403) so other users' bookings are not enumerable.

## Run it

### Option A — Docker (full production topology)
```bash
docker compose up --build
# Frontend http://localhost:5173 · Gateway http://localhost:8080
```

### Option B — Local dev (no infrastructure needed)
Backend services run on H2 + in-memory locks by default:
```bash
cd backend
./mvnw -pl user-service,catalog-service,booking-service,payment-service,notification-service,api-gateway -am spring-boot:run
# (or run each service's main class from your IDE — ports 8080-8085)
cd ../frontend
npm install && npm run dev   # http://localhost:5173
```
The frontend also has a **Demo mode**: if the API is unreachable it falls back to rich mock data (badge shown in header), so the UI can be demoed standalone.

### Tests
```bash
cd backend && ./mvnw test    # 38 tests: auth, seat-lock conflicts, idempotency, commission, expiry…
cd frontend && npm run build
```

## Demo accounts

| Role | Email | Password |
|---|---|---|
| Admin | admin@getmytix.in | Admin@123 |
| Organizer | organizer@getmytix.in | Organizer@123 |
| User | user@getmytix.in | User@123 |

Seed data includes sample movies, events and concerts in Bangalore/Hyderabad with venues, shows for the next 7 days, cinema seat layouts (PREMIUM/GOLD/SILVER) and concert zones (VIP/GOLD/GENERAL). Sample data is clearly fictional.

## API docs

Swagger UI per service: `http://localhost:8081/swagger-ui.html` (user), `8082` catalog, `8083` booking, `8084` payment, `8085` notification. All traffic goes through the gateway on `8080` in normal use.

Key flows:
```
POST /api/auth/register|login          -> JWT
GET  /api/events?type=MOVIE&city=Bangalore
GET  /api/events/{id}/shows            -> timings + categories
GET  /api/shows/{id}/seats             -> seat map
POST /api/bookings/lock                -> 5-min seat lock (PENDING)
POST /api/payments                     -> idempotent charge
POST /api/bookings/{id}/confirm        -> CONFIRMED + QR ticket
POST /api/admin/events|venues|shows    -> catalogue management
GET  /api/admin/stats · /api/organizer/stats
```

## Project structure

```
getmytix/
├── backend/                 Maven multi-module
│   ├── common-lib/          JWT, security, error handling shared by services
│   ├── api-gateway/         Spring Cloud Gateway
│   ├── user-service/        auth + roles
│   ├── catalog-service/     events, venues, shows, seat layouts, admin/organizer
│   ├── booking-service/     seat locks, booking lifecycle, expiry job
│   ├── payment-service/     idempotent payments, commission, refunds
│   └── notification-service/ Kafka consumer, inbox, email interface
├── frontend/                React + TypeScript + Vite + Tailwind
├── docker-compose.yml       postgres, redis, kafka, services, frontend
└── .github/workflows/ci.yml backend tests + frontend build
```

Each service follows clean architecture: `controller → service → repository`, DTO records at the boundary, entities never exposed directly.

## Interview talking points

1. **"How do you prevent double booking?"** — Redis atomic lock with TTL + DB unique constraint + all-or-nothing group lock + expiry job. Three layers, each covering a different failure.
2. **"What if payment succeeds but confirmation fails?"** — Booking stays PENDING with paymentId recorded; confirm is idempotent and can be safely retried; expiry job only releases unpaid bookings after reconciliation window (roadmap: payment-status check before expiry).
3. **"How does it scale for a big concert on-sale?"** — Stateless services behind gateway, Redis locks are O(1), catalog reads cacheable, Kafka absorbs notification spikes; next step would be a waiting-room/queue for hot shows.
4. **"Why microservices here?"** — Booking, payment and catalog have different scaling and failure profiles; payment isolation also limits PCI scope. Trade-off acknowledged: distributed transactions handled via idempotency + events instead of 2PC.

## Roadmap

- Merge live locked/booked state into catalog seat map (booking-service reserved-seats endpoint)
- Razorpay live integration (interface + stub already in place, keys via env)
- Email/SMS delivery via SES/Twilio behind the existing interfaces
- Waiting room for high-demand on-sales, dynamic pricing, seat recommendations
- Kubernetes manifests + observability (Micrometer/Prometheus, distributed tracing)

## Honest status

Backend tests (38) and frontend build are verified. Docker Compose, Postgres/Redis/Kafka profiles are authored and compile but were not live-run in the build environment (no Docker there). Payments use a mock gateway; Razorpay integration point is stubbed with documented steps and never fake-succeeds.
