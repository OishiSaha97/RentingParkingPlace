# ParkingSlot

![CI](https://github.com/your-org/parkingslot/actions/workflows/ci.yml/badge.svg)

Full-stack parking reservation platform where **Drivers** find nearby parking lots on an interactive map, book time slots, and receive a QR code; **Owners** manage lots, slots, images, and check drivers in; and **Admins** approve lots and manage users.

## Architecture

```mermaid
flowchart LR
    Browser["Angular 18 SPA + Leaflet"] -->|"/api/v1/*"| Nginx["Nginx Reverse Proxy"]
    Nginx -->|"REST / JWT"| Backend["Spring Boot 3.3 API (Java 21)"]
    Backend -->|"Spring Data MongoDB"| MongoDB[("MongoDB / MongoDB Atlas")]
    Backend -->|"UUID Images"| Disk["Uploads Volume"]
```

## What You Can Do (Features by Role)

### For Drivers
- **Find Nearby Parking on a Map:** Search by city/name or use your current location, filter by radius (1–50 km), price range, covered parking, EV charging, and 24/7 access. Colour-coded map markers show live slot availability (green/amber/red/grey).
- **Check Availability & Book:** Pick a date and time window, preview the calculated price (`price/hour × started hours`), and reserve a slot with automatic slot assignment and double-booking protection.
- **QR Code & Directions:** Receive a unique booking code and scannable QR code, open directions in Google Maps, filter/sort your bookings, or cancel before the cut-off window.

### For Parking Lot Owners
- **Manage Lots & Slots:** Create parking lots with a map coordinate picker (auto-generating slots `S-01..S-NN`), upload up to 5 photos, and manage individual slot types (`STANDARD`, `EV`, `DISABLED`) or active status.
- **Dashboard & Bookings:** Track today's bookings, currently parked vehicles, upcoming reservations, revenue, and 7-day occupancy percentage.
- **Driver Check-in:** Enter or scan a driver's booking code at arrival to check them in.

### For Admins
- **Approve or Reject Lots:** Review newly submitted parking lots (`PENDING`) and approve them to appear on the public map, or reject them with a reason shown to the owner.
- **Manage Users:** Search users by name/email, filter by role, and enable or disable accounts.

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.3.5, Spring Security, Spring Data MongoDB, ZXing, springdoc-openapi |
| Database | MongoDB / MongoDB Atlas |
| Frontend | Angular 18, Angular Material, RxJS, Leaflet |
| Testing | JUnit 5, Mockito, MockMvc, Testcontainers (MongoDB), JaCoCo, Jasmine/Karma |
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

This repository includes a Render Blueprint ([`render.yaml`](render.yaml)) that provisions:
- `parkingslot-backend` (Docker Web Service, `render` profile, connected to MongoDB Atlas via `MONGODB_URI`)
- `parkingslot-frontend` (Angular Static Site with `/api/*` rewrite)

To deploy:
1. In the Render Dashboard, go to **New + → Blueprint** and connect this GitHub repository (`feature-branch` or `main`).
2. Set **`MONGODB_URI`** to your MongoDB Atlas connection string (e.g., `mongodb+srv://.../parkingslot?retryWrites=true&w=majority`).
3. Click **Apply** — `JWT_SECRET` and service routing are wired automatically.
4. If Render assigns a different subdomain to `parkingslot-backend` or `parkingslot-frontend`, update `CORS_ORIGIN` on the backend and the `/api/*` rewrite destination in `render.yaml` (or in the Static Site's **Redirects/Rewrites** tab).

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
backend/   Spring Boot API, MongoDB documents/repositories, unit/slice/Testcontainers tests
frontend/  Angular 18 standalone SPA, Material theme, Leaflet map, Jasmine tests
.github/   GitHub Actions CI workflow
```
