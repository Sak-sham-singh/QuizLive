import type { ReactNode } from 'react'

/** A panel framed by chasing marquee lights, for the big game-show moments. */
export function Stage({ children, className = '' }: { children: ReactNode; className?: string }) {
  return (
    <div className={`relative ${className}`}>
      <div className="bulbs" aria-hidden />
      <div className="relative rounded-[1.6rem] border border-gold/25 bg-gradient-to-b from-night-700/90 to-night-800/95 shadow-[0_0_80px_-20px_rgb(255_197_61/0.35)]">
        {children}
      </div>
    </div>
  )
}
