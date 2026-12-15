import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { requests, units, type RequestAction } from '../api/endpoints'
import {
  REQUEST_STATUSES,
  type CurrentUser,
  type LoanRequest,
  type RequestFilters,
  type RequestStatus,
  type StatusChange,
  type Unit,
} from '../api/types'
import { ErrorBanner, SuccessBanner } from '../components/ErrorBanner'
import { StatusBadge } from '../components/StatusBadge'
import { errorMessage, formatDate, localToIso } from '../util/format'

interface ActionButton {
  action: RequestAction
  label: string
  style: string
}

// Qué botones mostrar según perfil y estado. El backend vuelve a validar todo:
// esto solo evita ofrecer acciones que de todos modos serían rechazadas.
function actionsFor(isLab: boolean, status: RequestStatus): ActionButton[] {
  if (!isLab) {
    return status === 'PENDIENTE' || status === 'APROBADA'
      ? [{ action: 'cancel', label: 'Cancelar', style: 'danger' }]
      : []
  }
  switch (status) {
    case 'PENDIENTE':
      return [
        { action: 'approve', label: 'Aprobar', style: '' },
        { action: 'reject', label: 'Rechazar', style: 'danger' },
      ]
    case 'APROBADA':
      return [{ action: 'deliver', label: 'Registrar entrega', style: '' }]
    case 'ENTREGADA':
      return [{ action: 'return', label: 'Registrar devolución', style: '' }]
    default:
      return []
  }
}

const DONE: Record<RequestAction, string> = {
  approve: 'aprobada',
  reject: 'rechazada',
  cancel: 'cancelada',
  deliver: 'marcada como entregada',
  return: 'marcada como devuelta',
}

export function RequestsPage({ user, onSessionExpired }: { user: CurrentUser; onSessionExpired: () => void }) {
  const isLab = user.role === 'LABORATORISTA'
  const [list, setList] = useState<LoanRequest[]>([])
  const [unitList, setUnitList] = useState<Unit[]>([])
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [openHistory, setOpenHistory] = useState<Record<number, StatusChange[]>>({})

  // Filtros del formulario (texto tal cual se escribe) y filtros aplicados.
  const [status, setStatus] = useState<RequestStatus | ''>('')
  const [unitId, setUnitId] = useState('')
  const [requester, setRequester] = useState('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [applied, setApplied] = useState<RequestFilters>({})
  // Cambia para volver a pedir la lista después de una acción.
  const [reloadKey, setReloadKey] = useState(0)
  // Momento de la última carga: sirve para marcar préstamos vencidos.
  const [loadedAt, setLoadedAt] = useState(0)

  const fail = useCallback(
    (e: unknown) => {
      if ((e as { status?: number }).status === 401) onSessionExpired()
      setNotice(null)
      setError(errorMessage(e))
    },
    [onSessionExpired],
  )

  useEffect(() => {
    let ignore = false
    requests
      .search(applied)
      .then((result) => {
        if (ignore) return
        setList(result)
        setLoadedAt(Date.now())
      })
      .catch(fail)
    return () => {
      ignore = true
    }
  }, [applied, reloadKey, fail])

  useEffect(() => {
    units.list().then(setUnitList).catch(fail)
  }, [fail])

  function applyFilters(event: FormEvent) {
    event.preventDefault()
    setApplied({
      status: status || undefined,
      unitId: unitId ? Number(unitId) : undefined,
      // El backend ignora "requester" para un SOLICITANTE: solo ve las suyas.
      requester: isLab ? requester.trim() || undefined : undefined,
      from: localToIso(from),
      to: localToIso(to),
    })
  }

  function clearFilters() {
    setStatus('')
    setUnitId('')
    setRequester('')
    setFrom('')
    setTo('')
    setApplied({})
  }

  async function act(request: LoanRequest, action: RequestAction) {
    try {
      await requests.act(request.id, action)
      setError(null)
      setNotice(`Solicitud #${request.id} ${DONE[action]}.`)
      setOpenHistory((prev) => {
        const next = { ...prev }
        delete next[request.id]
        return next
      })
      setReloadKey((k) => k + 1)
    } catch (e) {
      fail(e)
    }
  }

  async function toggleHistory(id: number) {
    if (openHistory[id]) {
      setOpenHistory((prev) => {
        const next = { ...prev }
        delete next[id]
        return next
      })
      return
    }
    try {
      const history = await requests.history(id)
      setOpenHistory((prev) => ({ ...prev, [id]: history }))
    } catch (e) {
      fail(e)
    }
  }

  return (
    <section>
      <h2>{isLab ? 'Todas las solicitudes' : 'Mis solicitudes'}</h2>
      <ErrorBanner message={error} onClose={() => setError(null)} />
      <SuccessBanner message={notice} />

      <form className="card toolbar" onSubmit={applyFilters}>
        <label>
          Estado
          <select value={status} onChange={(e) => setStatus(e.target.value as RequestStatus | '')}>
            <option value="">Todos</option>
            {REQUEST_STATUSES.map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
        </label>
        <label>
          Unidad
          <select value={unitId} onChange={(e) => setUnitId(e.target.value)}>
            <option value="">Todas</option>
            {unitList.map((u) => (
              <option key={u.id} value={u.id}>
                {u.code} — {u.name}
              </option>
            ))}
          </select>
        </label>
        {isLab && (
          <label>
            Solicitante
            <input value={requester} onChange={(e) => setRequester(e.target.value)} placeholder="sol.ana" />
          </label>
        )}
        <label>
          Desde
          <input type="datetime-local" value={from} onChange={(e) => setFrom(e.target.value)} />
        </label>
        <label>
          Hasta
          <input type="datetime-local" value={to} onChange={(e) => setTo(e.target.value)} />
        </label>
        <div className="actions">
          <button type="submit">Filtrar</button>
          <button type="button" className="secondary" onClick={clearFilters}>
            Limpiar
          </button>
        </div>
      </form>

      <table>
        <thead>
          <tr>
            <th>#</th>
            <th>Unidad</th>
            {isLab && <th>Solicitante</th>}
            <th>Periodo</th>
            <th>Estado</th>
            <th>Acciones</th>
          </tr>
        </thead>
        <tbody>
          {list.map((r) => {
            const overdue = r.status === 'ENTREGADA' && new Date(r.endAt).getTime() < loadedAt
            const history = openHistory[r.id]
            return (
              <tr key={r.id}>
                <td>{r.id}</td>
                <td>
                  {r.unitName}
                  {r.reason && <div className="muted small">{r.reason}</div>}
                </td>
                {isLab && <td>{r.requester}</td>}
                <td>
                  {formatDate(r.startAt)}
                  <br />→ {formatDate(r.endAt)}
                </td>
                <td>
                  <StatusBadge status={r.status} />
                  {overdue && <span className="badge badge-vencido">Vencido</span>}
                </td>
                <td className="actions">
                  {actionsFor(isLab, r.status).map((b) => (
                    <button key={b.action} type="button" className={b.style} onClick={() => act(r, b.action)}>
                      {b.label}
                    </button>
                  ))}
                  <button type="button" className="secondary" onClick={() => toggleHistory(r.id)}>
                    {history ? 'Ocultar historial' : 'Historial'}
                  </button>
                  {history && (
                    <ol className="history">
                      {history.map((h, i) => (
                        <li key={i}>
                          {h.from ?? '—'} → <strong>{h.to}</strong> · {formatDate(h.at)} · {h.by}
                        </li>
                      ))}
                    </ol>
                  )}
                </td>
              </tr>
            )
          })}
          {list.length === 0 && (
            <tr>
              <td colSpan={isLab ? 6 : 5} className="muted">
                No hay solicitudes con estos filtros.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </section>
  )
}
