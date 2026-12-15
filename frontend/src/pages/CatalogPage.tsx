import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { requests, units } from '../api/endpoints'
import type { Availability, CurrentUser, Unit, UnitInput } from '../api/types'
import { ErrorBanner, SuccessBanner } from '../components/ErrorBanner'
import { StatusBadge } from '../components/StatusBadge'
import { errorMessage, formatDate, localToIso } from '../util/format'

const EMPTY_UNIT: UnitInput = { code: '', name: '', type: '', description: '' }

export function CatalogPage({ user, onSessionExpired }: { user: CurrentUser; onSessionExpired: () => void }) {
  const isLab = user.role === 'LABORATORISTA'
  const [list, setList] = useState<Unit[]>([])
  const [search, setSearch] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  // Periodo elegido: sirve para consultar disponibilidad y para reservar.
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [reason, setReason] = useState('')
  const [availability, setAvailability] = useState<Record<number, Availability>>({})

  // Formulario de unidad (LABORATORISTA): editingId null = crear.
  const [form, setForm] = useState<UnitInput>(EMPTY_UNIT)
  const [editingId, setEditingId] = useState<number | null>(null)

  const fail = useCallback(
    (e: unknown) => {
      if ((e as { status?: number }).status === 401) onSessionExpired()
      setNotice(null)
      setError(errorMessage(e))
    },
    [onSessionExpired],
  )

  // Cambia para volver a pedir el catálogo después de crear o modificar una unidad.
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let ignore = false
    units
      .list()
      .then((result) => {
        if (!ignore) setList(result)
      })
      .catch(fail)
    return () => {
      ignore = true
    }
  }, [reloadKey, fail])

  function period(): { start: string; end: string } | null {
    const start = localToIso(from)
    const end = localToIso(to)
    if (!start || !end) {
      setError('Elige la fecha de inicio y de fin del periodo.')
      return null
    }
    return { start, end }
  }

  async function checkAvailability(unit: Unit) {
    const p = period()
    if (!p) return
    try {
      const result = await units.availability(unit.id, p.start, p.end)
      setAvailability((prev) => ({ ...prev, [unit.id]: result }))
      setError(null)
    } catch (e) {
      fail(e)
    }
  }

  async function reserve(unit: Unit) {
    const p = period()
    if (!p) return
    try {
      const created = await requests.create({
        unitId: unit.id,
        startAt: p.start,
        endAt: p.end,
        reason: reason.trim() || undefined,
      })
      setError(null)
      setNotice(`Solicitud #${created.id} creada para ${unit.name}. Queda pendiente de aprobación.`)
    } catch (e) {
      fail(e)
    }
  }

  async function saveUnit(event: FormEvent) {
    event.preventDefault()
    const body = { ...form, description: form.description?.trim() || undefined }
    try {
      if (editingId === null) {
        await units.create(body)
        setNotice(`Unidad ${body.code} creada.`)
      } else {
        await units.update(editingId, body)
        setNotice(`Unidad ${body.code} actualizada.`)
      }
      setError(null)
      setForm(EMPTY_UNIT)
      setEditingId(null)
      setReloadKey((k) => k + 1)
    } catch (e) {
      fail(e)
    }
  }

  async function changeUnit(action: () => Promise<Unit>, message: string) {
    try {
      await action()
      setError(null)
      setNotice(message)
      setReloadKey((k) => k + 1)
    } catch (e) {
      fail(e)
    }
  }

  function edit(unit: Unit) {
    setEditingId(unit.id)
    setForm({ code: unit.code, name: unit.name, type: unit.type, description: unit.description ?? '' })
  }

  const term = search.trim().toLowerCase()
  const visible = list.filter(
    (u) =>
      (isLab || u.active) &&
      (!term || [u.code, u.name, u.type].some((v) => v.toLowerCase().includes(term))),
  )

  return (
    <section>
      <h2>Catálogo de equipos</h2>
      <ErrorBanner message={error} onClose={() => setError(null)} />
      <SuccessBanner message={notice} />

      <div className="card toolbar">
        <label>
          Buscar
          <input
            placeholder="Código, nombre o tipo"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </label>
        <label>
          Desde
          <input type="datetime-local" value={from} onChange={(e) => setFrom(e.target.value)} />
        </label>
        <label>
          Hasta
          <input type="datetime-local" value={to} onChange={(e) => setTo(e.target.value)} />
        </label>
        {!isLab && (
          <label className="grow">
            Motivo (opcional)
            <input value={reason} onChange={(e) => setReason(e.target.value)} maxLength={500} />
          </label>
        )}
      </div>

      <table>
        <thead>
          <tr>
            <th>Código</th>
            <th>Nombre</th>
            <th>Tipo</th>
            <th>Estado</th>
            <th>Disponibilidad</th>
            <th>Acciones</th>
          </tr>
        </thead>
        <tbody>
          {visible.map((u) => {
            const a = availability[u.id]
            return (
              <tr key={u.id}>
                <td>{u.code}</td>
                <td>
                  {u.name}
                  {u.description && <div className="muted small">{u.description}</div>}
                </td>
                <td>{u.type}</td>
                <td>
                  <StatusBadge status={u.active ? u.status : 'INACTIVA'} />
                </td>
                <td>
                  {a ? (
                    <span title={`${formatDate(a.from)} → ${formatDate(a.to)}`}>
                      {a.available ? '✅ Disponible' : `❌ ${a.reason ?? 'No disponible'}`}
                    </span>
                  ) : (
                    <span className="muted">—</span>
                  )}
                </td>
                <td className="actions">
                  <button type="button" className="secondary" onClick={() => checkAvailability(u)}>
                    Consultar
                  </button>
                  {!isLab && (
                    <button
                      type="button"
                      onClick={() => reserve(u)}
                      disabled={!u.active || u.status !== 'OPERATIVA'}
                    >
                      Reservar
                    </button>
                  )}
                  {isLab && u.active && (
                    <>
                      <button type="button" className="secondary" onClick={() => edit(u)}>
                        Editar
                      </button>
                      {u.status === 'OPERATIVA' ? (
                        <button
                          type="button"
                          className="secondary"
                          onClick={() => changeUnit(() => units.outOfService(u.id), `${u.code} fuera de servicio.`)}
                        >
                          Fuera de servicio
                        </button>
                      ) : (
                        <button
                          type="button"
                          className="secondary"
                          onClick={() => changeUnit(() => units.operational(u.id), `${u.code} operativa.`)}
                        >
                          Marcar operativa
                        </button>
                      )}
                      <button
                        type="button"
                        className="danger"
                        onClick={() => changeUnit(() => units.deactivate(u.id), `${u.code} desactivada.`)}
                      >
                        Desactivar
                      </button>
                    </>
                  )}
                </td>
              </tr>
            )
          })}
          {visible.length === 0 && (
            <tr>
              <td colSpan={6} className="muted">
                No hay unidades que coincidan.
              </td>
            </tr>
          )}
        </tbody>
      </table>

      {isLab && (
        <form className="card form-grid" onSubmit={saveUnit}>
          <h3>{editingId === null ? 'Nueva unidad' : `Editar unidad #${editingId}`}</h3>
          <label>
            Código
            <input
              value={form.code}
              onChange={(e) => setForm({ ...form, code: e.target.value })}
              maxLength={50}
              required
            />
          </label>
          <label>
            Nombre
            <input
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              maxLength={120}
              required
            />
          </label>
          <label>
            Tipo
            <input
              value={form.type}
              onChange={(e) => setForm({ ...form, type: e.target.value })}
              placeholder="Laptop, Proyector…"
              maxLength={60}
              required
            />
          </label>
          <label className="wide">
            Descripción (opcional)
            <input
              value={form.description ?? ''}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              maxLength={500}
            />
          </label>
          <div className="actions wide">
            <button type="submit">{editingId === null ? 'Crear unidad' : 'Guardar cambios'}</button>
            {editingId !== null && (
              <button
                type="button"
                className="secondary"
                onClick={() => {
                  setEditingId(null)
                  setForm(EMPTY_UNIT)
                }}
              >
                Cancelar edición
              </button>
            )}
          </div>
        </form>
      )}
    </section>
  )
}
