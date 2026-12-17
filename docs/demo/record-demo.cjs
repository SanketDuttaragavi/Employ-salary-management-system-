/**
 * Records the product walkthrough video with Playwright.
 *
 *   backend:  cd backend && mvn spring-boot:run   (seeds 10,000 employees on first start)
 *   frontend: cd frontend && npm run dev
 *   then:     node docs/demo/record-demo.cjs   (needs the `playwright` package)
 *
 * Captions are injected into the page so the video explains itself without narration.
 * The script also asserts key outcomes, so it doubles as an end-to-end smoke test.
 */
const { chromium } = require('playwright')
const path = require('path')

const BASE = process.env.BASE_URL || 'http://localhost:5173'
const OUT = path.join(__dirname, 'raw')
const SIZE = { width: 1440, height: 900 }

async function caption(page, text) {
  await page.evaluate((t) => {
    let el = document.getElementById('demo-caption')
    if (!el) {
      el = document.createElement('div')
      el.id = 'demo-caption'
      Object.assign(el.style, {
        position: 'fixed', left: '50%', bottom: '28px', transform: 'translateX(-50%)',
        background: 'rgba(20,20,35,.88)', color: '#fff', padding: '12px 22px',
        borderRadius: '10px', font: '600 18px/1.35 system-ui, sans-serif', zIndex: 100000,
        maxWidth: '900px', textAlign: 'center', pointerEvents: 'none',
      })
      document.body.appendChild(el)
    }
    el.textContent = t
  }, text)
}

const pause = (page, ms = 1800) => page.waitForTimeout(ms)

;(async () => {
  const browser = await chromium.launch()
  const context = await browser.newContext({ viewport: SIZE, recordVideo: { dir: OUT, size: SIZE } })
  const page = await context.newPage()

  // 1. Directory
  await page.goto(`${BASE}/employees`)
  await page.waitForSelector('tbody tr')
  await caption(page, 'ACME Salary Management — 10,000 employees across 12 countries, paginated server-side')
  await pause(page, 3000)

  await caption(page, 'Search by name, email or employee code (debounced)')
  await page.getByLabel('Search employees').pressSequentially('sharma', { delay: 120 })
  await pause(page, 2200)

  await caption(page, 'Filter by country / department / job title — the view is stored in the URL, so it can be shared')
  await page.getByLabel('Search employees').fill('')
  await page.getByLabel('Country filter', { exact: true }).first().click()
  await page.getByRole('option', { name: 'India' }).click()
  await pause(page, 1000)
  await page.getByLabel('Job title filter', { exact: true }).first().click()
  await page.getByRole('option', { name: 'Software Engineer', exact: true }).click()
  // Guard: both filters must survive the pending debounced search (regression check).
  await page.waitForURL(/country=IN.*job_title=Software/)
  await pause(page, 1500)
  await caption(page, 'Sort by salary — normalised to USD in SQL so mixed currencies sort correctly')
  await page.getByRole('button', { name: 'Sort by Salary' }).click()
  await pause(page, 800)
  await page.getByRole('button', { name: 'Sort by Salary' }).click()
  await pause(page, 2200)

  // 2. Details + salary change
  await caption(page, 'Open an employee: profile and full salary history with % change per step')
  await page.locator('tbody tr').first().click()
  const opened = await page.getByRole('dialog').innerText()
  if (!opened.includes('India')) throw new Error('Expected an employee in India, got: ' + opened)
  await pause(page, 3000)

  await caption(page, 'Change salary: quick raises, live delta, and a mandatory reason for the audit trail')
  await page.getByRole('button', { name: 'Change salary' }).click()
  await pause(page, 800)
  await page.getByRole('button', { name: '+5%' }).click()
  await pause(page, 1200)
  await page.getByPlaceholder('e.g. Annual review').pressSequentially('Annual review', { delay: 60 })
  await page.keyboard.press('Escape') // close autocomplete dropdown
  await pause(page, 800)
  await page.getByRole('button', { name: 'Save salary' }).click()
  await caption(page, 'Saved — the history timeline updates immediately')
  await page.getByRole('dialog').getByText('Annual review').first().waitFor()
  await pause(page, 3000)
  await page.keyboard.press('Escape')
  await pause(page, 600)

  // 3. Create employee
  await page.goto(`${BASE}/employees`)
  await page.waitForSelector('tbody tr')
  await caption(page, 'Add an employee — currency is derived from the country, never typed by hand')
  await page.getByRole('button', { name: 'Add employee' }).click()
  await pause(page, 600)
  const dialog = page.getByRole('dialog')
  await dialog.getByLabel('Full name').pressSequentially('Ada Lovelace', { delay: 40 })
  await dialog.getByLabel('Work email').pressSequentially('ada.lovelace@acme.example', { delay: 25 })
  await dialog.getByLabel('Job title').first().fill('Staff Engineer')
  await dialog.getByLabel('Department').first().fill('Engineering')
  await page.keyboard.press('Escape')
  await dialog.getByLabel('Country').first().click()
  await page.getByRole('option', { name: 'United Kingdom (GBP)' }).click()
  await dialog.getByLabel('Hire date').fill('2024-03-01')
  await dialog.getByLabel(/Annual salary/).pressSequentially('115000', { delay: 50 })
  await pause(page, 1500)
  await dialog.getByRole('button', { name: 'Add employee' }).click()
  await pause(page, 2500)

  // 4. Insights
  await page.getByText('Pay insights').click()
  await page.waitForSelector('text=By country')
  await pause(page, 1000)
  await caption(page, 'Pay insights: org KPIs in USD (static, dated FX rates for reproducible numbers)')
  await pause(page, 3000)
  await caption(page, 'By country: local-currency and USD medians, ranges and payroll')
  await page.mouse.wheel(0, 350)
  await pause(page, 3000)
  await caption(page, 'Click a country to focus: job-title pay bands switch to local currency')
  await page.getByRole('row', { name: /India INR/ }).click()
  await pause(page, 1200)
  await page.mouse.wheel(0, 650)
  await pause(page, 3500)
  await caption(page, 'Pay band = min–max line, middle 50% bar, median tick — answers "what do we pay an X in Y?"')
  await page.locator('tbody tr').filter({ hasText: 'Software Engineer' }).last().hover()
  await pause(page, 3500)
  await page.mouse.wheel(0, 1400)
  await caption(page, 'Median by department and the salary distribution for the focused country')
  await pause(page, 4000)

  await context.close() // flushes the video
  await browser.close()
  console.log('video written to', OUT)
})()
