import { useEffect, useState } from 'react'

// Becomes true only after `active` has stayed true for `delayMs`.
// Used to show a "waking up the server" notice only when a request is slow.
export function useDelayedFlag(active: boolean, delayMs = 3000): boolean {
  const [elapsed, setElapsed] = useState(false)

  useEffect(() => {
    if (!active) return
    const timer = setTimeout(() => setElapsed(true), delayMs)
    return () => {
      clearTimeout(timer)
      setElapsed(false)
    }
  }, [active, delayMs])

  return active && elapsed
}
