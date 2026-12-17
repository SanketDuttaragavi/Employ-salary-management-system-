import { describe, expect, it } from 'vitest'
import { applyRaise, email, notInFuture, positiveSalary, required } from './validation'

describe('validation', () => {
  it('required', () => {
    expect(required('Name')('  ')).toBe('Name is required')
    expect(required('Name')('Ana')).toBeNull()
  })

  it('email', () => {
    expect(email('ana@acme.example')).toBeNull()
    expect(email('ana@')).not.toBeNull()
  })

  it.each([
    [0, 'Salary must be a positive whole number'],
    [-5, 'Salary must be a positive whole number'],
    [10.5, 'Salary must be a positive whole number'],
    ['', 'Salary is required'],
    ['abc', 'Salary must be a positive whole number'],
    [undefined, 'Salary is required'],
    [2_000_000_000, 'Salary looks too large'],
    [85_000, null],
  ])('positiveSalary(%j) → %j', (input, expected) => {
    expect(positiveSalary(input as number)).toBe(expected)
  })

  it('notInFuture compares ISO dates', () => {
    const check = notInFuture('2026-12-17')
    expect(check('2026-12-18')).toBe('Date cannot be in the future')
    expect(check('2026-12-17')).toBeNull()
  })

  it('applyRaise rounds to whole units', () => {
    expect(applyRaise(2_000_000, 5)).toBe(2_100_000)
    expect(applyRaise(99_999, 3)).toBe(102_999)
  })
})
