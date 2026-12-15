import { api } from './client'
import type { CurrentUser } from './types'

// El login lo atiende Spring Security como formulario (username, password).
// El cliente pide un token CSRF nuevo antes de cada mutación, así que tras login
// o logout (que cambian el token) la siguiente petición ya usa el vigente.
export const login = (username: string, password: string) =>
  api.post<CurrentUser>('/api/auth/login', new URLSearchParams({ username, password }))

export const logout = () => api.post<void>('/api/auth/logout')

export const me = () => api.get<CurrentUser>('/api/auth/me')
