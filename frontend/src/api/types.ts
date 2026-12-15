// Tipos del contrato de API (docs/PLAN-EQUIPO.md, sección 4).

export type Role = 'SOLICITANTE' | 'LABORATORISTA'

export interface CurrentUser {
  username: string
  role: Role
}

export type OperationalStatus = 'OPERATIVA' | 'FUERA_DE_SERVICIO'

export interface Unit {
  id: number
  code: string
  name: string
  type: string
  description?: string | null
  status: OperationalStatus
  active: boolean
}

/** Cuerpo para crear o editar una unidad (solo LABORATORISTA). */
export interface UnitInput {
  code: string
  name: string
  type: string
  description?: string
}

export interface Availability {
  unitId: number
  from: string
  to: string
  available: boolean
  reason?: string | null
}

export type RequestStatus =
  | 'PENDIENTE'
  | 'APROBADA'
  | 'RECHAZADA'
  | 'CANCELADA'
  | 'ENTREGADA'
  | 'DEVUELTA'

export const REQUEST_STATUSES: RequestStatus[] = [
  'PENDIENTE',
  'APROBADA',
  'RECHAZADA',
  'CANCELADA',
  'ENTREGADA',
  'DEVUELTA',
]

export interface StatusChange {
  from: RequestStatus | null
  to: RequestStatus
  at: string
  by: string
}

export interface LoanRequest {
  id: number
  unitId: number
  unitName: string
  requester: string
  startAt: string
  endAt: string
  reason?: string | null
  status: RequestStatus
  createdAt: string
  decidedAt?: string | null
  cancelledAt?: string | null
  deliveredAt?: string | null
  returnedAt?: string | null
  history: StatusChange[]
}

/** Sin userId: el backend toma al dueño de la sesión. */
export interface CreateRequestInput {
  unitId: number
  startAt: string
  endAt: string
  reason?: string
}

export interface RequestFilters {
  status?: RequestStatus
  unitId?: number
  requester?: string
  from?: string
  to?: string
}
