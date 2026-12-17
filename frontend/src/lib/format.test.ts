import { describe, expect, it } from 'vitest'
import { formatChange, formatDate, formatMoney, formatNumber } from './format'

describe('formatMoney', () => {
  it('formats whole units with the currency symbol', () => {
    expect(formatMoney(2_400_000, 'INR')).toBe('₹2,400,000')
    expect(formatMoney(103_000.4, 'USD')).toBe('$103,000')
  })

  it('supports compact notation', () => {
    expect(formatMoney(751_210_270, 'USD', { compact: true })).toBe('$751.2M')
  })

  it('renders missing values as a dash', () => {
    expect(formatMoney(null, 'USD')).toBe('—')
    expect(formatMoney(undefined, 'USD')).toBe('—')
  })
})

describe('formatDate', () => {
  it('formats an ISO date without timezone drift', () => {
    expect(formatDate('2021-01-01')).toBe('1 Jan 2021')
  })
})

describe('formatChange', () => {
  it('shows signed percentage', () => {
    expect(formatChange(100, 105)).toBe('+5.0%')
    expect(formatChange(100, 90)).toBe('-10.0%')
  })

  it('guards against division by zero', () => {
    expect(formatChange(0, 10)).toBe('—')
  })
})

it('formatNumber groups thousands', () => {
  expect(formatNumber(10000)).toBe('10,000')
})
