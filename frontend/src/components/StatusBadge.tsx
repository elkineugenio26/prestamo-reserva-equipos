import type { OperationalStatus, RequestStatus } from '../api/types'

const LABELS: Record<RequestStatus | OperationalStatus | 'INACTIVA', string> = {
  PENDIENTE: 'Pendiente',
  APROBADA: 'Aprobada',
  RECHAZADA: 'Rechazada',
  CANCELADA: 'Cancelada',
  ENTREGADA: 'Entregada',
  DEVUELTA: 'Devuelta',
  OPERATIVA: 'Operativa',
  FUERA_DE_SERVICIO: 'Fuera de servicio',
  INACTIVA: 'Desactivada',
}

export function StatusBadge({ status }: { status: RequestStatus | OperationalStatus | 'INACTIVA' }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{LABELS[status]}</span>
}
