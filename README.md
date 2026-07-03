# wow-explorer

[![Backend CI](https://github.com/rwdenmark/wow-explorer/actions/workflows/backend-ci.yml/badge.svg)](https://github.com/rwdenmark/wow-explorer/actions/workflows/backend-ci.yml)
[![Frontend CI](https://github.com/rwdenmark/wow-explorer/actions/workflows/frontend-ci.yml/badge.svg)](https://github.com/rwdenmark/wow-explorer/actions/workflows/frontend-ci.yml)

Local WoW character explorer. The Spring Boot backend pulls from the Battle.net (Blizzard) API and Raider.IO. The React frontend renders a single page with a name input, a US realm dropdown, and a character summary card with the official character render.

## Stack

- Backend: Java 21, Spring Boot 3.5, Maven, Spring Data JPA, Flyway, Caffeine cache
- Database: Postgres 16 (via docker-compose)
- Frontend: Vite + React 18 + TypeScript + Tailwind
- External APIs: Battle.net (OAuth Client Credentials), Raider.IO (no auth)

## Layout

```
wow-explorer/
├── docker-compose.yml         Postgres only
├── .env                       Local credentials (gitignored)
├── .env.example               Template
├── backend/                   Spring Boot
└── frontend/                  Vite + React + TS
```

## IDE setup (IntelliJ)

The Maven project lives in `backend/`, not at the repo root. If you open the **root**
`wow-explorer/` folder, IntelliJ creates a bare generic module and never imports
`backend/pom.xml`, so no dependencies are on the classpath, symbols don't resolve, and the
editor shows methods/classes/variables in plain white (only keywords/strings get colored).
You may also see a "Cannot load N facets" error.

Fix it one of two ways:

- Monorepo, keeps `frontend/` visible. Right-click `backend/pom.xml` in the Project tree
  → **Add as Maven Project**.
- Backend only. Open IntelliJ directly on `backend/pom.xml` → **Open as Project**.

Verify under **Project Structure → Modules**. You should see `wow-explorer-backend` with
libraries attached, not an empty module.

## Prereqs

- Docker Desktop
- JDK 21 (use `java -version` to confirm)
- Maven 3.9+ (or use IntelliJ's bundled one)
- Node 20+

## Run it

First time only, copy `.env.example` to `.env` and fill in your Battle.net Client ID + Secret.

The backend starts Postgres for you. On startup it runs `docker compose up`, waits for the
healthcheck, loads `.env`, and connects, via Spring Boot's docker-compose support
(`spring-boot-docker-compose`) plus `spring.config.import` of the repo-root `.env`. So you
do **not** need a separate `docker compose up -d` or to export `.env` by hand.

**One command (Windows):**

```powershell
.\start.ps1
```

Brings up Postgres, the backend (`mvn spring-boot:run`), and the frontend, each in its own
window. Flags are `-SkipFrontend` and `-SkipBackend`.

**Or run the pieces yourself:**

```bash
# Backend, from your IDE (run WowExplorerApplication) or the CLI.
# Postgres + .env are handled automatically. Docker Desktop must be running.
cd backend
mvn spring-boot:run

# Frontend (separate terminal)
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The page auto-loads Zeuh / Proudmoore on first visit, so it is
never blank. Search for any other character from there.

> Postgres is left running when the backend stops (`lifecycle-management: start-only`). Stop it
> with `docker compose down`. To opt out of the auto-start, set `spring.docker.compose.enabled: false`.
> The compose file binds Postgres to 127.0.0.1 only, so nothing off this machine can reach it.

## How auth works

The backend exchanges your Client ID + Secret for a Battle.net OAuth access token (Client Credentials grant), caches it until ~60 seconds before expiry, and attaches it as a Bearer token on every API call. The token never reaches the frontend. If Blizzard rejects a token with a 401 before its advertised expiry, the backend drops the cached token, fetches a fresh one, and retries the request once. To rotate, change the values in `.env` and restart the backend.

## What the page shows

- Item Level (equipped)
- Raid Progress (Raider.IO summary for the current tier, the newest raid the character has actually killed a boss in, e.g. `8/8 H`)
- Raider IO (current-season Mythic+ overall score)
- Achievements (total points)
- Maxed Reputations
- Total Mounts
- Total Pets
- Total Toys
- Official Blizzard render image (the high-res `main-raw` asset), with race, class, and faction labels on the render card

If Raider.IO has no profile for the character (common for low-played characters), the page falls back to Blizzard-only data and shows `—` for the two Raider.IO fields.

If the realm list fails to load, the dropdown is replaced by an error state with a Retry button. The rest of the page keeps working.

## API endpoints

- `GET /api/realms` returns the sorted list of US realms (`{slug, name}`). Cached 24 h.
- `GET /api/characters/{realmSlug}/{name}` returns `CharacterSummary` JSON. Cached 5 min per character.
- `GET /api/characters/recent` returns the most recently viewed characters.
- `DELETE /api/characters/recent/{realmSlug}/{name}` removes one entry from that list.
- `GET /api/health` is a liveness probe that also warms the database in the background.

Lookup and delete inputs are validated first. A blank or over-100-character realm or name gets a 400 before any Blizzard quota is spent.

The page keeps a recently-viewed list backed by Postgres. Every successful search updates it, cached lookups included.

## Cache + rate limit notes

Blizzard allows 100 req/sec and 36 000 req/hour per Client ID. Caffeine fronts every call so repeated lookups stay free. Idempotent GETs to Blizzard and Raider.IO retry exactly once on connect-level failures (timeouts, dropped connections), never on HTTP error statuses. A 429 from Blizzard or Raider.IO surfaces to the client as a 502 with a try-again message.

Render-bounds analysis (the pixel scan that sizes the character in its frame) caches successful results per render URL for a day and skips any image over 5 MB.

## Tests

```bash
cd backend
mvn test

cd ../frontend
npm test
```

`CharacterServiceTest` mocks `BlizzardClient` and `RaiderIoClient` and asserts the summary is assembled correctly, including the current-tier raid pick and the Raider.IO-missing fallback. Other backend suites pin the recent-list recording on cache hits, the connect retry and 401 token refresh, the 429-to-502 mapping, the render-bounds scan with its 5 MB guard, and the Flyway migration. Frontend tests run on Vitest with Testing Library (jsdom) and cover the default auto-load, the error banner, the realm error state with retry, and the api layer's URL building and error shaping. Both run in CI.

## Deploying

See [DEPLOY.md](DEPLOY.md) for the Render + Neon free-tier setup.
