/** Circular countdown that turns pink in the last five seconds. */
export function CountdownRing({ remainingMs, totalMs, size = 96 }: { remainingMs: number; totalMs: number; size?: number }) {
  const fraction = totalMs > 0 ? Math.min(1, remainingMs / totalMs) : 0
  const secondsLeft = Math.ceil(remainingMs / 1000)
  const urgent = remainingMs > 0 && remainingMs <= 5000
  const radius = 44
  const circumference = 2 * Math.PI * radius
  return (
    <div className="relative shrink-0" style={{ width: size, height: size }} role="timer" aria-label={`${secondsLeft} seconds left`}>
      <svg viewBox="0 0 100 100" className="size-full -rotate-90">
        <circle cx="50" cy="50" r={radius} fill="var(--color-night-900)" stroke="var(--color-night-700)" strokeWidth="9" />
        <circle
          cx="50"
          cy="50"
          r={radius}
          fill="none"
          stroke={urgent ? 'var(--color-pink)' : 'var(--color-gold)'}
          strokeWidth="9"
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={circumference * (1 - fraction)}
          className="transition-[stroke-dashoffset] duration-100 ease-linear"
        />
      </svg>
      <span
        className={`absolute inset-0 grid place-items-center font-display ${urgent ? 'text-pink' : 'text-white'}`}
        style={{ fontSize: size * 0.34 }}
      >
        {secondsLeft}
      </span>
    </div>
  )
}

/** Slim bar version for phones. */
export function CountdownBar({ remainingMs, totalMs }: { remainingMs: number; totalMs: number }) {
  const fraction = totalMs > 0 ? Math.min(1, remainingMs / totalMs) : 0
  const urgent = remainingMs > 0 && remainingMs <= 5000
  return (
    <div className="h-2.5 w-full overflow-hidden rounded-full bg-night-700" role="presentation">
      <div
        className={`h-full rounded-full transition-[width] duration-100 ease-linear ${urgent ? 'bg-pink' : 'bg-gold'}`}
        style={{ width: `${fraction * 100}%` }}
      />
    </div>
  )
}
