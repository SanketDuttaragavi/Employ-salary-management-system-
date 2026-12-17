/** Thin fetch wrapper: JSON in/out, and errors carry the backend's `detail` message. */

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

type Params = Record<string, string | number | undefined | null>

export function buildUrl(path: string, params?: Params): string {
  const qs = new URLSearchParams()
  for (const [k, v] of Object.entries(params ?? {})) {
    if (v !== undefined && v !== null && v !== '') qs.set(k, String(v))
  }
  const s = qs.toString()
  return s ? `${path}?${s}` : path
}

/** FastAPI returns `detail` as a string (our errors) or a list (validation errors). */
export function extractDetail(body: unknown, fallback: string): string {
  if (body && typeof body === 'object' && 'detail' in body) {
    const detail = (body as { detail: unknown }).detail
    if (typeof detail === 'string') return detail
    if (Array.isArray(detail)) {
      return detail
        .map((d) => {
          const field = Array.isArray(d?.loc) ? d.loc[d.loc.length - 1] : undefined
          return field ? `${field}: ${d.msg}` : String(d?.msg ?? d)
        })
        .join('; ')
    }
  }
  return fallback
}

export async function request<T>(
  method: string,
  path: string,
  options: { params?: Params; body?: unknown } = {},
): Promise<T> {
  const res = await fetch(buildUrl(path, options.params), {
    method,
    headers: options.body !== undefined ? { 'Content-Type': 'application/json' } : undefined,
    body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
  })
  if (res.status === 204) return undefined as T
  const body = await res.json().catch(() => null)
  if (!res.ok) throw new ApiError(res.status, extractDetail(body, res.statusText))
  return body as T
}
