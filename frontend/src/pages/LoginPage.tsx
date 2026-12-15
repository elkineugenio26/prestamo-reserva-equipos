import { useState, type FormEvent } from 'react'
import { login } from '../api/auth'
import type { CurrentUser } from '../api/types'
import { ErrorBanner } from '../components/ErrorBanner'
import { errorMessage } from '../util/format'

// La contraseña solo vive en el estado del formulario mientras se escribe:
// no se guarda en localStorage/sessionStorage. La sesión la mantiene la cookie del servidor.
export function LoginPage({ onLogin }: { onLogin: (user: CurrentUser) => void }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const user = await login(username.trim(), password)
      setPassword('')
      onLogin(user)
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="login">
      <form className="card" onSubmit={submit}>
        <h1>Préstamo y reserva de equipos</h1>
        <p className="muted">Inicia sesión con una cuenta de demostración.</p>
        <ErrorBanner message={error} />
        <label>
          Usuario
          <input
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoComplete="username"
            required
          />
        </label>
        <label>
          Contraseña
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
            required
          />
        </label>
        <button type="submit" disabled={busy}>
          {busy ? 'Entrando…' : 'Entrar'}
        </button>
      </form>
    </main>
  )
}
