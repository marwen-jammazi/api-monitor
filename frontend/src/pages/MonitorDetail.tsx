import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api, describeError } from '../api'
import IncidentLog from '../components/IncidentLog'
import LatencyChart from '../components/LatencyChart'
import Topbar from '../components/Topbar'
import { formatInterval, formatMs, formatPercent } from '../format'
import type { Incident, Monitor, Stats, StatsRange } from '../types'

const RANGES: { key: StatsRange; label: string }[] = [
  { key: '24h', label: '24 hours' },
  { key: '7d', label: '7 days' },
  { key: '30d', label: '30 days' },
]

function Tile({ label, value }: { label: string; value: string }) {
  return (
    <div className="tile">
      <span className="tile-label">{label}</span>
      <span className="tile-value">{value}</span>
    </div>
  )
}

export default function MonitorDetail() {
  const { id } = useParams()
  const [monitor, setMonitor] = useState<Monitor | null>(null)
  const [stats, setStats] = useState<Stats | null>(null)
  const [incidents, setIncidents] = useState<Incident[] | null>(null)
  const [range, setRange] = useState<StatsRange>('24h')
  const [error, setError] = useState<string | null>(null)
  const [loadedKey, setLoadedKey] = useState('')
  const [tick, setTick] = useState(0)
  const [now, setNow] = useState(() => Date.now())

  // refresh every 30 seconds so new checks appear without reloading the page
  useEffect(() => {
    const timer = setInterval(() => {
      setTick((t) => t + 1)
      setNow(Date.now())
    }, 30_000)
    return () => clearInterval(timer)
  }, [])

  useEffect(() => {
    let cancelled = false
    api<Monitor>(`/api/monitors/${id}`)
      .then((data) => { if (!cancelled) setMonitor(data) })
      .catch((e) => { if (!cancelled) setError(describeError(e)) })
    return () => { cancelled = true }
  }, [id])

  // the stats are "loading" until the data for the current id, range and refresh tick has arrived
  const requestKey = `${id}:${range}:${tick}`
  const loading = loadedKey !== requestKey

  useEffect(() => {
    let cancelled = false
    api<Stats>(`/api/monitors/${id}/stats?range=${range}`)
      .then((data) => { if (!cancelled) { setStats(data); setError(null); setLoadedKey(requestKey) } })
      .catch((e) => { if (!cancelled) { setError(describeError(e)); setLoadedKey(requestKey) } })
    return () => { cancelled = true }
  }, [id, range, requestKey])

  useEffect(() => {
    let cancelled = false
    api<Incident[]>(`/api/monitors/${id}/incidents`)
      .then((data) => { if (!cancelled) setIncidents(data) })
      .catch(() => { /* the stats request already shows errors */ })
    return () => { cancelled = true }
  }, [id, tick])

  return (
    <div className="page">
      <Topbar />
      <main className="content">
        <Link to="/" className="back">← Monitors</Link>

        {error && !monitor && <p className="error" role="alert">{error}</p>}

        {monitor && (
          <div className="detail-head">
            <h2>{monitor.name}</h2>
            <p className="muted-line">
              {monitor.url} · every {formatInterval(monitor.intervalSeconds)}
              {!monitor.active && <span className="badge"> Paused</span>}
            </p>
          </div>
        )}

        <div className="filters" role="group" aria-label="Time range">
          {RANGES.map((r) => (
            <button key={r.key} type="button" aria-pressed={range === r.key}
                    className={`seg ${range === r.key ? 'selected' : ''}`} onClick={() => setRange(r.key)}>
              {r.label}
            </button>
          ))}
        </div>

        {stats === null && !error && <p className="muted">Loading…</p>}

        {stats && (
          <div className={loading ? 'dim' : undefined}>
            <div className="tiles">
              <Tile label="Uptime" value={formatPercent(stats.uptimePercent)} />
              <Tile label="Average response" value={formatMs(stats.avgLatencyMs)} />
              <Tile label="p95 response" value={formatMs(stats.p95LatencyMs)} />
              <Tile label="Checks" value={stats.totalChecks.toLocaleString()} />
            </div>

            <section className="card chart-card">
              <h3>Response time</h3>
              <LatencyChart points={stats.series} range={range} />
            </section>
          </div>
        )}

        <section className="card chart-card">
          <h3>Incidents</h3>
          {incidents === null ? <p className="muted">Loading…</p> : <IncidentLog incidents={incidents} now={now} />}
        </section>
      </main>
    </div>
  )
}