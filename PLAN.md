# Fantasy Football Draft Helper — Architecture & Roadmap

## Overview

A backend service (Kotlin + Spring Boot) that ingests NFL player data, stores it in PostgreSQL,
monitors live fantasy drafts via third-party platform APIs, and surfaces ranked draft suggestions
based on an optimization algorithm. A web frontend is a future phase.

---

## Technology Recommendations

| Concern | Choice | Rationale |
|---|---|---|
| Language | Kotlin | As requested |
| Framework | Spring Boot 3.x | Industry standard, excellent Kotlin support |
| Build tool | Gradle (Kotlin DSL) | Native Kotlin, superior to Maven for this stack |
| Database | PostgreSQL | As requested; relational fits player/league/roster data well |
| DB migrations | Flyway | Simple, SQL-based, reliable |
| ORM | Spring Data JPA + Hibernate | Good Kotlin support; JOOQ is a viable alternative if type-safe SQL is preferred |
| Scheduling | Spring `@Scheduled` | Built-in, sufficient for data sync jobs |
| Real-time drafts | Spring WebSocket (STOMP) | Needed to push draft suggestions to the UI in real time |
| Testing | JUnit 5 + Testcontainers | Testcontainers spins up a real Postgres for integration tests |

---

## Third-Party Integrations

### NFL Player Data

**Recommended: Sleeper API** (free, no API key required)
- Endpoint: `https://api.sleeper.app/v1/players/nfl`
- Returns all NFL players with position, team, injury status, stats, ADP
- Updated in real time during the season
- No rate-limiting concerns for a personal app

**Alternative: MySportsFeeds** (paid, ~$9/month for historical + live data)
- More detailed box scores, projections, and advanced stats
- Worth adding later if deeper statistical modeling is desired

### Fantasy League Integration

**Primary: Sleeper** (free, best-in-class API)
- Fully documented REST API for leagues, rosters, picks, draft boards
- Live draft state is available via polling or their websocket
- Does not require OAuth for read-only public league data (just a user_id)
- `GET /v1/draft/{draft_id}/picks` — live draft picks
- `GET /v1/league/{league_id}/rosters` — current rosters

**Secondary (future): Yahoo Fantasy Sports API**
- Official OAuth 2.0 API
- Requires an app registration at developer.yahoo.com
- More complex but covers a much larger user base

**Secondary (future): ESPN Fantasy API**
- Unofficial (reverse-engineered), no official docs
- Requires session cookies (swid + espn_s2) for private leagues
- Fragile; only add if there is demand

**Recommendation:** Start with Sleeper only. It removes all auth complexity and has excellent
coverage. Add Yahoo later when a UI and user authentication exist.

---

## System Architecture

```
┌─────────────────────────────────────────────┐
│              Spring Boot App                 │
│                                             │
│  ┌─────────────┐   ┌──────────────────────┐ │
│  │  Data Sync  │   │   REST API Layer     │ │
│  │  (Scheduled)│   │  /api/v1/...         │ │
│  └──────┬──────┘   └──────────┬───────────┘ │
│         │                     │             │
│  ┌──────▼─────────────────────▼───────────┐ │
│  │           Service Layer                 │ │
│  │  PlayerService | DraftService           │ │
│  │  RankingService | LeagueService         │ │
│  └──────────────────┬──────────────────── ┘ │
│                     │                        │
│  ┌──────────────────▼──────────────────────┐ │
│  │        Repository Layer (JPA)            │ │
│  └──────────────────┬──────────────────────┘ │
└─────────────────────┼───────────────────────┘
                      │
              ┌───────▼────────┐
              │   PostgreSQL    │
              └────────────────┘
```

---

## Database Schema (High-Level)

### `players`
Core table. Synced from Sleeper nightly (and before each draft season).

| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| sleeper_id | VARCHAR | Sleeper's player ID |
| name | VARCHAR | |
| position | VARCHAR | QB, RB, WR, TE, K, DEF |
| nfl_team | VARCHAR | |
| status | VARCHAR | Active, Injured, IR, etc. |
| injury_status | VARCHAR | Questionable, Out, etc. |
| age | INT | |
| years_exp | INT | |
| adp | DECIMAL | Average Draft Position |
| updated_at | TIMESTAMP | |

### `player_projections`
Season-long and weekly projections. Updated weekly during season.

| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| player_id | UUID FK → players | |
| season | INT | e.g. 2025 |
| week | INT | NULL = season-long |
| projected_points | DECIMAL | Fantasy points (PPR) |
| source | VARCHAR | "sleeper", "mysfeedss", etc. |

### `leagues`
Fantasy league metadata.

| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| platform | VARCHAR | "sleeper", "yahoo", "espn" |
| external_id | VARCHAR | Platform's league ID |
| name | VARCHAR | |
| scoring_format | VARCHAR | PPR, Half-PPR, Standard |
| roster_positions | JSONB | Ordered list of roster slots |
| team_count | INT | |
| season | INT | |

### `drafts`
A draft event within a league.

| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| league_id | UUID FK → leagues | |
| external_draft_id | VARCHAR | Platform's draft ID |
| status | VARCHAR | pre_draft, drafting, complete |
| draft_order | JSONB | Map of pick slot → team |
| settings | JSONB | Rounds, snake vs. linear, etc. |
| started_at | TIMESTAMP | |

### `draft_picks`
Individual picks made during a draft.

| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| draft_id | UUID FK → drafts | |
| player_id | UUID FK → players | |
| pick_number | INT | Overall pick number |
| round | INT | |
| roster_slot | INT | Which team slot picked |
| picked_at | TIMESTAMP | |

### `user_teams`
The user's current roster during a draft session.

| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| draft_id | UUID FK → drafts | |
| player_id | UUID FK → players | |
| drafted_at | TIMESTAMP | |

---

## Service Layer

### `PlayerSyncService`
- Scheduled job (nightly + on-demand)
- Fetches all NFL players from Sleeper
- Upserts into `players` table
- Fetches and stores projections

### `LeagueService`
- Given a Sleeper `user_id`, fetches all leagues for the current season
- Syncs league settings, roster positions, scoring format into DB
- Identifies active or upcoming drafts

### `DraftMonitorService`
- Polls the Sleeper draft endpoint every ~5 seconds during an active draft
- Detects new picks and writes them to `draft_picks`
- Triggers the ranking algorithm after each pick
- (Future: switch from polling to Sleeper WebSocket when available)

### `RankingService`
- Core algorithm (see below)
- Inputs: current `draft_picks`, `user_teams`, league settings
- Output: ordered list of recommended players with scores

### `DraftSessionService`
- Orchestrates a live draft session
- Tracks which picks belong to the user
- Exposes recommendation snapshots per pick

---

## Draft Recommendation Algorithm

The algorithm should combine three signals, each weighted:

### 1. Value Over Replacement (VOR) — ~50% weight
The gold standard in fantasy draft theory.
- For each position, identify the "replacement level" player (the first player
  available at that position after the roster requires it — typically the
  N+1th player, where N = teams × roster slots for that position)
- VOR = player's projected points − replacement level player's projected points
- Higher VOR = more valuable than what you'd get if you waited

### 2. Positional Scarcity — ~25% weight
Adjusts for how quickly a position dries up relative to roster requirements.
- Track how many players remain at each position vs. how many picks remain
- Boost score when a position is thinning out faster than expected (e.g., TEs)
- Penalize positions with deep benches still available

### 3. Roster Construction / Team Needs — ~25% weight
Steers picks toward filling gaps in the user's roster.
- After each pick, evaluate which roster slots remain unfilled
- Apply a multiplier to positions the user still needs
- Avoid drafting a 4th WR before getting a TE, for example

### Output Format (per recommendation)
```json
{
  "player": { "name": "...", "position": "...", "team": "..." },
  "score": 87.4,
  "vor": 42.1,
  "scarcityBonus": 8.3,
  "needBonus": 15.0,
  "reasoning": "Top remaining TE; positional drop-off is steep after pick 78"
}
```

### Future Algorithm Enhancements
- Injury/bye week adjustments
- Strength of schedule scoring
- Target share / usage rate signals
- ML-based projection blending (MySportsFeeds + Sleeper consensus)
- Tiered drafting (pick best player in tier, not just top-ranked)

---

## REST API Surface

```
GET  /api/v1/players                     # All players (filterable by position, team)
GET  /api/v1/players/{id}                # Single player with projections
POST /api/v1/players/sync                # Trigger manual data sync

GET  /api/v1/leagues?platform=sleeper&userId={id}  # Fetch user's leagues
GET  /api/v1/leagues/{id}                # League details
POST /api/v1/leagues/sync                # Import league from platform

GET  /api/v1/drafts/{id}                 # Draft state
POST /api/v1/drafts/{id}/start-monitor   # Begin polling / monitoring
GET  /api/v1/drafts/{id}/recommendations # Current pick recommendations
GET  /api/v1/drafts/{id}/picks           # All picks made so far

WS   /ws/draft/{id}                      # WebSocket — push recommendations to UI
```

---

## Phased Roadmap

### Phase 1 — Foundation (Backend Core)
- [ ] Initialize Kotlin + Spring Boot project with Gradle
- [ ] Configure PostgreSQL + Flyway migrations
- [ ] Write all schema migrations
- [ ] Implement `PlayerSyncService` (Sleeper → DB)
- [ ] Expose `/api/v1/players` endpoints

### Phase 2 — League Integration
- [ ] Implement `LeagueService` for Sleeper
- [ ] Import leagues, rosters, scoring settings
- [ ] Identify and import active drafts

### Phase 3 — Draft Monitoring
- [ ] Implement `DraftMonitorService` (polling Sleeper draft picks)
- [ ] Write picks to `draft_picks` as they happen
- [ ] Track user's team vs. other teams

### Phase 4 — Ranking Algorithm
- [ ] Implement VOR calculation
- [ ] Implement positional scarcity scoring
- [ ] Implement roster-need weighting
- [ ] Expose `/api/v1/drafts/{id}/recommendations`

### Phase 5 — Real-Time Push
- [ ] Add Spring WebSocket / STOMP endpoint
- [ ] Push updated recommendations to connected clients after each pick

### Phase 6 — UI (Future)
- [ ] Web frontend (likely React or Next.js)
- [ ] Live draft board view
- [ ] Recommendation panel beside the draft board
- [ ] Historical draft analysis

---

## Open Questions / Decisions Needed

1. **Auth**: For a personal tool, no auth may be needed initially. For multi-user,
   Spring Security + JWT is the natural fit.
2. **Yahoo/ESPN integration**: Scope for later — Yahoo requires OAuth app registration,
   ESPN requires session cookie extraction from the browser.
3. **Projection source**: Sleeper projections are adequate to start. MySportsFeeds
   adds cost but significantly improves accuracy.
4. **Deployment**: Local-only vs. hosted (Fly.io or Railway are easy Kotlin/Postgres hosts).
5. **JOOQ vs JPA**: JPA is simpler to start. JOOQ gives type-safe SQL and is better
   for complex ranking queries — worth reconsidering in Phase 4.
