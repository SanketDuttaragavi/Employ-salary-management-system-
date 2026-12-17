# How AI was used

This project was built with **Claude Code** (an agentic coding tool) working in the
repository: it planned, wrote code, ran the tests, linters and the app, and committed
incrementally. The human's role was to set the goal and constraints (the assignment brief)
and review the result. This document records *how* the AI was steered and checked, because
the point is not that code was generated but that it is correct.

## Prompt
The assignment brief itself was the initial prompt (goal, persona, requirements, tech
constraints, "incremental commits", "artifacts"). No further hand-written code was supplied.

## Working method the agent followed
1. **Requirements before code.** The first commit is `docs/REQUIREMENTS.md` + `docs/DESIGN.md`:
   scope, explicit non-goals with reasons, data model and API. Code was written against that.
2. **Pure core first.** Currency conversion and statistics (median, percentiles, histogram)
   were written as I/O-free functions with exhaustive unit tests before any endpoint used them.
3. **Thin vertical slices, each committed green**: CRUD + history → insights → seed →
   UI → tests → deploy. Every commit ran `ruff`, `pytest`, `oxlint`, `tsc`, `prettier`, `vitest`.
4. **Verify in the real app, not just tests.** The agent ran both servers and drove the UI with
   Playwright, inspecting screenshots, before calling the UI done. The demo video is the same
   technique, scripted (`docs/demo/record-demo.cjs`), so it is reproducible.
5. **Check unfamiliar library versions instead of trusting memory.** Mantine 9 was newer than the
   agent's prior knowledge, so it introspected the installed package's exports before using them,
   and used Mantine's documented `env="test"` mode for component tests.

## Mistakes caught by the process (not by luck)
| Where | What went wrong | Caught by |
|---|---|---|
| Frontend validation | An empty salary field said "must be a positive whole number" instead of "Salary is required". | Component test for the create form |
| React hooks | A query helper named `insight()` called `useQuery` — violates the rules of hooks. | `oxlint` (react-hooks rule) |
| Backend tests | In-memory SQLite engines were never disposed (ResourceWarnings). Added an app lifespan that disposes the engine. | Reading test output, then `-W error::ResourceWarning` |
| SPA serving | Path-traversal check compared against an unresolved path; unknown `/api/*` routes would have returned `index.html` with 200. | Review while writing deploy step; now covered by `tests/test_app.py` |
| Run command | `uvicorn app.main:app` failed — the app is a factory. Documented `--factory`. | Running the server |
| Repo hygiene | SQLite WAL files were committed once; removed and ignored. | Reviewing `git status` |
| Tests | A URL test asserted query-param order (an implementation detail); made order-independent. | Failing test, judged as test bug not code bug |

## Where human judgement matters most (review checklist)
- Business rules encoded in `backend/app/services/employees.py` (currency from country,
  salary only changes with a reason, relocation across currencies requires a new salary).
- The currency rule for insights: local currency within a country, USD across countries.
- What was deliberately left out (REQUIREMENTS.md) — e.g. pay-gap analytics on sensitive data.
- Static FX rates in `backend/app/domain/currency.py` are illustrative, not authoritative.
