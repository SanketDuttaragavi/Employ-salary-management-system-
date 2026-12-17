// Builds docs/TEST_REPORT.md from real tool output (no hand-typed numbers):
//   backend/target/surefire-reports/*.xml   JUnit results
//   backend/target/site/jacoco/jacoco.csv   backend coverage
//   reports/vitest.json                     frontend results
//   reports/frontend-coverage/coverage-summary.json
import { execSync } from 'node:child_process'
import { readFileSync, readdirSync, writeFileSync } from 'node:fs'
import { join, relative } from 'node:path'

const [root, out] = process.argv.slice(2)
const sh = (cmd) => {
  try {
    return execSync(cmd, { cwd: root, stdio: ['ignore', 'pipe', 'pipe'] }).toString().trim()
  } catch {
    return 'unknown'
  }
}
const pct = (covered, total) => (total ? (100 * covered) / total : 0)
const fmtPct = (p) => `${p.toFixed(1)}%`
const bar = (p, width = 20) => {
  const filled = Math.round((p / 100) * width)
  return '`' + '█'.repeat(filled) + '░'.repeat(width - filled) + '`'
}
const secs = (s) => `${s.toFixed(2)} s`
const unescape = (s) =>
  s.replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"').replace(/&amp;/g, '&')

/** Test name -> readable sentence: `rejectsBlankName()` -> "Rejects blank name". */
const humanize = (raw) => {
  // Parameterized: "method(args) display name" -> "display name"
  const name = unescape(raw).replace(/^\w+\([^)]*\)\s+(?=\S)/, '')
  const sentence = /\s/.test(name.replace(/\(.*\)$/, ''))
    ? name // already a display name, e.g. "rejects salary 0"
    : name.replace(/\(.*\)$/, '').replace(/([a-z0-9])([A-Z])/g, '$1 $2').toLowerCase()
  return sentence.charAt(0).toUpperCase() + sentence.slice(1)
}

// ---------- backend: JUnit XML ----------
const surefire = join(root, 'backend/target/surefire-reports')
const backendCases = []
for (const file of readdirSync(surefire).filter((f) => f.endsWith('.xml'))) {
  const xml = readFileSync(join(surefire, file), 'utf8')
  const re = /<testcase name="([^"]*)" classname="([^"]*)" time="([^"]*)"(\/>|>([\s\S]*?)<\/testcase>)/g
  for (const m of xml.matchAll(re)) {
    const body = m[5] ?? ''
    const status = /<(failure|error)/.test(body) ? 'failed' : /<skipped/.test(body) ? 'skipped' : 'passed'
    const [cls, nested] = m[2].split('.').pop().split('$')
    backendCases.push({ cls, nested, name: unescape(m[1]), time: Number(m[3]), status })
  }
}

// ---------- backend: JaCoCo ----------
const jacoco = readFileSync(join(root, 'backend/target/site/jacoco/jacoco.csv'), 'utf8')
  .trim()
  .split('\n')
  .slice(1)
  .map((l) => l.split(','))
  .map((c) => ({
    pkg: c[1].replace('com.acme.salary', '').replace(/^\./, '') || '(root)',
    lineMissed: +c[7], lineCovered: +c[8], branchMissed: +c[5], branchCovered: +c[6],
  }))
const byPkg = new Map()
for (const r of jacoco) {
  const p = byPkg.get(r.pkg) ?? { lm: 0, lc: 0, bm: 0, bc: 0 }
  p.lm += r.lineMissed; p.lc += r.lineCovered; p.bm += r.branchMissed; p.bc += r.branchCovered
  byPkg.set(r.pkg, p)
}
const beTotal = [...byPkg.values()].reduce(
  (a, p) => ({ lm: a.lm + p.lm, lc: a.lc + p.lc, bm: a.bm + p.bm, bc: a.bc + p.bc }),
  { lm: 0, lc: 0, bm: 0, bc: 0 },
)
const beLine = pct(beTotal.lc, beTotal.lc + beTotal.lm)
const beBranch = pct(beTotal.bc, beTotal.bc + beTotal.bm)

// ---------- frontend: Vitest ----------
const vitest = JSON.parse(readFileSync(join(out, 'vitest.json'), 'utf8'))
const frontendFiles = vitest.testResults.map((f) => ({
  file: relative(join(root, 'frontend'), f.name),
  time: (f.endTime - f.startTime) / 1000,
  cases: f.assertionResults.map((a) => ({
    name: [...a.ancestorTitles.slice(1), a.title].join(' › '),
    status: a.status,
    time: (a.duration ?? 0) / 1000,
  })),
}))
const feCov = JSON.parse(readFileSync(join(out, 'frontend-coverage/coverage-summary.json'), 'utf8'))
const feFolders = new Map()
for (const [file, s] of Object.entries(feCov)) {
  if (file === 'total') continue
  const folder = relative(join(root, 'frontend'), file).split('/').slice(0, 2).join('/')
  const f = feFolders.get(folder) ?? { lc: 0, lt: 0, bc: 0, bt: 0 }
  f.lc += s.lines.covered; f.lt += s.lines.total; f.bc += s.branches.covered; f.bt += s.branches.total
  feFolders.set(folder, f)
}
const feLine = feCov.total.lines.pct
const feBranch = feCov.total.branches.pct

// ---------- totals ----------
const count = (cases, s) => cases.filter((c) => c.status === s).length
const beCases = backendCases
const feCases = frontendFiles.flatMap((f) => f.cases)
const beTime = beCases.reduce((a, c) => a + c.time, 0)
const feTime = frontendFiles.reduce((a, f) => a + f.time, 0)
const allPassed = count(beCases, 'failed') + count(feCases, 'failed') === 0
const icon = (s) => (s === 'passed' ? '✅' : s === 'skipped' ? '⏭️' : '❌')

// ---------- markdown ----------
const L = []
const commit = sh('git rev-parse --short HEAD')
const date = new Date().toISOString().replace('T', ' ').slice(0, 16) + ' UTC'
L.push('# 🧪 Test Report', '')
L.push('> **Generated, not hand-written.** Produced by `./scripts/test-report.sh` from JUnit XML,')
L.push('> JaCoCo, and Vitest JSON output. Re-run it to reproduce every number on this page.', '')
L.push('| | |', '|---|---|')
L.push(`| **Result** | ${allPassed ? '✅ **All tests passed**' : '❌ **Failures present**'} |`)
L.push(`| **Code commit** | \`${commit}\` |`)
L.push(`| **Generated** | ${date} |`)
L.push(`| **Environment** | ${sh("java -version 2>&1 | grep -v '^Picked up' | head -1").replace(/"/g, '')} · Node ${process.version} |`, '')

L.push('## Summary', '')
L.push('| Suite | Tests | ✅ Passed | ❌ Failed | ⏭️ Skipped | Time | Line coverage | Branch coverage |')
L.push('|---|---:|---:|---:|---:|---:|---:|---:|')
L.push(
  `| **Backend** · JUnit 5 + MockMvc | ${beCases.length} | ${count(beCases, 'passed')} | ${count(beCases, 'failed')} | ${count(beCases, 'skipped')} | ${secs(beTime)} | **${fmtPct(beLine)}** | ${fmtPct(beBranch)} |`,
)
L.push(
  `| **Frontend** · Vitest + Testing Library | ${feCases.length} | ${count(feCases, 'passed')} | ${count(feCases, 'failed')} | ${count(feCases, 'skipped')} | ${secs(feTime)} | **${fmtPct(feLine)}** | ${fmtPct(feBranch)} |`,
)
L.push(
  `| **Total** | **${beCases.length + feCases.length}** | **${count(beCases, 'passed') + count(feCases, 'passed')}** | **${count(beCases, 'failed') + count(feCases, 'failed')}** | ${count(beCases, 'skipped') + count(feCases, 'skipped')} | ${secs(beTime + feTime)} | | |`,
  '',
)
L.push('_Times are the sum of test execution; backend excludes the one-off Spring context start (~3 s)._')
L.push('_Coverage excludes only the two entry points (`SalaryApplication.main`, `src/main.tsx`) and test helpers._', '')

L.push('## Backend coverage by package', '')
L.push('| Package | Lines | | Branches |', '|---|---:|---|---:|')
for (const [pkg, p] of [...byPkg.entries()].sort()) {
  const lp = pct(p.lc, p.lc + p.lm)
  const bp = p.bc + p.bm ? fmtPct(pct(p.bc, p.bc + p.bm)) : '—'
  L.push(`| \`${pkg}\` | ${fmtPct(lp)} | ${bar(lp)} | ${bp} |`)
}
L.push(`| **Total** | **${fmtPct(beLine)}** | ${bar(beLine)} | **${fmtPct(beBranch)}** |`, '')

L.push('## Frontend coverage by folder', '')
L.push('| Folder | Lines | | Branches |', '|---|---:|---|---:|')
for (const [folder, f] of [...feFolders.entries()].sort()) {
  const lp = pct(f.lc, f.lt)
  L.push(`| \`${folder}\` | ${fmtPct(lp)} | ${bar(lp)} | ${f.bt ? fmtPct(pct(f.bc, f.bt)) : '—'} |`)
}
L.push(`| **Total** | **${fmtPct(feLine)}** | ${bar(feLine)} | **${fmtPct(feBranch)}** |`, '')
L.push(
  '_Pure logic (`src/lib`) is near-fully covered; page components are covered by behaviour-level',
  'tests of the important flows rather than chasing every render branch._',
  '',
)

L.push('## Every test case', '')
L.push('### Backend', '')
const classes = new Map()
for (const c of beCases) {
  if (!classes.has(c.cls)) classes.set(c.cls, [])
  classes.get(c.cls).push(c)
}
for (const [cls, cases] of [...classes.entries()].sort()) {
  const t = cases.reduce((a, c) => a + c.time, 0)
  L.push(`<details><summary><b>${cls}</b> — ${count(cases, 'passed')}/${cases.length} passed · ${secs(t)}</summary>`, '')
  L.push('| | Test | Time |', '|---|---|---:|')
  for (const c of cases.sort((a, b) => (a.nested ?? '').localeCompare(b.nested ?? ''))) {
    const group = c.nested ? `**${c.nested}** › ` : ''
    L.push(`| ${icon(c.status)} | ${group}${humanize(c.name)} | ${(c.time * 1000).toFixed(0)} ms |`)
  }
  L.push('', '</details>', '')
}
L.push('### Frontend', '')
for (const f of frontendFiles.sort((a, b) => a.file.localeCompare(b.file))) {
  L.push(`<details><summary><b>${f.file}</b> — ${count(f.cases, 'passed')}/${f.cases.length} passed · ${secs(f.time)}</summary>`, '')
  L.push('| | Test | Time |', '|---|---|---:|')
  for (const c of f.cases) {
    L.push(`| ${icon(c.status)} | ${c.name} | ${(c.time * 1000).toFixed(0)} ms |`)
  }
  L.push('', '</details>', '')
}

L.push('## How to reproduce', '', '```bash', './scripts/test-report.sh   # runs everything and rewrites this file', '```', '')
L.push('Raw artefacts after a run: `backend/target/surefire-reports/`, `backend/target/site/jacoco/index.html`,')
L.push('`reports/vitest.json`, `reports/frontend-coverage/`.', '')

writeFileSync(join(root, 'docs/TEST_REPORT.md'), L.join('\n'))

// Machine-readable summary for the README badges.
const summary = {
  backend: { tests: beCases.length, passed: count(beCases, 'passed'), line: +beLine.toFixed(1), branch: +beBranch.toFixed(1) },
  frontend: { tests: feCases.length, passed: count(feCases, 'passed'), line: +feLine.toFixed(1), branch: +feBranch.toFixed(1) },
  commit,
  generated: date,
}
writeFileSync(join(root, 'docs/test-summary.json'), JSON.stringify(summary, null, 2) + '\n')
console.log(JSON.stringify(summary))
