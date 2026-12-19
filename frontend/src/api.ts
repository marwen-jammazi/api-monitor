const API_URL: string = import.meta.env.VITE_API_URL ?? 'http://localhost:8080'
const TOKEN_KEY = 'apimonitor.token'

export const AUTH_EXPIRED = 'apimonitor:auth-expired'

export function getToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_KEY)
  } catch {
    return null // storage can be blocked, the app still works for this session
  }
}

export function setToken(token: string | null): void {
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token)
    else localStorage.removeItem(TOKEN_KEY)
  } catch {
    // ignore: storage unavailable
  }
}

export class ApiError extends Error {
  status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

interface Options {
  method?: string
  body?: unknown
}

export async function api<T>(path: string, options: Options = {}): Promise<T> {
  const headers: Record<string, string> = {}
  const token = getToken()
  // Never send a token to the login endpoints: an expired one would be rejected there too.
  const isAuthCall = path.startsWith('/api/auth/')
  if (token && !isAuthCall) headers.Authorization = `Bearer ${token}`
  if (options.body !== undefined) headers['Content-Type'] = 'application/json'

  const response = await fetch(`${API_URL}${path}`, {
    method: options.method ?? 'GET',
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  })

  if (response.status === 401 && token && !isAuthCall) {
    window.dispatchEvent(new Event(AUTH_EXPIRED)) // token expired: the app logs out
  }
  if (!response.ok) {
    throw new ApiError(response.status, await errorMessage(response))
  }
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

async function errorMessage(response: Response): Promise<string> {
  try {
    const data = await response.json()
    return data.detail ?? data.message ?? `Request failed (${response.status})`
  } catch {
    return `Request failed (${response.status})`
  }
}
export function describeError(error: unknown): string {
  return error instanceof ApiError ? error.message : 'Could not reach the server'
}

/** Reads the "guest" flag from the token. Only for the UI: the server enforces the real limits. */
export function isGuestToken(token: string | null): boolean {
  if (!token) return false
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(atob(payload)).guest === true
  } catch {
    return false
  }
}