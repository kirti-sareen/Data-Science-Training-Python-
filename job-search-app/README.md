# Job Search Companion

A full-stack job search command center: application tracker with full stage
history and callback metrics, AI resume tailoring with accept/reject diffs and
.docx export, contact + outreach templates with reply-rate tracking, interview
prep with a practice queue and reflections, and a dashboard tying it together.

**Stack:** Java 21 · Spring Boot 3.x · Spring AI (Anthropic) · PostgreSQL ·
React (Vite) — structured as a modular monolith, configured to deploy to
Google Cloud Run without rework.

## Modules (modular monolith)

```
backend/src/main/java/com/kirti/jobsearch/
├── tracker/    Phase 1 — applications, stage history, callback metrics
├── resume/     Phase 2 — AI tailoring sessions, suggestion diffs, .docx export
├── network/    Phase 3 — contacts, outreach templates, reply-rate tracking
├── interview/  Phase 4 — prep questions, practice queue, reflections
├── dashboard/  Phase 5 — cross-module aggregates
├── demo/       Demo Mode seed data
├── config/     Demo Mode filter, CORS, profiles
└── common/     shared error handling
```

Each module owns its entities, repositories, service, and controller. Modules
only depend on earlier modules (dashboard reads from all), so the monolith can
be split later if ever needed.

## Demo Mode

Every entity carries a `demo` flag. The frontend toggle (bottom of the
sidebar) sends an `X-Demo-Mode: true` header; a servlet filter scopes every
read and write of that request to the seeded demo dataset. Flip it on in an
interview to walk through a realistic, healthy-looking pipeline without
exposing your real application/rejection history. Seeding is controlled by
`DEMO_SEED` (default `true`).

## Running locally

Backend (defaults to the `local` profile — file-based H2 in PostgreSQL mode,
no external services needed):

```bash
cd backend
mvn spring-boot:run          # http://localhost:8080
```

Frontend dev server (proxies /api to the backend):

```bash
cd frontend
npm install
npm run dev                  # http://localhost:5173
```

With real PostgreSQL:

```bash
docker compose up -d
cd backend && SPRING_PROFILES_ACTIVE=postgres mvn spring-boot:run
```

### AI resume tailoring

Set `ANTHROPIC_API_KEY` to enable live tailoring through Spring AI
(model configurable via `ANTHROPIC_MODEL`). Without a key the app falls back
to a deterministic offline tailoring engine that keyword-matches the job
description against your resume — every feature stays demoable end to end.

## Single-image production build (Cloud Run)

```bash
docker build -t job-search-companion .
docker run -p 8080:8080 job-search-companion
```

The image serves the React build from the Spring Boot jar. On Cloud Run, set:

- `SPRING_PROFILES_ACTIVE=postgres`
- `DB_URL`, `DB_USER`, `DB_PASSWORD` (Cloud SQL connection string)
- `ANTHROPIC_API_KEY` (optional, enables live AI tailoring)
- `DEMO_SEED=true|false`

`PORT` is injected by Cloud Run and picked up automatically; the app is
stateless, so instances scale horizontally.

## Build phases

| Phase | Scope |
|-------|-------|
| 0 | Scaffold: Spring Boot skeleton, profiles, Demo Mode plumbing, React shell |
| 1 | Tracker: applications CRUD, stage history events, callback metrics |
| 2 | Resume Studio: base resumes, AI tailoring diffs (accept/reject), .docx export |
| 3 | Network: contacts, outreach templates, outreach log, reply rates |
| 4 | Interview prep: question bank, practice queue, reflections |
| 5 | Dashboard + demo seed data |

## API sketch

- `GET/POST /api/applications`, `GET/PUT/DELETE /api/applications/{id}`,
  `POST /api/applications/{id}/stage`, `GET /api/applications/metrics`
- `GET/POST /api/resumes`, `POST /api/tailoring`, `POST /api/tailoring/{id}/suggestions/{sid}/accept|reject`,
  `GET /api/tailoring/{id}/export.docx`
- `GET/POST /api/contacts`, `GET/POST /api/templates`, `GET/POST /api/outreach`,
  `POST /api/outreach/{id}/reply`, `GET /api/outreach/metrics`
- `GET/POST /api/questions`, `GET /api/questions/queue`, `POST /api/questions/{id}/practice`
- `GET /api/dashboard`
