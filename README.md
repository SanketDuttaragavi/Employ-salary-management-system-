<div align="center">

# 💼 ACME Salary Management

**Manage salaries for 10,000 employees across 12 countries, and answer _"how do we pay people?"_ in seconds.**
<br/>Built for HR managers who are done with spreadsheets.

[![CI](https://github.com/SanketDuttaragavi/Employ-salary-management-system-/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/SanketDuttaragavi/Employ-salary-management-system-/actions/workflows/ci.yml)
[![Tests](https://img.shields.io/badge/tests-142%20passed-brightgreen)](docs/TEST_REPORT.md)
[![Backend coverage](https://img.shields.io/badge/backend%20coverage-98.7%25-brightgreen)](docs/TEST_REPORT.md#backend-coverage-by-package)
[![Frontend coverage](https://img.shields.io/badge/frontend%20coverage-86.5%25-green)](docs/TEST_REPORT.md#frontend-coverage-by-folder)
[![Latency](https://img.shields.io/badge/API%20latency-%3C20%20ms-blue)](docs/PERFORMANCE.md)

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![TypeScript](https://img.shields.io/badge/TypeScript-strict-3178C6?logo=typescript&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-WAL-003B57?logo=sqlite&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-single%20image-2496ED?logo=docker&logoColor=white)

[**Demo video**](docs/demo/demo.mp4) · [**Test report**](docs/TEST_REPORT.md) · [**Evidence report**](docs/EVIDENCE.md) · [Requirements](docs/REQUIREMENTS.md) · [Design](docs/DESIGN.md) · [Performance](docs/PERFORMANCE.md) · [AI usage](docs/AI_USAGE.md)

<br/>

<img src="docs/demo/demo.gif" alt="Walkthrough: search, filter, change a salary, add an employee, explore pay insights" width="880"/>

<sub>Real app, real data (React → Spring Boot → SQLite). The script that recorded this also asserts the results.</sub>

</div>

---

## 📊 At a glance

<table>
<tr>
<td align="center"><h3>10,000</h3>employees seeded<br/><sub>in 0.2 s, deterministic</sub></td>
<td align="center"><h3>12</h3>countries<br/><sub>local currency + USD</sub></td>
<td align="center"><h3>142 / 142</h3>tests passing<br/><sub>in ~10 s</sub></td>
<td align="center"><h3>98.7%</h3>backend line coverage<br/><sub>JaCoCo</sub></td>
<td align="center"><h3>&lt; 20 ms</h3>worst API response<br/><sub>target was 200 ms</sub></td>
</tr>
</table>

## ✨ What the HR manager gets

| | Feature | Why it matters |
|---|---|---|
| 🔎 | **Employee directory**: search by name, email or code; filter by country, department and job title; sort; paginate on the server | Find anyone among 10,000 in seconds. Filtered views live in the URL, so they can be shared. |
| ✏️ | **Add, edit, delete** with validation | Currency comes from the country, never typed, so a rupee salary can't be saved as dollars. |
| 🧾 | **Salary changes with an audit trail**: every change needs a reason and lands in a timeline showing the % change | The *why* and *when* that spreadsheets lose. |
| 🌍 | **Relocation-aware**: moving to a new currency *requires* a new salary; moving within the euro zone doesn't | Encodes a real HR rule instead of trusting memory. |
| 📈 | **Pay insights**: payroll, median and interquartile range; per-country stats; **pay bands by job title** (min · p25 · median · p75 · max); department medians; distribution | Answers *"what do we pay a Software Engineer in India?"* in one click. |
| 💱 | **Fair comparisons**: local currency within a country, USD across countries (static, dated FX rates) | Numbers that are reproducible and explainable. |

## 📸 Tour

<table>
<tr>
<td width="50%" valign="top">

**Directory**: 10,000 people, server-side paging, salary in local currency with a USD equivalent.

<img src="docs/screenshots/employees.png" alt="Employee directory"/>
</td>
<td width="50%" valign="top">

**Salary change**: quick raises, a live delta, a required reason, and the full history beside it.

<img src="docs/screenshots/salary-change.png" alt="Salary change with history"/>
</td>
</tr>
</table>

<details>
<summary><b>📈 Pay insights page (full screenshot)</b></summary>
<br/>
<img src="docs/screenshots/insights.png" alt="Pay insights" width="760"/>
</details>

## 🏗️ Architecture

```mermaid
flowchart LR
    subgraph Browser
        UI["React 19 + Mantine<br/>TanStack Query · URL state"]
    end
    subgraph SB["Spring Boot 3.5 · Java 21"]
        C["Controllers<br/>validation · DTOs"] --> S["Services<br/>business rules · transactions"]
        S --> D["domain/<br/>FX · statistics (pure Java)"]
        S --> R["JPA · Criteria API · JPQL projections"]
        SEED["Seeder<br/>10k on first start"] --> DB
    end
    R --> DB[("SQLite<br/>schema.sql + indexes")]
    UI -- "JSON /api/*" --> C
    SB -. "serves built UI (Docker)" .-> UI
```

- **Layered by feature**: `employee/`, `insights/`, `seed/`, with pure, I/O-free `domain/` logic that is unit-tested exhaustively.
- **One deployable**: the Docker image serves the UI and the API from a single JVM.
- **Contract first**: snake_case JSON and one error shape (`{"detail": …}`). The backend moved from Python to Java without changing a line of the UI.

More in [DESIGN.md](docs/DESIGN.md): data model, API, and a trade-offs table.

## 🚀 Quick start

> **You need:** Java 21 (JDK) and Node.js 20+. No Maven install is needed: `mvnw` fetches it.

```bash
git clone https://github.com/SanketDuttaragavi/Employ-salary-management-system-.git
cd Employ-salary-management-system-
```

| Step | Command | Result |
|---|---|---|
| 1️⃣ Backend | `cd backend && ./mvnw spring-boot:run` <br/><sub>Windows: `mvnw.cmd spring-boot:run`</sub> | API on **:8000**; seeds 10,000 employees on first start |
| 2️⃣ Frontend | `cd frontend && npm ci && npm run dev` | UI on **http://localhost:5173** |

<details>
<summary><b>🐳 Run as one container instead</b></summary>

```bash
docker build -t acme-salary .
docker run -p 8000:8000 -v salary-data:/data acme-salary   # → http://localhost:8000
```
</details>

<details>
<summary><b>⚙️ Configuration</b></summary>

| Env var | Default | Purpose |
|---|---|---|
| `SEED_MODE` | `if-empty` | `if-empty` (keep data across restarts) · `reset` (start over) · `never` |
| `DATABASE_URL` | `jdbc:sqlite:salary.db?…` | JDBC URL |
| `STATIC_DIR` | unset | Built UI to serve (set in the Docker image) |
| `CORS_ORIGINS` | `http://localhost:5173` | Comma-separated |
| `PORT` | `8000` | HTTP port |

Reset to the original 10,000: `./mvnw spring-boot:run -Dspring-boot.run.arguments=--app.seed.mode=reset`
</details>

<details>
<summary><b>☁️ Deploy</b></summary>

`render.yaml` is a Render blueprint: *New → Blueprint → select this repo*. It builds the Dockerfile and health-checks `/api/health`. Any Docker host (Fly.io, Railway, Cloud Run) works the same way. Attach a disk at `/data` to keep changes across redeploys.
</details>

## ✅ Quality, with evidence

Every number below is **generated** from JUnit XML, JaCoCo and Vitest output by [`scripts/test-report.sh`](scripts/test-report.sh). See the full [**Test Report**](docs/TEST_REPORT.md) for each of the 142 tests by name.

| Suite | Tests | Passed | Line coverage | Branch coverage | What it covers |
|---|---:|---:|---:|---:|---|
| **Backend** · JUnit 5 + MockMvc | 84 | ✅ 84 | **98.7%** | 88.2% | Domain math, every endpoint (real SQLite, fresh per test), business rules, error shapes, seeding modes, SPA serving and path traversal |
| **Frontend** · Vitest + Testing Library | 58 | ✅ 58 | **86.5%** | 86.1% | URL state, formatting, validation, API client, routing, salary and relocation flows, directory and insights |
| **End-to-end** · Playwright | 1 scripted journey | ✅ | | | Search → filter → raise salary → add employee → insights, with assertions on the outcome |

The [**Evidence Report**](docs/EVIDENCE.md) traces each requirement → code → named tests → screenshot or measurement, and lists the defects the process caught:

| | Caught before any user saw it | Found by |
|---|---|---|
| 🔴 | A debounce race wiped a filter, so a salary change landed on the **wrong employee** | E2E run, confirmed frame by frame |
| 🟠 | `100000.5` was silently truncated to `100000` | Test-first on money handling |
| 🟠 | IDs didn't restart after a data reset (SQLite `AUTOINCREMENT`) | A test that advanced the counter first |

Each fix is guarded by a regression test, verified to **fail on the old code**.

<details>
<summary><b>🧪 Run the checks yourself</b></summary>

```bash
./scripts/test-report.sh                                          # everything + regenerate the report
cd backend  && ./mvnw spotless:check verify                       # format, tests, coverage
cd frontend && npm run lint && npm run format:check && npm test   # lint, format, tests
```
CI runs all of this on every push, then builds the Docker image and smoke-tests it.
</details>

## ⚡ Performance

Real HTTP against the running server with 10,000 employees, after warm-up ([`benchmark.sh`](backend/scripts/benchmark.sh)):

| Endpoint | p50 | max |
|---|---:|---:|
| Org overview | 14 ms | 19 ms |
| Pay by job title (org-wide) | 13 ms | 18 ms |
| Pay by job title in one country | 4 ms | 8 ms |
| Directory search + sort by USD salary | 9 ms | 11 ms |
| Directory filtered page | 3 ms | 4 ms |

The target was 200 ms, so there's at least 10× headroom. How it would scale to 1M+ employees: [PERFORMANCE.md](docs/PERFORMANCE.md).

## 🧭 Key decisions

| Decision | Why |
|---|---|
| **SQLite** (not Postgres) | Zero-ops and fast enough for 10k rows; tests run on the **same engine** as production. JPA keeps the move to Postgres to a URL and dialect change. |
| **Exact medians in Java** | SQLite has no `MEDIAN`; one narrow projection of 10k rows costs milliseconds. |
| **Sort by USD in SQL** | A `CASE` expression, so the database sorts and paginates across currencies correctly. |
| **Salary changes only via a reasoned endpoint** | Guarantees a complete audit trail. |
| **Static, dated FX rates** | Reports are reproducible; the as-of date is shown in the UI. |
| **React** (the brief suggests Angular for Java roles) | The UI was already built and tested; the API contract is framework-agnostic. |

What's deliberately **out of scope**, and why (auth, payroll, pay-gap analytics, live FX, approvals): [REQUIREMENTS.md](docs/REQUIREMENTS.md).

<details>
<summary><b>🔌 API reference</b></summary>

| Method | Path | Purpose |
|---|---|---|
| `GET` | `/api/employees?search=&country=&department=&job_title=&sort=&order=&page=&page_size=` | Paginated directory |
| `POST` | `/api/employees` | Create |
| `GET` · `PATCH` · `DELETE` | `/api/employees/{id}` | Read · update · delete |
| `POST` | `/api/employees/{id}/salary` | Change salary with a reason |
| `GET` | `/api/employees/{id}/salary-history` | History, newest first |
| `GET` | `/api/insights/overview` | Org KPIs |
| `GET` | `/api/insights/by-country` | Per-country stats |
| `GET` | `/api/insights/by-job-title?country=` | Pay bands by title |
| `GET` | `/api/insights/by-department?country=` | Per-department stats |
| `GET` | `/api/insights/distribution?country=` | Salary histogram |
| `GET` | `/api/meta` · `/api/health` | Filter options · liveness |

Errors are always `{"detail": "message"}`, or for field validation `{"detail": [{"loc": ["body","salary"], "msg": "…"}]}`.
</details>

<details>
<summary><b>🗂️ Project structure</b></summary>

```
├── backend/                         Spring Boot 3.5 · Java 21
│   ├── src/main/java/com/acme/salary/
│   │   ├── domain/                  pure logic: FX rates, statistics
│   │   ├── employee/                entities, search, CRUD + salary rules, REST
│   │   ├── insights/                pay statistics service + REST
│   │   ├── seed/                    deterministic generator + startup seeding
│   │   ├── common/  config/  meta/  errors, web config, filter options
│   ├── src/main/resources/schema.sql
│   └── src/test/java/…              84 tests
├── frontend/                        React 19 · TypeScript · Mantine
│   └── src/{api,lib,components,pages}   58 tests alongside the code
├── docs/                            requirements, design, evidence, test report, demo
├── scripts/test-report.sh           regenerates docs/TEST_REPORT.md
├── Dockerfile · render.yaml · .github/workflows/ci.yml
```
</details>

## 🤖 Built with AI, verified by evidence

Built with **Claude Code** as an agentic pair programmer: requirements first, pure domain logic
first, thin vertical slices committed green, and every claim checked in the running app. The
backend was later rewritten from Python to Java on request, with the same API contract, so the
UI and its tests served as the acceptance suite. Prompts, method and every mistake caught:
[AI_USAGE.md](docs/AI_USAGE.md). The [commit history](https://github.com/SanketDuttaragavi/Employ-salary-management-system-/commits/main) tells the story step by step.
