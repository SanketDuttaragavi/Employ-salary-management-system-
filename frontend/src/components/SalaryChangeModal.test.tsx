import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { anEmployee, mockFetch, renderWithProviders } from '../test/utils'
import SalaryChangeModal from './SalaryChangeModal'

describe('SalaryChangeModal', () => {
  it('applies a quick raise and shows the delta', async () => {
    renderWithProviders(<SalaryChangeModal employee={anEmployee()} onClose={() => {}} />)
    await userEvent.click(screen.getByRole('button', { name: '+5%' }))
    expect(screen.getByLabelText(/New annual salary/)).toHaveValue('2,100,000')
    expect(screen.getByText('+5.0% (₹100,000)')).toBeInTheDocument()
  })

  it('requires a reason before calling the API', async () => {
    const spy = mockFetch(() => ({ body: {} }))
    renderWithProviders(<SalaryChangeModal employee={anEmployee()} onClose={() => {}} />)
    await userEvent.click(screen.getByRole('button', { name: '+3%' }))
    await userEvent.click(screen.getByRole('button', { name: 'Save salary' }))
    expect(await screen.findByText('Reason is required')).toBeInTheDocument()
    expect(spy).not.toHaveBeenCalled()
  })

  it('rejects an unchanged salary', async () => {
    renderWithProviders(<SalaryChangeModal employee={anEmployee()} onClose={() => {}} />)
    await userEvent.click(screen.getByRole('button', { name: 'Save salary' }))
    expect(await screen.findByText('Salary is unchanged')).toBeInTheDocument()
  })

  it('submits the change and closes', async () => {
    const spy = mockFetch(() => ({ body: anEmployee({ salary: 2_200_000 }) }))
    const onClose = vi.fn()
    renderWithProviders(<SalaryChangeModal employee={anEmployee()} onClose={onClose} />)
    await userEvent.click(screen.getByRole('button', { name: '+10%' }))
    await userEvent.type(screen.getByPlaceholderText('e.g. Annual review'), 'Promotion')
    await userEvent.click(screen.getByRole('button', { name: 'Save salary' }))

    await waitFor(() => expect(onClose).toHaveBeenCalled())
    const [url, init] = spy.mock.calls[0]
    expect(String(url)).toBe('/api/employees/1/salary')
    expect(JSON.parse(String(init!.body))).toMatchObject({ salary: 2_200_000, reason: 'Promotion' })
  })

  it('shows the API error and stays open', async () => {
    mockFetch(() => ({
      status: 422,
      body: { detail: 'Effective date cannot be before the hire date' },
    }))
    const onClose = vi.fn()
    renderWithProviders(<SalaryChangeModal employee={anEmployee()} onClose={onClose} />)
    await userEvent.click(screen.getByRole('button', { name: '+3%' }))
    await userEvent.type(screen.getByPlaceholderText('e.g. Annual review'), 'Annual review')
    await userEvent.click(screen.getByRole('button', { name: 'Save salary' }))
    expect(await screen.findByText(/cannot be before the hire date/)).toBeInTheDocument()
    expect(onClose).not.toHaveBeenCalled()
  })
})
