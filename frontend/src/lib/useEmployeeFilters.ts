import { useCallback, useLayoutEffect, useMemo, useRef } from 'react'
import { useSearchParams } from 'react-router-dom'
import { parseFilters, toSearchParams, updateFilters, type EmployeeFilters } from './employeeQuery'

/**
 * Directory filters stored in the URL, with updates that are safe against stale state.
 *
 * Every change is applied to the latest *requested* filters, not to the ones from the last
 * render. Otherwise two updates before React re-renders (e.g. the debounced search firing just
 * after a country is picked) would make the second overwrite the first. react-router's
 * functional `setSearchParams` reads the last-rendered params, so it does not help.
 */
export function useEmployeeFilters() {
  const [params, setParams] = useSearchParams()
  const filters = useMemo(() => parseFilters(params), [params])

  // Only read/written in callbacks. Re-synced after every URL change, including ones we did not
  // make (back button, a shared link).
  const latest = useRef(filters)
  useLayoutEffect(() => {
    latest.current = filters
  }, [filters])

  const replace = useCallback(
    (next: EmployeeFilters) => {
      latest.current = next
      setParams(toSearchParams(next))
    },
    [setParams],
  )

  /** Merge a change into the latest filters (any non-page change resets to page 1). */
  const update = useCallback(
    (patch: Partial<EmployeeFilters>) => replace(updateFilters(latest.current, patch)),
    [replace],
  )

  /** Derive the next filters from the latest ones, e.g. to toggle sort. */
  const apply = useCallback(
    (fn: (current: EmployeeFilters) => EmployeeFilters) => replace(fn(latest.current)),
    [replace],
  )

  return { filters, update, apply, replace }
}
