# CravePulse

CravePulse is a food ordering and delivery application built as a Spring Boot modular monolith with a React frontend. It uses MySQL and Flyway for persistent data and includes role-based customer, restaurant owner, delivery partner, and admin experiences.

## What’s included

- JWT authentication and role-protected routes
- Restaurant search, menus, persistent single-restaurant carts, saved addresses, and checkout
- Order status workflows and live updates over STOMP WebSockets
- Owner menu and order management; delivery partner availability and order handling; admin dashboards
- Razorpay test integration and cash on delivery
- Flyway migrations and development seed data
- Redis-backed caching with cache error handling
- Playwright browser smoke tests and Maven integration tests

Some integrations need local services or credentials. Redis and SMTP are optional for core app flows. Razorpay needs test credentials for real Checkout behavior; local test fallback behavior is available when test keys are not configured.

## Stack

| Area | Technology |
| --- | --- |
| API | Java 17, Spring Boot 3, Spring Security, Spring Data JPA, Bean Validation |
| Database | MySQL 8, Flyway |
| Optional services | Redis 7, SMTP, Razorpay test mode |
| Frontend | React 18, Vite, React Router, Tailwind CSS, Axios |
| Tests | JUnit 5, Spring Boot Test, Playwright |

## Repository layout

```text
backend/       Spring Boot API, migrations, integration tests
frontend/      React app and Playwright smoke tests
docs/          API contract and Postman collection
.github/       GitHub Actions workflow
docker-compose.yml
.env.example
```

## Architecture

The backend is divided by domain: `auth`, `user`, `restaurant`, `cart`, `order`, `payment`, `delivery`, `admin`, and `realtime`. Controllers expose DTOs; services own application rules and transactions; repositories persist entities. Hibernate validates the Flyway-managed schema (`ddl-auto: validate`).

```mermaid
erDiagram
    users ||--o{ addresses : owns
    users ||--o| restaurants : owns
    users ||--o| delivery_partners : profile
    users ||--o| carts : owns
    restaurants ||--o{ categories : contains
    restaurants ||--o{ menu_items : offers
    carts ||--o{ cart_items : contains
    users ||--o{ orders : places
    restaurants ||--o{ orders : receives
    orders ||--|{ order_items : snapshots
    orders ||--o{ order_status_history : records
    orders ||--o{ payments : has
    payments ||--o{ refunds : may_have
    orders ||--o| reviews : receives
```

Order lifecycle:

```mermaid
stateDiagram-v2
    [*] --> PAYMENT_PENDING: online payment
    [*] --> PLACED: cash on delivery
    PAYMENT_PENDING --> PLACED: payment verified
    PAYMENT_PENDING --> CANCELLED: unpaid timeout or cancel
    PLACED --> ACCEPTED
    PLACED --> REJECTED
    PLACED --> CANCELLED
    ACCEPTED --> PREPARING
    PREPARING --> READY_FOR_PICKUP
    READY_FOR_PICKUP --> PICKED_UP
    PICKED_UP --> DELIVERED: delivery code verified
```

## Local setup on Windows

### Requirements

- JDK 17 or newer
- Node.js and npm
- MySQL 8 (local install or Docker Desktop)
- Optional: Redis 7

### 1. Start MySQL

With Docker Desktop:

```powershell
cd D:\cravepulse
docker compose up -d mysql
```

The Compose defaults create database `cravepulse` with local development credentials. If MySQL is installed directly, create a database and user matching `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` defaults in `backend/src/main/resources/application.yml`.

Redis can be started separately with `docker compose up -d redis`. The app’s cache layer is configured to continue when Redis is unavailable. SMTP is not required for normal local browsing, cart, and order flows.

### 2. Start the backend

Open a PowerShell terminal:

```powershell
cd D:\cravepulse\backend
.\mvnw.cmd spring-boot:run
```

Flyway applies migrations and seed data at startup. API docs are at [Swagger UI](http://localhost:8080/swagger-ui.html). The API contract is in [docs/API_CONTRACT.md](docs/API_CONTRACT.md), and the Postman collection is [docs/CravePulse.postman_collection.json](docs/CravePulse.postman_collection.json).

Spring Boot does **not** automatically read `.env`. The application has local development defaults in `application.yml`; to override settings, set environment variables in the same PowerShell session before starting the backend, for example:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/cravepulse'
$env:DB_USERNAME = 'cravepulse_user'
$env:DB_PASSWORD = 'your-local-password'
$env:JWT_SECRET = 'replace-with-a-random-secret-at-least-32-bytes-long'
.\mvnw.cmd spring-boot:run
```

Use `.env.example` as a reference. Docker Compose reads `.env` automatically, but the backend process does not. Never commit `.env` or real credentials.

### 3. Start the frontend

In another PowerShell terminal:

```powershell
cd D:\cravepulse\frontend
npm install
npm run dev
```

Open [http://localhost:5173](http://localhost:5173).

## Development seed data

Flyway seeds five sample restaurants, 40 menu items, addresses, and development accounts for the customer, restaurant owner, delivery partner, and admin roles. The seed accounts and their development password hashes are defined in the migration files for local testing and are not production credentials. Do not deploy the seeded accounts; use environment-specific account provisioning and credentials for any hosted environment.
## Tests

Backend integration tests use the test profile and H2:

```powershell
cd D:\cravepulse\backend
.\mvnw.cmd test
```

Browser smoke tests use the real local API and seeded development accounts. Start the backend first; Playwright starts Vite automatically:

```powershell
cd D:\cravepulse\frontend
npm.cmd run test:e2e
```

The browser suite checks restaurant browsing, customer login/cart/checkout display, and owner, delivery, and admin dashboard access. It does not submit orders or payments. Credentials can be overridden with `E2E_CUSTOMER_EMAIL` and `E2E_CUSTOMER_PASSWORD`.

## Configuration and integrations

See `.env.example` for supported environment variables. Checkout fee, tax rate, currency, and brand name are backend-configurable through `ORDER_DELIVERY_FEE`, `ORDER_TAX_RATE`, `CURRENCY`, and `BRAND_NAME`. Razorpay keys and SMTP settings must stay in backend environment variables.

To test Razorpay with real test credentials, configure the three `RAZORPAY_*` variables, then forward the webhook endpoint `/api/v1/payments/webhook` through a tunnel to port 8080. Configure the same webhook URL and secret in Razorpay. Don’t put secrets in source, screenshots, issue reports, or logs.

## Troubleshooting

- **Actuator health reports `DOWN`:** `/actuator/health` reports individual contributors. MySQL must be up. Redis and mail can also report `DOWN` when they are not configured or running; SMTP needs valid credentials. This does not by itself mean the frontend is blank. Check the `db`, `redis`, and `mail` components in the health response.
- **MySQL connection failure:** Check MySQL is listening on port 3306 and confirm the backend environment values match the local database user and password.

## Screenshots

The screenshots below show the local development UI with browser chrome and the Windows taskbar cropped out.

### Customer experience

![Restaurant search results](docs/screenshots/10-home.png)

![Filtered restaurant search](docs/screenshots/01-home-filtered.png)

![Restaurant menu](docs/screenshots/09-restaurant-menu.png)

![Cart and checkout](docs/screenshots/08-cart-checkout.png)

### Operations dashboards

![Restaurant owner orders and menu](docs/screenshots/05-owner-orders-menu.png)

![Restaurant owner ready orders](docs/screenshots/07-owner-ready.png)

![Delivery partner active orders](docs/screenshots/03-delivery-active.png)

![Delivery partner ready orders](docs/screenshots/06-delivery-ready.png)

![Admin dashboard](docs/screenshots/04-admin-dashboard.png)

![Admin orders and users](docs/screenshots/02-admin-orders-users.png)
