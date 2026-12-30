import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, describeError } from '../api'
import { useAuth } from '../authContext'
import MonitorForm from '../components/MonitorForm'
import Topbar from '../components/Topbar'
import { formatInterval } from '../format'
import { useDelayedFlag } from '../useDelayedFlag'
import type { Monitor, MonitorInput } from '../types'

type Editing = { kind: 'new' } | { kind: 'edit'; monitor: Monitor } | null

const GUEST_LIMIT = 3

export default function Dashboard() {
  const { isGuest } = useAuth()
  const [monitors, setMonitors] = useState<Monitor[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [editing, setEditing] = useState<Editing>(null)
  const [formError, setFormError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const waking = useDelayedFlag(monitors === null && !error)

  useEffect(() => {
    let cancelled = false
    api<Monitor[]>('/api/monitors')
      .then((data) => { if (!cancelled) setMonitors(data) })
      .catch((e) => { if (!cancelled) setError(describeError(e)) })
    return () => { cancelled = true }
  }, [])

  function openForm(next: Editing) {
    setFormError(null)
    setEditing(next)
  }

  async function save(input: MonitorInput) {
    setBusy(true)
    setFormError(null)
    try {
      if (editing?.kind === 'edit') {
        const updated = await api<Monitor>(`/api/monitors/${editing.monitor.id}`, { method: 'PUT', body: input })
        setMonitors((list) => (list ?? []).map((m) => (m.id === updated.id ? updated : m)))
      } else {
        const created = await api<Monitor>('/api/monitors', { method: 'POST', body: input })
        setMonitors((list) => [...(list ?? []), created])
      }
      setEditing(null)
    } catch (e) {
      setFormError(describeError(e))
    } finally {
      setBusy(false)
    }
  }

  async function remove(monitor: Monitor) {
    if (!window.confirm(`Delete "${monitor.name}"? Its history and incidents are deleted too.`)) return
    setError(null)
    try {
      await api<void>(`/api/monitors/${monitor.id}`, { method: 'DELETE' })
      setMonitors((list) => (list ?? []).filter((m) => m.id !== monitor.id))
    } catch (e) {
      setError(describeError(e))
    }
  }

  const atGuestLimit = isGuest && (monitors?.length ?? 0) >= GUEST_LIMIT

  return (
    <div className="page">
      <Topbar />

      <main className="content">
        {isGuest && (
          <p className="notice">
            Demo accounts are limited to {GUEST_LIMIT} monitors and are deleted after 24 hours.
          </p>
        )}

        <div className="page-head">
          <h2>Monitors</h2>
          <button className="button primary" disabled={atGuestLimit || monitors === null}
                  title={atGuestLimit ? 'Demo accounts are limited to 3 monitors' : undefined}
                  onClick={() => openForm({ kind: 'new' })}>
            Add monitor
          </button>
        </div>

        {error && <p className="error" role="alert">{error}</p>}

        {editing && (
          <MonitorForm
            key={editing.kind === 'edit' ? editing.monitor.id : 'new'}
            initial={editing.kind === 'edit' ? editing.monitor : null}
            isGuest={isGuest}
            busy={busy}
            error={formError}
            onSave={(input) => void save(input)}
            onCancel={() => setEditing(null)}
          />
        )}

        {monitors === null && !error && (
          <p className="muted" role="status">
            {waking
              ? 'Waking up the server… free hosting sleeps when idle, so this can take up to a minute.'
              : 'Loading…'}
          </p>
        )}
        {monitors?.length === 0 && !editing && (
          <p className="muted">No monitors yet. Add one to start checking a URL.</p>
        )}

        <ul className="monitor-list">
          {monitors?.map((m) => (
            <li key={m.id} className="card monitor-row">
              <div className="monitor-main">
                <Link to={`/monitors/${m.id}`} className="monitor-link">{m.name}</Link>
                <span>{m.url}</span>
              </div>
              <span className={`badge ${m.active ? 'on' : ''}`}>{m.active ? 'Active' : 'Paused'}</span>
              <span className="meta">every {formatInterval(m.intervalSeconds)}</span>
              <div className="actions">
                <button className="button small" onClick={() => openForm({ kind: 'edit', monitor: m })}>Edit</button>
                <button className="button small danger" onClick={() => void remove(m)}>Delete</button>
              </div>
            </li>
          ))}
        </ul>
      </main>
    </div>
  )
}