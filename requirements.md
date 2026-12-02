# ParkingSlot - Requirements

> One sentence: **Drivers find nearby parking lots on a map, book a time slot and get a QR code; lot owners manage lots and check drivers in; admins approve lots.**

## 1. Goals and Non-goals

**Goals**
- A complete, working full-stack portfolio project that shows clean architecture, security, testing and CI.
- Runs with one command: `docker compose up --build`.
- Every feature is covered by tests and documented in Swagger.

**Non-goals (do NOT build in this version)**
- Real payments (price is calculated and shown; "pay at the lot").
- IoT sensors, number plate recognition, ML prediction, push/SMS notifications.
- Native mobile app (the web UI must be responsive instead).

## 2. Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.3+, Maven, Spring Web, Spring Data JPA, Spring Security, Validation, Lombok |
| Auth | JWT access token (15 min) + refresh token (7 days, stored hashed, rotated), BCrypt |
| Database | MySQL 8, Flyway migrations (never use `ddl-auto=update`; use `validate`) |
| API docs | springdoc-openapi (Swagger UI at `/swagger-ui.html`) |
| QR code | ZXing (backend generates PNG) |
| Frontend | Angular 18+ (standalone components, lazy routes), Angular Material, RxJS, Leaflet + OpenStreetMap |
| Tests | JUnit 5, Mockito, Spring Boot Test, Testcontainers (MySQL), JaCoCo; Jasmine/Karma for Angular |
| DevOps | Docker, docker-compose, GitHub Actions |

## 3. Roles and Permissions

Roles: `DRIVER`, `OWNER`, `ADMIN`. User picks DRIVER or OWNER at registration. ADMIN exists only through seed data.

| Action | Public | DRIVER | OWNER | ADMIN |
|---|---|---|---|---|
| Register / login / refresh | yes | yes | yes | yes |
| View approved lots, details, availability | yes | yes | yes | yes |
| Create / cancel own booking, view own bookings, get QR | no | yes | no | no |
| Create / edit / delete own lots, slots, images | no | no | yes | no |
| View bookings of own lots, check-in a booking, dashboard | no | no | yes | no |
| Approve / reject lots, list and disable users | no | no | no | yes |

## 4. Functional Requirements

### 4.1 Authentication (FR-AUTH)
- FR-AUTH-01 Register with full name, email (unique), phone (optional), password, role (DRIVER or OWNER).
- FR-AUTH-02 Password policy: min 8 chars, at least 1 upper, 1 lower, 1 digit.
- FR-AUTH-03 Login returns access token, refresh token, and user info.
- FR-AUTH-04 Refresh endpoint issues a new access token and a NEW refresh token (rotation). The old refresh token becomes invalid. Re-using an old refresh token returns 401.
- FR-AUTH-05 Logout revokes the refresh token.
- FR-AUTH-06 `GET /api/v1/auth/me` returns the current user.
- FR-AUTH-07 Disabled users cannot log in or refresh.
- FR-AUTH-08 Angular: interceptor adds the token; on 401 it refreshes once (queueing parallel requests) and retries; if refresh fails it logs out and goes to /login.

### 4.2 Parking Lots (FR-LOT)
- FR-LOT-01 Owner creates a lot: name, description, address, city, latitude, longitude, price per hour, number of slots, opening and closing time (or 24h), covered (bool), EV charging (bool), timezone (default `Europe/Berlin`).
- FR-LOT-02 Creating a lot auto-generates slots `S-01 ... S-NN` (type STANDARD). Owner can later add a slot, change its type (STANDARD, EV, DISABLED) or deactivate it.
- FR-LOT-03 A new lot has status `PENDING`. Only `APPROVED` lots are visible to the public.
- FR-LOT-04 Owner can edit and delete only their own lots. Deleting a lot with future active bookings is rejected (409). Delete is a soft delete (`status = DELETED`).
- FR-LOT-05 Image upload: up to 5 images per lot, JPG/PNG/WEBP, max 5 MB each, stored on disk (docker volume), stored name = UUID, served via `GET /api/v1/files/{filename}`.
- FR-LOT-06 Owner lot list is paginated and filterable by status.

### 4.3 Search and Map (FR-SEARCH)
- FR-SEARCH-01 `GET /api/v1/lots` returns approved lots near a coordinate with `distanceKm` and `availableSlotsNow` for each lot.
- FR-SEARCH-02 Filters: `lat`, `lng`, `radiusKm` (default 5, max 50), `q` (name or city), `minPrice`, `maxPrice`, `covered`, `evCharging`, `open24h`.
- FR-SEARCH-03 Sorting: `sort=distance|price|name` + `dir=asc|desc` (default distance asc).
- FR-SEARCH-04 Pagination: `page` (0-based), `size` (default 10, max 50). Response uses the standard page format (section 8).
- FR-SEARCH-05 `GET /api/v1/lots/{id}/availability?start=&end=` returns free slot count for a time range.
- FR-SEARCH-06 Map markers are colour coded by availability now: green (>50% free), amber (10-50%), red (<10%), grey (closed).

### 4.4 Booking (FR-BOOK)
- FR-BOOK-01 Driver books a lot for `start` and `end` with a vehicle plate. The system auto-assigns a free active slot.
- FR-BOOK-02 Booking gets a unique `bookingCode` (UUID) and starts as `CONFIRMED`.
- FR-BOOK-03 QR code PNG contains the `bookingCode`. Endpoint requires authentication and ownership.
- FR-BOOK-04 Driver lists own bookings with filters (`status`, `from`, `to`), sorting (`startTime`, `createdAt`) and pagination.
- FR-BOOK-05 Driver can cancel a CONFIRMED booking until the cancel cut-off (30 min before start).
- FR-BOOK-06 Status flow: `CONFIRMED -> CHECKED_IN -> COMPLETED`, `CONFIRMED -> CANCELLED`, `CONFIRMED -> EXPIRED` (never checked in and end time passed).
- FR-BOOK-07 A scheduled job (every 5 minutes) sets EXPIRED / COMPLETED.

### 4.5 Owner Dashboard and Check-in (FR-OWNER)
- FR-OWNER-01 Dashboard stats for own lots: bookings today, active now (CHECKED_IN), upcoming, revenue (CHECKED_IN + COMPLETED), average occupancy % for the last 7 days.
- FR-OWNER-02 Owner lists bookings of own lots with filters (`lotId`, `status`, `date`) and pagination.
- FR-OWNER-03 Check-in: owner enters or scans a booking code. Allowed from 15 min before start until the end time. Only for bookings of own lots.

### 4.6 Admin (FR-ADMIN)
- FR-ADMIN-01 List lots by status (default PENDING), approve or reject (reject requires a reason, shown to the owner).
- FR-ADMIN-02 List users (search by email/name, filter by role, paginated); enable or disable a user.

## 5. Business Rules

- BR-01 Booking duration: min 30 minutes, max 24 hours. `start` must be in the future (1 minute tolerance).
- BR-02 Price = `pricePerHour x ceil(durationMinutes / 60)`, `BigDecimal`, 2 decimals. Example: 2h15m at 2.00 EUR/h = 3 hours = 6.00 EUR.
- BR-03 Overlap rule: a slot is busy if an existing CONFIRMED or CHECKED_IN booking has `existing.start < new.end AND existing.end > new.start`. Back-to-back bookings (end = next start) are allowed.
- BR-04 For non-24h lots, `start` and `end` (in the lot timezone) must be on the same day and inside opening hours.
- BR-05 No double booking, even with parallel requests: lock the lot row (`PESSIMISTIC_WRITE`) while creating a booking, and re-check overlap inside the transaction.
- BR-06 Only APPROVED lots can be booked. Inactive slots are never assigned.
- BR-07 Times are stored in UTC and sent as ISO-8601 (`2026-12-01T14:00:00Z`). The UI shows them in the browser's local time.
- BR-08 Cancel cut-off, check-in window and max images are configurable in `application.yml`.

## 6. Non-functional Requirements

- NFR-01 Layered architecture: controller -> service -> repository. Controllers never touch repositories or entities directly (use DTOs).
- NFR-02 Global exception handling with one JSON error format (section 8). No stack traces in responses.
- NFR-03 Bean Validation on every request DTO; validation errors list each field.
- NFR-04 All list endpoints paginated. Default and maximum page size enforced.
- NFR-05 Security: BCrypt, stateless JWT, `@PreAuthorize` role checks, CORS allows only the frontend origin, secrets from environment variables, files validated (type, size, no path traversal).
- NFR-06 Every endpoint is documented in Swagger (summary, request/response, error responses, Bearer security scheme).
- NFR-07 Responsive UI (375 px phone, tablet, desktop). Loading, empty and error states on every list/page.
- NFR-08 Code quality: no business logic in controllers, no unused code, meaningful names, constants/config instead of magic numbers.

## 7. Data Model (MySQL, managed by Flyway)

| Table | Columns |
|---|---|
| `users` | id PK, full_name, email UNIQUE, phone, password_hash, role, enabled, created_at |
| `refresh_tokens` | id PK, user_id FK, token_hash UNIQUE, expires_at, revoked, created_at |
| `parking_lots` | id PK, owner_id FK, name, description, address, city, latitude DECIMAL(9,6), longitude DECIMAL(9,6), price_per_hour DECIMAL(8,2), opening_time, closing_time, is_24h, is_covered, has_ev_charging, timezone, status (PENDING/APPROVED/REJECTED/DELETED), reject_reason, created_at, updated_at |
| `parking_slots` | id PK, lot_id FK, slot_number, type (STANDARD/EV/DISABLED), active; UNIQUE(lot_id, slot_number) |
| `lot_images` | id PK, lot_id FK, file_name UNIQUE, original_name, content_type, size_bytes, created_at |
| `bookings` | id PK, booking_code UNIQUE, user_id FK, lot_id FK, slot_id FK, vehicle_plate, start_time, end_time, total_price, status, created_at, cancelled_at, checked_in_at |

Indexes: `parking_lots(status, latitude, longitude)`, `bookings(slot_id, start_time, end_time)`, `bookings(user_id, start_time)`, `bookings(lot_id, start_time)`.

Migration files: `V1__init_schema.sql`, then one new `Vn__description.sql` per schema change. **Never edit a migration that was already applied.**

## 8. API Contract (base path `/api/v1`)

**Standard page response**
```
{ "content": [...], "page": 0, "size": 10, "totalElements": 42, "totalPages": 5 }
```

**Standard error response**
```
{ "timestamp": "2026-12-01T10:15:30Z", "status": 400, "error": "Bad Request",
  "message": "Validation failed", "path": "/api/v1/bookings",
  "fieldErrors": [ { "field": "vehiclePlate", "message": "must not be blank" } ] }
```

| Method | Path | Role | Purpose |
|---|---|---|---|
| POST | /auth/register | public | Register |
| POST | /auth/login | public | Login |
| POST | /auth/refresh | public | Rotate tokens |
| POST | /auth/logout | any logged in | Revoke refresh token |
| GET | /auth/me | any logged in | Current user |
| GET | /lots | public | Search nearby lots (filter, sort, page) |
| GET | /lots/{id} | public | Lot details with images |
| GET | /lots/{id}/availability | public | Free slots for a time range |
| GET | /files/{filename} | public | Serve image |
| POST | /bookings | DRIVER | Create booking |
| GET | /bookings/my | DRIVER | My bookings (filter, sort, page) |
| GET | /bookings/{id} | DRIVER | Booking details (own only) |
| POST | /bookings/{id}/cancel | DRIVER | Cancel |
| GET | /bookings/{id}/qr | DRIVER | QR code PNG |
| POST | /owner/lots | OWNER | Create lot |
| GET | /owner/lots | OWNER | Own lots (filter, page) |
| PUT | /owner/lots/{id} | OWNER | Edit lot |
| DELETE | /owner/lots/{id} | OWNER | Soft delete lot |
| POST | /owner/lots/{id}/images | OWNER | Upload image (multipart) |
| DELETE | /owner/lots/{id}/images/{imageId} | OWNER | Delete image |
| GET | /owner/lots/{id}/slots | OWNER | List slots |
| POST | /owner/lots/{id}/slots | OWNER | Add slot |
| PATCH | /owner/slots/{slotId} | OWNER | Change type / active |
| GET | /owner/bookings | OWNER | Bookings of own lots |
| POST | /owner/bookings/check-in | OWNER | Check-in by `bookingCode` |
| GET | /owner/dashboard | OWNER | Stats |
| GET | /admin/lots | ADMIN | Lots by status |
| PATCH | /admin/lots/{id}/approve | ADMIN | Approve |
| PATCH | /admin/lots/{id}/reject | ADMIN | Reject with reason |
| GET | /admin/users | ADMIN | Users (search, page) |
| PATCH | /admin/users/{id}/status | ADMIN | Enable / disable |

HTTP codes: 200, 201, 204, 400 (validation / rule), 401, 403, 404, 409 (conflict, e.g. no free slot, duplicate email), 413 (file too large).

## 9. UI / UX Specification

**Design tokens**: primary `#2563EB`, success `#16A34A`, warning `#F59E0B`, danger `#DC2626`, background `#F8FAFC`, text `#0F172A`, font Inter, card radius 12 px, soft shadows. Angular Material with a custom theme. Logo: a blue rounded square with a white "P".

**Pages**

| Route | Page | Role |
|---|---|---|
| /login, /register | Auth forms with inline validation | public |
| / (map) | Map + lot list + filters | public |
| /lots/:id | Lot details + booking form | public (book needs login) |
| /bookings | My bookings | DRIVER |
| /bookings/:id | Booking detail + QR | DRIVER |
| /owner | Dashboard | OWNER |
| /owner/lots, /owner/lots/new, /owner/lots/:id/edit | Lot list, form with image upload and slot manager | OWNER |
| /owner/bookings | Bookings of own lots | OWNER |
| /owner/check-in | Enter booking code | OWNER |
| /admin/lots, /admin/users | Approval queue, user list | ADMIN |
| /forbidden, /not-found | Error pages | any |

**Map page (desktop)**
```
+----------------------------------------------------------------------+
| [P] ParkingSlot     Find Parking | My Bookings              (User) v |
+----------------------------------------------------------------------+
| [ Search destination...        ] [Use my location] [Filters v]       |
+-------------------------------------+--------------------------------+
|                                     | 12 lots found   Sort: [Distance v]
|          MAP (Leaflet)              | +----------------------------+ |
|     (green)   (amber)               | | [img] City Center Garage   | |
|          [you]        (red)         | | 0.4 km | 2.00 EUR/h        | |
|                                     | | Covered | EV | 12/40 free  | |
|                                     | |                  [Book]    | |
|                                     | +----------------------------+ |
|                                     |   < 1  2  3 >                  |
+-------------------------------------+--------------------------------+
```
On mobile: map on top (40% height), list below, filters in a bottom sheet.

**Lot details**: image gallery, name, address, price, hours, badges (Covered, EV), small map, booking card (date, start, end, plate, live price preview, "Check availability", "Book now").

**Booking confirmation**: big QR, booking code, lot, slot number, time, price, buttons "Cancel booking" and "Get directions" (opens map app).

**Owner dashboard**: 4 stat cards (Today, Active now, Revenue, Occupancy), table of upcoming bookings, quick links.

**UX rules**: snackbar for success/error, skeleton loaders, confirm dialog for destructive actions, disabled buttons while submitting, no raw error text from the server shown to users.

## 10. Project Structure

```
parkingslot/
  backend/
    pom.xml
    Dockerfile
    src/main/java/com/app/
      ParkingSlotApplication.java
      controller/   (AuthController, LotController, BookingController, OwnerController, AdminController, FileController)
      service/      (AuthService, LotService, SlotService, BookingService, FileStorageService, QrService, DashboardService, AdminService)
      repository/   (UserRepository, RefreshTokenRepository, LotRepository, SlotRepository, LotImageRepository, BookingRepository)
      entity/       (User, RefreshToken, ParkingLot, ParkingSlot, LotImage, Booking + enums)
      dto/          (request/ and response/ sub-packages)
      mapper/       (entity <-> dto)
      config/       (SecurityConfig, OpenApiConfig, CorsConfig, AppProperties)
      security/     (JwtService, JwtAuthFilter, CustomUserDetailsService)
      exception/    (GlobalExceptionHandler, custom exceptions)
      scheduler/    (BookingScheduler)
      seed/         (DataSeeder - dev profile only)
    src/main/resources/
      application.yml, application-dev.yml, application-docker.yml
      db/migration/V1__init_schema.sql ...
    src/test/java/com/app/   (unit, web slice, integration with Testcontainers)
  frontend/
    Dockerfile, nginx.conf, angular.json, package.json
    src/app/
      core/       (services, interceptors, guards, models, layout)
      shared/     (components, pipes, directives, material module)
      features/   (auth, map, lots, bookings, owner, admin)
    src/environments/
  docker-compose.yml
  .env.example
  .github/workflows/ci.yml
  README.md
  requirements.md  testing.md  TRACKER.md  ANTIGRAVITY_STEPS.md
```

## 11. Docker and Configuration

- `docker-compose.yml` services: `mysql` (with healthcheck and volume), `backend` (depends on mysql healthy, uploads volume), `frontend` (nginx serving the Angular build, proxy `/api` to backend).
- All secrets and URLs come from `.env` (copy of `.env.example`): `MYSQL_*`, `JWT_SECRET`, `JWT_ACCESS_MINUTES`, `JWT_REFRESH_DAYS`, `CORS_ORIGIN`, `UPLOAD_DIR`.
- Profiles: `dev` (local, seed data on), `docker`, `test`.
- Map default center and city are set in `environment.ts` (change them to your own city).

## 12. Seed Data (dev and docker profile, idempotent)

| Email | Password | Role |
|---|---|---|
| admin@parking.test | Admin@123 | ADMIN |
| owner1@parking.test | Owner@123 | OWNER |
| owner2@parking.test | Owner@123 | OWNER |
| driver1@parking.test | Driver@123 | DRIVER |
| driver2@parking.test | Driver@123 | DRIVER |

Plus 6 approved lots around the default map center (mix of covered / EV / 24h / cheap / expensive, 5-20 slots each), 1 pending lot, and a few sample bookings.

## 13. Testing and CI Requirements

- Unit tests (JUnit 5 + Mockito) for all services: price calculation, overlap logic, cancel cut-off, token rotation, role rules.
- Web slice tests (`@WebMvcTest`) for controllers: validation errors, 401/403 behaviour.
- Integration tests with Testcontainers MySQL: Flyway runs, repository queries (nearby search), full booking flow, concurrent booking of the last slot (only one succeeds).
- Coverage target: >= 70% on `service` package (JaCoCo report).
- Angular: Jasmine tests for services, guards, interceptors and key components.
- GitHub Actions on every push and pull request: backend `mvn -B verify`, frontend `npm ci`, lint, test (ChromeHeadless), production build; failure blocks merge.

## 14. Definition of Done (for every step)

1. All tasks of the step implemented and matching this document.
2. New and old automated tests pass (`mvn verify`, `ng test`).
3. Swagger updated; Flyway migrations are additive only.
4. `TRACKER.md` updated (feature status, files touched, tests, change log).
5. The manual tests of this step in `testing.md` are listed for the user, then the agent STOPS and waits.
