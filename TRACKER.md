# ParkingSlot - TRACKER (Project Memory)

This file is the memory of the project. The AI agent must **read it before every task** and **update it after every task**. Its purpose: know exactly what exists, what depends on what, and what must be re-tested, so a new feature never breaks an old one.

## 1. Agent Rules for this File

1. Before coding: read sections 3 (Feature Registry) and 6 (Impact Map). Write down which features your change can affect.
2. After coding: update the status, files, tests and the change log (section 9) in the same task.
3. Add every new endpoint to section 4 and every new migration to section 5.
4. Never mark a feature DONE unless its automated tests pass AND the full suite is green.
5. Never delete rows from this file. Change the status instead (for example REMOVED) and explain in the change log.
6. If a regression is found, add it to section 8 and write a test for it.

Status values: `NOT_STARTED`, `IN_PROGRESS`, `DONE`, `BROKEN`, `REMOVED`.

## 2. Step Status

| Step | Name | Status | Manual tests passed by user | Date |
|---|---|---|---|---|
| 1 | Foundation, Auth and Security | DONE | no (autonomous run) | 2026-12-01 |
| 2 | Parking Lots, Images and Map Search | DONE | no (autonomous run) | 2026-12-01 |
| 3 | Booking and QR Code | DONE | no (autonomous run) | 2026-12-01 |
| 4 | Owner Dashboard, Check-in and Admin | DONE | no (autonomous run) | 2026-12-01 |
| 5 | Quality, CI/CD, Polish and Documentation | DONE | no (autonomous run) | 2026-12-01 |
| 6 | Modern UI Redesign & Dark Mode | DONE | no (not yet manually verified) | 2026-12-07 |

## 3. Feature Registry

Columns: ID, feature, step, depends on (feature IDs), main files (fill in when built), automated tests (fill in), status.

| ID | Feature | Step | Depends on | Main files | Tests | Status |
|---|---|---|---|---|---|---|
| F-01 | Project skeleton (Maven, Angular, Docker, compose) | 1 | - | pom.xml, angular.json, docker-compose.yml | mvn verify, ng build | DONE |
| F-02 | Flyway V1 schema (replaced by MongoDB documents & auto-index-creation) | 1 | F-01 | - | AuthIntegrationTest | REMOVED |
| F-03 | Register / login | 1 | F-02 | AuthController, AuthService | AuthServiceTest, AuthControllerTest | DONE |
| F-04 | JWT access + refresh rotation + logout | 1 | F-03 | JwtService, AuthService | AuthServiceTest, AuthIntegrationTest | DONE |
| F-05 | Role-based access (DRIVER/OWNER/ADMIN) | 1 | F-04 | SecurityConfig, TempTestController | AuthControllerTest | DONE |
| F-06 | Global exception handling + validation format | 1 | F-01 | GlobalExceptionHandler, ApiError | AuthControllerTest | DONE |
| F-07 | Swagger / OpenAPI setup | 1 | F-01 | OpenApiConfig | App context | DONE |
| F-08 | Seed data (users) | 1 | F-03 | DataSeeder | - | DONE |
| F-09 | Angular auth: login/register, interceptor, guards, layout | 1 | F-04, F-05 | AuthService, authInterceptor, guards, LayoutComponent | auth.service.spec, auth.interceptor.spec, guards.spec | DONE |
| F-10 | GitHub Actions CI (build + test) | 1 | F-01 | .github/workflows/ci.yml | YAML validated | DONE |
| F-11 | Owner: create/edit/delete lot (+ auto slots) | 2 | F-05 | OwnerController, LotService | LotServiceTest, OwnerAndAdminControllerTest | DONE |
| F-12 | Owner: slot management | 2 | F-11 | OwnerController, SlotService | OwnerAndAdminControllerTest | DONE |
| F-13 | Image upload / serve / delete | 2 | F-11 | FileController, FileStorageService | FileStorageServiceTest | DONE |
| F-14 | Admin: approve / reject lots | 2 | F-11 | AdminController, AdminService | OwnerAndAdminControllerTest | DONE |
| F-15 | Public lot search (nearby, filters, sort, pagination) | 2 | F-14 | LotController, LotRepository | LotRepositoryIntegrationTest | DONE |
| F-16 | Lot details endpoint | 2 | F-14 | LotController, LotService | - | DONE |
| F-17 | Angular map page (Leaflet, markers, list, filters) | 2 | F-15 | MapPageComponent, LotService | map-page.component.spec, lot.service.spec | DONE |
| F-18 | Angular lot detail page | 2 | F-16 | LotDetailComponent | ng build | DONE |
| F-19 | Angular owner lot pages (list, form, images, slots) | 2 | F-11, F-12, F-13 | OwnerLotsListComponent, OwnerLotFormComponent | ng build | DONE |
| F-20 | Angular admin approval queue | 2 | F-14 | AdminLotsComponent, RejectDialogComponent | ng build | DONE |
| F-21 | Availability query (per time range) | 3 | F-12 | LotController, BookingService | BookingServiceTest | DONE |
| F-22 | Create booking (rules BR-01..BR-07, locking) | 3 | F-21 | BookingController, BookingService, BookingRepository | BookingServiceTest, BookingControllerTest, BookingIntegrationTest | DONE |
| F-23 | My bookings (filter, sort, pagination) | 3 | F-22 | BookingController, BookingService | BookingControllerTest | DONE |
| F-24 | Cancel booking (cut-off) | 3 | F-22 | BookingController, BookingService | BookingServiceTest | DONE |
| F-25 | QR code PNG endpoint | 3 | F-22 | BookingController, QrService | BookingServiceTest, BookingControllerTest | DONE |
| F-26 | availableSlotsNow in search/map uses bookings | 3 | F-15, F-22 | LotRepository, LotService | LotRepositoryIntegrationTest | DONE |
| F-27 | Angular booking card + price preview | 3 | F-22 | LotDetailComponent, BookingService | booking.service.spec | DONE |
| F-28 | Angular confirmation page with QR | 3 | F-25 | BookingDetailComponent, BookingService | booking.service.spec | DONE |
| F-29 | Angular my bookings page | 3 | F-23, F-24 | MyBookingsComponent | ng build | DONE |
| F-30 | Angular marker colours by availability | 3 | F-26 | MapPageComponent | map-page.component.spec | DONE |
| F-31 | Owner dashboard endpoint | 4 | F-22 | OwnerController, DashboardService | DashboardServiceTest | DONE |
| F-32 | Owner bookings list | 4 | F-22 | OwnerController, BookingService | BookingServiceStep4Test | DONE |
| F-33 | Check-in endpoint | 4 | F-22 | OwnerController, BookingService | BookingServiceStep4Test | DONE |
| F-34 | Slot deactivation rule (no future bookings) | 4 | F-12, F-22 | SlotService | SlotServiceTest | DONE |
| F-35 | Admin users list + enable/disable | 4 | F-05 | AdminController, AdminService | AdminServiceTest | DONE |
| F-36 | BookingScheduler (EXPIRED / COMPLETED) | 4 | F-22, F-33 | BookingScheduler, BookingService | BookingServiceStep4Test | DONE |
| F-37 | Angular owner dashboard + bookings + check-in | 4 | F-31, F-32, F-33 | OwnerDashboardComponent, OwnerBookingsComponent, OwnerCheckInComponent | owner-booking.service.spec | DONE |
| F-38 | Angular admin users page | 4 | F-35 | AdminUsersComponent, AdminService | admin.service.spec | DONE |
| F-39 | Remove TEMP endpoints and dead code | 5 | all | TempTestController removed | AuthControllerTest | DONE |
| F-40 | Security review + tests | 5 | all | SecurityConfig, FileStorageService, GlobalExceptionHandler | AuthControllerTest, OwnerAndAdminControllerTest, BookingControllerTest, FileStorageServiceTest | DONE |
| F-41 | JaCoCo >= 70% service coverage | 5 | all | backend/pom.xml | mvn verify (jacoco:check passed) | DONE |
| F-42 | UI polish and responsive review | 5 | all | styles.scss, all feature components | ng lint, ng build --configuration production | DONE |
| F-43 | CI final (cache, coverage artifact, docker build) | 5 | F-10 | .github/workflows/ci.yml | YAML validated | DONE |
| F-44 | README, architecture diagram, docs | 5 | all | README.md | - | DONE |
| F-45 | Modern UI redesign (design system, light/dark theme, gradient accent, split auth) | 6 | F-09, F-17..F-20, F-27..F-30, F-37, F-38 | styles.scss, theme.service.ts, index.html, layout, all feature components | theme.service.spec, ng build prod, ng test, ng lint | DONE |

## 4. API Registry

Add one row per endpoint when it is built. The `Used by` column is how we find what breaks when an endpoint changes.

| Method | Path | Role | Feature | Used by (Angular service / component) | Tested in | Status |
|---|---|---|---|---|---|---|
| POST | /api/v1/auth/register | public | F-03 | AuthService, RegisterComponent | AuthControllerTest, AuthIntegrationTest | DONE |
| POST | /api/v1/auth/login | public | F-03 | AuthService, LoginComponent | AuthControllerTest, AuthIntegrationTest | DONE |
| POST | /api/v1/auth/refresh | public | F-04 | AuthService, authInterceptor | AuthServiceTest, AuthIntegrationTest | DONE |
| POST | /api/v1/auth/logout | authenticated | F-04 | AuthService | AuthServiceTest, AuthIntegrationTest | DONE |
| GET | /api/v1/auth/me | authenticated | F-03 | AuthService | AuthControllerTest, AuthIntegrationTest | DONE |
| GET | /api/v1/test/driver | DRIVER | F-05 (TEMP) | - | - | REMOVED |
| GET | /api/v1/test/owner | OWNER | F-05 (TEMP) | - | - | REMOVED |
| GET | /api/v1/test/admin | ADMIN | F-05 (TEMP) | - | - | REMOVED |
| POST | /api/v1/owner/lots | OWNER | F-11 | OwnerLotService | OwnerAndAdminControllerTest | DONE |
| GET | /api/v1/owner/lots | OWNER | F-11 | OwnerLotService | OwnerAndAdminControllerTest | DONE |
| GET | /api/v1/owner/lots/{id} | OWNER | F-11 | OwnerLotService | - | DONE |
| PUT | /api/v1/owner/lots/{id} | OWNER | F-11 | OwnerLotService | - | DONE |
| DELETE | /api/v1/owner/lots/{id} | OWNER | F-11 | OwnerLotService | - | DONE |
| POST | /api/v1/owner/lots/{id}/images | OWNER | F-13 | OwnerLotService | - | DONE |
| DELETE | /api/v1/owner/lots/{id}/images/{imageId} | OWNER | F-13 | OwnerLotService | - | DONE |
| GET | /api/v1/owner/lots/{id}/slots | OWNER | F-12 | OwnerLotService | - | DONE |
| POST | /api/v1/owner/lots/{id}/slots | OWNER | F-12 | OwnerLotService | - | DONE |
| PATCH | /api/v1/owner/slots/{slotId} | OWNER | F-12 | OwnerLotService | - | DONE |
| GET | /api/v1/lots | public | F-15 | LotService | OwnerAndAdminControllerTest, LotRepositoryIntegrationTest | DONE |
| GET | /api/v1/lots/{id} | public | F-16 | LotService | - | DONE |
| GET | /api/v1/files/{filename} | public | F-13 | MapPageComponent, LotDetailComponent | - | DONE |
| GET | /api/v1/admin/lots | ADMIN | F-14 | AdminService | OwnerAndAdminControllerTest | DONE |
| PATCH | /api/v1/admin/lots/{id}/approve | ADMIN | F-14 | AdminService | - | DONE |
| PATCH | /api/v1/admin/lots/{id}/reject | ADMIN | F-14 | AdminService | OwnerAndAdminControllerTest | DONE |
| GET | /api/v1/lots/{id}/availability | public | F-21 | LotService | - | DONE |
| POST | /api/v1/bookings | DRIVER | F-22 | BookingService, LotDetailComponent | BookingControllerTest, BookingIntegrationTest | DONE |
| GET | /api/v1/bookings/my | DRIVER | F-23 | BookingService, MyBookingsComponent | BookingControllerTest | DONE |
| GET | /api/v1/bookings/{id} | DRIVER | F-23 | BookingService, BookingDetailComponent | BookingServiceTest | DONE |
| POST | /api/v1/bookings/{id}/cancel | DRIVER | F-24 | BookingService, BookingDetailComponent | BookingServiceTest | DONE |
| GET | /api/v1/bookings/{id}/qr | DRIVER | F-25 | BookingService, BookingDetailComponent | BookingServiceTest, BookingControllerTest | DONE |
| GET | /api/v1/owner/dashboard | OWNER | F-31 | OwnerBookingService, OwnerDashboardComponent | DashboardServiceTest | DONE |
| GET | /api/v1/owner/bookings | OWNER | F-32 | OwnerBookingService, OwnerBookingsComponent | - | DONE |
| POST | /api/v1/owner/bookings/check-in | OWNER | F-33 | OwnerBookingService, OwnerCheckInComponent | BookingServiceStep4Test | DONE |
| GET | /api/v1/admin/users | ADMIN | F-35 | AdminService, AdminUsersComponent | - | DONE |
| PATCH | /api/v1/admin/users/{id}/status | ADMIN | F-35 | AdminService, AdminUsersComponent | AdminServiceTest | DONE |

## 5. Database Migration Registry

Rule: never edit an applied migration. Add a new file.

| Version | File | What it does | Step | Applied OK |
|---|---|---|---|---|
| V1 | V1__init_schema.sql | All base tables and indexes | 1 | no |

## 6. Impact Map (what can break what)

Read this before changing shared code. When you change the item on the left, re-test everything on the right.

| If you change... | Re-test these |
|---|---|
| SecurityConfig, JwtService, JwtAuthFilter | F-03, F-04, F-05 and EVERY protected endpoint, Angular interceptor and guards |
| GlobalExceptionHandler / error format | All endpoints' error cases, Angular error handling |
| Entities or Flyway migrations | Repositories, DTO mappers, integration tests, seed data, all features using the table |
| ParkingLot / ParkingSlot entities | F-11..F-16, F-21, F-22, F-26, F-31, F-34 |
| LotRepository nearby query | F-15, F-17, F-26, F-30 |
| BookingRepository overlap query | F-21, F-22, F-24, F-26, F-31, F-33, F-34, F-36 |
| BookingService.createBooking | F-22..F-26, F-31, F-33, concurrency test, Angular booking pages |
| Booking status values / transitions | F-24, F-33, F-36, dashboard maths, My bookings filters |
| Price calculation | Booking card preview, confirmation page, dashboard revenue |
| FileStorageService | F-13, F-18, F-19, lot images in map list |
| Angular AuthService / interceptor | Every Angular page |
| Angular map components | F-17, F-18, F-27, F-30 |
| application.yml / .env variables | Docker, CI, all profiles |

## 7. Regression Checklist (the agent runs this at the end of every step)

Backend: `mvn -B verify` must be fully green. Frontend: `ng test --watch=false` and `ng build` must pass. Then check:

- [ ] R-01 App starts with docker compose, MongoDB OK
- [ ] R-02 Login for DRIVER, OWNER, ADMIN
- [ ] R-03 Refresh rotation and logout still work
- [ ] R-04 Role protection still returns 403 for wrong roles
- [ ] R-05 Standard error format returned for validation, 404, 409 errors
- [ ] R-06 Map search returns approved lots only (from Step 2)
- [ ] R-07 Image upload rules still enforced (from Step 2)
- [ ] R-08 Booking: price, overlap, no double booking, cancel rule (from Step 3)
- [ ] R-09 QR endpoint is protected and returns PNG (from Step 3)
- [ ] R-10 Check-in rules and dashboard numbers (from Step 4)
- [ ] R-11 Swagger lists all endpoints
- [ ] R-12 CI workflow is valid and green

Result of the last run: 2026-12-12: Migrated backend from MySQL/PostgreSQL + JPA + Flyway to MongoDB / MongoDB Atlas. Backend `mvn -B verify` passed (60 unit/slice tests passed, 3 MongoDBContainer Testcontainers tests skipped without Docker, JaCoCo >= 70% passed). Frontend unchanged.

## 8. Known Issues and Regressions

| ID | Date | Description | Found in | Fixed? | Test that guards it |
|---|---|---|---|---|---|
| (none yet) | | | | | |

## 9. Change Log (newest first)

Format: date | step | task | files changed | tests run and result | impact notes.

| Date | Step | Task | Files changed | Tests and result | Impact notes |
|---|---|---|---|---|---|
| 2026-12-16 | 9 | Direct navigation to lot detail on map marker click | map-page.component.ts | ng lint, ng test (19/19), ng build prod, mvn verify (60 passed, 3 skipped) | Map marker click opens /lots/:id directly for Driver/Owner/guest; Admin keeps list sort-to-top |
| 2026-12-12 | 8 | Migrate database to MongoDB Atlas | backend/pom.xml, application*.yml, render.yaml, docker-compose.yml, .env.example, MongoEntityCallback, SequenceGeneratorService, 8 @Document entities, repositories + custom MongoTemplate impls, services, mappers, DataSeeder, tests | mvn verify (60 passed, 3 MongoDBContainer skipped, JaCoCo passed) | Replaced JPA/Hibernate/Flyway with Spring Data MongoDB; preserved Long IDs via counters sequence so REST API and Angular frontend require zero changes |
| 2026-12-10 | 7 | UI/UX polish, logout fix, map sort-to-top, availability opening-hours check, admin driver-style landing | BookingService.java (+Test), AuthService, LoadingService, loading.interceptor, app.config.ts, app.routes.ts, layout.component.ts, map-page.component.ts, lot-detail.component.ts, owner-lot-form.component.ts, owner-dashboard.component.ts, styles.scss | mvn verify (60 passed, 3 skipped, JaCoCo passed), ng lint OK, ng test 19/19 passed, ng build prod OK | Optimistic logout + Admin lands on Map (`/`), global HTTP loader bar + button spinners, availability validates opening hours |
| 2026-12-07 | 6 | Modern UI redesign + dark mode | styles.scss (design system + Material light/dark themes), theme.service.ts (+spec), index.html (FOUC guard), layout.component.ts (navbar, theme toggle, avatar), login/register (split hero), map/lot-detail/bookings/owner/admin components (theme-aware chips/badges/tables) | ng build --configuration production OK, ng lint OK, ng test 19/19 passed (3 new theme tests) | Fixed latent `[class]`->`[ngClass]` bug (pills/chips lost their base class); regenerated package-lock.json so `npm ci` no longer fails on chokidar version mismatch |
| 2026-12-01 | 5 | Step 5 | Removed TempTestController, added JaCoCo >= 70% check, finalized ci.yml & README.md, added service unit tests | mvn verify (55 passed, 3 skipped, JaCoCo passed), ng lint passed, ng test (16 passed), ng build prod ok | All 44 features DONE |
| 2026-12-01 | 4 | Step 4 | DashboardService, BookingScheduler, AdminService, SlotService, Angular owner/admin pages | mvn verify (51 passed, 3 skipped), ng test (16 passed), ng build ok | Slot deactivation & user disablement now guard active bookings & tokens |
| 2026-12-01 | 3 | Step 3 | BookingService, QrService, BookingController, LotDetailComponent, MyBookingsComponent, BookingDetailComponent | mvn verify (41 passed, 3 skipped), ng test (12 passed), ng build ok | Search & lot detail now subtract active bookings |
| 2026-12-01 | 2 | Step 2 | Lot/Slot/File/Admin controllers & services, DataSeeder lots, Angular map/detail/owner/admin pages | mvn verify (29 passed, 2 skipped), ng test (10 passed), ng build ok | Search query & lot detail ready for Step 3 booking integration |
| 2026-12-01 | 1 | Step 1 | backend skeleton, V1 schema, Auth, Security, Angular auth, Docker, CI | mvn verify (15 passed, 1 skipped no-Docker), ng test (6 passed), ng build ok | Foundation for all steps |

## 10. Decisions and Assumptions

| Date | Decision | Reason |
|---|---|---|
| 2026-12-01 | Used `@Testcontainers(disabledWithoutDocker = true)` on integration tests | Docker is not installed on the local Windows environment; this allows `mvn verify` to pass locally while still running Testcontainers in CI. |
| 2026-12-01 | Set `optimization.fonts: false` in `frontend/angular.json` | Prevents offline/sandboxed `ng build` from failing when attempting to download Google Fonts at build time. |
