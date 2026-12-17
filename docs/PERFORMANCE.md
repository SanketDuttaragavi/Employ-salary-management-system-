# Performance

## Targets
Every directory and insights request under **200 ms** on 10,000 employees (from REQUIREMENTS.md).

## Measured
Spring Boot + SQLite, 10,000 employees, over real HTTP on localhost, after JIT warm-up
(30 unmeasured requests per endpoint, then 30 measured). Reproduce with the server running:
`backend/scripts/benchmark.sh`.

| Endpoint | p50 | max |
|---|---|---|
| `/api/insights/overview` | 14 ms | 19 ms |
| `/api/insights/by-country` | 10 ms | 14 ms |
| `/api/insights/by-job-title?country=IN` | 4 ms | 8 ms |
| `/api/insights/by-job-title` (org-wide, USD) | 13 ms | 18 ms |
| `/api/insights/by-department` | 12 ms | 16 ms |
| `/api/insights/distribution` | 8 ms | 9 ms |
| `/api/employees?page=1` | 5 ms | 9 ms |
| `/api/employees?search=sharma&sort=salary_usd&order=desc` | 9 ms | 11 ms |
| `/api/employees?country=US&job_title=Software Engineer&page=5` | 3 ms | 4 ms |
| `/api/meta` | 3 ms | 3 ms |

- **Startup**: ~3.3 s to a running server.
- **Seeding**: 10,000 employees + ~26,000 salary-history rows in **~0.2 s** (JDBC batches of
  1,000 in a single transaction).
- The very first requests after startup are slower while the JVM compiles hot paths; the
  numbers above are steady-state.

## What makes it fast enough
- **Indexes** on `country`, `department`, `job_title`, composite `(country, job_title)`, unique
  `email` / `employee_code`, and `salary_history.employee_id`.
- **Narrow projections** for insights (JPQL constructor expressions selecting three columns);
  no entities or relationships are loaded.
- **Server-side pagination** with a capped page size (100); the UI never loads 10k rows.
- **Sorting by USD in SQL** via a Criteria API `CASE` expression, so the database sorts and
  paginates; nothing is sorted in application memory.
- **`open-in-view` disabled** and read-only transactions for queries.
- **SQLite WAL mode** so reads are not blocked by a write; a small connection pool (4), because
  SQLite allows one writer at a time.
- **Frontend**: debounced search (300 ms), `keepPreviousData` to avoid table flicker,
  insights page code-split so the chart library is not in the directory's bundle.

## How it would scale
| Scale | Change |
|---|---|
| ~100k employees | Still fine. Add full-text search (SQLite FTS5); consider caching insight responses (evict on write). |
| ~1M+ / many concurrent HR users | Postgres (`percentile_cont` for medians in SQL, trigram index for search), keyset pagination, pre-aggregated stats tables refreshed on write or by a job, Flyway migrations. |
| Many writers | SQLite serialises writes; beyond a handful of concurrent writers, Postgres. |
