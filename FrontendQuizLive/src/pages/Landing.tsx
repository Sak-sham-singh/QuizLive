import { ArrowRight, MonitorPlay, Smartphone, Trophy } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { homeFor, useAuth } from '../auth/AuthContext'
import { Logo } from '../components/Logo'
import { Stage } from '../components/Stage'
import { Button, ButtonLink } from '../components/ui'

export default function Landing() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [pin, setPin] = useState('')

  const submit = (e: FormEvent) => {
    e.preventDefault()
    const code = pin.trim().toUpperCase()
    if (code) navigate(`/play?code=${encodeURIComponent(code)}`)
  }

  return (
    <div className="flex min-h-dvh flex-col">
      <header className="mx-auto flex w-full max-w-6xl items-center justify-between px-4 py-5 sm:px-6">
        <Logo />
        {user ? (
          <ButtonLink to={homeFor(user)} variant="ghost" size="sm">
            My dashboard <ArrowRight className="size-4" />
          </ButtonLink>
        ) : (
          <div className="flex gap-2">
            <ButtonLink to="/login" variant="ghost" size="sm">Sign in</ButtonLink>
            <ButtonLink to="/register" variant="subtle" size="sm" className="hidden sm:inline-flex">Student sign up</ButtonLink>
          </div>
        )}
      </header>

      <main className="spotlight mx-auto flex w-full max-w-6xl flex-1 flex-col items-center px-4 pb-16 pt-6 sm:px-6 sm:pt-12">
        <p className="mb-4 animate-rise rounded-full border border-pink/40 bg-pink/10 px-4 py-1 text-sm font-semibold text-pink">
          ★ The classroom game show ★
        </p>
        <h1 className="animate-rise text-center font-display text-4xl leading-[1.05] text-white text-shadow-pop sm:text-6xl lg:text-7xl">
          Lights. Questions.
          <br />
          <span className="bg-gradient-to-r from-gold via-pink to-cyan bg-clip-text text-transparent">Showtime.</span>
        </h1>
        <p className="mt-5 max-w-xl animate-rise text-center text-lg text-night-300">
          Teachers run the show on the big screen. Students play from their phones. Every answer races up the live leaderboard.
        </p>

        <Stage className="mt-12 w-full max-w-md animate-pop">
          <form onSubmit={submit} className="flex flex-col gap-4 p-6 sm:p-8">
            <label htmlFor="pin" className="text-center font-display text-lg text-gold">Got a game PIN?</label>
            <input
              id="pin"
              value={pin}
              onChange={(e) => setPin(e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 6))}
              placeholder="ABC123"
              autoComplete="off"
              autoCapitalize="characters"
              inputMode="text"
              className="h-16 rounded-2xl border-2 border-night-500 bg-night-950/70 text-center font-display text-3xl tracking-[0.3em] text-white placeholder:text-night-600 outline-none focus:border-gold"
            />
            <Button type="submit" size="lg" disabled={pin.length < 6}>
              Enter the show
            </Button>
          </form>
        </Stage>

        <div className="mt-16 grid w-full gap-4 sm:grid-cols-3">
          {[
            { icon: <MonitorPlay className="size-6" />, title: 'Host on any screen', text: 'A projector-ready stage with a big PIN, QR code and countdown.', tone: 'text-gold' },
            { icon: <Smartphone className="size-6" />, title: 'Play from a phone', text: 'Scan, tap an answer, see if you nailed it the moment time is up.', tone: 'text-cyan' },
            { icon: <Trophy className="size-6" />, title: 'Live leaderboard', text: 'Points for every right answer; speed breaks the ties.', tone: 'text-pink' },
          ].map((f) => (
            <div key={f.title} className="rounded-3xl border border-night-700 bg-night-800/50 p-5">
              <div className={`mb-3 ${f.tone}`}>{f.icon}</div>
              <p className="font-semibold text-night-100">{f.title}</p>
              <p className="mt-1 text-sm text-night-300">{f.text}</p>
            </div>
          ))}
        </div>
      </main>
    </div>
  )
}
