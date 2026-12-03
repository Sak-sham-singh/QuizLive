import { Crown } from 'lucide-react'
import type { LeaderboardEntry } from '../api/types'
import { initials } from '../lib/format'

const medal = ['bg-gold text-night-950', 'bg-night-200 text-night-950', 'bg-[#e08a4c] text-night-950']

export function LeaderboardList({
  entries,
  highlightId,
  limit,
  big = false,
}: {
  entries: LeaderboardEntry[]
  highlightId?: string
  limit?: number
  big?: boolean
}) {
  const shown = limit ? entries.slice(0, limit) : entries
  if (shown.length === 0) return <p className="py-6 text-center text-night-400">No scores yet.</p>
  return (
    <ol className="flex flex-col gap-2">
      {shown.map((entry, i) => {
        const me = entry.studentId === highlightId
        return (
          <li
            key={entry.studentId}
            style={{ animationDelay: `${i * 50}ms` }}
            className={`flex animate-rise items-center gap-3 rounded-2xl px-3 py-2.5 ${big ? 'sm:px-5 sm:py-4' : ''} ${
              me ? 'bg-gold/15 ring-2 ring-gold/60' : 'bg-night-900/60'
            }`}
          >
            <span
              className={`grid shrink-0 place-items-center rounded-xl font-display ${big ? 'size-11 text-lg' : 'size-9 text-sm'} ${
                medal[entry.rank - 1] ?? 'bg-night-700 text-night-200'
              }`}
            >
              {entry.rank}
            </span>
            <span className={`hidden shrink-0 place-items-center rounded-full bg-night-700 text-xs font-bold text-night-200 sm:grid ${big ? 'size-10' : 'size-8'}`}>
              {initials(entry.studentName)}
            </span>
            <span className={`flex-1 truncate font-semibold text-night-100 ${big ? 'text-xl' : ''}`}>
              {entry.studentName}
              {me && <span className="ml-2 text-xs font-bold text-gold">YOU</span>}
            </span>
            {entry.rank === 1 && entry.score > 0 && <Crown className="size-5 text-gold" />}
            <span className={`font-display tabular-nums text-gold ${big ? 'text-2xl' : 'text-lg'}`}>{entry.score}</span>
          </li>
        )
      })}
    </ol>
  )
}
