# 🧪 Test Report

> **Generated, not hand-written.** Produced by `./scripts/test-report.sh` from JUnit XML,
> JaCoCo, and Vitest JSON output. Re-run it to reproduce every number on this page.

| | |
|---|---|
| **Result** | ✅ **All tests passed** |
| **Code commit** | `2f63c19` |
| **Generated** | 2026-12-17 12:57 UTC |
| **Environment** | openjdk version 21.0.13.1 2026-11-17 · Node v22.23.5 |

## Summary

| Suite | Tests | ✅ Passed | ❌ Failed | ⏭️ Skipped | Time | Line coverage | Branch coverage |
|---|---:|---:|---:|---:|---:|---:|---:|
| **Backend** · JUnit 5 + MockMvc | 84 | 84 | 0 | 0 | 3.11 s | **98.7%** | 88.2% |
| **Frontend** · Vitest + Testing Library | 58 | 58 | 0 | 0 | 7.69 s | **86.5%** | 86.1% |
| **Total** | **142** | **142** | **0** | 0 | 10.81 s | | |

_Times are the sum of test execution; backend excludes the one-off Spring context start (~3 s)._
_Coverage excludes only the two entry points (`SalaryApplication.main`, `src/main.tsx`) and test helpers._

## Backend coverage by package

| Package | Lines | | Branches |
|---|---:|---|---:|
| `common` | 97.8% | `████████████████████` | 64.3% |
| `config` | 100.0% | `████████████████████` | 85.7% |
| `domain` | 98.5% | `████████████████████` | 94.1% |
| `employee` | 99.6% | `████████████████████` | 89.3% |
| `insights` | 99.0% | `████████████████████` | 95.5% |
| `meta` | 100.0% | `████████████████████` | — |
| `seed` | 97.0% | `███████████████████░` | 86.7% |
| **Total** | **98.7%** | `████████████████████` | **88.2%** |

## Frontend coverage by folder

| Folder | Lines | | Branches |
|---|---:|---|---:|
| `src/App.tsx` | 100.0% | `████████████████████` | — |
| `src/api` | 93.4% | `███████████████████░` | 85.7% |
| `src/components` | 77.0% | `███████████████░░░░░` | 76.5% |
| `src/lib` | 100.0% | `████████████████████` | 98.7% |
| `src/pages` | 74.5% | `███████████████░░░░░` | 86.1% |
| **Total** | **86.5%** | `█████████████████░░░` | **86.1%** |

_Pure logic (`src/lib`) is near-fully covered; page components are covered by behaviour-level
tests of the important flows rather than chasing every render branch._

## Every test case

### Backend

<details><summary><b>CurrenciesTest</b> — 5/5 passed · 0.01 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | Every country has positive rate | 4 ms |
| ✅ | Currency is derived from country case insensitively | 0 ms |
| ✅ | Usd is identity | 3 ms |
| ✅ | Converts local currency to usd | 1 ms |
| ✅ | Unknown country throws | 2 ms |

</details>

<details><summary><b>DatabaseSeederTest</b> — 3/3 passed · 1.31 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | Employees created after seeding get the next id | 1090 ms |
| ✅ | Seeds and resets | 52 ms |
| ✅ | Seeded data is readable through the api | 169 ms |

</details>

<details><summary><b>EmployeeApiTest</b> — 36/36 passed · 1.01 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | Meta lists countries and existing values | 65 ms |
| ✅ | Health and unknown api route | 16 ms |
| ✅ | **Create** › Rejects blank name | 6 ms |
| ✅ | **Create** › Rejects future hire date | 7 ms |
| ✅ | **Create** › Generates code and derives currency from country | 15 ms |
| ✅ | **Create** › Records initial salary in history | 24 ms |
| ✅ | **Create** › Email is normalised and must be unique | 23 ms |
| ✅ | **Create** › Rejects unknown country with field error | 7 ms |
| ✅ | **Create** › Rejects salary 0 | 20 ms |
| ✅ | **Create** › Rejects salary -5 | 7 ms |
| ✅ | **Create** › Rejects salary 2000000000 | 6 ms |
| ✅ | **Create** › Rejects fractional salary instead of truncating | 8 ms |
| ✅ | **Create** › Rejects malformed json | 5 ms |
| ✅ | **ListEmployees** › Sorts by name ascending by default | 53 ms |
| ✅ | **ListEmployees** › Rejects unknown sort field | 11 ms |
| ✅ | **ListEmployees** › Caps page size | 28 ms |
| ✅ | **ListEmployees** › Sort by salary usd compares across currencies | 79 ms |
| ✅ | **ListEmployees** › Filters combine | 58 ms |
| ✅ | **ListEmployees** › Paginates with total | 102 ms |
| ✅ | **ListEmployees** › Search matches name email and code | 68 ms |
| ✅ | **ListEmployees** › Rejects non numeric page | 16 ms |
| ✅ | **ListEmployees** › Rejects unknown order | 6 ms |
| ✅ | **ReadAndDelete** › Missing employee is404 | 8 ms |
| ✅ | **ReadAndDelete** › Delete removes employee and history | 48 ms |
| ✅ | **SalaryChange** › Requires reason | 31 ms |
| ✅ | **SalaryChange** › Updates salary and appends history newest first | 58 ms |
| ✅ | **SalaryChange** › Rejects effective date before hire | 19 ms |
| ✅ | **SalaryChange** › Missing employee is404 | 8 ms |
| ✅ | **SalaryChange** › Rejects unchanged salary | 17 ms |
| ✅ | **Update** › Salary cannot change through profile update | 41 ms |
| ✅ | **Update** › Relocation records history | 32 ms |
| ✅ | **Update** › Move to new currency requires new salary | 19 ms |
| ✅ | **Update** › Move within same currency keeps salary | 24 ms |
| ✅ | **Update** › Rejects blank value for provided field | 22 ms |
| ✅ | **Update** › Updates profile fields | 25 ms |
| ✅ | **Update** › Email conflict | 32 ms |

</details>

<details><summary><b>InsightsApiTest</b> — 9/9 passed · 0.45 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | Unknown country is422 | 7 ms |
| ✅ | Overview of empty org | 7 ms |
| ✅ | **WithOrg** › Distribution buckets cover everyone | 65 ms |
| ✅ | **WithOrg** › Distribution for country is local | 58 ms |
| ✅ | **WithOrg** › By country reports local and usd largest first | 75 ms |
| ✅ | **WithOrg** › By job title within country uses local currency | 61 ms |
| ✅ | **WithOrg** › By department | 61 ms |
| ✅ | **WithOrg** › Overview | 55 ms |
| ✅ | **WithOrg** › By job title org wide is usd and sorted by median | 60 ms |

</details>

<details><summary><b>SeedGeneratorTest</b> — 6/6 passed · 0.10 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | History is chronological and ends at current salary | 46 ms |
| ✅ | Salaries are rounded to human granularity | 4 ms |
| ✅ | Covers every country | 6 ms |
| ✅ | Currency matches country and values are sane | 14 ms |
| ✅ | Generates requested count with unique identifiers | 4 ms |
| ✅ | Is deterministic | 29 ms |

</details>

<details><summary><b>SeedOnStartupTest</b> — 4/4 passed · 0.06 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | Never does nothing | 15 ms |
| ✅ | Rejects unknown mode | 20 ms |
| ✅ | If empty seeds afresh database but never overwrites | 9 ms |
| ✅ | Reset replaces everything | 14 ms |

</details>

<details><summary><b>SpaServingTest</b> — 7/7 passed · 0.14 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | Unknown api route is404 not index | 21 ms |
| ✅ | Api still works | 66 ms |
| ✅ | Cors allows the dev server | 7 ms |
| ✅ | Serves index for client side routes | 26 ms |
| ✅ | Root forwards to index | 10 ms |
| ✅ | No path traversal | 8 ms |
| ✅ | Serves static assets | 5 ms |

</details>

<details><summary><b>StatisticsTest</b> — 14/14 passed · 0.03 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | Summarize unsorted input without mutating it | 5 ms |
| ✅ | Summarize empty | 1 ms |
| ✅ | Nice bucket size rounds up to nice step | 2 ms |
| ✅ | **Histogram** › Invalid bucket size | 2 ms |
| ✅ | **Histogram** › Empty | 1 ms |
| ✅ | **Histogram** › Boundary value goes to upper bucket | 4 ms |
| ✅ | **Histogram** › Buckets are contiguous including empty ones | 1 ms |
| ✅ | **Median** › Odd length | 2 ms |
| ✅ | **Median** › Empty is null | 1 ms |
| ✅ | **Median** › Even length averages middle pair | 1 ms |
| ✅ | **Percentile** › Single value | 4 ms |
| ✅ | **Percentile** › Bounds | 0 ms |
| ✅ | **Percentile** › Rejects out of range | 1 ms |
| ✅ | **Percentile** › Interpolates | 1 ms |

</details>

### Frontend

<details><summary><b>src/api/client.test.ts</b> — 7/7 passed · 0.01 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | drops empty params | 2 ms |
| ✅ | reads string details | 0 ms |
| ✅ | flattens FastAPI validation errors | 0 ms |
| ✅ | falls back when the body is not JSON | 0 ms |
| ✅ | sends JSON and parses the response | 7 ms |
| ✅ | throws ApiError with the backend message | 2 ms |
| ✅ | handles 204 No Content | 1 ms |

</details>

<details><summary><b>src/App.test.tsx</b> — 3/3 passed · 1.39 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | opens the employee directory at the root URL | 478 ms |
| ✅ | redirects unknown URLs to the directory | 229 ms |
| ✅ | navigates to pay insights from the sidebar | 688 ms |

</details>

<details><summary><b>src/components/EmployeeFormModal.test.tsx</b> — 3/3 passed · 1.39 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | validates required fields on create without calling the API | 525 ms |
| ✅ | hides salary when editing (salary changes go through the reasoned flow) | 153 ms |
| ✅ | asks for a new salary when relocating to a different currency, and sends only changes | 708 ms |

</details>

<details><summary><b>src/components/SalaryChangeModal.test.tsx</b> — 5/5 passed · 1.60 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | applies a quick raise and shows the delta | 455 ms |
| ✅ | requires a reason before calling the API | 187 ms |
| ✅ | rejects an unchanged salary | 158 ms |
| ✅ | submits the change and closes | 416 ms |
| ✅ | shows the API error and stays open | 389 ms |

</details>

<details><summary><b>src/lib/employeeQuery.test.ts</b> — 9/9 passed · 0.01 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | returns defaults for an empty query string | 4 ms |
| ✅ | reads filters, sort and paging | 1 ms |
| ✅ | ignores invalid values instead of sending them to the API | 0 ms |
| ✅ | caps the page size | 0 ms |
| ✅ | omits defaults to keep URLs short, and round-trips | 0 ms |
| ✅ | resets to page 1 when a filter changes | 0 ms |
| ✅ | keeps the requested page when paging | 0 ms |
| ✅ | toggles direction on the same column | 0 ms |
| ✅ | starts a new column ascending | 0 ms |

</details>

<details><summary><b>src/lib/format.test.ts</b> — 7/7 passed · 0.03 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | formats whole units with the currency symbol | 24 ms |
| ✅ | supports compact notation | 1 ms |
| ✅ | renders missing values as a dash | 0 ms |
| ✅ | formats an ISO date without timezone drift | 5 ms |
| ✅ | shows signed percentage | 0 ms |
| ✅ | guards against division by zero | 0 ms |
| ✅ | formatNumber groups thousands | 0 ms |

</details>

<details><summary><b>src/lib/useEmployeeFilters.test.tsx</b> — 4/4 passed · 0.04 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | reads filters from the URL | 34 ms |
| ✅ | keeps both of two updates made before a re-render (the debounced-search race) | 6 ms |
| ✅ | apply derives from the latest filters | 2 ms |
| ✅ | replace sets exactly the given filters | 2 ms |

</details>

<details><summary><b>src/lib/validation.test.ts</b> — 12/12 passed · 0.00 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | required | 2 ms |
| ✅ | email | 0 ms |
| ✅ | positiveSalary(0) → "Salary must be a positive whole number" | 0 ms |
| ✅ | positiveSalary(-5) → "Salary must be a positive whole number" | 0 ms |
| ✅ | positiveSalary(10.5) → "Salary must be a positive whole number" | 0 ms |
| ✅ | positiveSalary("") → "Salary is required" | 0 ms |
| ✅ | positiveSalary("abc") → "Salary must be a positive whole number" | 0 ms |
| ✅ | positiveSalary(undefined) → "Salary is required" | 0 ms |
| ✅ | positiveSalary(2000000000) → "Salary looks too large" | 0 ms |
| ✅ | positiveSalary(85000) → null | 0 ms |
| ✅ | notInFuture compares ISO dates | 0 ms |
| ✅ | applyRaise rounds to whole units | 0 ms |

</details>

<details><summary><b>src/pages/EmployeesPage.test.tsx</b> — 6/6 passed · 2.52 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | renders employees with local and USD salary | 545 ms |
| ✅ | passes URL filters to the API | 264 ms |
| ✅ | sorting by a column re-queries the API | 395 ms |
| ✅ | debounces search into a single request | 850 ms |
| ✅ | shows a pagination summary | 199 ms |
| ✅ | shows an empty state | 271 ms |

</details>

<details><summary><b>src/pages/InsightsPage.test.tsx</b> — 2/2 passed · 0.68 s</summary>

| | Test | Time |
|---|---|---:|
| ✅ | shows org KPIs in USD | 324 ms |
| ✅ | clicking a country focuses job-title stats on it, in local currency | 360 ms |

</details>

## How to reproduce

```bash
./scripts/test-report.sh   # runs everything and rewrites this file
```

Raw artefacts after a run: `backend/target/surefire-reports/`, `backend/target/site/jacoco/index.html`,
`reports/vitest.json`, `reports/frontend-coverage/`.
