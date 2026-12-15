// Cliente HTTP con sesión (cookie) y CSRF.
// - Nunca guarda contraseñas ni tokens en localStorage/sessionStorage.
// - Pide un token CSRF fresco antes de cada petición mutante.
// - Tras login/logout el backend puede cambiar el token: por eso siempre se vuelve a pedir.
// Contrato: docs/PLAN-EQUIPO.md, sección 4.

export interface ApiError {
  status: number
  code: string
  message: string
}

interface CsrfToken {
  headerName: string
  token: string
}

async function fetchCsrf(): Promise<CsrfToken> {
  const res = await fetch('/api/auth/csrf', { credentials: 'same-origin' })
  if (!res.ok) throw await toError(res)
  return res.json()
}

async function toError(res: Response): Promise<ApiError> {
  let body: Partial<ApiError> = {}
  try {
    body = await res.json()
  } catch {
    /* respuesta sin cuerpo JSON */
  }
  return {
    status: res.status,
    code: body.code ?? `HTTP_${res.status}`,
    message: body.message ?? res.statusText,
  }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (method !== 'GET') {
    const csrf = await fetchCsrf()
    headers[csrf.headerName] = csrf.token
  }
  let payload: BodyInit | undefined
  if (body instanceof URLSearchParams) {
    payload = body // application/x-www-form-urlencoded (lo usa el login)
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
    payload = JSON.stringify(body)
  }

  const res = await fetch(path, {
    method,
    headers,
    credentials: 'same-origin',
    body: payload,
  })
  if (!res.ok) throw await toError(res)
  if (res.status === 204) return undefined as T
  return res.json()
}

export const api = {
  get: <T>(path: string) => request<T>('GET', path),
  post: <T>(path: string, body?: unknown) => request<T>('POST', path, body),
  put: <T>(path: string, body?: unknown) => request<T>('PUT', path, body),
}
