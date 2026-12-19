import type { StatsRange } from './types'

export function formatMs(value: number | null): string {
  return value === null ? '—' : `${Math.round(value)} ms`
}

// Rounds down, so a monitor with any downtime never shows as 100%.
export function formatPercent(value: number | null): string {
  return value === null ? '—' : `${Math.floor(value * 100) / 100}%`
}

export function formatDateTime(value: number | string): string {
  return new Date(value).toLocaleString([], {
    month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit',
  })
}

export function formatTick(value: number, range: StatsRange): string {
  const date = new Date(value)
  return range === '24h'
    ? date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    : date.toLocaleDateString([], { month: 'short', day: 'numeric' })
}

export function formatDuration(milliseconds: number): string {
  const minutes = Math.floor(milliseconds / 60_000)
  if (minutes < 1) return 'under 1 min'
  if (minutes < 60) return `${minutes} min`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours} h ${minutes % 60} min`
  return `${Math.floor(hours / 24)} d ${hours % 24} h`
}

export function formatInterval(seconds: number): string {
  if (seconds < 60) return `${seconds} s`
  if (seconds < 3600) return `${Math.round(seconds / 60)} min`
  return `${Math.round(seconds / 3600)} h`
}