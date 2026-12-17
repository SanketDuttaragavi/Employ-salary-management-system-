import { describe, expect, it } from 'vitest'
import {
  DEFAULT_FILTERS,
  parseFilters,
  toSearchParams,
  toggleSort,
  updateFilters,
} from './employeeQuery'

describe('parseFilters', () => {
  it('returns defaults for an empty query string', () => {
    expect(parseFilters(new URLSearchParams())).toEqual(DEFAULT_FILTERS)
  })

  it('reads filters, sort and paging', () => {
    const f = parseFilters(
      new URLSearchParams('search=ana&country=IN&sort=salary_usd&order=desc&page=3&page_size=50'),
    )
    expect(f).toMatchObject({
      search: 'ana',
      country: 'IN',
      sort: 'salary_usd',
      order: 'desc',
      page: 3,
      page_size: 50,
    })
  })

  it('ignores invalid values instead of sending them to the API', () => {
    const f = parseFilters(
      new URLSearchParams('sort=password&order=sideways&page=-2&page_size=abc'),
    )
    expect(f).toEqual(DEFAULT_FILTERS)
  })

  it('caps the page size', () => {
    expect(parseFilters(new URLSearchParams('page_size=5000')).page_size).toBe(100)
  })
})

describe('toSearchParams', () => {
  it('omits defaults to keep URLs short, and round-trips', () => {
    const f = { ...DEFAULT_FILTERS, country: 'US', page: 2 }
    const qs = toSearchParams(f)
    expect(Object.fromEntries(qs)).toEqual({ country: 'US', page: '2' })
    expect(parseFilters(qs)).toEqual(f)
  })
})

describe('updateFilters', () => {
  const onPage5 = { ...DEFAULT_FILTERS, page: 5 }

  it('resets to page 1 when a filter changes', () => {
    expect(updateFilters(onPage5, { country: 'IN' }).page).toBe(1)
  })

  it('keeps the requested page when paging', () => {
    expect(updateFilters(onPage5, { page: 6 }).page).toBe(6)
  })
})

describe('toggleSort', () => {
  it('toggles direction on the same column', () => {
    const asc = toggleSort(DEFAULT_FILTERS, 'full_name')
    expect(asc.order).toBe('desc')
    expect(toggleSort(asc, 'full_name').order).toBe('asc')
  })

  it('starts a new column ascending', () => {
    const desc = { ...DEFAULT_FILTERS, order: 'desc' as const }
    expect(toggleSort(desc, 'salary_usd')).toMatchObject({ sort: 'salary_usd', order: 'asc' })
  })
})
