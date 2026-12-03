import { useEffect, useRef, useState, type FormEvent } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { ApiError, errorMessage } from '../../api/client'
import { studentApi } from '../../api/endpoints'
import { Logo } from '../../components/Logo'
import { Stage } from '../../components/Stage'
import { Button, ButtonLink } from '../../components/ui'

function friendly(err: unknown): string {
  if (err instanceof ApiError) {
    if (err.status === 404) return 'No game with that PIN. Check the big screen and try again.'
    if (err.message.includes('not enrolled')) return 'You’re not in this game’s classroom yet. Ask your teacher for the class invite first.'
    if (err.message.includes('already ended')) return 'That game has already finished.'
  }
  return errorMessage(err)
}

export default function JoinGame() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const initial = (params.get('code') ?? '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 6)
  const [pin, setPin] = useState(initial)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const autoTried = useRef(false)

  const join = async (code: string) => {
    setBusy(true)
    setError('')
    try {
      const session = await studentApi.joinSession(code)
      navigate(`/play/${session.id}`, { replace: true })
    } catch (err) {
      setError(friendly(err))
      setBusy(false)
    }
  }

  // Arriving from the QR code: join straight away.
  useEffect(() => {
    if (initial.length === 6 && !autoTried.current) {
      autoTried.current = true
      void join(initial)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const submit = (e: FormEvent) => {
    e.preventDefault()
    if (pin.length === 6) void join(pin)
  }

  return (
    <div className="spotlight flex min-h-dvh flex-col items-center justify-center gap-10 px-4 py-10">
      <Logo size="lg" to="/student" />
      <Stage className="w-full max-w-md">
        <form onSubmit={submit} className="flex flex-col gap-4 p-6 sm:p-8">
          <label htmlFor="pin" className="text-center font-display text-lg text-gold">Game PIN</label>
          <input
            id="pin"
            value={pin}
            onChange={(e) => setPin(e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 6))}
            placeholder="ABC123"
            autoComplete="off"
            autoCapitalize="characters"
            autoFocus={!initial}
            className="h-16 rounded-2xl border-2 border-night-500 bg-night-950/70 text-center font-display text-3xl tracking-[0.3em] text-white placeholder:text-night-600 outline-none focus:border-gold"
          />
          {error && <p className="rounded-xl bg-ruby/10 px-4 py-3 text-center text-sm text-ruby" role="alert">{error}</p>}
          <Button type="submit" size="lg" busy={busy} disabled={pin.length < 6}>Join game</Button>
        </form>
      </Stage>
      <ButtonLink to="/student" variant="ghost" size="sm">My home</ButtonLink>
    </div>
  )
}
