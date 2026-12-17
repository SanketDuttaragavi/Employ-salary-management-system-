// Mirrors backend/app/schemas.py and backend/app/services/insights.py

export interface Employee {
  id: number
  employee_code: string
  full_name: string
  email: string
  job_title: string
  department: string
  country: string
  currency: string
  salary: number
  salary_usd: number
  hire_date: string // ISO date
}

export interface EmployeeInput {
  full_name: string
  email: string
  job_title: string
  department: string
  country: string
  salary: number
  hire_date: string
}

export type EmployeeUpdate = Partial<EmployeeInput>

export interface Page<T> {
  items: T[]
  total: number
  page: number
  page_size: number
}

export interface SalaryChange {
  salary: number
  reason: string
  effective_date?: string
}

export interface SalaryHistoryEntry {
  id: number
  salary: number
  currency: string
  effective_date: string
  reason: string
}

export interface Country {
  code: string
  name: string
  currency: string
  usd_per_unit: number
}

export interface Meta {
  countries: Country[]
  departments: string[]
  job_titles: string[]
  fx_rates_as_of: string
}

export interface Stats {
  headcount: number
  min: number | null
  max: number | null
  mean: number | null
  median: number | null
  p25: number | null
  p75: number | null
}

export interface Overview {
  headcount: number
  countries: number
  departments: number
  job_titles: number
  total_payroll_usd: number
  salary_usd: Stats
  fx_rates_as_of: string
}

export interface CountryStats {
  country: string
  country_name: string
  currency: string
  local: Stats
  usd: Stats
  total_payroll_usd: number
}

export interface GroupStats {
  key: string
  currency: string
  stats: Stats
}

export interface Distribution {
  currency: string
  bucket_size: number
  buckets: { lower: number; upper: number; count: number }[]
}

export type SortField =
  | 'full_name'
  | 'employee_code'
  | 'job_title'
  | 'department'
  | 'country'
  | 'hire_date'
  | 'salary'
  | 'salary_usd'
