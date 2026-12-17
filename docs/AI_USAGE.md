# How AI was used

This project was built with **Claude Code** (an agentic coding tool) working in the
repository: it planned, wrote code, ran the tests, linters and the app, and committed
incrementally. The human set the goal and constraints and steered direction. This document
records *how* the AI was steered and checked, because the point is not that code was
generated but that it is correct.

## Prompts (human → AI)
1. The assignment brief itself (goal, persona, requirements, tech constraints, "incremental
   commits", "artifacts").
2. "How to run a project on my laptop" → run instructions.
3. **"Please write a code in java not in the python"** → the backend was rewritten in Spring
   Boot. The commit history shows the Python version first, then the Java rewrite.

## Working method
1. **Requirements before code.** The first commit is `docs/REQUIREMENTS.md` + `docs/DESIGN.md`.
2. **Pure core first.** Currency conversion and statistics were written as I/O-free code with
   exhaustive unit tests before any endpoint used them (in both the Python and Java versions).
3. **Thin vertical slices, each committed green**: CRUD + history → insights → seed → UI →
   tests → deploy → docs. Each commit passed formatting, linting and tests.
4. **Keep the contract, swap the implementation.** For the Java rewrite the REST contract was
   kept byte-compatible (snake_case JSON, error shape, status codes), the Python API tests were
   ported to JUnit/MockMvc first-class, and the *unchanged* React app and its tests were then run
   against the new backend as the acceptance check.
5. **Verify in the real app, not just tests.** Both servers were started and the UI was driven
   with Playwright. The demo video is the same script (`docs/demo/record-demo.cjs`), which also
   asserts outcomes, so it doubles as an end-to-end smoke test.
6. **Check library versions instead of trusting memory.** Mantine 9 exports were introspected
   before use; for Spring, Boot 3.5 was chosen over the newer 4.x deliberately (see DESIGN.md).

## Mistakes caught by the process (not by luck)
| Where | What went wrong | Caught by |
|---|---|---|
| **Frontend (race)** | A pending debounced search could overwrite a filter picked in the meantime: in a demo run the country filter vanished and a salary change landed on the wrong employee. React-router's functional `setSearchParams` has the same flaw. Fixed with a hook that applies changes to the latest requested filters; a regression test fails on the old code. | Running the scripted E2E demo, then inspecting the recorded video frame by frame |
| Frontend validation | An empty salary said "must be a positive whole number" instead of "Salary is required". | Component test for the create form |
| React hooks | A helper named `insight()` called `useQuery` (rules of hooks); later, a ref read during render. | `oxlint` react rules |
| Java: SQLite ids | After a data reset, SQLite's `AUTOINCREMENT` counter kept counting, so new employees would not continue from ACME-010001. Reset now clears `sqlite_sequence`. | Writing a test that deliberately advanced the counter first |
| Java: money | Jackson silently truncates `100000.5` to an integer by default. Now rejected (422). | Writing the "fractional salary" test |
| Java: validation | Class-level `@Validated` made Spring use AOP validation (500 instead of 422 for `page_size=10000`). | API test |
| Java: SPA | `/` was a 404 when serving the React build (Spring skips the resolver for an empty path). | SPA serving test, then curl against the real jar |
| Tests | MockMvc `get(String)` treats the URL as a template and double-encodes `%20`; JSON-path list matching quirk. Both were test bugs, fixed in the tests, not the code. | Failing tests, judged case by case |
| Python version | Unclosed DB connections (ResourceWarnings); unknown `/api/*` returning `index.html`; WAL files committed. | Test output, review, `git status` |

## Where human judgement matters most (review checklist)
- Business rules in `employee/EmployeeService.java` (currency from country, salary only changes
  with a reason, relocation across currencies requires a new salary).
- The currency rule for insights: local currency within a country, USD across countries.
- What was deliberately left out (REQUIREMENTS.md), e.g. pay-gap analytics on sensitive data.
- Static FX rates in `domain/Currencies.java` are illustrative, not authoritative.
- UI framework: the brief suggests Angular for Java roles; this submission keeps React (see
  DESIGN.md trade-offs).
