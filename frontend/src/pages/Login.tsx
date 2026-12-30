    import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { ApiError } from '../api'
import { useAuth } from '../authContext'
import { useDelayedFlag } from '../useDelayedFlag'

export default function Login() {
  const auth = useAuth()
  const navigate = useNavigate()
  const [mode, setMode] = useState<'login' | 'register'>('login')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const slow = useDelayedFlag(busy)

  async function run(action: () => Promise<void>) {
    setBusy(true)
    setError(null)
    try {
      await action()
      navigate('/')
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not reach the server')
    } finally {
      setBusy(false)
    }
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    void run(() => (mode === 'login' ? auth.login(email, password) : auth.register(email, password)))
  }

  return (
    <main className="auth-page">
      <section className="card auth-card">
        <h1>API Monitor</h1>
        <p className="muted">Uptime and latency monitoring with incident alerts.</p>

        <button className="button demo" type="button" disabled={busy} onClick={() => void run(auth.guest)}>
          Try the demo
        </button>
        <p className="hint">No signup. A temporary account is created for you.</p>
        {slow && (
          <p className="notice" role="status">
            Waking up the server… free hosting sleeps when idle, so the first request can take up to a minute.
          </p>
        )}

        <div className="divider">or</div>

        <form onSubmit={submit}>
          <label>
            Email
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)}
                   autoComplete="email" required />
          </label>
          <label>
            Password
            <input type="password" value={password} onChange={(e) => setPassword(e.target.value)}
                   autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                   minLength={8} maxLength={72} required />
          </label>
          {error && <p className="error" role="alert">{error}</p>}
          <button className="button primary" type="submit" disabled={busy}>
            {mode === 'login' ? 'Log in' : 'Create account'}
          </button>
        </form>

        <button className="link" type="button"
                onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError(null) }}>
          {mode === 'login' ? 'Need an account? Register' : 'Have an account? Log in'}
        </button>
      </section>
    </main>
  )
}