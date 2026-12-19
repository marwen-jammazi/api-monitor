import { formatDateTime, formatDuration } from '../format'
import type { Incident } from '../types'

export default function IncidentLog({ incidents, now }: { incidents: Incident[]; now: number }) {
  if (incidents.length === 0) {
    return <p className="muted">No incidents. An incident opens after 3 failed checks in a row.</p>
  }
  return (
    <div className="table-scroll">
      <table className="log">
        <thead><tr><th>Status</th><th>Started</th><th>Duration</th><th>Last error</th></tr></thead>
        <tbody>
          {incidents.map((incident) => {
            const ongoing = incident.resolvedAt === null
            const end = ongoing ? now : Date.parse(incident.resolvedAt as string)
            return (
              <tr key={incident.id}>
                <td>
                  <span className={`status-dot ${ongoing ? 'critical' : 'ok'}`} aria-hidden="true" />
                  {ongoing ? 'Ongoing' : 'Resolved'}
                </td>
                <td>{formatDateTime(incident.startedAt)}</td>
                <td>{formatDuration(end - Date.parse(incident.startedAt))}</td>
                <td>{incident.lastError ?? '—'}</td>
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}