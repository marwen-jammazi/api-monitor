import {
  Area, AreaChart, CartesianGrid, ReferenceDot, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts'
import { formatDateTime, formatMs, formatTick } from '../format'
import type { StatsPoint, StatsRange } from '../types'

interface Row {
  t: number
  avg: number | null
  checks: number
  failures: number
}

interface TooltipProps {
  active?: boolean
  payload?: ReadonlyArray<{ payload: Row }>
}

function ChartTooltip({ active, payload }: TooltipProps) {
  if (!active || !payload || payload.length === 0) return null
  const row = payload[0].payload
  return (
    <div className="tooltip">
      <div className="tooltip-time">{formatDateTime(row.t)}</div>
      <div className="tooltip-row">
        <span className="key" style={{ background: 'var(--series-1)' }} />
        <strong>{formatMs(row.avg)}</strong>
        <span className="tooltip-label">average response</span>
      </div>
      {row.failures > 0 && (
        <div className="tooltip-row">
          <span className="key" style={{ background: 'var(--critical)' }} />
          <strong>{row.failures}</strong>
          <span className="tooltip-label">failed of {row.checks} checks</span>
        </div>
      )}
    </div>
  )
}

export default function LatencyChart({ points, range }: { points: StatsPoint[]; range: StatsRange }) {
  const rows: Row[] = points.map((p) => ({
    t: Date.parse(p.time), avg: p.avgLatencyMs, checks: p.checks, failures: p.failures,
  }))
  const last = [...rows].reverse().find((r) => r.avg !== null)

  if (rows.length === 0) {
    return <p className="muted">No checks in this period yet. The first result arrives within a minute or two.</p>
  }

  return (
    <figure className="chart" aria-label="Average response time over time">
      <figcaption className="chart-sub">Average response time in milliseconds, successful checks only</figcaption>
      <ResponsiveContainer width="100%" height={280}>
        <AreaChart data={rows} margin={{ top: 20, right: 56, bottom: 0, left: 0 }}>
          <CartesianGrid stroke="var(--grid)" vertical={false} />
          <XAxis dataKey="t" tickFormatter={(t: number) => formatTick(t, range)} minTickGap={56}
                 tick={{ fill: 'var(--muted)', fontSize: 12 }} tickLine={false}
                 axisLine={{ stroke: 'var(--baseline)' }} />
          <YAxis width={48} domain={[0, 'auto']} allowDecimals={false}
                 tick={{ fill: 'var(--muted)', fontSize: 12 }} tickLine={false} axisLine={false} />
          <Tooltip content={<ChartTooltip />} cursor={{ stroke: 'var(--baseline)', strokeWidth: 1 }} />
          <Area type="monotone" dataKey="avg" stroke="var(--series-1)" strokeWidth={2}
                fill="var(--series-1)" fillOpacity={0.1} dot={false} isAnimationActive={false}
                activeDot={{ r: 4, fill: 'var(--series-1)', stroke: 'var(--surface)', strokeWidth: 2 }} />
          {last && last.avg !== null && (
            <ReferenceDot x={last.t} y={last.avg} r={4} fill="var(--series-1)"
                          stroke="var(--surface)" strokeWidth={2} ifOverflow="visible"
                          label={{ value: `${Math.round(last.avg)} ms`, position: 'right', fill: 'var(--text)', fontSize: 12 }} />
          )}
        </AreaChart>
      </ResponsiveContainer>

      <details className="table-view">
        <summary>View data as a table</summary>
        <div className="table-scroll">
          <table className="log">
            <thead><tr><th>Time</th><th>Average response</th><th>Checks</th><th>Failed</th></tr></thead>
            <tbody>
              {[...rows].reverse().map((r) => (
                <tr key={r.t}>
                  <td>{formatDateTime(r.t)}</td><td>{formatMs(r.avg)}</td><td>{r.checks}</td><td>{r.failures}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </details>
    </figure>
  )
}