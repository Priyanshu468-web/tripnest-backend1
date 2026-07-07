# TripNest — Module 1: User Authentication & Role-Based Access

Spring Boot backend covering: JWT authentication, roles (TRAVELER / GROUP_ADMIN / ADMIN),
password reset, and profile management. OAuth2 (Google) dependency is wired in — see the
note at the bottom for finishing it once you have Google credentials.

## 1. Prerequisites

Install these once:

- **JDK 17** — check with `java -version`
- **Maven** (or use the included `mvnw` wrapper if you add one — this project assumes Maven is installed)
- **PostgreSQL** (or MySQL for local dev, per the project doc) — running locally with a database created
- **VS Code**

## 2. VS Code setup

1. Open VS Code → Extensions (`Ctrl+Shift+X`) → install:
   - **Extension Pack for Java** (Microsoft)
   - **Spring Boot Extension Pack** (VMware) — this bundles Spring Boot Dashboard, Spring Initializr support, and Spring Boot Tools
   - **Lombok Annotations Support for VS Code** — required, since the entities/DTOs use `@Data`, `@Builder` etc.
2. `File → Open Folder` → select the `tripnest-backend` folder (the one containing `pom.xml`).
3. VS Code will detect the Maven project and start downloading dependencies automatically
   (watch the bottom-right notification / the "Java Projects" panel). This can take a minute
   on first open.
4. Create your database before running the app:
   ```sql
   CREATE DATABASE tripnest_db;
   ```
5. Open `src/main/resources/application.properties` and update:
   - `spring.datasource.username` / `spring.datasource.password` to match your local Postgres
   - `jwt.secret` — replace with your own random base64 string before you ever deploy this
     (you can generate one with `openssl rand -base64 32`)

## 3. Running it

**Option A — Spring Boot Dashboard (left sidebar in VS Code)**
Find `tripnest-backend` in the dashboard → click the ▶ run icon.

**Option B — Terminal**
```bash
mvn spring-boot:run
```

**Option C — Run/Debug from the editor**
Open `TripnestBackendApplication.java` → click "Run" above the `main` method
(appears automatically once the Java extension indexes the project).

If it starts correctly you'll see Tomcat log lines ending with something like:
`Tomcat started on port(s): 8080 (http)`

Hibernate will auto-create the `users` table on first run (`ddl-auto=update`).

## 4. Testing the endpoints

Use the VS Code **Thunder Client** or **REST Client** extension, or Postman, or curl:

**Register**
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Priyanshu Piyush","email":"priyanshu@test.com","password":"test123","role":"TRAVELER"}'
```
Returns a JWT token in the response.

**Login**
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"priyanshu@test.com","password":"test123"}'
```

**Get profile (authenticated)**
```bash
curl http://localhost:8080/api/users/me \
  -H "Authorization: Bearer <paste-token-here>"
```

**Update profile**
```bash
curl -X PUT http://localhost:8080/api/users/me \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"bio":"CS student, loves the mountains","favoriteDestination":"Spiti Valley"}'
```

**Change password**
```bash
curl -X PUT http://localhost:8080/api/users/me/password \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"oldPassword":"test123","newPassword":"newpass456"}'
```

**Forgot / reset password**
```bash
curl -X POST http://localhost:8080/api/auth/forgot-password -H "Content-Type: application/json" -d '{"email":"priyanshu@test.com"}'
# returns a resetToken (stands in for an emailed link until the Notification module sends real emails)

curl -X POST http://localhost:8080/api/auth/reset-password -H "Content-Type: application/json" \
  -d '{"token":"<resetToken-from-above>","newPassword":"brandnewpass"}'
```

## 5. How the pieces fit together

- `entity/User.java`, `entity/Role.java` — the user table and the three roles from the project doc
- `security/JwtService.java` — signs and verifies tokens
- `security/JwtAuthFilter.java` — reads the `Authorization: Bearer <token>` header on every request
- `security/CustomUserDetailsService.java` — loads a user by email for Spring Security
- `config/SecurityConfig.java` — the rulebook: which routes are public (`/api/auth/**`), which
  need `ADMIN`, which need `GROUP_ADMIN`/`ADMIN`, and everything else needs to just be logged in
- `service/AuthService.java` — register / login / forgot-password / reset-password logic
- `controller/AuthController.java` — `/api/auth/*` routes
- `controller/ProfileController.java` — `/api/users/me*` routes (profile management)

## 6. Module 2 — Trip Management System

Adds trip CRUD and trip sharing on top of Module 1's auth. Every endpoint reads the
logged-in user from the JWT (`Authentication auth` → `auth.getName()` is the email),
so there's no separate login step to test this — just reuse the token from Module 1.

**Files added:**
- `entity/Trip.java`, `entity/TripStatus.java` — the trip table + its status enum
- `repository/TripRepository.java` — includes a query for "trips I own or I've been added to"
- `dto/CreateTripRequest.java`, `UpdateTripRequest.java`, `ShareTripRequest.java`, `TripResponse.java`, `UserSummary.java`
- `service/TripService.java` — ownership rules live here: only the **owner** can edit/delete/share
  a trip; the owner **or any collaborator** can view it
- `controller/TripController.java` — `/api/trips/*` routes

**Endpoints** (all require `Authorization: Bearer <token>`):

```bash
# Create a trip
curl -X POST http://localhost:8080/api/trips \
  -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  -d '{"title":"Spiti Valley Loop","destination":"Himachal Pradesh","startDate":"2026-10-14","endDate":"2026-10-19","travelers":6,"budget":30000}'

# List every trip you own or are on
curl http://localhost:8080/api/trips -H "Authorization: Bearer <token>"

# Get one trip
curl http://localhost:8080/api/trips/1 -H "Authorization: Bearer <token>"

# Update a trip (owner only) - send only the fields you want to change
curl -X PUT http://localhost:8080/api/trips/1 \
  -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  -d '{"status":"CONFIRMED","budget":35000}'

# Delete a trip (owner only)
curl -X DELETE http://localhost:8080/api/trips/1 -H "Authorization: Bearer <token>"

# Share a trip with another registered TripNest user by email (owner only)
curl -X POST http://localhost:8080/api/trips/1/share \
  -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  -d '{"email":"friend@test.com"}'

# Remove a collaborator (owner only) - collaboratorUserId is their user id, from the trip response
curl -X DELETE http://localhost:8080/api/trips/1/collaborators/2 -H "Authorization: Bearer <token>"
```

**Access rules enforced in `TripService`:**
- Only the owner can update, delete, or share a trip (`getOwnedTrip`)
- Owner + collaborators can view a trip (`getTripVisibleToUser`)
- Sharing requires the invited person to already have a TripNest account (matches "trip sharing"
  in the project doc; group invites without an account come later in the Notification module)

No new dependencies or `SecurityConfig` changes needed. `/api/trips/**` already falls under
`anyRequest().authenticated()` in Module 1's config, so it's protected automatically.

## 7. Module 3 — Itinerary Planning System

Day-wise activities attached to a trip. Unlike Module 2's trip edits (owner-only), itinerary
editing is open to the **owner and every collaborator** — this is the "plan together" piece:
anyone on the trip can add, edit, or remove activities.

**Files added:**
- `entity/Activity.java`, `entity/ActivityType.java` — one activity = one row: day number, time,
  name, type (sightseeing / transportation / accommodation / dining / adventure / shopping),
  location, notes, and an optional reminder ("notify me 30 minutes before")
- `repository/ActivityRepository.java`
- `dto/CreateActivityRequest.java`, `UpdateActivityRequest.java`, `ActivityResponse.java`, `DayItinerary.java`
- `service/ItineraryService.java` — reuses `TripService.getTripVisibleToUser()` for access control,
  and checks the day number against the trip's actual date range if both dates are set
- `controller/ItineraryController.java` — nested under `/api/trips/{tripId}/itinerary/*`

**Note:** `TripService.getTripVisibleToUser()` was changed from `private` to `public` so this
module (and the upcoming budget/group modules) can reuse the same "owner or collaborator" check
instead of duplicating it.

**Endpoints** (all require `Authorization: Bearer <token>`, and the trip must already exist):

```bash
# Add an activity to day 1 of trip 1
curl -X POST http://localhost:8080/api/trips/1/itinerary \
  -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  -d '{"dayNumber":1,"time":"06:30","name":"Shimla to Chitkul drive","type":"TRANSPORTATION","location":"Chitkul","reminderMinutesBefore":30}'

# Get the full itinerary, grouped by day
curl http://localhost:8080/api/trips/1/itinerary -H "Authorization: Bearer <token>"

# Get just day 2
curl http://localhost:8080/api/trips/1/itinerary/day/2 -H "Authorization: Bearer <token>"

# Update an activity (send only what changed)
curl -X PUT http://localhost:8080/api/trips/1/itinerary/5 \
  -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  -d '{"time":"07:00","notes":"Leave earlier to beat traffic"}'

# Delete an activity
curl -X DELETE http://localhost:8080/api/trips/1/itinerary/5 -H "Authorization: Bearer <token>"
```

No new dependencies. Hibernate will create the `activities` table automatically on next run.

## 8. Finishing Google OAuth2 login (optional, for later)

The `spring-boot-starter-oauth2-client` dependency is already in `pom.xml`. To finish it:
1. Create OAuth credentials at https://console.cloud.google.com/apis/credentials
2. Add authorized redirect URI: `http://localhost:8080/login/oauth2/code/google`
3. Uncomment and fill in the `spring.security.oauth2.client.registration.google.*` lines
   in `application.properties`
4. Add an `OAuth2SuccessHandler` that looks up or creates a `User` from the Google profile
   and issues a JWT the same way `AuthService.buildAuthResponse()` does — happy to write
   that piece with you once you've got your Google credentials.
