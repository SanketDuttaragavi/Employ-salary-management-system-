/** Money formatting. Salaries are whole units, so no decimals. */

const cache = new Map<string, Intl.NumberFormat>()

function formatter(currency: string, compact: boolean): Intl.NumberFormat {
  const key = `${currency}|${compact}`
  let f = cache.get(key)
  if (!f) {
    f = new Intl.NumberFormat('en-US', {
      style: 'currency',
      currency,
      maximumFractionDigits: compact ? 1 : 0,
      notation: compact ? 'compact' : 'standard',
    })
    cache.set(key, f)
  }
  return f
}

export function formatMoney(
  amount: number | null | undefined,
  currency: string,
  { compact = false } = {},
): string {
  if (amount === null || amount === undefined || Number.isNaN(amount)) return '—'
  return formatter(currency, compact).format(compact ? amount : Math.round(amount))
}

export function formatNumber(n: number | null | undefined): string {
  if (n === null || n === undefined) return '—'
  return new Intl.NumberFormat('en-US').format(n)
}

export function formatDate(iso: string): string {
  // Parse as a calendar date (no timezone shift).
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(Date.UTC(y, m - 1, d)).toLocaleDateString('en-GB', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    timeZone: 'UTC',
  })
}

/** Percentage change from `from` to `to`, e.g. +7.5%. */
export function formatChange(from: number, to: number): string {
  if (from === 0) return '—'
  const pct = ((to - from) / from) * 100
  const sign = pct > 0 ? '+' : ''
  return `${sign}${pct.toFixed(1)}%`
}
