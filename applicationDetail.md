# Wevol-lite — Application Detail

Single source of truth for this project. Read this at the start of every working session before making any changes.

**Maintenance rule:** every PR that adds or changes a feature updates this file in
the same PR — schema changes → §7, endpoint changes → §8, store changes → §9,
new files → §6, user-visible behaviour → §13. `CLAUDE.md` has the full mapping
under *Keeping the Docs in Sync*. A feature is not done until this file describes it.

---

## 1. What This App Is

**Wevol-lite** is a private web app for one couple to save memories, upload photos, and plan trips together. It is a simplified version of the original Wevol project with authentication, notifications, invite flow, RabbitMQ, and Redis removed.

There is no login. Anyone with the URL can access the app. Keep the URL private.

**Memories and Gallery (albums, photos, photo upload) are currently hidden in the UI.** Their data, backend endpoints and frontend code are kept; only the nav tabs, routes, dashboard pieces and memory search results are switched off. Each can be turned back on by setting its flag in `frontend/src/constants/features.js` to `true` and redeploying.

---

## 2. What Was Removed Compared to Original Wevol

| Removed | Reason |
|---|---|
| Login / Register / Invite views | No auth |
| `auth-service` (Spring Boot) | No auth |
| `notification-service` (Spring Boot) | Simplified scope |
| `api-gateway` (Spring Cloud Gateway) | Single monolith has no need |
| RabbitMQ | Only used for notification events |
| Redis | Was a cache layer only |
| JWT tokens | No auth |
| Spring Security | No auth |
| NotificationBell component | No notifications |
| `notification.js` store | No notifications |
| Per-user identity | All actions attributed to fixed USER_ID |
| Multiple DB schemas | All tables in `public` schema |

---

## 3. Architecture

```
Browser
  │
  ├── Vercel (Vue 3 frontend)
  │     └── /api/* → proxied to Render backend
  │
  └── Render (Spring Boot monolith, port 8080)
        ├── /api/memories
        ├── /api/media + /api/albums
        ├── /api/trips
        ├── /api/search
        ├── /api/couple
        └── /api/savings
              │
              ├── Neon PostgreSQL (all tables in public schema)
              └── Cloudflare R2 (photo storage, presigned URLs)
```

**No message queue. No cache layer. No auth layer.**

---

## 4. Fixed Constants (AppConstants.java)

These two UUIDs are hardcoded. All data belongs to the couple identified by COUPLE_ID.

```
COUPLE_ID = 11111111-1111-1111-1111-111111111111
USER_ID   = 22222222-2222-2222-2222-222222222222
```

No auth headers are sent from the frontend. The backend always uses these constants.

---

## 5. Tech Stack

### Backend
- Java 17, Spring Boot 3.2.5
- Spring Data JPA + Hibernate
- Flyway migrations
- PostgreSQL 16 (Neon)
- AWS SDK v2 (S3 API for Cloudflare R2)
- JUnit 5 + Mockito + MockMvc (`spring-boot-starter-test`): unit tests for savings and the error handler. Run them on JDK 17 with `mvn test`; the Docker build skips them
- No Spring Security, no RabbitMQ, no Redis

### Frontend
- Vue 3 (Composition API, `<script setup>`)
- Vite 5
- Pinia stores
- Vue Router 4
- Axios (no JWT interceptor)
- Day.js
- Lucide Vue icons
- VueUse
- Tailwind CSS v4
- vuedraggable (trip stop reordering)
- Translations: an in-house module, `src/i18n/` (no i18n library)
- Tests: Node's built-in runner (`npm test`), for the `src/i18n/` helpers and `src/utils/`

---

## 6. Project File Structure

```
Wevol-lite/
├── deployment.md              ← deploy steps and env vars reference
├── applicationDetail.md       ← this file
├── docker-compose.yml         ← local dev (Postgres + backend)
├── .env.example               ← copy to .env, fill R2 credentials
├── .gitignore
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   ├── src/test/java/com/wevol/           ← unit tests (savings/, exception/)
│   └── src/main/
│       ├── java/com/wevol/
│       │   ├── WevolApplication.java
│       │   ├── config/
│       │   │   ├── AppConstants.java      ← COUPLE_ID and USER_ID constants
│       │   │   ├── ClockConfig.java       ← Clock in Asia/Ho_Chi_Minh, the source of "today" for savings
│       │   │   ├── CorsConfig.java        ← allows all origins
│       │   │   └── R2Config.java          ← S3Client, S3Presigner, CORS setup
│       │   ├── exception/
│       │   │   ├── AppException.java
│       │   │   ├── FieldValidationException.java  ← 400 with a message per field
│       │   │   └── GlobalExceptionHandler.java
│       │   ├── memory/                    ← Memory CRUD
│       │   ├── media/                     ← Album CRUD + R2 presign/confirm
│       │   ├── trip/                      ← Trip + TripStop CRUD
│       │   ├── search/                    ← Full-text search (PostgreSQL tsvector)
│       │   ├── couple/                    ← Couple profile (name, start_date, anniversary)
│       │   └── savings/                   ← Gold holdings, gold prices, bank deposits; SavingsCalculator does all amounts
│       └── resources/
│           ├── application.yml
│           └── db/migration/
│               ├── V1__init_schema.sql    ← all tables
│               ├── V2__add_url_to_memory_media.sql
│               ├── V3__add_search_vectors.sql  ← tsvector + triggers
│               ├── V4__add_couples_table.sql   ← couples table + seed row
│               ├── V5__add_trip_checklist.sql  ← trip_checklist_items table
│               ├── V6__remap_trip_stop_types.sql  ← remap trip_stops.place_type to living/moving/food/shopping/other
│               ├── V7__add_savings.sql        ← gold_holdings, gold_prices, bank_deposits
│               └── V8__add_gold_23k.sql       ← allow GOLD_23K in gold_holdings and gold_prices
└── frontend/
    ├── vercel.json                        ← SPA rewrite rule
    ├── vite.config.js                     ← proxy /api → backend
    ├── package.json
    └── src/
        ├── App.vue                        ← minimal, no auth bootstrap
        ├── main.js
        ├── api/
        │   ├── axios.js                   ← plain axios, no JWT interceptor
        │   └── savings.js                 ← the 12 /api/savings requests; each returns the overview
        ├── router/index.js                ← no auth guards; hidden features redirect to /dashboard
        ├── stores/
        │   ├── auth.js                    ← couple profile, persisted via GET/PUT /api/couple
        │   ├── memory.js
        │   ├── gallery.js
        │   ├── media.js
        │   ├── trip.js
        │   ├── savings.js                 ← savings overview and its changes, see §9 "Savings"
        │   ├── search.js
        │   └── ui.js
        ├── i18n/                          ← Vietnamese / English, see §9 "Language"
        │   ├── index.js                   ← what the app imports: t(), tList(), locale, formatters, appError(), toMessage()
        │   ├── locale.js                  ← active language: detection, storage, <html lang>
        │   ├── translate.js               ← lookup, {params}, plurals, fallback to English
        │   ├── format.js                  ← dates, times (always Vietnam time), numbers, money, đồng, percentages
        │   ├── amount.js                  ← reading and showing typed amounts
        │   ├── tripText.js                ← trip dates, duration, day titles, status and category labels
        │   ├── messages/en.js, vi.js      ← all UI texts; same keys in both files
        │   └── i18n.test.js               ← run by `npm test`
        ├── composables/
        │   ├── useAmountInput.js          ← amount field: holds a number, shows localised text
        │   ├── useNumberInput.js          ← savings amounts, rate and term: keeps the text, gives the number it means, see §9 "Savings"
        │   └── useTripCollapse.js         ← collapsed trip sections, persisted per trip in localStorage
        ├── constants/
        │   ├── savings.js                 ← gold types, units, interest payouts and the API's limits
        │   ├── stopTypes.js               ← trip stop types (value, icon, tint) + getStopType(); labels are in src/i18n/messages
        │   └── features.js                ← feature visibility flags (memories, gallery), isFeatureEnabled(), SEARCH_TYPE
        ├── utils/                         ← plain helpers; *.test.js are run by `npm test`
        │   ├── savingsForm.js             ← savings forms: checks, request bodies, field texts, phân and lượng → chỉ, stale-form check
        │   ├── numberText.js              ← reads and shows the text of a savings number field
        │   └── replyOrder.js              ← tells whether a reply is older than the data shown
        ├── components/
        │   ├── savings/                   ← used only by SavingsView
        │   │   ├── SavingsSection.vue     ← title, active/all filter, Add, empty state
        │   │   ├── SavingsCard.vue        ← one gold holding or deposit
        │   │   ├── SavingsDialog.vue      ← shared dialog frame: checks, sends, shows errors, blocks stale forms, keeps the keyboard inside
        │   │   ├── GoldHoldingDialog.vue, SellGoldDialog.vue, GoldPriceDialog.vue
        │   │   ├── DepositDialog.vue, WithdrawDepositDialog.vue
        │   │   └── FormField.vue, AmountField.vue, UnitSelect.vue
        │   ├── AppShell.vue               ← sidebar + mobile nav (no NotificationBell); nav items filtered by feature flags
        │   ├── AddMemoryDialog.vue
        │   ├── AddAlbumDialog.vue
        │   ├── AddTripDialog.vue
        │   ├── AddStopDialog.vue
        │   ├── CollapseToggle.vue         ← chevron button for collapsible sections
        │   ├── EditActionBar.vue
        │   ├── DeleteConfirmDialog.vue
        │   ├── DiscardConfirmDialog.vue
        │   ├── EmptyState.vue
        │   ├── MoodSelector.vue
        │   ├── SearchBar.vue
        │   └── BackButton.vue
        └── views/
            ├── DashboardView.vue          ← days together, stats, upcoming trip; recent memories only when memories is enabled
            ├── TimelineView.vue           ← milestone timeline
            ├── MemoriesView.vue           ← hidden (memories flag off)
            ├── MemoryDetailView.vue       ← hidden (memories flag off)
            ├── GalleryView.vue            ← album list; hidden (gallery flag off)
            ├── GalleryFolderView.vue      ← photos inside album; hidden (gallery flag off)
            ├── TripsView.vue              ← trip list + checklist readiness count
            ├── TripDetailView.vue         ← itinerary + stops + budget + preparation checklist
            ├── SavingsView.vue            ← total, gold prices, gold and bank deposits
            └── ProfileView.vue            ← set couple name + start date + anniversary (persisted); language switch
```

---

## 7. Database Schema (all in `public` schema)

### memories
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| couple_id | UUID | always COUPLE_ID constant |
| created_by | UUID | always USER_ID constant |
| title | VARCHAR(255) | required |
| note | TEXT | |
| memory_date | DATE | |
| location | VARCHAR(255) | |
| mood | VARCHAR(50) | happy / romantic / cozy / adventure |
| search_vector | tsvector | auto-updated by trigger |
| created_at | TIMESTAMP | |
| updated_at | TIMESTAMP | |

### memory_media
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| memory_id | UUID FK → memories | cascade delete |
| media_id | UUID | references media.id |
| sort_order | INT | |
| url | VARCHAR(1000) | R2 public URL |

### media
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| couple_id | UUID | |
| uploaded_by | UUID | |
| r2_key | VARCHAR(500) | path in R2 bucket |
| url | VARCHAR(1000) | public URL |
| thumb_url | VARCHAR(1000) | |
| mime_type | VARCHAR(100) | |
| size_bytes | BIGINT | |
| uploaded_at | TIMESTAMP | |

### albums
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| couple_id | UUID | |
| title | VARCHAR(255) | |
| cover_media_id | UUID FK → media | nullable |
| created_at | TIMESTAMP | |
| updated_at | TIMESTAMP | |

### album_photos
| Column | Type | Notes |
|---|---|---|
| album_id | UUID FK → albums | composite PK |
| media_id | UUID FK → media | composite PK |
| added_at | TIMESTAMP | |

### couples
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | always COUPLE_ID constant (single seeded row) |
| name | VARCHAR(255) | default `'Us'`, NOT NULL |
| start_date | DATE | nullable — drives days-together counter |
| anniversary | DATE | nullable |
| created_at | TIMESTAMP | |
| updated_at | TIMESTAMP | |

### trips
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| couple_id | UUID | |
| created_by | UUID | |
| name | VARCHAR(255) | required |
| start_date | DATE | |
| end_date | DATE | |
| status | VARCHAR(50) | planning / confirmed / ongoing / done |
| notes | TEXT | |
| budget | DECIMAL(12,2) | |
| currency | VARCHAR(10) | default VND |
| search_vector | tsvector | auto-updated by trigger |
| created_at | TIMESTAMP | |
| updated_at | TIMESTAMP | |

### trip_stops
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| trip_id | UUID FK → trips | cascade delete |
| day_number | INT | 1-based |
| time | VARCHAR(50) | e.g. "09:00" |
| place_name | VARCHAR(255) | required |
| place_type | VARCHAR(50) | living / moving / food / shopping / other (validated; null → other) |
| address | VARCHAR(255) | |
| notes | TEXT | |
| cost | DECIMAL(10,2) | |
| currency | VARCHAR(10) | default VND |
| position | INT | for drag-and-drop ordering |
| created_at | TIMESTAMP | |

### trip_checklist_items
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| trip_id | UUID FK → trips | cascade delete |
| title | VARCHAR(255) | required |
| category | VARCHAR(50) | optional — documents / packing / booking / money |
| is_done | BOOLEAN | NOT NULL, default false |
| position | INT | NOT NULL, default 0 — drag-and-drop ordering |
| created_at | TIMESTAMP | |
| updated_at | TIMESTAMP | |

Indexed on `(trip_id, position)`. Ordering is by `position` only — completed
items are never re-sorted.

### gold_holdings
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| couple_id | UUID | always COUPLE_ID constant, indexed |
| gold_type | VARCHAR(20) | SJC_BAR / RING_9999 / GOLD_24K / GOLD_23K / GOLD_18K / OTHER (checked) |
| quantity_chi | NUMERIC(7,2) | in chỉ, > 0 |
| buy_price_per_chi | NUMERIC(10,0) | VND, > 0 |
| buy_date | DATE | required |
| shop | VARCHAR(255) | |
| note | VARCHAR(1000) | |
| sell_date | DATE | null = held; not before `buy_date` |
| sell_price_per_chi | NUMERIC(10,0) | VND, > 0; set together with `sell_date` |
| version | BIGINT | default 0, raised by every change (optimistic lock) |
| created_at | TIMESTAMPTZ | |
| updated_at | TIMESTAMPTZ | |

### gold_prices
| Column | Type | Notes |
|---|---|---|
| couple_id | UUID | composite PK |
| gold_type | VARCHAR(20) | composite PK, same six types |
| price_per_chi | NUMERIC(10,0) | VND, > 0 |
| updated_at | TIMESTAMPTZ | time of the last save |

One current price per type and no history. No row means the price was never set.

### bank_deposits
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| couple_id | UUID | always COUPLE_ID constant, indexed |
| bank_name | VARCHAR(255) | required |
| account_last4 | VARCHAR(4) | optional; last 4 characters only, a full number is never stored |
| principal | NUMERIC(12,0) | VND, > 0 |
| annual_rate | NUMERIC(5,2) | percent, > 0 and ≤ 100 |
| term_months | SMALLINT | 1–120 |
| start_date | DATE | required |
| interest_payout | VARCHAR(20) | AT_MATURITY / MONTHLY |
| note | VARCHAR(1000) | |
| withdrawn_date | DATE | null = not withdrawn; not before `start_date` |
| withdrawn_amount | NUMERIC(14,0) | VND, ≥ 0; set together with `withdrawn_date` |
| created_at | TIMESTAMPTZ | |
| updated_at | TIMESTAMPTZ | |

Savings statuses (held, sold, active, matured, withdrawn) and calculated amounts are
not stored. The savings time columns carry a time zone, unlike those of the other tables.

---

## 8. API Endpoints

All endpoints are public (no auth header required). `/api/memories`, `/api/media` and `/api/albums` stay public and reachable while Memories and Gallery are hidden in the UI.

### Errors (all endpoints)
| Status | When | Body |
|---|---|---|
| 400 | Invalid field, unreadable value (e.g. a bad date) or malformed path value | `{ status, message: "Validation failed", errors: { "<field>": "<message>" } }` |
| 400 | Missing body, or not usable JSON | `{ status, message: "Malformed request" }` |
| 404 | Unknown id | `{ status, message }` |
| 409 | The row was changed by another request at the same moment, or the action does not fit its state | `{ status, message }` |

An unreadable value is reported alone, before the other fields are checked, and is
never repeated in the response. Nested fields are named like `items[1].title`.
A few trip rules checked in the service (e.g. a reorder with `dayNumber < 1`) answer 400 with
`{ status, message }` only. A missing required query parameter (`GET /api/search` without
`q`) still answers 400 with Spring's default body, `{ timestamp, status, error, path }`.

### Memories — `/api/memories`
| Method | Path | Description |
|---|---|---|
| GET | `/api/memories` | List all memories |
| GET | `/api/memories/{id}` | Get one memory |
| POST | `/api/memories` | Create memory |
| PUT | `/api/memories/{id}` | Update memory |
| DELETE | `/api/memories/{id}` | Delete memory |
| POST | `/api/memories/{id}/media` | Attach media to memory |

### Media — `/api/media`
| Method | Path | Description |
|---|---|---|
| POST | `/api/media/presign` | Get presigned R2 upload URL |
| POST | `/api/media/confirm` | Confirm upload, save media record |
| DELETE | `/api/media/{id}` | Delete media from R2 + DB |

### Albums — `/api/albums`
| Method | Path | Description |
|---|---|---|
| GET | `/api/albums` | List all albums |
| GET | `/api/albums/{id}` | Get album with photos |
| POST | `/api/albums` | Create album |
| PUT | `/api/albums/{id}` | Update album (title, cover) |
| DELETE | `/api/albums/{id}` | Delete album |
| POST | `/api/albums/{id}/photos` | Add photos to album |
| DELETE | `/api/albums/{id}/photos/{mediaId}` | Remove photo from album |

### Trips — `/api/trips`
| Method | Path | Description |
|---|---|---|
| GET | `/api/trips` | List all trips |
| GET | `/api/trips/{id}` | Get trip with stops |
| POST | `/api/trips` | Create trip |
| PUT | `/api/trips/{id}` | Update trip |
| DELETE | `/api/trips/{id}` | Delete trip |
| POST | `/api/trips/{tripId}/stops` | Add stop to trip |
| PUT | `/api/trips/{tripId}/stops/{stopId}` | Update stop (incl. optional `dayNumber` to move it to another day) |
| DELETE | `/api/trips/{tripId}/stops/{stopId}` | Delete stop |
| DELETE | `/api/trips/{tripId}/days/{dayNumber}` | Delete entire day |
| PUT | `/api/trips/{tripId}/stops/reorder` | Reorder a day's stops (drag-drop), incl. moving a stop in from another day |
| GET | `/api/trips/{tripId}/checklist` | List preparation checklist items (ordered by position) |
| POST | `/api/trips/{tripId}/checklist` | Add a checklist item (appended at end) |
| POST | `/api/trips/{tripId}/checklist/bulk` | Add several checklist items in one request (template chips) |
| PUT | `/api/trips/{tripId}/checklist/{itemId}` | Partial update of an item (title / category / isDone) |
| DELETE | `/api/trips/{tripId}/checklist/{itemId}` | Delete a checklist item |
| PUT | `/api/trips/{tripId}/checklist/reorder` | Reorder checklist items (drag-drop) |

`PUT /stops/reorder` takes `{ dayNumber, stopIds }`: `stopIds` is the target day's
full ordered list and every listed stop is set to `dayNumber` with contiguous
positions, so a stop dragged in from another day is moved by the same call; the day
it left is then recompacted to stay contiguous. A `stopId` not belonging to the trip
→ `404`, and `dayNumber < 1` → `400`. `PUT /stops/{stopId}` accepts an optional
`dayNumber` (validated `≥ 1`); when it differs from the stop's current day the stop
is appended to the end of that day and its old day is recompacted. Empty days are
not persisted — a day with no stops is not returned by `GET`, so dragging the last
stop out of a day makes that day disappear on the next reload (same as an unsaved
"Add day").

Stop `placeType` (on `POST /stops` and `PUT /stops/{stopId}`) must be one of five
lowercase values: `living`, `moving`, `food`, `shopping`, `other`. A null or omitted
`placeType` is stored as `other`; any other value (including different casing or an
empty string) → `400` with `errors.placeType`. Responses therefore always carry one
of the five values.

`TripResponse` embeds the checklist as `checklist: TripChecklistItemResponse[]`
(alongside `stops`), ordered by `position`, for **both** `GET /api/trips` and
`GET /api/trips/{id}` — so the trips list gets its readiness counts with no extra
request. Item shape: `{ id, tripId, title, category, isDone, position, createdAt,
updatedAt }`. `category`, when present, must be one of `documents`, `packing`,
`booking`, `money`. An `itemId` that does not belong to `tripId` → `404`.

### Search — `/api/search`
| Method | Path | Description |
|---|---|---|
| GET | `/api/search?q=...&type=all` | Search memories and/or trips |

`type` values: `all`, `memories`, `trips`. Min query length: 2 chars. Uses PostgreSQL `tsvector` full-text search.

Response: `{ count, results: [{ type, id, title, snippet, date, thumbnailUrl }] }`. `stores/search.js` keeps these as `results` and `count`.

The UI sends `type` from `SEARCH_TYPE` in `constants/features.js`: `trips` while memories are hidden (so only trip results are returned), `all` when memories are enabled.

### Couple — `/api/couple`
| Method | Path | Description |
|---|---|---|
| GET | `/api/couple` | Get the couple profile (name, startDate, anniversary) |
| PUT | `/api/couple` | Update the couple profile |

Operates on the single seeded couple row (COUPLE_ID). Response shape:
`{ name, startDate, anniversary }`.

### Savings — `/api/savings`
| Method | Path | Body | Success |
|---|---|---|---|
| GET | `/api/savings` | — | 200 |
| POST | `/api/savings/gold` | gold holding | 201 |
| PUT | `/api/savings/gold/{id}` | gold holding + `version` | 200 |
| DELETE | `/api/savings/gold/{id}` | — | 200 |
| POST | `/api/savings/gold/{id}/sell` | `{ quantityChi, sellDate, sellPricePerChi, version }` | 200 |
| POST | `/api/savings/gold/{id}/revert` | — | 200 |
| PUT | `/api/savings/gold-prices/{goldType}` | `{ pricePerChi }` | 200 |
| POST | `/api/savings/deposits` | deposit | 201 |
| PUT | `/api/savings/deposits/{id}` | deposit | 200 |
| DELETE | `/api/savings/deposits/{id}` | — | 200 |
| POST | `/api/savings/deposits/{id}/withdraw` | `{ withdrawnDate, withdrawnAmount }` | 200 |
| POST | `/api/savings/deposits/{id}/undo-withdraw` | — | 200 |

**Every endpoint, including the deletes, returns the whole overview**, read in the same
transaction as the change:

- `today`: the date in Vietnam (`Asia/Ho_Chi_Minh`), which all date rules and statuses use.
- `summary`: `{ totalSavings, goldValue, goldPercent, bankPrincipal, bankPercent,
  goldUnrealizedProfit, expectedBankInterest }`. Counts held gold and deposits that are not
  withdrawn. Gold without a price counts at cost. Never null; all 0 when nothing is saved.
- `goldPrices`: always six `{ goldType, pricePerChi, updatedAt }`, in the order `SJC_BAR`,
  `RING_9999`, `GOLD_24K`, `GOLD_23K`, `GOLD_18K`, `OTHER`. `pricePerChi` and `updatedAt` are
  null when never set.
- `goldHoldings`: `{ id, version, status, goldType, quantityChi, buyPricePerChi, buyDate, shop,
  note, totalCost, currentPricePerChi, currentValue, unrealizedProfit, unrealizedProfitPercent,
  sellDate, sellPricePerChi, realizedProfit }`. `status` is `HELD` or `SOLD`. The current and
  unrealized fields are null when sold or when the type has no price; the last three are null
  unless sold.
- `deposits`: `{ id, status, bankName, accountLast4, principal, annualRate, termMonths, startDate,
  interestPayout, note, maturityDate, expectedInterest, expectedTotal, daysUntilMaturity,
  maturingSoon, withdrawnDate, withdrawnAmount }`. `status` is `ACTIVE`, `MATURED` (on or after
  the maturity date) or `WITHDRAWN`. `daysUntilMaturity` is null unless active; `maturingSoon`
  means active with 1–30 days left.

Held gold comes first by newest buy date, then sold by newest sell date. Open deposits come
first by nearest maturity, then withdrawn by newest withdrawal.

**Requests.** Gold holding: `{ goldType, quantityChi, buyPricePerChi, buyDate, shop?, note? }`.
Deposit: `{ bankName, accountLast4?, principal, annualRate, termMonths, startDate,
interestPayout, note? }`. PUT replaces every field, so an omitted optional one is cleared. Text is
trimmed and blank optional text becomes null. Dates are `YYYY-MM-DD`.

| Field | Limit |
|---|---|
| `quantityChi` | > 0, ≤ 99,999.99, up to 2 decimals; a sale is at most the quantity held |
| prices per chỉ | whole đồng, 1 – 9,999,999,999 |
| `principal` | whole đồng, 1 – 999,999,999,999 |
| `withdrawnAmount` | whole đồng, 0 – 99,999,999,999,999 |
| `annualRate` | > 0, ≤ 100, up to 2 decimals |
| `termMonths` | whole number, 1–120 |
| `accountLast4` | at most 4 characters; longer is rejected, never cut |
| `shop`, `bankName` / `note` | 255 / 1000 characters |
| `buyDate` | 1900-01-01 to today; not after the sell date of a sold holding |
| `sellDate` | buy date to today |
| `startDate` | 1900-01-01 to 2100-12-31; not after an existing withdrawal |
| `withdrawnDate` | start date to today |

**Calculation** uses `BigDecimal` only, rounded half up to whole đồng (percentages to 2
decimals). Interest = principal × rate × term ÷ 1200, whichever payout is chosen. Maturity =
start date + term in calendar months. The summary adds up the rounded item amounts, and
`bankPercent` = 100 − `goldPercent`.

**Selling** everything keeps the row and its id. Selling a part lowers the original quantity and
adds a sold row with the same purchase details, both or neither. Reverting clears the sale of that
row only and does not merge it back.

**409** is returned for a stale `version` on edit or sell, selling a sold holding, reverting a held
one, withdrawing twice, and undoing a deposit that is not withdrawn. Two identical sales sent at
once give one 200 and one 409. Deposits have no version: changes to one deposit run one after the
other and the last edit wins.

---

## 9. Frontend Auth Store

`src/stores/auth.js` holds the couple profile and syncs it with the backend via
`/api/couple`. It is **persisted** (no longer an in-memory stub).

**Available state/actions:**
```js
auth.couple          // { start_date, name, anniversary }
auth.initials        // always "We"
auth.coupleName      // couple.name or "Us"
auth.fetchCouple()         // GET /api/couple → load into store
auth.setStartDate(date)    // update start_date locally
auth.updateCouple(data)    // PUT /api/couple → persist, then update store
```

DashboardView and TimelineView use `auth.couple.start_date` for the days-together counter.
ProfileView lets the user set `couple.name`, `couple.start_date`, and
`couple.anniversary`; changes are saved via `updateCouple` and survive reloads.

### Trip detail collapse state

`src/composables/useTripCollapse.js` holds which sections of a trip's detail page are
collapsed. It is a per-device view preference: stored in `localStorage` under
`wevol.tripCollapse.<tripId>` as `{ days: number[], budget: boolean, checklist: boolean }`
(collapsed day numbers + flags) and never sent to the backend. No key means everything
is expanded; unavailable storage or invalid JSON falls back to the same. Day numbers
that no longer exist are pruned, deleting a day shifts the later entries along with the
store's renumbering, and `tripStore.remove` clears the trip's key.

### Language

`src/i18n/` holds the active language and every UI text. The language is a module-level
`ref`, `locale` (`vi` or `en`), not a Pinia store — a deliberate exception to "state
lives in stores", so stores, plain helpers and tests can read it without an active
Pinia. `setLocale(value)` changes it, sets `<html lang>` and stores it in
`localStorage` under `wevol.locale`; it is per device and never sent to the backend.
With no valid stored value, or when storage is blocked, the app uses Vietnamese if
`navigator.language` is Vietnamese and English otherwise. Detection never writes, so
the app follows the browser until the user picks a language.

- **Texts** are in `messages/en.js` and `messages/vi.js`, with the same keys in the same
  order (`npm test` checks this). Use `t('area.key', { param })`. `{ one, other }`
  entries are chosen by `count`; number params are formatted for the language. A key
  missing in Vietnamese falls back to English.
- **Stores hold raw data only**: dates, numbers, enum values and i18n keys. In
  `stores/trip.js` a trip has `start_date`, `end_date`, `raw_budget` and `currency`, and
  a stop has `raw_cost` and `currency`. Call `t()` and the formatters only in a template,
  a computed or an event handler and never keep the result, so a switch updates the
  screen at once without a reload or refetch.
- **Errors** are kept as keys. Trip store actions throw `appError(key, params)` and views
  read it with `toMessage(e)`; an unknown error becomes `errors.generic`.
  `stores/search.js` sets `error` to a key (`search.failed`).
- **Enum values** sent to the backend never change; labels are `status.<value>`,
  `stopType.<value>` and `category.<value>`. User-entered content is never translated.

### Savings

`src/stores/savings.js` holds the last overview received from `/api/savings` (`overview`, null
until the first load), `loading`, `loadError` and `pending`. The server does all calculation:
every action sends one request and replaces `overview` with the reply, and nothing changes on
screen before it. `pending` is true during a change and disables every action on the page.

Actions: `fetchOverview`, `saveGold`, `sellGold`, `revertGold`, `removeGold`, `saveGoldPrice`,
`saveDeposit`, `withdrawDeposit`, `undoWithdrawDeposit`, `removeDeposit`.

- **A failed change** leaves `overview` as it was and throws an `appError`. A 400 carries
  `fields`, the names the API rejected; the dialog shows its own translated text for each and
  never the backend's. After any other failure the store loads the overview once, because a
  change whose reply was lost may have been saved. The message says whether that load worked.
- **An older reply never replaces newer data.** Every load is numbered when sent and a saved change
  counts as the newest. A reply older than the data shown is dropped, and its failure is not reported.
- **A stale form cannot be saved.** A dialog keeps the copy of the record it was opened with. If a
  reload shows that the record changed, saving is blocked and the dialog offers "Load latest data",
  which fills the form again. If the record is gone, or its status no longer allows the action, it
  can only be closed. Calculated values do not count as a change.
- **Number fields.** The field keeps the text as typed or pasted, and the whole text is read at once:
  either it is clearly one number, or it is not used and the form cannot be saved.
  - Whole đồng (prices, principal, withdrawn amount): plain digits, or thousands grouped by `.`, `,`
    or spaces in either language's way, with an optional currency sign and zero fraction. `8000000`,
    `8.000.000` and `8,000,000.00` are all 8 million; `12.5`, `-5` and `1e6` are not amounts. A zero
    fraction is accepted only on a grouped amount: `500.00` can be an unfinished `500.000`, and
    one stray key makes `5000.00` of `500000`. The amount as understood is shown below the field while typing
    ("= 8.000.000 ₫").
  - An amount already in a whole-đồng field is edited as plain digits (`8000000`): they replace the
    grouped text on focus, also stay on a language switch, and are grouped again on leaving.
    Separators the user types stay until then.
  - Rate and term: both `.` and `,` are the decimal separator, once. `6.125` and a term of 6.5 are
    read as such and get the message of their own limit.
  - Unclear text shows its error on leaving the field or saving, not while typing, and stays for
    correction. On leaving the field, or switching language while not editing an amount, a clear
    number is shown in the active language.
  - Quantity follows the app's general rule, where the separators depend on the language. Its
    unit is phân, chỉ (the default) or lượng: 1 phân = 0.1 chỉ, 1 lượng = 10 chỉ. Only chỉ are sent,
    and the "= N chỉ" line shows the result. A quantity finer than 0.01 chỉ (0.1 phân) is rejected,
    not rounded.
  - Pasting a longer account number keeps its last 4 characters, not counting spaces.
- **Keyboard.** While a savings dialog is open the rest of the app is inert and Tab stays inside.
  Escape closes it, except during a request. Focus then returns to the button that opened it, or to
  its section when that button is gone.
- **Today** is `overview.today`, never the device's date. When the page becomes visible again on a
  later Vietnam date, the overview is loaded again.

---

## 10. Photo Upload Flow

1. Frontend calls `POST /api/media/presign` with `{ filename, mimeType }`
2. Backend saves a Media record with empty URL, returns `{ mediaId, uploadUrl, r2Key }`
3. Frontend uploads file directly to R2 using the presigned PUT URL
4. Frontend calls `POST /api/media/confirm` with `{ mediaId, mimeType, sizeBytes }`
5. Backend sets `media.url = R2_PUBLIC_URL + "/" + r2Key`
6. For memories: frontend then calls `POST /api/memories/{id}/media` with `{ mediaId, url }`

The flow and its code are kept, but no UI reaches it while Memories and Gallery are hidden.

---

## 11. Design System

Colors and styles match the original Wevol app (CSS variables in `src/assets/theme.css`):

- Background: soft white with gradient orbs (pastel pink top-right, pastel blue bottom-left)
- Sidebar: glassmorphic, 80px wide, floats on desktop
- Mobile: bottom navigation bar (4 tabs of equal width, 10px labels below 420px so "Dòng thời gian" fits at 360px) + top header bar
- Primary gradient: `var(--gradient-primary)` (blue-to-pink)
- Cards: `var(--color-surface)` background, subtle border
- Font: system sans-serif

Nav tabs: Dashboard · Trips · Timeline · Savings (Memories and Gallery appear in their original positions when their flags are re-enabled). Trips uses a plane icon (Lucide `Plane`), as do the plan-trip button and the Dashboard trips card.

---

## 12. Local Development

```bash
# Backend + DB
cp .env.example .env      # fill in R2 credentials
docker compose up -d      # starts Postgres on :5432, backend on :8080

# Frontend
cd frontend
npm install
npm run dev               # → http://localhost:5173
npm test                  # i18n, amount and savings helpers
```

Vite dev proxy: all `/api/*` → `http://localhost:8080`

Backend reads `.env` via Docker Compose. Frontend reads `VITE_API_URL` from `.env.local` (create one if needed, default is empty which uses Vite proxy).

---

## 13. Implemented Features

| Feature | Key files | Notes |
|---|---|---|
| Dashboard | `DashboardView.vue`, `stores/trip.js`, `constants/features.js` | Days counter, Adventures stat, upcoming trip. The Memories and Photos stats and the recent 4 memories show (and `stores/memory.js` / `stores/gallery.js` are fetched) only when their flags are enabled; the stat grid sizes itself to the visible cards |
| Milestone timeline | `TimelineView.vue` | 10 milestones from the first day to 5 years |
| Memories CRUD | `MemoriesView.vue`, `MemoryDetailView.vue`, `memory/` backend | With photo attach, mood, location, date. Hidden: no nav tab, `/memories` routes redirect to `/dashboard`; code and data retained; re-enable via `FEATURES.memories` |
| Photo upload | `GalleryView.vue`, `GalleryFolderView.vue`, `media/` backend | Presigned R2 upload, album management. Hidden: no nav tab, `/gallery` routes redirect to `/dashboard`; code and data retained; re-enable via `FEATURES.gallery` |
| Trip planning | `TripsView.vue`, `TripDetailView.vue`, `AddStopDialog.vue`, `constants/stopTypes.js`, `trip/` backend | Day-by-day stops, each typed as one of five stop types (Living, Moving, Food, Shopping, Other) with its own icon and tint (unknown or missing types show as Other), budget tracker, drag-drop reorder within and across days (or change a stop's day in the edit dialog); failed reorders revert the affected days and show an error banner. Amounts are typed and shown by the active language's rules: `1.500.000` and `12,5` in Vietnamese, `1,500,000` and `12.5` in English, with at most 2 decimals; the other convention is not guessed. An empty budget stays empty, and a stop keeps its own currency when edited |
| Collapsible trip sections | `TripDetailView.vue`, `CollapseToggle.vue`, `composables/useTripCollapse.js` | Budget, checklist and each day collapse to a one-line summary; "Collapse all" / "Expand all" for days; remembered per trip on the device; dropping a stop on a collapsed day appends it to that day |
| Trip preparation checklist | `TripDetailView.vue`, `TripsView.vue`, `stores/trip.js`, `trip/` backend | Items with optional category, template chips (bulk add), tick-off, drag-drop reorder, readiness count on the trips list |
| Full-text search | `SearchBar.vue`, `stores/search.js`, `search/` backend | A failed search shows a message in the dropdown. Searches trips via tsvector (`type=trips`, placeholder "Search trips…") while memories are hidden; memories + trips when re-enabled |
| Profile | `ProfileView.vue`, `stores/auth.js`, `couple/` backend | Set couple name, start date, anniversary; persisted via GET/PUT `/api/couple` |
| Savings | `SavingsView.vue`, `components/savings/`, `stores/savings.js`, `utils/savingsForm.js`, `savings/` backend | Total savings split into gold and bank deposits, gold profit or loss and expected interest. Gold: SJC bars, 9999 rings, 24K, 23K, 18K or other; add in phân, chỉ or lượng, edit, delete, sell all or part, undo a sale; valued at a price per type entered by hand, or at cost with "No current price". Deposits: add, edit, delete, maturity date and expected interest, withdraw with the actual amount, undo; deposits maturing in 1–30 days are highlighted. Each list shows active items or all. Amounts are shown as `12.500.000 ₫` / `12,500,000 ₫`. Limits are in §8 |
| Language | `src/i18n/`, `ProfileView.vue` | Vietnamese and English, chosen under Profile & Settings and applied at once without a reload; remembered on the device, first follows the browser language. Covers texts, plurals, dates (`05/04/2026` / `Apr 5, 2026`), numbers and amounts; checklist template chips add items in the active language |

---

## 14. Known Gaps / Future Work

- No real-time sync between partners (both must refresh to see each other's changes).
- Search requires at least 2 characters.
- Memories and Gallery are hidden, not removed: their APIs are still public, hidden routes redirect to `/dashboard`, and turning them back on takes a code change in `constants/features.js` plus a redeploy (no in-app toggle).
- `created_by` / `uploaded_by` columns exist in DB but are unused in UI (always USER_ID).
- Empty trip days are not persisted (days are derived from stops), so a day left with no stops disappears on reload.
- Stop edits (`addStop`, `updateStop`, `removeStop`, `removeDay`) are still fire-and-forget; only stop reorder and the checklist actions revert and surface errors on failure.
- Native date and time inputs follow the browser's format, not the app language.
- Search does not match text without diacritics ("da lat" does not find "Đà Lạt") and drops English stop words such as "An" in "Hội An": it uses the Postgres `english` configuration.
- The hidden Memories and Gallery screens, their Add dialogs and the dashboard's Recent Memories block are not translated. If a flag is turned on before that, they stay in English while the shared dialogs and navigation follow the language.
- Phone keypads offer only the decimal key of the device's region, which may not be the one the app language expects. This affects decimals only, and not the savings rate, which accepts both keys.
- The language choice is per device; other open tabs pick it up on reload.
- Savings are not protected: there is no login, so anyone with the URL can see and change them. Only the last 4 characters of an account number are kept.
- Gold prices are entered by hand and have no history; saving a price replaces the previous one.
- If the reply to "Add" is lost, the app cannot tell whether the item was saved: it reloads the list and asks the user to check before trying again.
- Two people editing the same deposit at once: the last save wins.
- Leaving the Savings page with the browser's Back button while a save is running hides its error if it fails. The data shown on return is current.
- The dialogs outside Savings, including the shared delete confirmation, do not keep the keyboard inside or close on Escape.
