import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { request } from './client'
import type {
  CountryStats,
  Distribution,
  Employee,
  EmployeeInput,
  EmployeeUpdate,
  GroupStats,
  Meta,
  Overview,
  Page,
  SalaryChange,
  SalaryHistoryEntry,
} from './types'
import type { EmployeeFilters } from '../lib/employeeQuery'

export const keys = {
  meta: ['meta'] as const,
  employees: (f: EmployeeFilters) => ['employees', f] as const,
  history: (id: number) => ['employees', id, 'history'] as const,
  insights: ['insights'] as const,
}

export const useMeta = () =>
  useQuery({
    queryKey: keys.meta,
    queryFn: () => request<Meta>('GET', '/api/meta'),
    staleTime: 5 * 60_000,
  })

export const useEmployees = (f: EmployeeFilters) =>
  useQuery({
    queryKey: keys.employees(f),
    queryFn: () => request<Page<Employee>>('GET', '/api/employees', { params: { ...f } }),
    placeholderData: keepPreviousData, // no table flicker while paging
  })

/** Single employee, so the details drawer refreshes after edits (invalidated by ['employees']). */
export const useEmployee = (id: number | null) =>
  useQuery({
    queryKey: ['employees', 'one', id],
    queryFn: () => request<Employee>('GET', `/api/employees/${id}`),
    enabled: id !== null,
    retry: false, // a 404 right after delete is expected
  })

export const useSalaryHistory = (id: number | null) =>
  useQuery({
    queryKey: keys.history(id ?? 0),
    queryFn: () => request<SalaryHistoryEntry[]>('GET', `/api/employees/${id}/salary-history`),
    enabled: id !== null,
    retry: false,
  })

/** Any write can change the directory, the filter options and every insight. */
function useInvalidateAll() {
  const qc = useQueryClient()
  return () =>
    Promise.all([
      qc.invalidateQueries({ queryKey: ['employees'] }),
      qc.invalidateQueries({ queryKey: keys.insights }),
      qc.invalidateQueries({ queryKey: keys.meta }),
    ])
}

export function useCreateEmployee() {
  const invalidate = useInvalidateAll()
  return useMutation({
    mutationFn: (body: EmployeeInput) => request<Employee>('POST', '/api/employees', { body }),
    onSuccess: invalidate,
  })
}

export function useUpdateEmployee() {
  const invalidate = useInvalidateAll()
  return useMutation({
    mutationFn: ({ id, body }: { id: number; body: EmployeeUpdate }) =>
      request<Employee>('PATCH', `/api/employees/${id}`, { body }),
    onSuccess: invalidate,
  })
}

export function useDeleteEmployee() {
  const invalidate = useInvalidateAll()
  return useMutation({
    mutationFn: (id: number) => request<void>('DELETE', `/api/employees/${id}`),
    onSuccess: invalidate,
  })
}

export function useChangeSalary() {
  const invalidate = useInvalidateAll()
  return useMutation({
    mutationFn: ({ id, body }: { id: number; body: SalaryChange }) =>
      request<Employee>('POST', `/api/employees/${id}/salary`, { body }),
    onSuccess: invalidate,
  })
}

const useInsight = <T>(name: string, params?: Record<string, string | undefined>) =>
  useQuery({
    queryKey: [...keys.insights, name, params],
    queryFn: () => request<T>('GET', `/api/insights/${name}`, { params }),
    placeholderData: keepPreviousData,
  })

export const useOverview = () => useInsight<Overview>('overview')
export const useByCountry = () => useInsight<CountryStats[]>('by-country')
export const useByJobTitle = (country?: string) =>
  useInsight<GroupStats[]>('by-job-title', { country })
export const useByDepartment = (country?: string) =>
  useInsight<GroupStats[]>('by-department', { country })
export const useDistribution = (country?: string) =>
  useInsight<Distribution>('distribution', { country })
