import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { META, anEmployee, mockFetch, renderWithProviders } from '../test/utils'
import EmployeeFormModal from './EmployeeFormModal'

const metaOnly = (url: URL) => (url.pathname === '/api/meta' ? { body: META } : { body: {} })

describe('EmployeeFormModal', () => {
  it('validates required fields on create without calling the API', async () => {
    const spy = mockFetch(metaOnly)
    renderWithProviders(<EmployeeFormModal opened onClose={() => {}} />)
    await userEvent.click(await screen.findByRole('button', { name: 'Add employee' }))
    expect(await screen.findByText('Name is required')).toBeInTheDocument()
    expect(screen.getByText('Salary is required')).toBeInTheDocument()
    expect(spy.mock.calls.every(([u]) => String(u) === '/api/meta')).toBe(true)
  })

  it('hides salary when editing (salary changes go through the reasoned flow)', async () => {
    mockFetch(metaOnly)
    renderWithProviders(<EmployeeFormModal opened employee={anEmployee()} onClose={() => {}} />)
    await screen.findByDisplayValue('Priya Sharma')
    expect(screen.queryByLabelText(/Annual salary/)).not.toBeInTheDocument()
  })

  it('asks for a new salary when relocating to a different currency, and sends only changes', async () => {
    const spy = mockFetch((url, init) =>
      init?.method === 'PATCH' ? { body: anEmployee({ country: 'US' }) } : metaOnly(url),
    )
    const onClose = vi.fn()
    renderWithProviders(<EmployeeFormModal opened employee={anEmployee()} onClose={onClose} />)
    await screen.findByDisplayValue('Priya Sharma')
    // wait until the country options from /api/meta are loaded
    await waitFor(() => expect(screen.getByDisplayValue('India (INR)')).toBeInTheDocument())

    const country = screen.getByDisplayValue('India (INR)')
    await userEvent.clear(country)
    await userEvent.type(country, 'United')
    await userEvent.click(await screen.findByRole('option', { name: 'United States (USD)' }))

    const salary = await screen.findByLabelText(/Annual salary \(USD\)/)
    expect(screen.getByText(/recorded as a relocation/)).toBeInTheDocument()
    await userEvent.clear(salary)
    await userEvent.type(salary, '90000')
    await userEvent.click(screen.getByRole('button', { name: 'Save changes' }))

    await waitFor(() => expect(onClose).toHaveBeenCalled())
    const patch = spy.mock.calls.find(([, init]) => init?.method === 'PATCH')!
    expect(String(patch[0])).toBe('/api/employees/1')
    expect(JSON.parse(String(patch[1]!.body))).toEqual({ country: 'US', salary: 90_000 })
  })
})
