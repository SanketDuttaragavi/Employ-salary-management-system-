import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import App from './App'
import { META, mockFetch, renderWithProviders } from './test/utils'

function api() {
  mockFetch((url) => {
    if (url.pathname === '/api/meta') return { body: META }
    if (url.pathname === '/api/employees')
      return { body: { items: [], total: 0, page: 1, page_size: 25 } }
    return { status: 404, body: { detail: 'not mocked' } }
  })
}

describe('App routing', () => {
  it('opens the employee directory at the root URL', async () => {
    api()
    renderWithProviders(<App />, { route: '/' })
    expect(await screen.findByRole('heading', { name: 'Employees' })).toBeInTheDocument()
  })

  it('redirects unknown URLs to the directory', async () => {
    api()
    renderWithProviders(<App />, { route: '/no-such-page' })
    expect(await screen.findByRole('heading', { name: 'Employees' })).toBeInTheDocument()
  })

  it('navigates to pay insights from the sidebar', async () => {
    api()
    renderWithProviders(<App />, { route: '/employees' })
    await userEvent.click(screen.getByText('Pay insights'))
    expect(await screen.findByRole('heading', { name: 'Pay insights' })).toBeInTheDocument()
  })
})
