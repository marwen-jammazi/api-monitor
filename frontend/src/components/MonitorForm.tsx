import { useState, type FormEvent } from 'react'
import type { Monitor, MonitorInput } from '../types'

const INTERVALS = [
  { seconds: 30, label: '30 seconds' },
  { seconds: 60, label: '1 minute' },
  { seconds: 300, label: '5 minutes' },
  { seconds: 900, label: '15 minutes' },
  { seconds: 1800, label: '30 minutes' },
  { seconds: 3600, label: '1 hour' },
]

interface Props {
  initial: Monitor | null
  isGuest: boolean
  busy: boolean
  error: string | null
  onSave: (input: MonitorInput) => void
  onCancel: () => void
}

export default function MonitorForm({ initial, isGuest, busy, error, onSave, onCancel }: Props) {
  const [name, setName] = useState(initial?.name ?? '')
  const [url, setUrl] = useState(initial?.url ?? '')
  const [intervalSeconds, setIntervalSeconds] = useState(initial?.intervalSeconds ?? 60)
  const [active, setActive] = useState(initial?.active ?? true)
  const [alertEmail, setAlertEmail] = useState(initial?.alertEmail ?? '')
  const [alertWebhookUrl, setAlertWebhookUrl] = useState(initial?.alertWebhookUrl ?? '')

  const options = INTERVALS.filter((o) => !isGuest || o.seconds >= 60)
  if (!options.some((o) => o.seconds === intervalSeconds)) {
    options.push({ seconds: intervalSeconds, label: `${intervalSeconds} seconds` })
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    onSave({
      name: name.trim(),
      url: url.trim(),
      intervalSeconds,
      active,
      alertEmail: isGuest ? '' : alertEmail.trim(),
      alertWebhookUrl: isGuest ? '' : alertWebhookUrl.trim(),
    })
  }

  return (
    <form className="card form" onSubmit={submit}>
      <h2>{initial ? 'Edit monitor' : 'New monitor'}</h2>

      <label>
        Name
        <input value={name} onChange={(e) => setName(e.target.value)} maxLength={100} required />
      </label>
      <label>
        URL to check
        <input type="url" value={url} onChange={(e) => setUrl(e.target.value)}
               placeholder="https://example.com/health" maxLength={2048} required />
      </label>
      <label>
        Check every
        <select value={intervalSeconds} onChange={(e) => setIntervalSeconds(Number(e.target.value))}>
          {options.map((o) => <option key={o.seconds} value={o.seconds}>{o.label}</option>)}
        </select>
      </label>
      {initial && (
        <label className="check">
          <input type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} />
          Active (uncheck to pause)
        </label>
      )}

      {isGuest ? (
        <p className="hint">Email and webhook alerts need a free account.</p>
      ) : (
        <fieldset>
          <legend>Alerts (optional)</legend>
          <label>
            Email
            <input type="email" value={alertEmail} onChange={(e) => setAlertEmail(e.target.value)} maxLength={254} />
          </label>
          <label>
            Webhook URL
            <input type="url" value={alertWebhookUrl} onChange={(e) => setAlertWebhookUrl(e.target.value)}
                   maxLength={2048} />
          </label>
        </fieldset>
      )}

      {error && <p className="error" role="alert">{error}</p>}
      <div className="form-actions">
        <button className="button primary" type="submit" disabled={busy}>Save</button>
        <button className="button" type="button" onClick={onCancel} disabled={busy}>Cancel</button>
      </div>
    </form>
  )
}