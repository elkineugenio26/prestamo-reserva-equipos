import { useEffect, useState } from 'react'

// Pantalla temporal: comprueba que el proxy y el backend responden.
// TODO(MAITE): reemplazar por Login, Catálogo y Solicitudes (ver docs/PLAN-EQUIPO.md).
function App() {
  const [health, setHealth] = useState('consultando…')

  useEffect(() => {
    fetch('/api/health')
      .then((r) => r.json())
      .then((b: { status: string; db: string }) => setHealth(`${b.status} (DB: ${b.db})`))
      .catch(() => setHealth('backend no disponible'))
  }, [])

  return (
    <main style={{ fontFamily: 'system-ui', padding: '2rem' }}>
      <h1>Préstamo y reserva de equipos</h1>
      <p>
        Estado del backend: <strong>{health}</strong>
      </p>
    </main>
  )
}

export default App
