import { useEffect, useState } from 'react'

/**
 * Counts down to `endsAt` (a Date.now() timestamp). Pass `frozenMs` to show a paused value.
 * The server sends "time remaining" rather than a clock time, so device clocks never matter.
 */
export function useCountdown(endsAt: number | null, frozenMs: number | null = null): number {
  const [now, setNow] = useState(() => Date.now())

  useEffect(() => {
    if (endsAt === null || frozenMs !== null) return
    const id = window.setInterval(() => setNow(Date.now()), 100)
    return () => window.clearInterval(id)
  }, [endsAt, frozenMs])

  if (frozenMs !== null) return frozenMs
  if (endsAt === null) return 0
  return Math.max(0, endsAt - now)
}
