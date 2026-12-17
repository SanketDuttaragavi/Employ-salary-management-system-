/** Client-side validation mirroring backend rules, for instant feedback. The API stays the
 * source of truth: its errors are shown too. Each validator returns an error or null. */

export const required = (label: string) => (v: unknown) =>
  v === undefined || v === null || String(v).trim() === '' ? `${label} is required` : null

export const email = (v: string) =>
  /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(v.trim()) ? null : 'Enter a valid email address'

export const positiveSalary = (v: number | string | undefined) => {
  if (v === undefined || v === '') return 'Salary is required'
  const n = typeof v === 'string' ? Number(v) : v
  if (Number.isNaN(n)) return 'Salary must be a positive whole number'
  if (!Number.isInteger(n) || n <= 0) return 'Salary must be a positive whole number'
  if (n > 1_000_000_000) return 'Salary looks too large'
  return null
}

export const notInFuture = (today: string) => (v: string) => {
  if (!v) return 'Date is required'
  return v > today ? 'Date cannot be in the future' : null
}

export const todayIso = () => new Date().toISOString().slice(0, 10)

/** Apply a percentage raise and round to a whole unit. */
export const applyRaise = (salary: number, pct: number) => Math.round(salary * (1 + pct / 100))
