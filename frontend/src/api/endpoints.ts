// Llamadas a la API agrupadas por recurso. Usan el cliente con sesión y CSRF (client.ts).
import { api } from './client'
import type {
  Availability,
  CreateRequestInput,
  LoanRequest,
  RequestFilters,
  StatusChange,
  Unit,
  UnitInput,
} from './types'

export const units = {
  list: () => api.get<Unit[]>('/api/units'),
  availability: (id: number, from: string, to: string) =>
    api.get<Availability>(
      `/api/units/${id}/availability?${new URLSearchParams({ from, to })}`,
    ),
  create: (body: UnitInput) => api.post<Unit>('/api/units', body),
  update: (id: number, body: UnitInput) => api.put<Unit>(`/api/units/${id}`, body),
  outOfService: (id: number) => api.post<Unit>(`/api/units/${id}/out-of-service`),
  operational: (id: number) => api.post<Unit>(`/api/units/${id}/operational`),
  deactivate: (id: number) => api.post<Unit>(`/api/units/${id}/deactivate`),
}

export type RequestAction = 'approve' | 'reject' | 'cancel' | 'deliver' | 'return'

export const requests = {
  search: (filters: RequestFilters) => {
    const params = new URLSearchParams()
    for (const [key, value] of Object.entries(filters)) {
      if (value !== undefined && value !== '') params.set(key, String(value))
    }
    const query = params.toString()
    return api.get<LoanRequest[]>(`/api/requests${query ? `?${query}` : ''}`)
  },
  create: (body: CreateRequestInput) => api.post<LoanRequest>('/api/requests', body),
  history: (id: number) => api.get<StatusChange[]>(`/api/requests/${id}/history`),
  act: (id: number, action: RequestAction) =>
    api.post<LoanRequest>(`/api/requests/${id}/${action}`),
}
