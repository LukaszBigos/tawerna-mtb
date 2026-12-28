# TawernaMTB (tawernamtb.pl) 🚵‍♂️🌲

A digital guide to bike parks and enduro trails, with an interactive location map and a public showcase of the founder's bikes. User accounts, community reviews, media galleries, and trip planning are planned.

---

## 🛠 Tech Stack

- **Backend:** Kotlin + Spring Boot + PostgreSQL
- **Frontend:** Angular (Signals, Leaflet.js / OpenStreetMap)

---

## 🚀 Roadmap

### ⏹ PHASE 1: Public MVP (In Progress)

- **Trail Database:** Comprehensive info on locations (`BIKE_PARK` / `MOUNTAIN_TRAIL`), geo-coordinates, and difficulty levels.
- **Media & Links:** Location and trail links, images, and YouTube URLs. Photo galleries and embedded POV videos are not implemented yet.
- **Interactive Dashboard:** Two-panel layout with dynamic filtering (Angular Signals) and an OpenStreetMap pinboard (Leaflet).
- **Public Garage:** A public showcase of the founder's bikes and specs.
- **Content management:** The current add forms create locations and trails directly; access control and moderation are part of Phase 2.

### 🔐 PHASE 2: Accounts, Authorization & Moderation

Implementation stages, in dependency order:

1. **Define access boundaries:** Keep location, trail, and public garage reads available to guests. Require authorization for all write operations. New accounts receive `ROLE_USER`; administrator accounts are provisioned out of band, never through public registration.
2. **Add account lifecycle:** Implement email-and-password registration and login, email verification, password hashing, and password reset. Use JWT-based authentication with secure, `HttpOnly`, `SameSite` cookies; protect cookie-authenticated requests against CSRF.
3. **Enforce authorization in the API:** Add `ROLE_USER` and `ROLE_ADMIN` checks on the server. Users may manage only their own data; administrators may manage shared catalog content and moderation. Cover public, authenticated, forbidden, and owner-only cases with API tests.
4. **Add moderated location submissions:** Let signed-in users submit locations and trails as pending. Only administrators can approve, publish, reject, or edit submissions. Guests see published catalog entries only.
5. **Add user-owned bike garages:** Allow users to manage their own bikes, separate from the founder's public garage. Keep owner-only data private by default and verify ownership on every API operation.

#### Initial API access matrix

The current API has no configured authentication or authorization. Until Spring Security is added, all endpoints below are publicly accessible.

| Endpoint | Current access | Intended access for the initial security step |
|---|---|---|
| `GET /api/v1/locations` | Public | Public |
| `POST /api/v1/locations` | Public | `ROLE_ADMIN` |
| `POST /api/v1/locations/{locationId}/trails` | Public | `ROLE_ADMIN` |
| `GET /api/v1/bikes` | Public | Public |
| `POST /api/v1/bikes` | Public | `ROLE_ADMIN` |
| `DELETE /api/v1/bikes/{id}` | Public | `ROLE_ADMIN` |

This initial policy protects every write operation with `ROLE_ADMIN`. User-submitted locations and trails with a moderation workflow are a later Phase 2 change, not part of this first security step.

### 🤝 PHASE 3: Community Features

- **Reviews & Ratings:** Signed-in users can review locations and rate them from 1 to 5 stars. Users manage their own reviews; administrators can moderate community content.
- **"Ridden on..."**: Let a user associate a review or ride with a bike from their own garage. This depends on Phase 2's user-owned garages and ownership checks.

### 🚗 PHASE 4: Community & Logistics

- **Bike Carpooling:** A trip planner to share rides, specifying available seats in the car and slots on the bike rack.
- **Live Trail Alerts:** Quick crowd-sourced reports on trail conditions (e.g., fallen trees) that auto-expire after 48 hours.
- **Bike Passport:** Check-in at locations, track riding stats, and earn community ranks.

---

## ⚡ Quick Start

### Backend

1. Set the required `API_ADMIN_PASSWORD` environment variable; `API_ADMIN_USERNAME` is optional and defaults to `admin`. Keep these credentials out of the repository.
2. Configure your PostgreSQL database credentials.
3. Run the application via your IDE or `./gradlew bootRun`.
4. To load or reset the local sample locations and trails, run `bash apps/tawerna-mtb-api/scripts/seed-dev-data.sh` after the API has started. This command replaces the locations and trails in the configured development database; it is no longer run automatically on every API startup.

Location and bike reads remain public. The frontend has a temporary administrator sign-in that checks credentials through `GET /api/v1/auth/admin-check`. After sign-in, credentials stay in browser memory until logout or tab close. Location and trail writes send HTTP Basic credentials and a CSRF token; the browser gets the token from `GET /api/v1/csrf`, keeps the returned session cookie, then sends the token in the `X-CSRF-TOKEN` header. This temporary setup is for local development; do not use it over an unencrypted network.

### Frontend

1. Navigate to the frontend directory: `cd apps/tawerna-mtb-ui`
2. Install dependencies: `pnpm install`
3. Start the dev server: `pnpm start` (available at `http://localhost:4200`)
