/**
 * Directory state lives in the URL (?search=&country=&page=…) so a filtered view can be
 * bookmarked or shared with a colleague, and the back button works. These pure functions
 * convert between URLSearchParams and a typed filter object.
 */
import type { SortField } from '../api/types'

export interface EmployeeFilters {
  search?: string
  country?: string
  department?: string
  job_title?: string
  sort: SortField
  order: 'asc' | 'desc'
  page: number
  page_size: number
}

export const DEFAULT_FILTERS: EmployeeFilters = {
  sort: 'full_name',
  order: 'asc',
  page: 1,
  page_size: 25,
}

const SORT_FIELDS: readonly SortField[] = [
  'full_name',
  'employee_code',
  'job_title',
  'department',
  'country',
  'hire_date',
  'salary',
  'salary_usd',
]

const positiveInt = (v: string | null, fallback: number) => {
  const n = Number(v)
  return Number.isInteger(n) && n > 0 ? n : fallback
}

export function parseFilters(params: URLSearchParams): EmployeeFilters {
  const sort = params.get('sort') as SortField
  return {
    search: params.get('search') || undefined,
    country: params.get('country') || undefined,
    department: params.get('department') || undefined,
    job_title: params.get('job_title') || undefined,
    sort: SORT_FIELDS.includes(sort) ? sort : DEFAULT_FILTERS.sort,
    order: params.get('order') === 'desc' ? 'desc' : 'asc',
    page: positiveInt(params.get('page'), DEFAULT_FILTERS.page),
    page_size: Math.min(100, positiveInt(params.get('page_size'), DEFAULT_FILTERS.page_size)),
  }
}

/** Serialises only non-default values, to keep URLs short. */
export function toSearchParams(f: EmployeeFilters): URLSearchParams {
  const out = new URLSearchParams()
  for (const [k, v] of Object.entries(f)) {
    if (v === undefined || v === '' || v === DEFAULT_FILTERS[k as keyof EmployeeFilters]) continue
    out.set(k, String(v))
  }
  return out
}

/**
 * Apply a change. Anything other than a page change resets to page 1, otherwise
 * narrowing a filter while on page 40 shows an empty table.
 */
export function updateFilters(
  current: EmployeeFilters,
  patch: Partial<EmployeeFilters>,
): EmployeeFilters {
  const next = { ...current, ...patch }
  if (!('page' in patch)) next.page = 1
  return next
}

/** Clicking a column header: same column toggles direction, new column starts ascending. */
export function toggleSort(current: EmployeeFilters, field: SortField): EmployeeFilters {
  const order = current.sort === field && current.order === 'asc' ? 'desc' : 'asc'
  return updateFilters(current, { sort: field, order })
}
