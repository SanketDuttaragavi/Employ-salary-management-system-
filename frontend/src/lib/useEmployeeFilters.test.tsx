import { act, renderHook } from '@testing-library/react'
import type { ReactNode } from 'react'
import { MemoryRouter, useLocation } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import { toggleSort } from './employeeQuery'
import { useEmployeeFilters } from './useEmployeeFilters'

function setup(initial = '/') {
  const wrapper = ({ children }: { children: ReactNode }) => (
    <MemoryRouter initialEntries={[initial]}>{children}</MemoryRouter>
  )
  return renderHook(() => ({ ...useEmployeeFilters(), search: useLocation().search }), {
    wrapper,
  })
}

describe('useEmployeeFilters', () => {
  it('reads filters from the URL', () => {
    const { result } = setup('/?country=IN&page=3')
    expect(result.current.filters).toMatchObject({ country: 'IN', page: 3 })
  })

  it('keeps both of two updates made before a re-render (the debounced-search race)', () => {
    const { result } = setup()
    const { update } = result.current // the same stale render's callbacks, as a timer would hold
    act(() => {
      update({ country: 'IN' })
      update({ search: 'priya' })
    })
    expect(result.current.filters).toMatchObject({ country: 'IN', search: 'priya' })
    expect(new URLSearchParams(result.current.search).get('country')).toBe('IN')
  })

  it('apply derives from the latest filters', () => {
    const { result } = setup('/?sort=salary_usd')
    act(() => {
      result.current.update({ department: 'Sales' })
      result.current.apply((f) => toggleSort(f, 'salary_usd'))
    })
    expect(result.current.filters).toMatchObject({
      department: 'Sales',
      sort: 'salary_usd',
      order: 'desc',
    })
  })

  it('replace sets exactly the given filters', () => {
    const { result } = setup('/?country=IN&search=x')
    act(() => result.current.replace({ ...result.current.filters, country: undefined }))
    expect(result.current.filters.country).toBeUndefined()
    expect(result.current.filters.search).toBe('x')
  })
})
