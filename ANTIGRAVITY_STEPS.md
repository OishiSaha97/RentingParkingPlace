# ParkingSlot - Antigravity Instructions (5 Steps)

How to use this file:
1. Create an empty project folder and copy `requirements.md`, `testing.md`, `TRACKER.md` and this file into the root.
2. Save the **Project Rules** below as `AGENTS.md` in the project root (you can also add them as a workspace rule in Antigravity). If unsure, paste them at the start of each step.
3. Run ONE step at a time. Ask the agent to produce an implementation plan first, read it, then let it execute.
4. When the agent finishes, run the manual tests for that step from `testing.md`. Only start the next step when all tests pass. If something fails, paste the failing test ID and the error to the agent and ask for a fix before moving on.

---

## Project Rules (save as AGENTS.md)

```
You are building the ParkingSlot project (Spring Boot + Angular + MySQL + Docker).

SOURCE OF TRUTH
- requirements.md defines WHAT to build. Do not invent features outside it.
- testing.md defines how the user will verify each step.
- TRACKER.md is the project memory. Read it BEFORE every task and update it AFTER every task.

WORKFLOW RULES
1. Work on one step at a time. Never start the next step by yourself.
2. Before coding: read requirements.md, TRACKER.md, and list the existing files/features that your change could affect (impact check).
3. Make additive changes. Do not rewrite or delete working code unless the task requires it, and say why in TRACKER.md.
4. Never edit a Flyway migration that already exists. Add a new Vn__ file.
5. Follow the layers: controller -> service -> repository. Use DTOs. No business logic in controllers.
6. Every new endpoint needs: validation, role check, Swagger annotations, unit tests, and an entry in TRACKER.md.
7. After every change run the FULL test suite (backend: mvn -B verify, frontend: ng test --watch=false). If any old test fails, fix the cause before continuing. Do not delete or weaken tests to make them pass.
8. Run the Regression Checklist in TRACKER.md at the end of every step and report the result.
9. When a step is finished: update TRACKER.md, print a short summary (what was built, files created or changed, tests run and results, how to start the app), list the manual tests from testing.md for this step, then STOP and wait for the user.
10. If requirements are unclear or conflict, ask the user instead of guessing.
11. Never commit secrets. Use environment variables and .env.example.
```

---

## STEP 1 - Foundation, Auth and Security

**Goal:** a running skeleton with Docker, database migrations, JWT auth with roles, error handling, Swagger, CI, and an Angular app with login/register.

**Prompt for Antigravity**
```
Read requirements.md, TRACKER.md and AGENTS.md. Implement STEP 1 only.

Backend
- Create the Maven project (Java 21, Spring Boot 3.3+) in /backend with the package structure from requirements.md section 10.
- Flyway: V1__init_schema.sql creating ALL tables from requirements.md section 7. Set ddl-auto=validate.
- Entities, repositories, enums for users and refresh_tokens (other entities can be created now but need no logic yet).
- Auth: register, login, refresh (rotation + reuse detection), logout, me. JWT access 15 min, refresh 7 days stored hashed. BCrypt. Roles DRIVER, OWNER, ADMIN. Disabled users cannot log in.
- SecurityConfig: stateless, JWT filter, CORS from env, @PreAuthorize enabled. Add three temporary protected test endpoints GET /api/v1/test/driver, /owner, /admin returning "ok" (mark them in TRACKER.md as TEMP, to be removed in Step 5).
- GlobalExceptionHandler with the standard error format (requirements section 8) covering validation, not found, conflict, bad request, access denied, authentication, and generic errors.
- OpenAPI config with Bearer scheme; annotate auth endpoints.
- DataSeeder (dev/docker profile, idempotent) creating the 5 seed users from requirements section 12.
- Unit tests (Mockito) for AuthService; @WebMvcTest tests for AuthController; one Testcontainers MySQL integration test that proves Flyway runs and register -> login -> refresh -> logout works.

Frontend
- Create the Angular app in /frontend (standalone components, lazy routes, Angular Material, custom theme from requirements section 9).
- core: AuthService, TokenStorage, auth interceptor with refresh queue, auth guard, role guard, models, layout (toolbar with role-based menu).
- features/auth: login and register pages with reactive forms and inline validation. Pages /forbidden and /not-found.
- After login redirect by role: DRIVER -> /, OWNER -> /owner, ADMIN -> /admin (placeholder pages are fine).
- Jasmine tests for AuthService, interceptor, guards.

DevOps
- Dockerfiles, docker-compose.yml (mysql with healthcheck, backend, frontend with nginx proxy for /api), .env.example.
- .github/workflows/ci.yml: backend verify, frontend test and build, on push and pull_request.
- README.md with run instructions and test accounts.

Finish: update TRACKER.md (features F-01 to F-10), run full tests, run the Regression Checklist, then STOP. Tell me to run manual tests S1-01 to S1-15 from testing.md.
```

---

## STEP 2 - Parking Lots, Images and Map Search

**Goal:** owners create lots with images, admin approves them, and the public map search works with filters, sorting and pagination.

**Prompt for Antigravity**
```
Read requirements.md, TRACKER.md and AGENTS.md. Step 1 is done and tested. Implement STEP 2 only. Do an impact check first and do not break Step 1 features.

Backend
- Owner lot endpoints: create, list (own, filter by status, paginated), update, soft delete. Auto-generate slots on create (FR-LOT-02). Ownership checks: an owner can never read or change another owner's lot.
- Slot endpoints: list, add slot, patch type/active.
- Image upload: multipart, JPG/PNG/WEBP, max 5 MB, max 5 per lot, UUID file names, safe path handling (no path traversal), stored in UPLOAD_DIR (docker volume), GET /files/{filename}, delete image.
- Admin endpoints: list lots by status, approve, reject with reason.
- Public search GET /lots with lat, lng, radiusKm, q, minPrice, maxPrice, covered, evCharging, open24h, sort, dir, page, size. Return distanceKm and availableSlotsNow (for now, availableSlotsNow = active slots; bookings come in Step 3 but write the query so it can subtract bookings later). GET /lots/{id}.
- New Flyway migration only if the schema needs a change.
- Tests: service unit tests, controller slice tests, Testcontainers test for the nearby search query (distance, radius, filters, sorting, paging) and for file validation.
- Swagger for every new endpoint.

Frontend
- features/map: Leaflet map (OpenStreetMap tiles), markers coloured by availability, lot list panel, filter panel (radius, price, covered, EV, 24h), sort, pagination, "Use my location" with graceful fallback to the default center when permission is denied. Clicking a marker or card highlights it and opens the lot.
- features/lots: lot detail page with image gallery, info, badges, small map. (Booking card is a disabled placeholder for now.)
- features/owner: lot list, lot form (create/edit) with image upload and preview, slot manager.
- features/admin: lot approval queue with approve/reject dialog.
- Responsive layout as in requirements section 9.

Finish: update TRACKER.md (features F-11 to F-20), run all tests and the Regression Checklist, then STOP. Tell me to run manual tests S2-01 to S2-16.
```

---

## STEP 3 - Booking and QR Code

**Goal:** drivers can check availability, book a slot, see a QR code, list and cancel bookings. No double booking.

**Prompt for Antigravity**
```
Read requirements.md, TRACKER.md and AGENTS.md. Steps 1 and 2 are done and tested. Implement STEP 3 only. Do an impact check first: the search results (availableSlotsNow) and the lot detail page will change, so protect them with tests.

Backend
- BookingService.createBooking implementing BR-01 to BR-07: validation of duration, future start, opening hours in the lot timezone, price calculation, slot auto-assignment, overlap check, lot row pessimistic lock inside the transaction, unique bookingCode.
- GET /lots/{id}/availability and update availableSlotsNow in search to subtract overlapping CONFIRMED/CHECKED_IN bookings.
- Driver endpoints: create, my bookings (status/from/to filters, sort, pagination), details (own only), cancel (cut-off rule), QR PNG via ZXing (own only).
- Configurable cancel cut-off in application.yml.
- Tests: unit tests for price, overlap, cut-off and ownership; slice tests; Testcontainers integration test including a concurrency test where two threads try to book the last slot and only one succeeds; test that back-to-back bookings are allowed.
- Swagger for every new endpoint.

Frontend
- Booking card on the lot detail page: date, start, end, vehicle plate, live price preview, availability check, Book now (requires login, redirect to /login and back).
- Booking confirmation page with QR (load the PNG as a blob through the authenticated HttpClient), booking details, Cancel (confirm dialog), Get directions.
- /bookings list with status filter, sorting, pagination, status chips, empty state.
- Map markers and list now show real availability.

Finish: update TRACKER.md (features F-21 to F-30), run all tests and the Regression Checklist, then STOP. Tell me to run manual tests S3-01 to S3-16.
```

---

## STEP 4 - Owner Dashboard, Check-in and Admin

**Goal:** owners see stats and bookings and check drivers in; admin manages users; background job closes old bookings.

**Prompt for Antigravity**
```
Read requirements.md, TRACKER.md and AGENTS.md. Steps 1 to 3 are done and tested. Implement STEP 4 only. Do an impact check first and protect the booking flow with tests.

Backend
- GET /owner/dashboard (FR-OWNER-01), GET /owner/bookings (filters + pagination), POST /owner/bookings/check-in (rules in FR-OWNER-03, only for own lots, clear error messages for invalid, already used, too early, not own).
- Slot management rules: a slot that has future active bookings cannot be deactivated (409). Inactive slots are excluded from availability and capacity.
- Admin: users list (search by email/name, role filter, pagination), enable/disable user. A disabled user's existing refresh tokens must stop working.
- BookingScheduler every 5 minutes (interval configurable so it can be tested): CONFIRMED with end time passed -> EXPIRED, CHECKED_IN with end time passed -> COMPLETED.
- Tests for dashboard maths, check-in rules, scheduler transitions, disabled-user behaviour.
- Swagger for every new endpoint.

Frontend
- /owner dashboard with 4 stat cards and an upcoming bookings table.
- /owner/bookings with filters and pagination.
- /owner/check-in page: input for booking code, result card (driver, plate, slot, time) and clear success/error messages.
- /admin/users page with search, role filter, enable/disable toggle with confirmation.
- Role-based navigation menus finalised.

Finish: update TRACKER.md (features F-31 to F-38), run all tests and the Regression Checklist, then STOP. Tell me to run manual tests S4-01 to S4-13.
```

---

## STEP 5 - Quality, CI/CD, Polish and Documentation

**Goal:** make it production-quality and portfolio-ready. No new features.

**Prompt for Antigravity**
```
Read requirements.md, TRACKER.md and AGENTS.md. Steps 1 to 4 are done and tested. Implement STEP 5 only. Do NOT add new features.

Tasks
1. Remove the TEMP test endpoints from Step 1 and any dead code, unused imports, TODO comments and debug logs.
2. Review error handling: every endpoint returns the standard error format, no stack traces, no sensitive data in logs or responses.
3. Security review against requirements NFR-05 (CORS, file upload path traversal test, role checks on every endpoint). Add missing tests.
4. Add JaCoCo to the backend build. Reach >= 70% coverage in the service package; add tests where coverage is low. Keep Testcontainers tests.
5. Complete the Angular tests for services, guards, interceptors and key components. Run lint and fix warnings.
6. UI polish: loading skeletons, empty states, error states, responsive check at 375 px, tablet and desktop, accessible labels, consistent spacing and colours.
7. Finalise Swagger: every endpoint has summary, descriptions, examples and error responses.
8. CI: finalise .github/workflows/ci.yml (dependency caching, JaCoCo report as artifact, Docker image build job). Add a CI status badge to README.
9. Docker: make sure `cp .env.example .env && docker compose up --build` works on a fresh clone. Add healthchecks and restart policies.
10. README.md: project description, features, screenshots placeholders, architecture diagram (Mermaid), tech stack, how to run, how to run tests, API overview, seed accounts, folder structure.
11. Run the complete Regression Checklist and the full end-to-end demo flow (register -> owner creates lot -> admin approves -> driver books -> QR -> owner checks in).

Finish: update TRACKER.md (features F-39 to F-44 and final state), then STOP. Tell me to run manual tests S5-01 to S5-11.
```

---

## Prompt for adding a NEW feature later (after Step 5)

```
Read TRACKER.md and requirements.md. I want to add: <feature>.
1. First write an impact analysis: which existing features, endpoints, tables, tests and screens could be affected (use the Feature Registry and Impact Map in TRACKER.md).
2. Add the requirement to requirements.md and a new row in TRACKER.md with status IN_PROGRESS.
3. Implement with additive changes and a new Flyway migration if needed.
4. Add tests for the new feature AND run the full suite plus the Regression Checklist.
5. Update TRACKER.md and testing.md (new manual test cases). Then stop and wait.
```
