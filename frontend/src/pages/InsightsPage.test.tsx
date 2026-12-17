import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { META, mockFetch, renderWithProviders } from '../test/utils'
import InsightsPage from './InsightsPage'

const stats = (median: number, headcount = 10) => ({
  headcount,
  min: median * 0.5,
  max: median * 2,
  mean: median,
  median,
  p25: median * 0.8,
  p75: median * 1.2,
})

function api() {
  const requests: URL[] = []
  mockFetch((url) => {
    requests.push(url)
    const country = url.searchParams.get('country')
    const currency = country === 'IN' ? 'INR' : 'USD'
    switch (url.pathname) {
      case '/api/meta':
        return { body: META }
      case '/api/insights/overview':
        return {
          body: {
            headcount: 10000,
            countries: 2,
            departments: 2,
            job_titles: 1,
            total_payroll_usd: 751_200_000,
            salary_usd: stats(68_340, 10000),
            fx_rates_as_of: '2026-12-01',
          },
        }
      case '/api/insights/by-country':
        return {
          body: [
            {
              country: 'IN',
              country_name: 'India',
              currency: 'INR',
              local: stats(2_400_000),
              usd: stats(28_800),
              total_payroll_usd: 1_000_000,
            },
          ],
        }
      case '/api/insights/by-job-title':
        return {
          body: [
            {
              key: 'Software Engineer',
              currency,
              stats: stats(country ? 1_900_000 : 86_000),
            },
          ],
        }
      case '/api/insights/by-department':
        return { body: [{ key: 'Engineering', currency, stats: stats(90_000) }] }
      case '/api/insights/distribution':
        return { body: { currency, bucket_size: 20000, buckets: [] } }
    }
    return { status: 404, body: { detail: 'not mocked' } }
  })
  return requests
}

describe('InsightsPage', () => {
  it('shows org KPIs in USD', async () => {
    api()
    renderWithProviders(<InsightsPage />)
    expect(await screen.findByText('10,000')).toBeInTheDocument()
    expect(screen.getByText('$751.2M')).toBeInTheDocument()
    expect(screen.getByText('$68,340')).toBeInTheDocument()
    expect(screen.getByText('Pay across the org (USD)')).toBeInTheDocument()
    expect((await screen.findAllByText('$86,000')).length).toBeGreaterThan(0)
  })

  it('clicking a country focuses job-title stats on it, in local currency', async () => {
    const requests = api()
    renderWithProviders(<InsightsPage />)
    await userEvent.click(await screen.findByRole('row', { name: /India INR/ }))

    expect(await screen.findByText('Pay in India')).toBeInTheDocument()
    expect((await screen.findAllByText('₹1,900,000')).length).toBeGreaterThan(0)
    await waitFor(() =>
      expect(
        requests.some(
          (u) =>
            u.pathname === '/api/insights/by-job-title' && u.searchParams.get('country') === 'IN',
        ),
      ).toBe(true),
    )
  })
})
