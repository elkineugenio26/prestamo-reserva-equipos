// Tipos del contrato de API (docs/PLAN-EQUIPO.md, sección 4). MAITE los usa en las pantallas.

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
  description?: string
  status: OperationalStatus
  active: boolean
}

export type RequestStatus =
  | 'PENDIENTE'
  | 'APROBADA'
  | 'RECHAZADA'
  | 'CANCELADA'
  | 'ENTREGADA'
  | 'DEVUELTA'

export interface LoanRequest {
  id: number
  unitId: number
  unitName: string
  requester: string
  startAt: string
  endAt: string
  reason?: string
  status: RequestStatus
}

export interface StatusChange {
  from: RequestStatus | null
  to: RequestStatus
  at: string
  by: string
}
