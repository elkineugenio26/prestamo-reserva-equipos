import { useCallback, useEffect, useState } from 'react'
import { logout, me } from './api/auth'
import type { CurrentUser } from './api/types'
import { CatalogPage } from './pages/CatalogPage'
import { LoginPage } from './pages/LoginPage'
import { RequestsPage } from './pages/RequestsPage'

type Page = 'catalog' | 'requests'

// La app no guarda nada en localStorage: al recargar pregunta al backend
// quién es el usuario de la sesión (GET /api/auth/me). 401 = mostrar login.
function App() {
  const [user, setUser] = useState<CurrentUser | null>(null)
  const [checking, setChecking] = useState(true)
  const [page, setPage] = useState<Page>('catalog')

  useEffect(() => {
    me()
      .then(setUser)
      .catch(() => setUser(null))
      .finally(() => setChecking(false))
  }, [])

  const sessionExpired = useCallback(() => setUser(null), [])

  async function handleLogout() {
    try {
      await logout()
    } finally {
      setUser(null)
      setPage('catalog')
    }
  }

  if (checking) return <p className="center muted">Cargando…</p>
  if (!user) return <LoginPage onLogin={setUser} />

  return (
    <>
      <header className="topbar">
        <strong>Préstamo y reserva de equipos</strong>
        <nav>
          <button
            type="button"
            className={page === 'catalog' ? 'tab active' : 'tab'}
            onClick={() => setPage('catalog')}
          >
            Catálogo
          </button>
          <button
            type="button"
            className={page === 'requests' ? 'tab active' : 'tab'}
            onClick={() => setPage('requests')}
          >
            {user.role === 'LABORATORISTA' ? 'Solicitudes' : 'Mis solicitudes'}
          </button>
        </nav>
        <span className="user">
          {user.username} · <em>{user.role}</em>
          <button type="button" className="secondary" onClick={handleLogout}>
            Cerrar sesión
          </button>
        </span>
      </header>
      <main className="content">
        {page === 'catalog' ? (
          <CatalogPage user={user} onSessionExpired={sessionExpired} />
        ) : (
          <RequestsPage user={user} onSessionExpired={sessionExpired} />
        )}
      </main>
    </>
  )
}

export default App
