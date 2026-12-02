# ParkingSlot

![CI](https://github.com/your-org/parkingslot/actions/workflows/ci.yml/badge.svg)

Full-stack parking reservation platform where **Drivers** find nearby parking lots on an interactive map, book time slots, and receive a QR code; **Owners** manage lots, slots, images, and check drivers in; and **Admins** approve lots and manage users.

## Architecture

```mermaid
flowchart LR
    Browser["Angular 18 SPA + Leaflet"] -->|"/api/v1/*"| Nginx["Nginx Reverse Proxy"]
    Nginx -->|"REST / JWT"| Backend["Spring Boot 3.3 API (Java 21)"]
    Backend -->|"JPA + Flyway"| MySQL[("MySQL 8.0")]
    Backend -->|"UUID Images"| Disk["Uploads Volume"]
```

## Features

- **Map Search & Filtering:** Leaflet + OpenStreetMap with colour-coded availability markers, Haversine radius search, price/EV/covered/24h filters, sorting, and pagination.
- **Bookings & QR Codes:** Pessimistic locking (`PESSIMISTIC_WRITE`) prevents double-booking; ZXing generates per-booking QR PNGs; cut-off cancellation & 5-minute scheduler (`EXPIRED` / `COMPLETED`).
- **Owner Portal:** Lot CRUD with map coordinate picker, image uploads (JPG/PNG/WEBP, max 5 MB, max 5/lot), slot management, dashboard stats, and QR/code check-in.
- **Admin Console:** Lot approval/rejection workflow with reasons, user search, and account enable/disable with refresh-token revocation.
- **Security:** Stateless JWT (15m access + 7d rotated refresh tokens with reuse detection), BCrypt, `@PreAuthorize`, CORS, and uniform JSON error responses.

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.3.5, Spring Security, Spring Data JPA, Flyway, ZXing, springdoc-openapi |
| Database | MySQL 8.0 |
| Frontend | Angular 18, Angular Material, RxJS, Leaflet |
| Testing | JUnit 5, Mockito, MockMvc, Testcontainers (MySQL), JaCoCo, Jasmine/Karma |
| DevOps | Docker, Docker Compose, GitHub Actions |

## Quick Start (Docker Compose)

```bash
cp .env.example .env
docker compose up --build
```

- Frontend: http://localhost:4200
- Backend API: http://localhost:8080/api/v1
- Swagger UI: http://localhost:8080/swagger-ui.html

## Deploy to Render

This repository includes a zero-config Render Blueprint ([`render.yaml`](render.yaml)) that provisions:
- `parkingslot-db` (Render Managed PostgreSQL)
- `parkingslot-backend` (Docker Web Service, `render` profile)
- `parkingslot-frontend` (Angular Static Site with `/api/*` rewrite)

To deploy:
1. In the Render Dashboard, go to **New + → Blueprint** and connect this GitHub repository (`feature-branch` or `main`).
2. Click **Apply** — all database credentials and `JWT_SECRET` are wired automatically.
3. If Render assigns a different subdomain to `parkingslot-backend` or `parkingslot-frontend`, update `CORS_ORIGIN` on the backend and the `/api/*` rewrite destination in `render.yaml` (or in the Static Site's **Redirects/Rewrites** tab).

## Seed Accounts (`dev` and `docker` profiles)

| Email | Password | Role |
|---|---|---|
| `admin@parking.test` | `Admin@123` | ADMIN |
| `owner1@parking.test` | `Owner@123` | OWNER |
| `owner2@parking.test` | `Owner@123` | OWNER |
| `driver1@parking.test` | `Driver@123` | DRIVER |
| `driver2@parking.test` | `Driver@123` | DRIVER |

## Running Tests

### Backend (JUnit 5 + Mockito + MockMvc + Testcontainers + JaCoCo >= 70%)
```bash
cd backend
mvn -B verify
```

### Frontend (ESLint + Jasmine/Karma + Production Build)
```bash
cd frontend
npm ci
npx ng lint
npx ng test --watch=false --browsers=ChromeHeadless
npx ng build --configuration production
```

## API Overview (`/api/v1`)

- **Auth:** `POST /auth/register`, `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `GET /auth/me`
- **Public Lots:** `GET /lots`, `GET /lots/{id}`, `GET /lots/{id}/availability`, `GET /files/{filename}`
- **Driver Bookings:** `POST /bookings`, `GET /bookings/my`, `GET /bookings/{id}`, `POST /bookings/{id}/cancel`, `GET /bookings/{id}/qr`
- **Owner:** `POST/GET/PUT/DELETE /owner/lots`, `POST/DELETE /owner/lots/{id}/images`, `GET/POST /owner/lots/{id}/slots`, `PATCH /owner/slots/{slotId}`, `GET /owner/dashboard`, `GET /owner/bookings`, `POST /owner/bookings/check-in`
- **Admin:** `GET /admin/lots`, `PATCH /admin/lots/{id}/approve`, `PATCH /admin/lots/{id}/reject`, `GET /admin/users`, `PATCH /admin/users/{id}/status`

## Screenshots

- `[Placeholder: Map Search & Filters]`
- `[Placeholder: Lot Detail & Booking Card]`
- `[Placeholder: Booking Confirmation & QR Code]`
- `[Placeholder: Owner Dashboard & Check-in]`

## Folder Structure

```text
backend/   Spring Boot API, Flyway migrations, unit/slice/Testcontainers tests
frontend/  Angular 18 standalone SPA, Material theme, Leaflet map, Jasmine tests
.github/   GitHub Actions CI workflow
```
