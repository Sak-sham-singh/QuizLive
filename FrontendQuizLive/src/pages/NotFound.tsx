import { homeFor, useAuth } from '../auth/AuthContext'
import { Logo } from '../components/Logo'
import { ButtonLink } from '../components/ui'

export default function NotFound() {
  const { user } = useAuth()
  return (
    <div className="spotlight flex min-h-dvh flex-col items-center justify-center gap-6 px-4 text-center">
      <Logo size="lg" />
      <p className="font-display text-7xl text-pink">404</p>
      <p className="text-lg text-night-300">This stage is empty. The show must be somewhere else.</p>
      <ButtonLink to={homeFor(user)}>Back to the show</ButtonLink>
    </div>
  )
}
