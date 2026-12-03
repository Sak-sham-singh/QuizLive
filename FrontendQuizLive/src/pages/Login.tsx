import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom'
import { errorMessage } from '../api/client'
import { homeFor, useAuth } from '../auth/AuthContext'
import { Logo } from '../components/Logo'
import { Button, Card, TextField } from '../components/ui'

/** Only follow in-app paths after login, never an external URL. */
export function safeNext(next: string | null): string | null {
  return next && next.startsWith('/') && !next.startsWith('//') ? next : null
}

export function AuthLayout({ title, subtitle, children }: { title: string; subtitle: string; children: React.ReactNode }) {
  return (
    <div className="spotlight flex min-h-dvh flex-col items-center justify-center px-4 py-10">
      <Logo size="lg" />
      <Card className="mt-8 w-full max-w-md animate-pop">
        <h1 className="font-display text-2xl text-white">{title}</h1>
        <p className="mt-1 mb-6 text-night-300">{subtitle}</p>
        {children}
      </Card>
    </div>
  )
}

export default function Login() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const next = safeNext(params.get('next'))
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  if (user) return <Navigate to={next ?? homeFor(user)} replace />

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      const signedIn = await login(email, password)
      navigate(next ?? homeFor(signedIn), { replace: true })
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <AuthLayout title="Welcome back" subtitle="Sign in to host or play.">
      <form onSubmit={submit} className="flex flex-col gap-4">
        <TextField label="Email" type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
        <TextField label="Password" type="password" autoComplete="current-password" required value={password} onChange={(e) => setPassword(e.target.value)} />
        {error && <p className="rounded-xl bg-ruby/10 px-4 py-3 text-sm text-ruby" role="alert">{error}</p>}
        <Button type="submit" size="lg" busy={busy}>Sign in</Button>
      </form>
      <p className="mt-6 text-center text-sm text-night-300">
        Student without an account?{' '}
        <Link to={`/register${next ? `?next=${encodeURIComponent(next)}` : ''}`} className="font-semibold text-gold hover:underline">
          Create one
        </Link>
      </p>
      <p className="mt-2 text-center text-xs text-night-400">Teacher accounts are created by your school admin.</p>
    </AuthLayout>
  )
}
