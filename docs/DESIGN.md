# Design notes

## Architecture

```
┌──────────────────────────┐      JSON/HTTP       ┌──────────────────────────────────────────────┐
│  React + Vite + Mantine  │  ─────────────────▶  │  Spring Boot 3.5 (Java 21)                    │
│  (TanStack Query, Router)│   /api/employees     │   *Controller  HTTP, validation, DTO mapping  │
│  pages: Employees,       │   /api/insights/*    │   *Service     business rules, transactions   │
│         Insights         │   /api/meta          │   domain/      currency, statistics (pure)    │
└──────────────────────────┘                      │   JPA entities + Criteria API / JPQL          │
          ▲  in production the built UI is        └──────────────┬───────────────────────────────┘
          └─ served by the same Spring Boot process              │ Hibernate 6 (SQLite dialect)
                                                                 ▼
                                                   SQLite file (schema.sql owns the DDL)
```

Packages are organised **by feature** (`employee`, `insights`, `seed`, `meta`), with the
cross-cutting pieces in `domain` (pure logic), `common` (errors, converters) and `config`.

Layering rule: **controllers** only translate HTTP <-> service calls and entities <-> response
records; **services** own the rules (e.g. "a salary change writes a history row") and the
transaction boundaries; **domain** is plain Java with no Spring or I/O, which keeps the most
important logic (FX conversion, median/percentiles, seed generation) trivially unit-testable.

The REST contract (paths, snake_case JSON, `{"detail": ...}` errors, status codes) was kept
identical when the backend moved from Python to Java, so the React client did not change.

## Data model

```
employees                                   salary_history
---------                                   --------------
id               PK (AUTOINCREMENT)         id             PK
employee_code    UNIQUE  (ACME-000123)      employee_id    FK -> employees.id (ON DELETE CASCADE)
full_name                                   salary         INTEGER (new value)
email            UNIQUE                     currency
job_title        INDEX                      effective_date ISO date text
department       INDEX                      reason         ("Initial salary", "Promotion", …)
country          INDEX (ISO-3166 alpha-2)   created_at
currency         (derived from country)
salary           INTEGER > 0, annual, local currency
hire_date        ISO date text
created_at / updated_at
INDEX (country, job_title)
```

Decisions:
- **`schema.sql` owns the DDL** (Hibernate `ddl-auto=none`): indexes and constraints are explicit
  and reviewable, and nothing changes the schema implicitly at startup.
- **Integer money**: salaries are whole units of local currency (`long` in Java). Jackson is
  configured to *reject* `10.5` rather than silently truncating it.
- **Currency derived from country** in the service layer — avoids an "India / USD" class of error.
- **History as an append-only table** — keeps the hot table narrow and gives an audit log.
- **Dates stored as ISO-8601 text** via a JPA `AttributeConverter`: unambiguous in SQLite and they
  sort correctly as text.
- **Composite index (country, job_title)** backs the most common insight query and filters.

## Key implementation choices
- **Directory search** uses the JPA **Criteria API**: optional filters compose naturally, and
  "sort by salary in USD" is a SQL `CASE country WHEN 'IN' THEN salary * 0.012 … END`
  expression, so the database sorts and paginates across currencies.
- **Insights** use JPQL **constructor projections** (`select new …Row(e.country, e.salary, …)`)
  so no entities are loaded; grouping and exact statistics run in `domain/Statistics`
  (SQLite has no `MEDIAN`). ~4–14 ms at 10k rows; see `PERFORMANCE.md`.
- **Seeding** is a pure `SeedGenerator` (deterministic for a given seed) plus a `DatabaseSeeder`
  doing JDBC batch inserts in one transaction (~0.2 s for 10k employees + 26k history rows).
  It runs on startup with `app.seed.mode=if-empty` (default), `reset` or `never`, so
  `mvn spring-boot:run` on a fresh checkout just works and restarts never overwrite data.
- **Errors**: one `@RestControllerAdvice` maps everything to `{"detail": "..."}` or, for field
  validation, `{"detail": [{"loc": ["body", "salary"], "msg": "..."}]}` with 404/409/422.
- **A `Clock` bean** supplies "today" (default effective date), so time is injectable in tests.
- **SPA serving**: when `STATIC_DIR` is set (Docker), unknown non-API paths return `index.html`
  so client-side routes survive refresh; unknown `/api/**` routes stay 404s.

## Insights computation
Within-country stats are reported in local currency (the meaningful unit there); cross-country
views (org overview, departments and distribution without a country focus) are in USD, using a
static, dated FX table (`domain/Currencies.java`).

## API (summary)
| Method | Path | Purpose |
|---|---|---|
| GET | `/api/employees?search=&country=&department=&job_title=&sort=&order=&page=&page_size=` | paginated directory |
| POST | `/api/employees` | create |
| GET/PATCH/DELETE | `/api/employees/{id}` | read / partial update (profile; salary only on currency-changing relocation) / delete |
| POST | `/api/employees/{id}/salary` | change salary with reason (writes history) |
| GET | `/api/employees/{id}/salary-history` | history, newest first |
| GET | `/api/meta` | countries (+currency), departments, job titles for filters/forms |
| GET | `/api/insights/overview` | org KPIs |
| GET | `/api/insights/by-country` | per-country stats |
| GET | `/api/insights/by-job-title?country=` | per-title stats (optionally within a country) |
| GET | `/api/insights/by-department?country=` | per-department stats |
| GET | `/api/insights/distribution?country=` | salary histogram |
| GET | `/api/health` | liveness for the deploy platform |

## Frontend structure

```
src/
  api/        client.ts (fetch + error mapping), hooks.ts (TanStack Query), types.ts (API contract)
  lib/        pure, fully unit-tested logic: URL filter state, formatting, validation
  components/ EmployeeFormModal, SalaryChangeModal, EmployeeDrawer, PayBand, StatCard
  pages/      EmployeesPage, InsightsPage (lazy-loaded: it carries the chart library)
```

- **Server state** lives in TanStack Query; every write invalidates `employees`, `insights`
  and `meta`, so the directory, the open drawer and the charts never show stale numbers.
- **Directory state lives in the URL** (`?country=IN&sort=salary_usd&order=desc&page=3`):
  bookmarkable, shareable with a colleague, and the back button works. Changing any filter
  resets to page 1 (otherwise narrowing a filter on page 40 shows an empty table).
- **Validation is duplicated on purpose**: the client mirrors the rules for instant feedback,
  the API remains the source of truth and its messages are surfaced verbatim.

## Trade-offs

| Decision | Alternative | Why this one |
|---|---|---|
| Spring Boot 3.5 | Spring Boot 4.x (newest) | 3.5 is mature, widely known and well documented; nothing here needs 4.x. Upgrading is mostly dependency and Jackson 3 changes. |
| SQLite | Postgres / H2 | Zero-ops single file, and fast enough for 10k rows (see PERFORMANCE.md). Tests run on the same engine as production (no H2-vs-prod drift). JPA keeps a Postgres move to dialect + URL changes. |
| `schema.sql` | Hibernate DDL generation / Flyway | Explicit, reviewable DDL. Flyway is the right next step once the schema starts evolving. |
| Exact stats in Java | SQL aggregates / pre-aggregated tables | SQLite lacks `MEDIAN`/`PERCENTILE`; one narrow scan of 10k rows costs a few ms. Revisit past ~1M rows. |
| No caching of insights | Cache + invalidate on write | Not needed at measured latencies; caching adds an invalidation problem for no visible gain. |
| Offset pagination | Keyset/cursor pagination | HR needs "jump to page N" and totals; fine at 10k. Stable ordering via an `id` tiebreak. |
| `LIKE '%term%'` search | FTS5 / full-text index | A 10k-row scan is a few ms. FTS would be the next step for fuzzy search or much larger data. |
| Salary only via a dedicated endpoint | Editable in the profile form | Guarantees every change has a reason in history. Exception: cross-currency relocation, where the API *requires* a new salary. |
| Hard delete | Soft delete / archive | Simpler; real HR systems retain leavers for compliance — listed as a follow-up. |
| Static FX table | Live rates | Reproducible, explainable reports; the as-of date is shown in the UI. |
| Single Docker image (Spring serves the SPA) | Separate frontend host + API | One deployable unit, no CORS in production, runs anywhere. |
| React UI | Angular (suggested by the brief for Java roles) | The UI was already built and tested in React when the backend moved to Java; the API contract is framework-agnostic. |
