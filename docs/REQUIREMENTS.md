# Salary Management — Requirements (one page)

## Goal
Replace ACME's spreadsheet-based salary management with a web application that lets an
**HR Manager** (a) maintain salary data for ~10,000 employees across multiple countries and
(b) answer *"how does the org pay people?"* without building pivot tables by hand.

Success looks like: the HR Manager can find any employee in seconds, change a salary with
an audit trail, and see pay statistics by country, job title and department — in local
currency and normalised to USD — from one screen.

## Users
Single persona: the HR Manager. They are domain experts, not engineers; they think in
"country", "job title", "department", "annual salary", and they care about *correctness*
and *traceability* of every salary change.

## Scope & features (in)
| # | Feature | Why |
|---|---------|-----|
| F1 | **Employee directory**: server-side paginated table; search by name / email / employee code; filter by country, department, job title; sort by name, salary, hire date. | 10k rows is too many to scroll; finding a person is the most frequent task. |
| F2 | **Create / edit / delete employee** with validation (unique email & code, positive salary, currency derived from country). | Core CRUD replacing the spreadsheet rows. |
| F3 | **Salary change with reason + history** (every change is appended to a `salary_history` table and visible per employee). | Excel loses *why* and *when* a salary changed; this is the biggest qualitative win. |
| F4 | **Insights — org overview**: headcount, countries, total annual payroll (USD), median & average salary (USD). | The "one glance" view for leadership questions. |
| F5 | **Insights — by country**: headcount, min / max / avg / median salary, in local currency and USD. | Pay must be compared in local currency within a country. |
| F6 | **Insights — by job title (within a country)**: min / max / avg / median, headcount. | "What do we pay a Software Engineer in India?" — the canonical question. |
| F7 | **Insights — by department** (USD normalised) and **salary distribution** histogram (USD bands). | Spot outliers and the overall shape of pay. |
| F8 | **Seed script** generating 10,000 realistic, deterministic employees (+ initial salary history). | Required; determinism makes demos and tests reproducible. |

## Deliberately out of scope (and why)
| Left out | Reasoning |
|----------|-----------|
| Authentication / RBAC / multi-tenant | Single persona; adds a lot of surface with no insight into the core problem. Designed so an auth middleware can be added at the API boundary. Called out as the #1 item before production. |
| Live FX rates | A static, dated FX table (`backend/src/main/java/com/acme/salary/domain/Currencies.java`) gives deterministic, explainable numbers. Live rates make reports drift day-to-day and add an external dependency. |
| Payroll processing (tax, deductions, payslips, bonuses, equity) | That is a payroll system, not salary *management*. Base annual salary is the unit HR reasons about. |
| Gender / ethnicity pay-gap analytics | Requires collecting sensitive personal data with legal (GDPR) implications; should be a conscious product decision, not a side feature. The insight engine is generic so a dimension can be added later. |
| Bulk Excel import/export | Valuable for migration, but the seed script proves bulk ingestion; CSV import is the first follow-up. |
| Approval workflows for salary changes | Needs multiple personas (manager, finance). The history table is the foundation for it. |
| Soft delete / archival | Hard delete keeps the model simple; history rows cascade. Noted as a follow-up for compliance. |

## Non-functional requirements
- **Performance**: directory page and every insight endpoint respond in < 200 ms on 10k employees with SQLite (measured in `docs/PERFORMANCE.md`).
- **Correctness**: money stored as integers (whole currency units); medians computed exactly; currency is derived from country, never typed free-hand.
- **Quality**: fast deterministic unit + API tests (real SQLite, isolated per test), typed code, formatting and linting enforced in CI.
- **Deployability**: single Docker image serving API + built UI.
