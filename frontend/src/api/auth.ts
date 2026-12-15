import { api } from './client'
import type { CurrentUser } from './types'

export const login = (username: string, password: string) =>
  api.post<CurrentUser>('/api/auth/login', { username, password })

export const logout = () => api.post<void>('/api/auth/logout')

export const me = () => api.get<CurrentUser>('/api/auth/me')
