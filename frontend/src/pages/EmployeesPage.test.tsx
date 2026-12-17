import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { META, anEmployee, mockFetch, renderWithProviders } from '../test/utils'
import EmployeesPage from './EmployeesPage'

function api(total = 2) {
  const employeeRequests: URL[] = []
  const spy = mockFetch((url) => {
    if (url.pathname === '/api/meta') return { body: META }
    if (url.pathname === '/api/employees') {
      employeeRequests.push(url)
      return {
        body: {
          items: [
            anEmployee(),
            anEmployee({
              id: 2,
              full_name: 'John Smith',
              country: 'US',
              currency: 'USD',
              salary: 120_000,
              salary_usd: 120_000,
            }),
          ],
          total,
          page: Number(url.searchParams.get('page') ?? 1),
          page_size: 25,
        },
      }
    }
    return { status: 404, body: { detail: 'not mocked' } }
  })
  return { spy, employeeRequests }
}

describe('EmployeesPage', () => {
  it('renders employees with local and USD salary', async () => {
    api()
    renderWithProviders(<EmployeesPage />)
    expect(await screen.findByText('Priya Sharma')).toBeInTheDocument()
    expect(screen.getByText('₹2,000,000')).toBeInTheDocument()
    expect(screen.getByText('≈ $24,000')).toBeInTheDocument()
    expect(screen.getByText('2 total')).toBeInTheDocument()
  })

  it('passes URL filters to the API', async () => {
    const { employeeRequests } = api()
    renderWithProviders(<EmployeesPage />, { route: '/?country=IN&sort=salary_usd&order=desc' })
    await screen.findByText('Priya Sharma')
    const params = employeeRequests[0].searchParams
    expect(params.get('country')).toBe('IN')
    expect(params.get('sort')).toBe('salary_usd')
    expect(params.get('order')).toBe('desc')
  })

  it('sorting by a column re-queries the API', async () => {
    const { employeeRequests } = api()
    renderWithProviders(<EmployeesPage />)
    await screen.findByText('Priya Sharma')
    await userEvent.click(screen.getByRole('button', { name: 'Sort by Salary' }))
    await waitFor(() =>
      expect(employeeRequests.at(-1)!.searchParams.get('sort')).toBe('salary_usd'),
    )
  })

  it('debounces search into a single request', async () => {
    const { employeeRequests } = api()
    renderWithProviders(<EmployeesPage />)
    await screen.findByText('Priya Sharma')
    const before = employeeRequests.length
    await userEvent.type(screen.getByLabelText('Search employees'), 'priya')
    await waitFor(() => expect(employeeRequests.at(-1)!.searchParams.get('search')).toBe('priya'))
    expect(employeeRequests.length - before).toBe(1)
  })

  it('shows a pagination summary', async () => {
    api(240)
    renderWithProviders(<EmployeesPage />, { route: '/?page=2' })
    expect(await screen.findByText('Showing 26–50 of 240')).toBeInTheDocument()
  })

  it('shows an empty state', async () => {
    mockFetch((url) =>
      url.pathname === '/api/meta'
        ? { body: META }
        : { body: { items: [], total: 0, page: 1, page_size: 25 } },
    )
    renderWithProviders(<EmployeesPage />, { route: '/?search=zzz' })
    expect(await screen.findByText('No employees match these filters.')).toBeInTheDocument()
  })
})
