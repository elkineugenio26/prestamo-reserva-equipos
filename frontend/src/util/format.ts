import type { ApiError } from '../api/client'

/** Convierte el valor de un <input type="datetime-local"> (hora local) a ISO-8601 UTC. */
export function localToIso(value: string): string | undefined {
  if (!value) return undefined
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? undefined : date.toISOString()
}

/** Muestra una fecha ISO en la hora local del navegador. */
export function formatDate(iso?: string | null): string {
  if (!iso) return '—'
  return new Date(iso).toLocaleString('es', { dateStyle: 'short', timeStyle: 'short' })
}

/** Mensaje claro para cada error del backend. */
export function errorMessage(error: unknown): string {
  const e = error as Partial<ApiError>
  switch (e.code) {
    case 'UNAUTHENTICATED':
      return 'Tu sesión terminó. Vuelve a iniciar sesión.'
    case 'BAD_CREDENTIALS':
      return 'Usuario o contraseña incorrectos.'
    case 'FORBIDDEN':
      return 'Tu perfil no tiene permiso para esta acción.'
    case 'CSRF_INVALID':
      return 'La petición fue rechazada por seguridad (CSRF). Inténtalo otra vez.'
    default:
      return e.message || 'No se pudo completar la operación.'
  }
}
