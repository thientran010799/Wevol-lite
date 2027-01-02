# CLAUDE.md

Guidance for working in the **Wevol-lite** repository.

> **⚠️ START HERE — every session:** Before making any changes, read
> [`applicationDetail.md`](./applicationDetail.md). It is the single source of
> truth for this product: full architecture, database schema, every API
> endpoint, the auth store contract, design system, and known gaps. This
> `CLAUDE.md` is a quick orientation; `applicationDetail.md` is the authoritative
> detail. When the two disagree, `applicationDetail.md` wins — and update it
> when the product changes (see
> [Keeping the Docs in Sync](#keeping-the-docs-in-sync)).

## Development Workflow (Agents)

This project is built by a team of specialized subagents. See
[`.claude/agents/README.md`](./.claude/agents/README.md) for the full pipeline.
In short: **PO** turns a requirement into a GitHub issue → **Tech Lead** plans it
and splits the work → **Backend** and **Frontend** agents implement in parallel →
**Tech Lead** reviews the PRs and merges (after you approve) → **you test** the
result → **PO** closes the issue on your acceptance. Subagents can't spawn other subagents,
so the main session orchestrates: it spawns each agent based on the previous
agent's output. All four agents are built: PO, Tech Lead, Backend, Frontend.

## What This Is

Wevol-lite is a private web app for **one couple** to save memories, upload photos,
and plan trips. It is a simplified fork of the original Wevol app.

**Memories and Gallery are currently hidden** in the UI (nav, routes, dashboard,
search). Data, endpoints and code are kept; flip the flags in
`frontend/src/constants/features.js` to bring them back.

**No authentication.** Anyone with the URL has full access. The backend always
operates on a single hard-coded couple/user (see Constants below); the frontend
sends no auth headers.

**Deployment:** Vercel (frontend) + Render (Spring Boot, port 8080) + Neon
PostgreSQL + Cloudflare R2 (photo storage).

## Tech Stack

- **Backend:** Java 17, Spring Boot 3.2.5, Spring Data JPA, Flyway, PostgreSQL 16,
  AWS SDK v2 (for R2). No Spring Security, no RabbitMQ, no Redis.
- **Frontend:** Vue 3 (Composition API, `<script setup>`), Vite 5, Pinia,
  Vue Router 4, Axios, Tailwind CSS v4, Lucide Vue, VueUse, vuedraggable, Day.js.

## Fixed Constants

Defined in `backend/src/main/java/com/wevol/config/AppConstants.java`:

- `COUPLE_ID = 11111111-1111-1111-1111-111111111111`
- `USER_ID   = 22222222-2222-2222-2222-222222222222`

Every request uses these constants server-side. Do not add auth headers or
per-user logic unless the project explicitly moves off the single-couple model.

## Folder Structure

```
Wevol-lite/
├── docker-compose.yml          # Local Postgres (:5432) + backend (:8080)
├── .env / .env.example         # R2 credentials, DB config (shared)
├── applicationDetail.md        # Authoritative product spec — keep it in sync
├── deployment.md               # Deploy notes (Vercel / Render / Neon / R2)
│
├── backend/                    # Spring Boot API
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── resources/
│       │   ├── application.yml
│       │   └── db/migration/   # Flyway V1..V8 (schema, search vectors, couples, trip checklist, stop-type remap, savings, 23K gold type)
│       └── java/com/wevol/
│           ├── WevolApplication.java
│           ├── config/         # AppConstants, ClockConfig, R2Config, CorsConfig
│           ├── exception/      # GlobalExceptionHandler, AppException, FieldValidationException
│           └── <feature>/      # one package per domain, each with:
│               ├── controller/ #   REST endpoints (/api/...)
│               ├── service/    #   business logic
│               ├── repository/ #   Spring Data JPA
│               ├── entity/     #   JPA entities (DB tables)
│               └── dto/        #   request/response records
│
│           Feature packages: memory/  media/  trip/  search/  couple/  savings/
│
└── frontend/                   # Vue 3 SPA
    ├── vite.config.js          # dev server; proxies /api/* → localhost:8080
    ├── vercel.json
    └── src/
        ├── main.js  App.vue
        ├── router/index.js     # route definitions
        ├── api/                # Axios client + per-feature API modules
        ├── stores/             # Pinia: auth, memory, media, gallery, trip, savings, search, ui
        ├── views/              # routed pages (Dashboard, Timeline, Memories, Gallery, Trips, Savings, Profile, detail views)
        ├── i18n/               # Vietnamese/English: language state, texts (messages/), date and amount helpers, tests
        ├── composables/        # reusable view logic (useTripCollapse, useAmountInput, useNumberInput)
        ├── constants/          # shared constants (stopTypes, savings, features)
        ├── utils/              # plain helpers with tests (savingsForm, numberText, replyOrder)
        ├── components/         # shared UI (dialogs, AppShell, SearchBar, EditActionBar, icons/); savings/ = Savings page parts
        └── assets/
```

### Backend package convention

Each domain feature is a **vertical slice** under `com.wevol.<feature>` with the
same five layers: `controller → service → repository → entity` plus `dto`. When
adding a feature, mirror this layout rather than grouping by layer at the top level.

### Frontend convention

- **views/** = routed pages. **components/** = reusable pieces shared across views.
- State and API calls live in **stores/** (Pinia); components stay thin.
- API calls go through the modules in **src/api/** — don't call Axios directly
  from components.
- **UI text goes in `src/i18n/messages/`**, always in **both** `en.js` and `vi.js`, and is
  read with `t()`. Stores keep raw data and i18n keys, never translated or formatted text.
- Format dates and numbers with the helpers from `@/i18n`; never call `toLocaleString()`
  without a locale. Run `npm test` in `frontend/` after changing `src/i18n/` or `src/utils/`.

## Key Features → Files

| Feature | Frontend | Backend |
|---|---|---|
| Dashboard | `DashboardView.vue`, `stores/trip.js` (memory/gallery stores only when their flags are on) | — |
| Milestone timeline (10 milestones, first day → 5 years) | `TimelineView.vue` | — |
| Memories CRUD + photo attach (hidden) | `MemoriesView.vue`, `MemoryDetailView.vue` | `memory/` |
| Photo upload (presigned R2) + Albums (hidden) | `GalleryView.vue`, `GalleryFolderView.vue` | `media/` |
| Feature visibility flags (memories, gallery) | `constants/features.js`, `router/index.js`, `AppShell.vue` | — |
| Trip planning (day stops, budget, drag-drop, stop types) | `TripsView.vue`, `TripDetailView.vue`, `constants/stopTypes.js` | `trip/` |
| Collapsible trip sections (localStorage, per trip) | `TripDetailView.vue`, `composables/useTripCollapse.js` | — |
| Trip preparation checklist (categories, drag-drop, readiness count) | `TripDetailView.vue`, `TripsView.vue`, `stores/trip.js` | `trip/` |
| Full-text search (Postgres tsvector; trips only via `type=trips` while memories are hidden) | `SearchBar.vue`, `stores/search.js` | `search/` |
| Couple profile (name, start date, anniversary) | `ProfileView.vue`, `stores/auth.js` | `couple/` |
| Savings (gold, gold prices, bank deposits) | `SavingsView.vue`, `components/savings/`, `stores/savings.js`, `utils/savingsForm.js` | `savings/` |
| Language switch (Vietnamese / English, per device) | `src/i18n/`, `ProfileView.vue` | — |

## Keeping the Docs in Sync

**Any change that adds or modifies a feature must update `applicationDetail.md`
in the same PR.** The doc is not a changelog written afterwards — it is the spec,
so a PR that ships behaviour the doc does not describe is incomplete. Reviewers
(and the Tech Lead agent) should request changes on a feature PR that touches
`backend/` or `frontend/src/` without a matching `applicationDetail.md` diff.

Which section to touch, by kind of change:

| You changed… | Update in `applicationDetail.md` |
|---|---|
| A Flyway migration / table / column | §7 Database Schema |
| A controller route, request/response shape, or validation rule | §8 API Endpoints |
| A Pinia store's state or actions | §9 Frontend Auth Store (or the relevant store notes) |
| The media/presign flow | §10 Photo Upload Flow |
| New view, component, store, or backend package | §6 Project File Structure |
| Anything user-visible | §13 Implemented Features |
| Colors, layout, nav tabs | §11 Design System |
| A limitation you knowingly shipped | §14 Known Gaps / Future Work |

Also update `CLAUDE.md` itself when the change alters something it summarises —
the **Key Features → Files** table, folder structure, tech stack, or a guardrail.
Keep it short here; the depth belongs in `applicationDetail.md`.

Write the doc in the present tense, describing how the app behaves now. Do not
add "new in vN" or dated notes — git history covers that.

## Photo Upload Flow

1. `POST /api/media/presign` → `{ mediaId, uploadUrl, r2Key }`
2. Frontend `PUT`s the file directly to the R2 presigned URL.
3. `POST /api/media/confirm` → backend sets `media.url`.
4. For memories: `POST /api/memories/{id}/media` with `{ mediaId, url }`.

## Local Development

```bash
cp .env.example .env          # fill in R2 credentials
docker compose up -d          # Postgres :5432, backend :8080
cd frontend && npm install && npm run dev   # → http://localhost:5173
```

Vite proxies all `/api/*` requests to `http://localhost:8080`.

## Conventions & Guardrails

- **Docs ship with the code.** Every feature add/change updates
  `applicationDetail.md` in the same PR — see [Keeping the Docs in Sync](#keeping-the-docs-in-sync).
- **Migrations are append-only.** Add a new `V<N>__*.sql` under
  `db/migration/`; never edit an applied migration.
- **DTOs are records.** Entities never leak directly out of controllers.
- **Search requires ≥ 2 characters.**
- Keep the app single-couple: no login screens, no per-user data partitioning.
- `created_by` / `uploaded_by` columns exist but are currently unused in the UI.
```
