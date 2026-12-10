# Arusuvai: restaurant discovery and table reservations

Arusuvai (அறுசுவை, "the six tastes") lets diners find restaurants, read menus, see which tables are free and book one online. Restaurant owners run their restaurant, menu, tables and bookings from a dashboard, and administrators manage the platform.

> **Status.** The backend compiles and passes all 40 automated tests (`mvn test`), and the full app has been run locally against MySQL. The frontend builds with `npm run build`.

## Features

**Customers**: register and log in; search by name or location; filter by cuisine and price; sort; paginate; restaurant pages with photos, hours, facilities and menu; real-time availability by date, time slot and party size; book a table; booking confirmation; upcoming and past bookings; cancel; edit profile and password.

**Owners**: dashboard with stats and charts; restaurant details, opening hours and photo upload; menu categories and dishes; tables and capacities; approve, reject, complete or cancel reservations. Owners can only touch their own restaurant.

**Admins**: platform statistics and charts; users (search, create, activate or deactivate); restaurants (add, edit, delete, activate or deactivate, assign owner); all reservations; contact messages.

**Reservation rules, enforced on the server**
- No overlapping bookings for a table; guests must fit the table; no past times; only valid slots.
- Cancelled, rejected and completed bookings release the table.
- Concurrency: pessimistic row locks on the table, a locking overlap query inside one transaction, and a database safeguard (a generated column plus unique index, `active_slot_key`, populated only for PENDING and CONFIRMED bookings) so two simultaneous requests cannot both succeed.
- Duration and slot spacing are configurable per restaurant.

## Stack

| Layer | Technology |
| --- | --- |
| Frontend | React 18, Vite 5, React Router 6, Axios, plain CSS |
| Backend | Java 17+, Spring Boot 3.5, Spring Web, Spring Data JPA (Hibernate), Spring Security (stateless JWT), Bean Validation, Maven |
| Database | MySQL 8 (`arusuvai_db`); H2 for automated tests only |

## Architecture

```
arusuvai/
  backend/    Spring Boot API: controller -> service -> repository -> entity, plus dto, security, config, exception
  frontend/   React app: components, pages, layouts (customer / owner / admin), services (Axios), context, hooks, styles
  database/   schema.sql (full DDL with keys, constraints, indexes)
  postman/    API collection with test scripts
```

Requests go browser -> React -> `/api/*` (Vite proxy in development) -> Spring controllers. Controllers use DTOs only; services hold business rules and transactions; JWT authentication and role checks (`CUSTOMER`, `OWNER`, `ADMIN`) are applied in Spring Security and re-checked in services (for example, an owner can only change their own restaurant).

## Setup

Requirements: JDK 17+, Maven 3.9+, Node 18+, MySQL 8.

### 1. Database
```sql
CREATE DATABASE arusuvai_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
Tables are created by Hibernate on first start (`DDL_AUTO=update`). To create them yourself with every constraint, run `database/schema.sql` first and start the app with `DDL_AUTO=validate`.

### 2. Backend
Configuration is by environment variables (nothing secret is committed):

| Variable | Purpose | Default |
| --- | --- | --- |
| `DB_URL` | JDBC URL | `jdbc:mysql://localhost:3306/arusuvai_db?...` |
| `DB_USERNAME`, `DB_PASSWORD` | database login | `root` and an empty password |
| `JWT_SECRET` | signing key, 32+ characters. **Set your own**; if empty a random key is used and logins reset on every restart | random |
| `CORS_ORIGINS` | allowed frontend origins | `http://localhost:5173,http://localhost:3000` |
| `UPLOAD_DIR` | where uploaded images are stored | `uploads` |
| `SEED_DEMO_DATA` | create demo users, restaurants, menus, tables | `true` |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | create an admin account if missing | empty |
| `DDL_AUTO` | Hibernate schema mode | `update` |

```bash
cd backend
mvn test                 # run this first; it has never been run
mvn spring-boot:run      # API on http://localhost:8080
```

### 3. Frontend
```bash
cd frontend
npm install
npm run dev              # http://localhost:5173 (proxies /api and /uploads to :8080)
npm run build            # production bundle in dist/
```
For a deployed frontend, copy `.env.example` to `.env` and set `VITE_API_URL` to the API address.

## Demo accounts

With `SEED_DEMO_DATA=true` the app creates sample restaurants, menus and tables and these logins:

| Role | Email | Password |
| --- | --- | --- |
| Admin | admin@arusuvai.com | Admin@123 |
| Owner | owner1@arusuvai.com (up to owner*N*) | Owner@123 |
| Customer | customer@arusuvai.com | Customer@123 |

**Turn demo data off (`SEED_DEMO_DATA=false`) and create your own admin with `ADMIN_EMAIL` / `ADMIN_PASSWORD` for anything public.** Seeded photos are Unsplash links that were not checked individually; a plate placeholder shows if one fails. The homepage testimonials in `frontend/src/data/testimonials.js` are sample text, not real reviews. Replace them before publishing.

## API overview

Base URL `http://localhost:8080`. Send `Authorization: Bearer <token>` where marked. Errors use a common JSON body (`status`, `message`, `fieldErrors`).

| Method and path | Access | Purpose |
| --- | --- | --- |
| POST `/api/auth/register`, `/api/auth/login` | public | create account (customer or owner), log in |
| GET `/api/home`, POST `/api/contact` | public | homepage data, contact form |
| GET `/api/restaurants` | public | search: `q`, `location`, `cuisine`, `minPrice`, `maxPrice`, `sort`, `page`, `size` |
| GET `/api/restaurants/filters`, `/{id}`, `/{id}/menu` | public | filter options, details, menu |
| GET `/api/restaurants/{id}/availability?date=&guests=` | public | free slots and tables |
| POST/PUT/DELETE `/api/restaurants[/{id}]` | owner (own) / admin | manage restaurant |
| POST/PUT/DELETE `/api/menu[/{id}]` | owner (own) / admin | manage dishes |
| POST `/api/reservations` | customer | book a table |
| GET `/api/reservations/my`, `/{id}` | customer | history, details |
| PUT `/api/reservations/{id}/cancel` | customer | cancel (outside the cut-off window) |
| GET/PUT `/api/profile`, PUT `/api/profile/password` | logged in | profile |
| GET `/api/owner/dashboard`, `/restaurant`, `/reservations`, `/tables`, `/menu` | owner | owner data |
| PUT `/api/owner/reservations/{id}/status` | owner | confirm, reject, complete, cancel |
| PUT `/api/owner/hours`; POST `/api/owner/uploads`, `/images`; PUT `/images/{id}/primary`; DELETE `/images/{id}` | owner | hours and photos |
| POST/PUT/DELETE `/api/owner/tables[/{id}]`, `/api/owner/categories[/{id}]` | owner | tables and categories |
| GET `/api/admin/dashboard`, `/users`, `/restaurants`, `/restaurants/{id}`, `/reservations`, `/messages`, `/owners/available` | admin | platform data |
| POST `/api/admin/users`; PUT `/api/admin/users/{id}/active`; PUT `/api/admin/restaurants/{id}/active` | admin | manage accounts and visibility |

Status codes: 200/201/204 success, 400 validation or rule failure, 401 not logged in, 403 wrong role, 404 not found, 409 conflict (double booking, duplicate email).

## Testing

- **Unit tests** (`backend/src/test/.../service`): slot generation, reservation rules, upload validation.
- **Integration tests** (`.../integration`): about 20 MockMvc scenarios covering registration, login, invalid login, search, details, menu, availability, booking, duplicate prevention, past dates, capacity, cancellation, owner management and admin restrictions; plus `ConcurrentBookingTest`, which fires 8 simultaneous bookings at one table and expects exactly one to succeed. Run with `mvn test` (uses in-memory H2).
- **Postman**: import `postman/Arusuvai.postman_collection.json`, start the backend with demo data, and run the collection. It chains tokens and ids, and its test scripts assert status codes for the same scenarios.

## Screenshots

| Home | Restaurants |
| --- | --- |
| ![Home page](docs/home.png) | ![Restaurant search](docs/restaurants.png) |

| Restaurant and booking | Booking confirmation |
| --- | --- |
| ![Restaurant details and reservation](docs/restaurant-details.png) | ![Booking confirmation](docs/booking-confirmation.png) |

| Customer dashboard | Owner dashboard |
| --- | --- |
| ![Customer dashboard](docs/customer-dashboard.png) | ![Owner dashboard](docs/owner-dashboard.png) |

| Owner reservations | Admin dashboard |
| --- | --- |
| ![Owner reservations](docs/owner-reservations.png) | ![Admin dashboard](docs/admin-dashboard.png) |

## Future enhancements

Email or SMS booking confirmations and reminders; reviews and ratings from completed bookings; online deposits; map view and distance search; waiting list; owner analytics over longer ranges; refresh tokens and password reset; Flyway migrations; Docker Compose for the whole stack.
