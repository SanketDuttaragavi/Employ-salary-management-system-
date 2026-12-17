# Performance

## Targets
Every directory and insights request under **200 ms** on 10,000 employees (from REQUIREMENTS.md).

## Measured (SQLite, 10,000 employees, in-process, 20 runs each)
Reproduce with `cd backend && python -m app.seed && python -W ignore -m scripts.benchmark`.

| Endpoint | p50 | max |
|---|---|---|
| `/api/insights/overview` | 21 ms | 58 ms |
| `/api/insights/by-country` | 16 ms | 52 ms |
| `/api/insights/by-job-title?country=IN` | 7 ms | 9 ms |
| `/api/insights/by-job-title` (org-wide, USD) | 20 ms | 49 ms |
| `/api/insights/by-department` | 20 ms | 24 ms |
| `/api/insights/distribution` | 20 ms | 23 ms |
| `/api/employees?page=1` | 6 ms | 12 ms |
| `/api/employees?search=sharma&sort=salary_usd&order=desc` | 14 ms | 21 ms |
| `/api/employees?country=US&job_title=Software Engineer&page=5` | 5 ms | 8 ms |
| `/api/meta` | 5 ms | 7 ms |

Seeding 10,000 employees + ~25,000 salary-history rows: **~0.3 s** (single transaction,
executemany bulk insert).

## What makes it fast enough
- **Indexes** on `country`, `department`, `job_title`, a composite `(country, job_title)` for
  the most common insight/filter, unique indexes on `email` and `employee_code`, and
  `salary_history.employee_id`.
- **Narrow scans** for insights: only `(group_key, country, salary)` is selected; no ORM objects.
- **Server-side pagination** with a capped page size (100); the UI never loads 10k rows.
- **Sorting by USD in SQL** via a `CASE country WHEN … THEN salary * rate` expression, so the
  database sorts and paginates; nothing is sorted in Python.
- **Frontend**: debounced search (300 ms), `keepPreviousData` to avoid table flicker,
  insights page code-split so the chart library is not in the directory's bundle.

## How it would scale
| Scale | Change |
|---|---|
| ~100k employees | Still fine. Add SQLite FTS5 for search; consider caching insight responses (invalidate on write). |
| ~1M+ / many concurrent HR users | Move to Postgres (`percentile_cont` for medians in SQL, GIN/trigram for search), keyset pagination, pre-aggregated stats tables refreshed on write or by a job. |
| Multiple writers | SQLite WAL mode is already enabled; beyond a handful of writers, Postgres. |
