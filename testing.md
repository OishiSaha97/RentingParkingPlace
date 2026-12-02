# ParkingSlot - Testing Guide

How to use: after Antigravity finishes a step, run the manual tests of that step, then the **Regression Smoke Test**. Tick each box. If a test fails, give the agent the test ID, what you did, what you expected and what happened (plus screenshot or console error). Do NOT start the next step until everything passes.

**Tools:** browser (Chrome) with DevTools, Swagger UI (`http://localhost:8080/swagger-ui.html`), the app (`http://localhost:4200` or the port in README), a MySQL client (DBeaver or `docker exec`), and optionally Postman.

**Start the app:** `cp .env.example .env` then `docker compose up --build`.

## Test Accounts (seed data)

| Email | Password | Role |
|---|---|---|
| admin@parking.test | Admin@123 | ADMIN |
| owner1@parking.test | Owner@123 | OWNER |
| owner2@parking.test | Owner@123 | OWNER |
| driver1@parking.test | Driver@123 | DRIVER |
| driver2@parking.test | Driver@123 | DRIVER |

Use two different browsers (or one normal and one incognito window) when a test needs two users at the same time.

---

## Regression Smoke Test (run after EVERY step)

Mark only the items that exist at that step.

- [ ] R-01 `docker compose up --build` starts all containers without errors
- [ ] R-02 Login works for DRIVER, OWNER and ADMIN and redirects to the right page
- [ ] R-03 Wrong password shows a friendly error (no stack trace)
- [ ] R-04 Refresh token flow works (stay logged in after the access token expires)
- [ ] R-05 Logout works and protected pages redirect to /login
- [ ] R-06 Map page loads, markers and list show approved lots (from Step 2)
- [ ] R-07 Lot details page opens with images (from Step 2)
- [ ] R-08 A driver can create a booking and see the QR (from Step 3)
- [ ] R-09 A driver can cancel a booking (from Step 3)
- [ ] R-10 Owner dashboard and check-in work (from Step 4)
- [ ] R-11 Swagger UI opens and the Authorize button works
- [ ] R-12 `mvn -B verify` and `ng test --watch=false` pass, CI is green

---

## Step 1 - Foundation, Auth and Security

| ID | Test steps | Expected result | Pass |
|---|---|---|---|
| S1-01 | Run `docker compose up --build` | mysql, backend, frontend all running; backend log shows Flyway migration success | [ ] |
| S1-02 | Open Swagger UI | Page opens; auth endpoints listed; Authorize button visible | [ ] |
| S1-03 | In MySQL run `SELECT * FROM flyway_schema_history;` | V1 listed with success = 1; all tables from requirements section 7 exist | [ ] |
| S1-04 | Register a new DRIVER in the UI | Success message, can log in with the new account | [ ] |
| S1-05 | Register again with the same email | Error "email already exists" (HTTP 409) shown nicely | [ ] |
| S1-06 | Register with email `abc`, password `123` | Field errors shown for email and password; request rejected with 400 and `fieldErrors` | [ ] |
| S1-07 | Log in with admin, owner1 and driver1 | Redirect: ADMIN -> /admin, OWNER -> /owner, DRIVER -> / | [ ] |
| S1-08 | Log in with a wrong password | 401, friendly message, no stack trace | [ ] |
| S1-09 | Swagger: call `GET /auth/me` without token, then with token | 401 without, 200 with user data (no password hash!) | [ ] |
| S1-10 | Swagger: with the DRIVER token call `/test/admin` and `/test/owner` | Both return 403. `/test/driver` returns 200 | [ ] |
| S1-11 | Call `POST /auth/refresh` with a valid refresh token; then call it again with the OLD refresh token | First call returns new tokens; second call returns 401 (rotation works) | [ ] |
| S1-12 | Call `POST /auth/logout`, then use that refresh token | Refresh returns 401 | [ ] |
| S1-13 | Log in as DRIVER and open `/owner` and `/admin` in the address bar | Redirected to /forbidden page | [ ] |
| S1-14 | Run `mvn -B verify` and `ng test --watch=false`; push to GitHub | All tests pass; GitHub Actions run is green | [ ] |
| S1-15 | Optional: set `JWT_ACCESS_MINUTES=1`, log in, wait 2 minutes, click around | UI silently refreshes the token; you are not logged out | [ ] |

Run the Regression Smoke Test (R-01 to R-05, R-11, R-12).

---

## Step 2 - Parking Lots, Images and Map Search

| ID | Test steps | Expected result | Pass |
|---|---|---|---|
| S2-01 | Log in as owner1, create a lot with valid data (10 slots) | Lot saved with status PENDING; 10 slots S-01..S-10 exist | [ ] |
| S2-02 | Create a lot with latitude 200, negative price, empty name | Validation errors shown on each field | [ ] |
| S2-03 | Upload a valid JPG, then a PDF, then a file larger than 5 MB | JPG shown in gallery; PDF rejected (400); big file rejected (400/413) | [ ] |
| S2-04 | Upload 6 images to one lot | The 6th is rejected with a clear message | [ ] |
| S2-05 | Try uploading a file named `../../evil.jpg` through Swagger or curl | Safe: stored with a UUID name, nothing written outside the upload folder | [ ] |
| S2-06 | Log in as owner2 and try to edit/delete owner1's lot (Swagger) | 403 or 404; data unchanged | [ ] |
| S2-07 | As a logged-out visitor open the map | The new PENDING lot is NOT visible | [ ] |
| S2-08 | Log in as admin, approve the pending lot, reject another with a reason | Approved lot appears on the map; rejected lot shows the reason to its owner | [ ] |
| S2-09 | Map: change radius between 1 km and 10 km | Number of lots and markers changes correctly | [ ] |
| S2-10 | Map: filter by max price, covered, EV, 24h, and combine them | Only lots matching all filters are shown | [ ] |
| S2-11 | Sort by distance, price, name, asc and desc | List order is correct each time | [ ] |
| S2-12 | Set page size 5 and move through pages | Correct items per page; total count matches | [ ] |
| S2-13 | Click a marker, then a list card | Popup and card highlight; lot details page opens with gallery | [ ] |
| S2-14 | Click "Use my location": allow, then block permission | Allow: map centers on you. Block: falls back to default center with a message | [ ] |
| S2-15 | `docker compose down` then `up` (no `-v`) | Lots and uploaded images are still there | [ ] |
| S2-16 | Owner deletes a lot | Lot disappears from owner list and public map (soft delete) | [ ] |

Run the Regression Smoke Test (R-01 to R-07, R-11, R-12).

---

## Step 3 - Booking and QR Code

Example lot used below: price 2.00 EUR/h, 3 slots, not 24h (08:00-20:00) unless stated.

| ID | Test steps | Expected result | Pass |
|---|---|---|---|
| S3-01 | Lot details: choose tomorrow 10:00-12:00, click check availability | Shows free slots (e.g. 3 of 3) | [ ] |
| S3-02 | Book tomorrow 10:00-12:15 as driver1 (plate `AB-123`) | Booking CONFIRMED; price 6.00 EUR (3 started hours); slot assigned; QR shown | [ ] |
| S3-03 | Try a start time in the past | 400 with clear message | [ ] |
| S3-04 | Try end before start, a 10 minute booking, and a 25 hour booking | Each rejected with a clear message | [ ] |
| S3-05 | Try a booking from 19:00 to 21:00 (after closing) on a non-24h lot | Rejected (outside opening hours) | [ ] |
| S3-06 | Book the same time window until all 3 slots are taken, then try a 4th | 409 "no free slot"; UI shows a friendly message | [ ] |
| S3-07 | Book 12:00-13:00 right after a booking that ends at 12:00 | Allowed (back-to-back) | [ ] |
| S3-08 | Two browsers: both open the same lot with 1 slot left, click Book at the same time | Exactly one succeeds, the other gets 409 | [ ] |
| S3-09 | Open the QR on the confirmation page, scan with your phone | Phone shows the booking code text; code matches the booking details | [ ] |
| S3-10 | Open the QR URL (`/bookings/{id}/qr`) in a private window without login | 401 (not public) | [ ] |
| S3-11 | My Bookings: filter by status, sort by start time, paginate | Correct results each time | [ ] |
| S3-12 | Cancel a booking that starts in more than 30 minutes | Status CANCELLED; the slot becomes bookable again | [ ] |
| S3-13 | Cancel a booking that starts in less than 30 minutes | Rejected with a clear message | [ ] |
| S3-14 | Log in as driver2 and open driver1's booking by ID | 403 or 404 | [ ] |
| S3-15 | Plate validation: empty plate, 30 characters, special characters | Validation errors | [ ] |
| S3-16 | Map page: availability numbers and marker colours after bookings | Numbers match the bookings (e.g. 2/3 free); colours follow the green/amber/red rule | [ ] |

Run the Regression Smoke Test (R-01 to R-09, R-11, R-12).

---

## Step 4 - Owner Dashboard, Check-in and Admin

| ID | Test steps | Expected result | Pass |
|---|---|---|---|
| S4-01 | Owner dashboard: compare cards with a DB query (`SELECT ... FROM bookings`) | Today, active now, revenue and occupancy match the database | [ ] |
| S4-02 | Owner bookings list: filter by lot, status and date; paginate | Only bookings of own lots; filters work | [ ] |
| S4-03 | Check in a valid booking code (within 15 min of start) | Status CHECKED_IN; success card shows driver, plate, slot | [ ] |
| S4-04 | Check in the same code again | 409 "already checked in" | [ ] |
| S4-05 | Check in a booking that starts in 3 hours | 400 "too early" | [ ] |
| S4-06 | Check in a random/invalid code | 404 "booking not found" | [ ] |
| S4-07 | Owner2 tries to check in a booking of owner1's lot | 403 or 404 | [ ] |
| S4-08 | Deactivate a slot that has a future booking | Rejected with 409; a slot without bookings can be deactivated and then is not counted in availability | [ ] |
| S4-09 | Admin: approval queue, approve and reject with reason | Works; owner sees the status/reason | [ ] |
| S4-10 | Admin: search users, filter by role, paginate | Correct results | [ ] |
| S4-11 | Admin disables driver1 while driver1 is logged in; then driver1 tries to refresh / log in | Login blocked; refresh returns 401 | [ ] |
| S4-12 | Scheduler: set the interval to 1 minute (env), wait; check old bookings | Past CONFIRMED -> EXPIRED, past CHECKED_IN -> COMPLETED | [ ] |
| S4-13 | Open another role's pages by URL for every role | Always /forbidden | [ ] |

Run the Regression Smoke Test (R-01 to R-12).

---

## Step 5 - Quality, CI/CD, Polish and Documentation

| ID | Test steps | Expected result | Pass |
|---|---|---|---|
| S5-01 | Fresh clone in a new folder: `cp .env.example .env && docker compose up --build` | Everything works with no manual changes | [ ] |
| S5-02 | `mvn -B verify` and open the JaCoCo report | All tests pass; service package coverage >= 70% | [ ] |
| S5-03 | `ng test --watch=false`, `ng lint`, `ng build --configuration production` | All pass with no errors | [ ] |
| S5-04 | Push to GitHub; then push a change with a deliberately failing test | Green run on normal push; red run on the failing one (revert afterwards) | [ ] |
| S5-05 | Browser DevTools device mode: 375 px, 768 px, 1280 px on every page | No horizontal scroll, buttons reachable, map usable | [ ] |
| S5-06 | Check loading, empty and error states (stop the backend container and reload) | Skeletons, empty-state messages and friendly error banners appear | [ ] |
| S5-07 | Swagger review: Authorize with a token, try 5 random endpoints | Every endpoint has a description, examples and error responses | [ ] |
| S5-08 | Security check: wrong role on each endpoint group; look at responses and logs | 403 where expected; no stack traces, tokens or passwords in responses or logs | [ ] |
| S5-09 | Run the full demo: register -> owner creates lot -> admin approves -> driver books -> QR -> owner checks in | Whole flow works in under 5 minutes | [ ] |
| S5-10 | Read the README on a clean machine view | Setup, accounts, architecture and test commands are correct and complete | [ ] |
| S5-11 | Test endpoints `/test/*` from Step 1 | Gone (404) | [ ] |

Run the full Regression Smoke Test (R-01 to R-12).

---

## Automated Test Checklist (what must exist in the code)

**Backend**
- [ ] AuthService: register, duplicate email, login, wrong password, disabled user, refresh rotation, reuse detection, logout
- [ ] LotService: create with slot generation, ownership, soft delete rules, status transitions
- [ ] FileStorageService: type, size, count limits, safe file names
- [ ] BookingService: price (exact hours, partial hour), duration limits, past start, opening hours, overlap, back-to-back, cancel cut-off, ownership
- [ ] BookingService concurrency (Testcontainers): two threads, one slot, only one booking
- [ ] LotRepository nearby query: radius, filters, sorting, paging
- [ ] DashboardService numbers; check-in rules; BookingScheduler transitions
- [ ] Controllers (`@WebMvcTest`): validation errors, 401, 403 per role
- [ ] Flyway migration test: schema builds from scratch and matches entities

**Frontend**
- [ ] AuthService, token interceptor (refresh queue), auth guard, role guard
- [ ] Booking price preview, filter components, lot card, QR component

## Bug Report Template (paste this to Antigravity)

```
Test ID: S3-08
What I did: ...
Expected: ...
Actual: ...
Screenshot / console error / backend log: ...
Please fix it, add an automated test that would have caught it, run all tests and the regression checklist, and update TRACKER.md.
```
