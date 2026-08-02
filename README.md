# Fantasy Football Draft Helper

A Kotlin + Spring Boot backend that ingests NFL player data, monitors live fantasy drafts via the Sleeper API, and surfaces ranked draft suggestions in real time.

---

## Tech Stack

| Concern | Choice |
|---|---|
| Language | Kotlin |
| Framework | Spring Boot 3.x |
| Build tool | Gradle (Kotlin DSL) |
| Database | PostgreSQL |
| Migrations | Flyway |
| ORM | Spring Data JPA + Hibernate |
| Real-time | Spring WebSocket (STOMP) |
| Scheduling | Spring `@Scheduled` |
| Testing | JUnit 5 + Testcontainers + Mockito-Kotlin |

---

## Getting Started

### Prerequisites

- JDK 17+
- Docker (for local PostgreSQL)

### Run locally

```bash
# Start PostgreSQL
docker run -d \
  --name fantasy-postgres \
  -e POSTGRES_DB=fantasy_helper \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 \
  postgres:16

# Run the app (Flyway migrations run automatically)
./gradlew bootRun
```

The app starts on `http://localhost:8080`.

Override DB connection via environment variables:

```bash
DB_URL=jdbc:postgresql://host:5432/fantasy_helper
DB_USERNAME=postgres
DB_PASSWORD=postgres
```

### Run tests

```bash
./gradlew test
```

### Frontend (Draft Room UI)

A Vite + React + TypeScript SPA in `frontend/` provides a basic live draft assistant: top-pick
recommendations, a filterable/searchable big board of available players, your roster by slot, and
a live pick feed — updated in real time over the `/ws` STOMP endpoint.

```bash
cd frontend
npm install
cp .env.example .env   # points VITE_API_BASE_URL at the backend, defaults to localhost:8080
npm run dev
```

The UI starts on `http://localhost:5173` and expects the backend running on `http://localhost:8080`
(CORS is preconfigured for this origin via `CORS_ALLOWED_ORIGINS`, see `application.yml`).

### Full stack via Docker Compose

```bash
cp .env.example .env   # set a real POSTGRES_PASSWORD
docker compose up -d --build
```

Starts Postgres, the backend, and an nginx-served frontend (reverse-proxying `/api` and `/ws` to
the backend) — reachable at `http://localhost`. See [DEPLOY.md](DEPLOY.md) for running this on a
Proxmox LXC/VM.

Tests spin up a real PostgreSQL container via Testcontainers — no manual setup needed.

---

## Docker

A `Dockerfile` is included. Build and run:

```bash
docker build -t fantasy-draft-helper .
docker run -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/fantasy_helper \
  fantasy-draft-helper
```

---

## API Reference

All endpoints are prefixed with `/api/v1`.

### Players

| Method | Path | Description |
|---|---|---|
| `GET` | `/players` | List players (query params: `position`, `team`, pagination) |
| `GET` | `/players/{id}` | Get player by ID |
| `POST` | `/players/sync` | Trigger a manual sync from the Sleeper API |

### Leagues

| Method | Path | Description |
|---|---|---|
| `POST` | `/leagues/sync` | Import leagues from Sleeper for a given `username` and `season` |
| `GET` | `/leagues` | List imported leagues (query param: `season`) |
| `GET` | `/leagues/{id}` | Get league details |
| `GET` | `/leagues/{id}/draft` | Get the draft associated with a league |
| `GET` | `/leagues/resolve-user?username=` | Resolve a Sleeper username to its numeric `userId` (needed to start draft monitoring) |

**Sync request body:**
```json
{ "username": "your-sleeper-username", "season": 2025 }
```

### Drafts

| Method | Path | Description |
|---|---|---|
| `GET` | `/drafts/{id}` | Get draft state |
| `POST` | `/drafts/{id}/start-monitor` | Begin polling the Sleeper draft endpoint |
| `POST` | `/drafts/{id}/stop-monitor` | Stop monitoring |
| `GET` | `/drafts/{id}/picks` | All picks made so far (query param: `sleeperUserId` to flag user picks) |
| `GET` | `/drafts/{id}/recommendations` | Current ranked player recommendations |

**Start-monitor request body:**
```json
{ "sleeperUserId": "your-sleeper-user-id" }
```

### WebSocket

Connect via STOMP over SockJS at `/ws`. Subscribe to:

```
/topic/draft/{draftId}/recommendations
```

Recommendations are pushed automatically after each new pick is detected.

---

## Recommendation Algorithm

Each available player is scored by combining three signals:

| Signal | Weight | Description |
|---|---|---|
| Value Over Replacement (VOR) | 50% | Player's projected points minus the replacement-level player at that position |
| Positional Scarcity | 25% | Boost when a position is thinning faster than remaining picks warrant |
| Roster Need | 25% | Boost for positions where the user still has unfilled starting slots |

**Example response:**
```json
{
  "playerName": "Travis Kelce",
  "position": "TE",
  "score": 84.2,
  "vor": 62.1,
  "scarcityBonus": 18.0,
  "needBonus": 10.0,
  "reasoning": "high VOR over replacement; TE thinning fast (8 left)"
}
```

---

## Live Draft Workflow

1. **Import your league** — `POST /leagues/sync` with your Sleeper username and current season.
2. **Find the draft ID** — `GET /leagues/{id}/draft` returns the draft linked to your league.
3. **Start monitoring** — `POST /drafts/{id}/start-monitor` with your Sleeper user ID. The service polls the Sleeper draft endpoint every 5 seconds, persisting picks as they happen.
4. **Get recommendations** — Either poll `GET /drafts/{id}/recommendations` or subscribe to the WebSocket topic to receive updates automatically after each pick.
5. **Stop monitoring** — `POST /drafts/{id}/stop-monitor`, or monitoring stops automatically when the draft completes.

---

## Project Structure

```
src/main/kotlin/com/fantasyhelper/
├── Application.kt
├── GlobalExceptionHandler.kt
├── config/
│   ├── RestClientConfig.kt       # Sleeper HTTP client config
│   └── WebSocketConfig.kt        # STOMP WebSocket config
├── player/
│   ├── Player.kt                 # Entity
│   ├── PlayerProjection.kt       # Entity
│   ├── PlayerController.kt       # REST: /api/v1/players
│   ├── PlayerService.kt          # Player query service
│   ├── PlayerSyncService.kt      # Nightly sync from Sleeper
│   └── sleeper/                  # Sleeper API client + DTOs
└── league/
    ├── League.kt                 # Entity
    ├── Draft.kt                  # Entity
    ├── DraftPick.kt              # Entity
    ├── UserTeam.kt               # Entity (user's roster during draft)
    ├── LeagueController.kt       # REST: /api/v1/leagues
    ├── DraftController.kt        # REST: /api/v1/drafts
    ├── LeagueService.kt          # League + draft sync
    ├── DraftMonitorService.kt    # Polls Sleeper every 5s during draft
    ├── RankingService.kt         # VOR + scarcity + need algorithm
    ├── DraftWebSocketService.kt  # Pushes recommendations via STOMP
    └── sleeper/                  # Sleeper API client + DTOs
```

---

## Roadmap

- [x] Phase 1 — Foundation (Kotlin + Spring Boot + PostgreSQL + Flyway + player sync)
- [x] Phase 2 — League integration (Sleeper leagues, rosters, draft import)
- [x] Phase 3 — Draft monitoring (poll picks, track user roster)
- [x] Phase 4 — Ranking algorithm (VOR + positional scarcity + roster need)
- [x] Phase 5 — Real-time WebSocket push
- [ ] Phase 6 — Web UI (React/Next.js draft board + recommendation panel)

Future algorithm enhancements:
- Injury / bye-week adjustments
- Strength-of-schedule scoring
- Target share / usage rate signals
- ML-based projection blending (MySportsFeeds + Sleeper consensus)
- Tiered drafting
