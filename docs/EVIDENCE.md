# 🔎 Evidence Report

Every claim in the README is backed by something you can check here: the code that
implements it, the **named tests** that prove it (full list with timings in
[TEST_REPORT.md](TEST_REPORT.md)), and visual or measured proof.

**Contents:** [Requirements traceability](#1-requirements-traceability) ·
[Business rules](#2-business-rules-and-their-guards) ·
[Performance](#3-performance-evidence) · [End-to-end](#4-end-to-end-evidence) ·
[Defects found and fixed](#5-defects-found-and-fixed) · [How to verify yourself](#6-verify-it-yourself)

---

## 1. Requirements traceability

Requirements are from [REQUIREMENTS.md](REQUIREMENTS.md). ✅ = implemented and proven by tests.

| # | Requirement | Implemented in | Proven by (tests) | Visual proof |
|---|---|---|---|---|
| F1 | Paginated directory with search, filters, sort | [`EmployeeSearch.java`](../backend/src/main/java/com/acme/salary/employee/EmployeeSearch.java), [`EmployeesPage.tsx`](../frontend/src/pages/EmployeesPage.tsx) | `ListEmployees` › *Paginates with total*, *Search matches name email and code*, *Filters combine*, *Sort by salary usd compares across currencies*; frontend *passes URL filters to the API*, *debounces search into a single request* | [employees.png](screenshots/employees.png) |
| F2 | Create / edit / delete with validation | [`EmployeeService.java`](../backend/src/main/java/com/acme/salary/employee/EmployeeService.java), [`Dtos.java`](../backend/src/main/java/com/acme/salary/employee/Dtos.java), [`EmployeeFormModal.tsx`](../frontend/src/components/EmployeeFormModal.tsx) | `Create` › 11 tests (unique email, unknown country, salary range, fractional salary, future hire date, blank name, malformed JSON…); `Update` › 7 tests; `ReadAndDelete` › 2 tests; frontend *validates required fields on create without calling the API* | demo 0:40–0:50 |
| F3 | Salary change with reason + history | `EmployeeService.changeSalary`, [`SalaryHistory.java`](../backend/src/main/java/com/acme/salary/employee/SalaryHistory.java), [`SalaryChangeModal.tsx`](../frontend/src/components/SalaryChangeModal.tsx), [`EmployeeDrawer.tsx`](../frontend/src/components/EmployeeDrawer.tsx) | `SalaryChange` › *Updates salary and appends history newest first*, *Requires reason*, *Rejects unchanged salary*, *Rejects effective date before hire*; frontend *submits the change and closes*, *requires a reason before calling the API* | [salary-change.png](screenshots/salary-change.png) |
| F4 | Org overview KPIs | [`InsightsService.overview`](../backend/src/main/java/com/acme/salary/insights/InsightsService.java) | `WithOrg` › *Overview* (hand-computed: payroll $492,000, median $100,000, mean $98,400); *Overview of empty org* | [insights.png](screenshots/insights.png) |
| F5 | Stats by country, local currency + USD | `InsightsService.byCountry` | *By country reports local and usd largest first* (India median ₹3,000,000 = $36,000) | insights.png, “By country” |
| F6 | Stats by job title within a country | `InsightsService.byGroup` | *By job title within country uses local currency* (min/p25/median/p75/max all asserted); *By job title org wide is usd and sorted by median*; frontend *clicking a country focuses job-title stats on it* | insights.png, pay bands |
| F7 | By department + salary distribution | `InsightsService.byGroup`, `InsightsService.distribution`, [`Statistics.histogram`](../backend/src/main/java/com/acme/salary/domain/Statistics.java) | *By department*, *Distribution buckets cover everyone*, *Distribution for country is local*; `Histogram` › 4 unit tests | insights.png, charts |
| F8 | Seed script: 10,000 realistic, deterministic employees | [`SeedGenerator.java`](../backend/src/main/java/com/acme/salary/seed/SeedGenerator.java), [`DatabaseSeeder.java`](../backend/src/main/java/com/acme/salary/seed/DatabaseSeeder.java) | `SeedGeneratorTest` › *Is deterministic*, *Generates requested count with unique identifiers*, *History is chronological and ends at current salary*; `SeedOnStartupTest` › all 4 modes | startup log: `Seeded 10000 employees and 26238 salary history rows in 200 ms` |

| Non-functional requirement | Target | Evidence | Status |
|---|---|---|---|
| Latency on 10k employees | < 200 ms | worst observed **19 ms** ([§3](#3-performance-evidence)) | ✅ 10× headroom |
| Correct money handling | integers, exact medians, currency from country | *Rejects fractional salary instead of truncating*; `Median`/`Percentile` unit tests; *Generates code and derives currency from country* | ✅ |
| Test quality | fast, deterministic | 142 tests in ~10 s, no sleeps or network, a fresh DB per test, fixed seeds and a fixed reference date | ✅ |
| Deployability | single image | [Dockerfile](../Dockerfile); GitHub Actions builds the image and smoke-tests `/`, `/employees` and `/api/insights/overview` (headcount 10000) on every push: **green** | ✅ |

## 2. Business rules and their guards

| Rule | Why it matters to HR | Enforced in | Guarding test |
|---|---|---|---|
| Currency is derived from country, never typed | Prevents "₹ salary recorded as USD" errors | `EmployeeService.create/update` | *Generates code and derives currency from country* |
| Salary changes only through the reasoned endpoint | Every change has a *why* in the audit trail | `EmployeeService.update` | *Salary cannot change through profile update* |
| Relocation to a new currency requires a new salary | The old number is meaningless in a new currency | `EmployeeService.update` | *Move to new currency requires new salary*, *Relocation records history*, frontend *asks for a new salary when relocating* |
| Moving within the same currency keeps salary | DE → FR shouldn't force a pay decision | `EmployeeService.update` | *Move within same currency keeps salary* |
| Effective date can't precede hire date | History stays chronological | `EmployeeService.changeSalary` | *Rejects effective date before hire* |
| Emails unique, case-insensitive | One person, one record | `EmployeeService` + DB `UNIQUE` | *Email is normalised and must be unique*, *Email conflict* |
| Within-country stats in local currency, cross-country in USD | HR negotiates in local currency; comparisons need one unit | `InsightsService` | *By job title within country uses local currency* vs *…org wide is usd* |
| Sorting by salary compares across currencies | ₹5,000,000 ($60k) must rank below $70,000 | SQL `CASE` in `EmployeeSearch` | *Sort by salary usd compares across currencies* |

## 3. Performance evidence

Measured over real HTTP against the running Spring Boot server with the 10,000-employee seed,
after JIT warm-up (`backend/scripts/benchmark.sh`; 30 runs per endpoint):

| Endpoint | p50 | max | vs 200 ms target |
|---|---:|---:|---|
| `/api/insights/overview` | 14 ms | 19 ms | ✅ |
| `/api/insights/by-country` | 10 ms | 14 ms | ✅ |
| `/api/insights/by-job-title` (org-wide) | 13 ms | 18 ms | ✅ |
| `/api/insights/by-job-title?country=IN` | 4 ms | 8 ms | ✅ |
| `/api/insights/by-department` | 12 ms | 16 ms | ✅ |
| `/api/insights/distribution` | 8 ms | 9 ms | ✅ |
| `/api/employees?page=1` | 5 ms | 9 ms | ✅ |
| `/api/employees?search=…&sort=salary_usd` | 9 ms | 11 ms | ✅ |
| `/api/employees?country=…&job_title=…&page=5` | 3 ms | 4 ms | ✅ |

Startup ≈ 3.3 s · seeding 10k employees + 26k history rows ≈ 0.2 s. Details and the scaling
plan: [PERFORMANCE.md](PERFORMANCE.md).

## 4. End-to-end evidence

[`docs/demo/record-demo.cjs`](demo/record-demo.cjs) drives the real app (React UI → Spring
Boot → SQLite) in Chromium and **asserts** outcomes while recording
[the demo video](demo/demo.mp4):

| Step | Assertion |
|---|---|
| Filter by India + Software Engineer | URL keeps **both** filters (`/country=IN.*job_title=Software/`): guards the debounce race in §5 |
| Open the top-paid result | Drawer shows an employee **in India** |
| Raise salary +5% with a reason | "Annual review" appears in the history timeline |
| Add "Ada Lovelace" (UK) | Created as **ACME-010001**, currency **GBP**, salary_usd **$146,050** (verified via API) |
| Insights → focus India | Job-title pay bands switch to ₹ |

A run against a fresh database left exactly this in the DB (queried directly):
`Sarah Garcia · IN · Software Engineer · ₹4,000,000 → ₹4,200,000 · "Annual review"`, plus Ada Lovelace's initial salary.

## 5. Defects found and fixed

Found by tests, linters or the E2E run, not by users. Each is now guarded by a test.

| Severity | Defect | How it was found | Fix | Guard |
|---|---|---|---|---|
| 🔴 High | A pending debounced search could wipe a filter picked meanwhile, so a salary change landed on the **wrong employee** | E2E demo run; confirmed frame by frame in the recording | `3253487`: [`useEmployeeFilters.ts`](../frontend/src/lib/useEmployeeFilters.ts) applies changes to the latest requested state | *keeps both of two updates made before a re-render*, verified to **fail on the old code** |
| 🟠 Medium | Jackson silently truncated `100000.5` to `100000` | Writing the test | `accept-float-as-int=false` | *Rejects fractional salary instead of truncating* |
| 🟠 Medium | After a data reset, SQLite `AUTOINCREMENT` kept counting, so codes would not restart | A test that deliberately advanced the counter first | Reset clears `sqlite_sequence` | *Employees created after seeding get the next id* |
| 🟡 Low | `page_size=10000` returned 500 instead of 422 (class-level `@Validated`) | API test | Use Spring MVC's built-in method validation | *Caps page size* |
| 🟡 Low | `/` returned 404 when serving the React build | SPA test, then curl on the real jar | Explicit forward to `index.html` | *Root forwards to index*, plus a CI Docker smoke test |
| 🟡 Low | An empty salary said "must be positive" instead of "required" | Component test | `a2c4087` | *positiveSalary("") → "Salary is required"* unit test |
| ⚪ Infra | One CI Docker build failed: Maven Central answered `429 Too Many Requests`. Same commit passed on the next run. | CI history | Image build step retries up to 3× with backoff | CI |
| ⚪ Hygiene | Hook called from a non-`use` function; ref read during render | `oxlint` | Renamed; restructured hook | Lint in CI |

## 6. Verify it yourself

```bash
./scripts/test-report.sh              # all tests + coverage → regenerates docs/TEST_REPORT.md
cd backend && ./mvnw spring-boot:run  # then, in another terminal:
backend/scripts/benchmark.sh          # latency table above
cd frontend && npm run dev            # http://localhost:5173
node docs/demo/record-demo.cjs        # E2E run with assertions (needs Playwright)
```
