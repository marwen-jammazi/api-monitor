export interface TokenResponse {
  token: string
  expiresInSeconds: number
}

export interface Monitor {
  id: number
  name: string
  url: string
  intervalSeconds: number
  active: boolean
  createdAt: string
  alertEmail: string | null
  alertWebhookUrl: string | null
}   
export interface MonitorInput {
  name: string
  url: string
  intervalSeconds: number
  active: boolean
  alertEmail: string
  alertWebhookUrl: string
}
export type StatsRange = '24h' | '7d' | '30d'

export interface StatsPoint {
  time: string
  avgLatencyMs: number | null
  checks: number
  failures: number
}

export interface Stats {
  range: StatsRange
  totalChecks: number
  uptimePercent: number | null
  avgLatencyMs: number | null
  p95LatencyMs: number | null
  series: StatsPoint[]
}

export interface Incident {
  id: number
  startedAt: string
  resolvedAt: string | null
  lastError: string | null
}