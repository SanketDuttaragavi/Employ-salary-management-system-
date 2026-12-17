import { describe, expect, it } from 'vitest'
import { mockFetch } from '../test/utils'
import { ApiError, buildUrl, extractDetail, request } from './client'

describe('buildUrl', () => {
  it('drops empty params', () => {
    expect(buildUrl('/api/x', { a: 'b', c: undefined, d: '', e: null, n: 2 })).toBe(
      '/api/x?a=b&n=2',
    )
    expect(buildUrl('/api/x')).toBe('/api/x')
  })
})

describe('extractDetail', () => {
  it('reads string details', () => {
    expect(extractDetail({ detail: 'Email taken' }, 'x')).toBe('Email taken')
  })

  it('flattens FastAPI validation errors', () => {
    const body = { detail: [{ loc: ['body', 'salary'], msg: 'must be > 0' }] }
    expect(extractDetail(body, 'x')).toBe('salary: must be > 0')
  })

  it('falls back when the body is not JSON', () => {
    expect(extractDetail(null, 'Bad Gateway')).toBe('Bad Gateway')
  })
})

describe('request', () => {
  it('sends JSON and parses the response', async () => {
    const spy = mockFetch(() => ({ body: { ok: true } }))
    await expect(request('POST', '/api/x', { body: { a: 1 } })).resolves.toEqual({ ok: true })
    const init = spy.mock.calls[0][1]!
    expect(init.body).toBe('{"a":1}')
    expect(init.headers).toEqual({ 'Content-Type': 'application/json' })
  })

  it('throws ApiError with the backend message', async () => {
    mockFetch(() => ({ status: 409, body: { detail: 'Email taken' } }))
    const err = await request('POST', '/api/x', { body: {} }).catch((e) => e)
    expect(err).toBeInstanceOf(ApiError)
    expect(err).toMatchObject({ status: 409, message: 'Email taken' })
  })

  it('handles 204 No Content', async () => {
    mockFetch(() => ({ status: 204 }))
    await expect(request('DELETE', '/api/x')).resolves.toBeUndefined()
  })
})
