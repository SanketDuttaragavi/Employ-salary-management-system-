import { MantineProvider } from '@mantine/core'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import type { ReactElement } from 'react'
import { MemoryRouter } from 'react-router-dom'
import { vi } from 'vitest'
import type { Employee } from '../api/types'

export function renderWithProviders(ui: ReactElement, { route = '/' } = {}) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={client}>
      <MantineProvider env="test">
        <MemoryRouter initialEntries={[route]}>{ui}</MemoryRouter>
      </MantineProvider>
    </QueryClientProvider>,
  )
}

type Handler = (url: URL, init?: RequestInit) => { status?: number; body?: unknown }

/** Route-based fetch mock; returns the spy so tests can assert on requests. */
export function mockFetch(handler: Handler) {
  return vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
    const url = new URL(String(input), 'http://localhost')
    const { status = 200, body } = handler(url, init)
    return new Response(status === 204 ? null : JSON.stringify(body), {
      status,
      headers: { 'Content-Type': 'application/json' },
    })
  })
}

export const anEmployee = (overrides: Partial<Employee> = {}): Employee => ({
  id: 1,
  employee_code: 'ACME-000001',
  full_name: 'Priya Sharma',
  email: 'priya.sharma@acme.example',
  job_title: 'Software Engineer',
  department: 'Engineering',
  country: 'IN',
  currency: 'INR',
  salary: 2_000_000,
  salary_usd: 24_000,
  hire_date: '2021-04-01',
  ...overrides,
})

export const META = {
  countries: [
    { code: 'IN', name: 'India', currency: 'INR', usd_per_unit: 0.012 },
    { code: 'US', name: 'United States', currency: 'USD', usd_per_unit: 1 },
  ],
  departments: ['Engineering', 'Sales'],
  job_titles: ['Software Engineer'],
  fx_rates_as_of: '2026-12-01',
}
