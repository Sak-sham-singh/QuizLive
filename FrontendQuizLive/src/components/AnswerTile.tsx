import { Check, X } from 'lucide-react'
import type { OptionKey } from '../api/types'

export const OPTION_STYLE: Record<OptionKey, { tile: string; letter: string; label: string }> = {
  A: { tile: 'bg-pink text-white shadow-[0_6px_0_#c2185b]', letter: 'bg-white/20 text-white', label: 'pink' },
  B: { tile: 'bg-cyan text-night-950 shadow-[0_6px_0_#0e9ea2]', letter: 'bg-night-950/15 text-night-950', label: 'cyan' },
  C: { tile: 'bg-gold text-night-950 shadow-[0_6px_0_var(--color-gold-deep)]', letter: 'bg-night-950/15 text-night-950', label: 'gold' },
  D: { tile: 'bg-violet text-white shadow-[0_6px_0_#5b21b6]', letter: 'bg-white/20 text-white', label: 'violet' },
}

export type TileState = 'idle' | 'selected' | 'correct' | 'wrong' | 'dimmed'

interface AnswerTileProps {
  letter: OptionKey
  text?: string
  state?: TileState
  size?: 'phone' | 'screen' | 'projector'
  onClick?: () => void
  disabled?: boolean
}

export function AnswerTile({ letter, text, state = 'idle', size = 'screen', onClick, disabled }: AnswerTileProps) {
  const style = OPTION_STYLE[letter]
  const textSize =
    size === 'projector' ? 'text-[clamp(1.25rem,2.6vw,2.75rem)]' : size === 'phone' ? 'text-lg' : 'text-lg sm:text-xl'
  const letterSize = size === 'projector' ? 'size-[clamp(2.5rem,4.5vw,4.5rem)] text-[clamp(1.25rem,2.4vw,2.5rem)]' : 'size-11 text-xl'
  const stateClasses = {
    idle: '',
    selected: 'ring-4 ring-white ring-offset-4 ring-offset-night-950 scale-[1.02]',
    correct: 'ring-4 ring-lime ring-offset-4 ring-offset-night-950 scale-[1.03]',
    wrong: 'opacity-45 saturate-50',
    dimmed: 'opacity-35 saturate-50',
  }[state]

  const classes = `relative flex h-full min-h-20 w-full items-center gap-4 rounded-2xl p-4 text-left font-semibold transition-all duration-300 sm:p-5 ${style.tile} ${stateClasses} ${
    onClick && !disabled ? 'cursor-pointer hover:-translate-y-0.5 active:translate-y-1 active:shadow-none' : ''
  }`
  const content = (
    <>
      <span className={`grid shrink-0 place-items-center rounded-xl font-display ${letterSize} ${style.letter}`}>{letter}</span>
      {text && <span className={`flex-1 leading-snug ${textSize}`}>{text}</span>}
      {state === 'correct' && (
        <span className="absolute -right-2 -top-2 grid size-9 place-items-center rounded-full bg-lime text-night-950 shadow-lg">
          <Check className="size-5" strokeWidth={3} />
        </span>
      )}
      {state === 'wrong' && (
        <span className="absolute -right-2 -top-2 grid size-9 place-items-center rounded-full bg-ruby text-white shadow-lg">
          <X className="size-5" strokeWidth={3} />
        </span>
      )}
    </>
  )
  if (!onClick) return <div className={classes}>{content}</div>
  return (
    <button type="button" onClick={onClick} disabled={disabled} aria-label={`Answer ${letter}${text ? `: ${text}` : ''}`} className={classes}>
      {content}
    </button>
  )
}
