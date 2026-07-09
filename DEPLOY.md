# Deploying for free (Render + Neon)

This app deploys as a **single service**. The `Dockerfile` builds the React SPA, bakes it
into the Spring Boot jar, and Spring serves both the UI (`/`) and the API (`/api/**`) from
one origin.

- The app runs on a [Render](https://render.com) free Web Service (Docker).
- The database is [Neon](https://neon.tech) free serverless Postgres. It stores the
  "Recently viewed" history. The rest is in-memory cache.

Both are free. Expect a **cold start** (~30-60 s) when the app wakes after ~15 min idle.
That is normal for Render's free tier.

---

## 1. Create the database (Neon)

1. Sign up at neon.tech and create a project (any region near you).
2. On the dashboard, open **Connection Details** and copy the connection string. It looks like:
   ```
   postgresql://USER:PASSWORD@ep-xxxx.us-east-2.aws.neon.tech/neondb?sslmode=require
   ```
3. You'll split this into three values for Render below. The JDBC URL is the same string
   with a `jdbc:` prefix and the credentials removed:
   ```
   jdbc:postgresql://ep-xxxx.us-east-2.aws.neon.tech/neondb?sslmode=require
   ```

Under the `prod` profile, Flyway creates the `character_lookup` table automatically on first
boot (`V1__init.sql`). Locally (default profile) the app runs on in-memory H2 and Hibernate
builds the schema, so no database setup is needed to run it on your machine.

## 2. Deploy the app (Render)

1. Push this repo to GitHub (Render deploys from a repo).
2. In Render: **New → Web Service** → connect the repo.
3. Settings:
   - **Runtime:** Docker
   - **Dockerfile Path:** `./Dockerfile`
   - **Docker Build Context Directory:** `.` (repo root, the build needs both `frontend/`
     and `backend/`)
   - **Instance Type:** Free
4. Add **Environment Variables** (Render → Environment):

   | Key | Value |
   |---|---|
   | `SPRING_PROFILES_ACTIVE` | `prod` |
   | `BLIZZARD_CLIENT_ID` | your Battle.net client id |
   | `BLIZZARD_CLIENT_SECRET` | your Battle.net client secret |
   | `SPRING_DATASOURCE_URL` | `jdbc:postgresql://ep-xxxx...neon.tech/neondb?sslmode=require` |
   | `SPRING_DATASOURCE_USERNAME` | Neon user |
   | `SPRING_DATASOURCE_PASSWORD` | Neon password |

   `SPRING_PROFILES_ACTIVE=prod` is what switches the app off the in-memory H2 default and
   onto Neon Postgres with Flyway. Without it, Render would boot on throwaway H2 and lose the
   history on every restart. `PORT` is set for you by Render.
5. **Create Web Service.** First build takes a few minutes (Maven + npm). When it's live,
   open the Render URL. The page should load and Search should work.

## 3. Restrict the Battle.net app (optional but recommended)

In the [Battle.net developer portal](https://develop.battle.net), the Client Credentials
grant doesn't use redirect URLs, so there's nothing to whitelist. Just keep the secret in
Render's env vars and never commit it.

---

## Notes & limits

- Free Render services sleep after ~15 min idle, so expect cold starts. The first request
  after that waits for the JVM to boot. To keep it warm you'd need a paid instance or an
  external pinger (against Render's free-tier terms if abused, fine for occasional use).
- The free instance has 512 MB of memory. The Dockerfile caps the heap at 75% of that.
- Neon's free tier gives ~0.5 GB storage and autosuspends on idle, plenty for a lookup log.
- If your Battle.net secret has ever been shared or committed, regenerate it in the
  Battle.net portal and update the Render env var.

## Local box (Tailscale Funnel)

The app also runs on a home Linux box exposed through Tailscale Funnel at
`https://rdenmark.savannah-luma.ts.net`. There it listens on port 8081 with
`APP_BASE_PATH=/wow` so it serves under a subpath behind the funnel proxy. The health
endpoint's CORS list in `HealthController` includes that origin so the warm-up pinger
can poll either deployment.

The box copy runs on the default (H2) profile, so it uses in-memory storage and never
touches Neon. Only add `SPRING_PROFILES_ACTIVE=prod` and the `SPRING_DATASOURCE_*` vars
there if you actually want the box to share the Neon database. Its "recently viewed"
history is in-memory and resets whenever the box restarts.

## Updating

Push to the deployed branch → Render rebuilds and redeploys automatically.
