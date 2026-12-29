# CravePulse — Food Ordering & Delivery Platform

> A full-stack, portfolio-grade food ordering and delivery system built with **Spring Boot 3**, **MySQL 8 + Flyway**, **Redis**, **STOMP WebSockets**, **Razorpay Test Mode**, and **React 18 + Tailwind CSS**.

---

## Architecture Overview

CravePulse is structured as a **modular monolith** with strict separation of concerns:

```text
cravepulse/
├── backend/                  # Spring Boot 3 REST + STOMP WebSocket API
│   ├── src/main/java/com/cravepulse/
│   │   ├── common/           # ApiResponse, GlobalExceptionHandler, PagedResponse, RateLimiter
│   │   ├── config/           # Security, JWT, CORS, Redis, WebSocket STOMP, OpenAPI, Upload storage
│   │   ├── auth/             # Registration, Login, Forgot/Reset Password, Rate Limiting
│   │   ├── user/             # Users & Customer Addresses
│   │   ├── restaurant/       # Restaurants, Categories, Menu Items, Image Uploads, Caching
│   │   ├── cart/             # Single-restaurant DB-backed Cart
│   │   ├── order/            # Idempotent Checkout, State Machine, History, Reviews
│   │   ├── payment/          # Razorpay Test Orders, Signature Verification, Webhooks, Refunds
│   │   ├── delivery/         # Partner Profile, Availability, Atomic Order Accept, Earnings
│   │   ├── realtime/         # Authenticated STOMP Topics & Event Publisher
│   │   └── admin/            # Approvals, User Blocking, Platform Analytics
│   └── src/main/resources/
│       └── db/migration/     # Flyway SQL migrations (V1 schema, V2 dev seed data)
├── frontend/                 # React 18 + Vite + Tailwind CSS + Axios + STOMP
├── docs/                     # API Contract & Postman Collection
├── .github/workflows/        # CI pipeline (backend tests + frontend build)
├── docker-compose.yml        # MySQL 8 + Redis (+ optional backend/frontend services)
├── .env.example              # Safe environment variable template
└── README.md
```

---

## Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o{ addresses : has
    users ||--o| restaurants : owns
    users ||--o| delivery_partners : "registers as"
    users ||--o| carts : "has active"
    users ||--o{ orders : places
    users ||--o{ password_reset_tokens : requests
    restaurants ||--o{ categories : contains
    restaurants ||--o{ menu_items : serves
    categories ||--o{ menu_items : groups
    restaurants ||--o{ carts : "linked to"
    carts ||--o{ cart_items : contains
    menu_items ||--o{ cart_items : "referenced in"
    restaurants ||--o{ orders : receives
    delivery_partners ||--o{ orders : delivers
    orders ||--o{ order_items : "snapshots"
    orders ||--o{ order_status_history : tracks
    orders ||--o{ payments : "paid via"
    payments ||--o{ refunds : "refunded via"
    orders ||--o| reviews : "rated once"
```

---

## Order State Machine

```mermaid
stateDiagram-v2
    [*] --> PAYMENT_PENDING: Online Checkout
    [*] --> PLACED: Cash on Delivery (COD)
    PAYMENT_PENDING --> PLACED: Payment Verified / Webhook
    PAYMENT_PENDING --> CANCELLED: Unpaid Timeout (15m) / Customer Cancel
    PLACED --> ACCEPTED: Restaurant Accepts
    PLACED --> REJECTED: Restaurant Rejects (Auto-Refund if Paid)
    PLACED --> CANCELLED: Customer Cancels (Auto-Refund if Paid)
    ACCEPTED --> PREPARING: Restaurant Marks Preparing
    PREPARING --> READY_FOR_PICKUP: Restaurant Marks Ready
    READY_FOR_PICKUP --> PICKED_UP: Assigned Partner Picks Up
    PICKED_UP --> DELIVERED: Partner Verifies 4-Digit Code
```

---

## Key Design Decisions

1. **No Lombok:** All entities, DTOs, services, and controllers use explicit constructors, getters/setters, and builders where appropriate for full transparency and interview readability.
2. **JDK Compatibility:** The local environment runs JDK 17 (`17.0.12`). `pom.xml` targets `java.version=17` (100% compatible with Spring Boot 3.3 and Java 21 LTS; bump `<java.version>21</java.version>` when building on JDK 21).
3. **Flyway-Only Schema Management:** `spring.jpa.hibernate.ddl-auto=validate` is enforced in all environments. All tables, constraints, indexes, and development seed data are managed in `db/migration/`.
4. **Authoritative Server Pricing & Snapshots:** Client-submitted totals are ignored. Checkout recalculates item subtotals, delivery fee (`₹30.00`), and tax (`5%` GST) on the server using `BigDecimal`, and snapshots item names, unit prices, and delivery address fields into `order_items` and `orders`.
5. **Graceful Redis Degradation:** Restaurant lists and menus are cached for 10 minutes in Redis. A custom `CacheErrorHandler` catches Redis connection/serialization errors and falls back to MySQL transparently so Redis downtime never breaks browsing or ordering.
6. **Razorpay Test Mode + Local Fallback:** When `RAZORPAY_KEY_ID` / `RAZORPAY_KEY_SECRET` are dummy or unconfigured in local dev, the backend uses deterministic test-mode order IDs and HMAC-SHA256 verification with the configured secret so end-to-end payment flows can still be tested locally.
7. **Local Image Upload Storage:** Uploaded menu item images are validated (JPEG/PNG/WEBP, max 2 MB) and stored outside static/executable source directories (`uploads/menu-items/`), served through a dedicated `/api/v1/uploads/**` resource handler.

---

## Windows Local Setup & Run Instructions

### Prerequisites
- **JDK 17+** (verified on `17.0.12`; Maven Wrapper `mvnw.cmd` is included so global Maven is not required)
- **Node.js 20+** & **npm**
- **MySQL 8** and **Redis 7** (via Docker Desktop or local Windows installers)

### 1. Configure Environment
```powershell
cd d:\cravepulse
Copy-Item .env.example .env
```

### 2. Start MySQL & Redis (Docker Compose)
```powershell
docker compose up -d
```
*(If Docker is not installed, install MySQL 8 locally on port `3306` with database `cravepulse` and user matching `.env`. Redis is optional in local dev — CravePulse degrades gracefully to MySQL if Redis is down.)*

### 3. Run Backend Tests (H2 MySQL-mode + Flyway)
```powershell
cd d:\cravepulse\backend
.\mvnw.cmd test
```
Expected indicator: `Tests run: 7, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.

### 4. Start Backend API & Swagger UI
```powershell
cd d:\cravepulse\backend
.\mvnw.cmd spring-boot:run
```
- Health check: `http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Postman Collection: [CravePulse.postman_collection.json](file:///d:/cravepulse/docs/CravePulse.postman_collection.json)
- API Contract: [API_CONTRACT.md](file:///d:/cravepulse/docs/API_CONTRACT.md)

### 5. Start Frontend (React + Vite)
```powershell
cd d:\cravepulse\frontend
npm install
npm run dev
```
Open `http://localhost:5173`.

---

## Development Sample Accounts & Seed Data

Flyway `V2__seed_dev_data.sql` seeds **5 restaurants** and **40 menu items** (8 per restaurant), plus **4 development-only user accounts** (replace or disable before production):

| Role | Email | Notes |
| --- | --- | --- |
| `CUSTOMER` | `customer@cravepulse.local` | Has 2 saved Bengaluru addresses |
| `RESTAURANT_OWNER` | `owner@cravepulse.local` | Owns the 5 seeded restaurants |
| `DELIVERY_PARTNER` | `delivery@cravepulse.local` | Pre-approved and online |
| `ADMIN` | `admin@cravepulse.local` | Platform admin console access |

*(For quick local testing, register a fresh account via `/register` for `CUSTOMER`, `RESTAURANT_OWNER`, or `DELIVERY_PARTNER`, or update the BCrypt hash in `V2__seed_dev_data.sql` before first migration.)*

---

## Razorpay Test Mode & Local Webhook Tunnel

1. Create a Razorpay Test Mode account and set `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, and `RAZORPAY_WEBHOOK_SECRET` in `.env`.
2. Start a local tunnel (e.g., `ngrok http 8080`).
3. Register `https://<your-ngrok-domain>/api/v1/payments/webhook` in the Razorpay Dashboard under **Webhooks** for `payment.captured`, `order.paid`, and `payment.failed`.
4. Never commit `.env` or log webhook/key secrets.

---

## Troubleshooting

- **Redis unavailable:** Browsing and ordering continue to work via `RedisCacheConfig.errorHandler()`, which logs a warning and falls back to MySQL.
- **`409 CART_RESTAURANT_MISMATCH`:** A customer cart can only hold items from one restaurant; pass `clearExisting: true` (handled by the UI confirmation modal).
- **JDK 21 vs JDK 17:** `pom.xml` currently sets `<java.version>17</java.version>` for local JDK 17 compatibility; update to `21` when building on JDK 21.

---

## Deployment Options & Cost Caveats

- **Railway / Render / Fly.io + Managed MySQL & Redis:** Easiest single-command container deployment (~$5–$20/month depending on managed DB tiers).
- **AWS (ECS Fargate / EC2 + RDS MySQL + ElastiCache Redis + S3 for uploads):** Production-grade; note RDS + ElastiCache incur hourly charges even when idle.

---

## Portfolio & Resume Bullets

- **Engineered CravePulse**, a full-stack food ordering & delivery modular monolith using **Spring Boot 3, Spring Security 6, MySQL 8 (Flyway), Redis, STOMP WebSockets, and React 18**.
- **Designed concurrency-safe order workflows** using atomic conditional SQL updates and optimistic `@Version` locking to guarantee single-partner delivery assignment, paired with idempotent checkout (`(customer_id, idempotency_key)`) and server-side `BigDecimal` pricing.
- **Implemented Razorpay payment verification & idempotent webhook processing** (HMAC-SHA256 signature validation, automatic refunds on cancellation/rejection, and 15-minute unpaid order expiration).
- **Built resilient Redis caching** (10-minute TTL with automatic MySQL fallback on cache outage) and **JWT-authenticated STOMP WebSocket** topic authorization.

---

## Mock Interview Questions

1. *How do you prevent two delivery partners from accepting the same `READY_FOR_PICKUP` order simultaneously?* (Atomic conditional `UPDATE ... WHERE status = 'READY_FOR_PICKUP' AND delivery_partner_id IS NULL` + `@Version` optimistic locking).
2. *Why does checkout snapshot item prices and delivery addresses instead of referencing live tables?* (Menu prices and customer addresses change over time; historical orders must remain immutable).
3. *How do you guarantee a Razorpay webhook isn't processed twice?* (Verify `X-Razorpay-Signature` with HMAC-SHA256, then deduplicate on unique `provider_event_id` before state transitions).
4. *How do you immediately revoke access when an admin blocks a user with an active stateless JWT?* (`JwtAuthenticationFilter` checks `user.isActive()` from the database on each request).

## Browser smoke tests

The Playwright config starts the Vite frontend automatically. Start the backend first (`cd backend; .\mvnw.cmd spring-boot:run`) with the local MySQL database available, then in another terminal run `cd frontend; npm.cmd run test:e2e`. The tests use seeded customer credentials by default; override them with `E2E_CUSTOMER_EMAIL` and `E2E_CUSTOMER_PASSWORD`. The suite does not place orders or trigger payments.
