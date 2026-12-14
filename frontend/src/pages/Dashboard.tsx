import { useEffect, useState } from 'react'
import { api, ApiError } from '../api'
import { useAuth } from '../authContext'
import type { Monitor } from '../types'

export default function Dashboard() {
  const { logout } = useAuth()
  const [monitors, setMonitors] = useState<Monitor[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api<Monitor[]>('/api/monitors')
      .then(setMonitors)
      .catch((e) => setError(e instanceof ApiError ? e.message : 'Could not reach the server'))
  }, [])

  return (
    <div className="page">
      <header className="topbar">
        <strong>API Monitor</strong>
        <button className="button" onClick={logout}>Log out</button>
      </header>
      <main className="content">
        {error && <p className="error" role="alert">{error}</p>}
        {!error && monitors === null && <p className="muted">Loading…</p>}
        {monitors && <p>You have {monitors.length} monitor{monitors.length === 1 ? '' : 's'}.</p>}
      </main>
    </div>
  )
}   