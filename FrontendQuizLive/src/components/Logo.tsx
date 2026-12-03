import { Link } from 'react-router-dom'

export function Logo({ to = '/', size = 'md' }: { to?: string; size?: 'md' | 'lg' | 'xl' }) {
  const text = size === 'xl' ? 'text-5xl sm:text-7xl' : size === 'lg' ? 'text-3xl sm:text-4xl' : 'text-xl'
  return (
    <Link to={to} className={`font-display leading-none tracking-wide ${text} text-shadow-pop`} aria-label="QuizLive home">
      <span className="text-gold">QUIZ</span>
      <span className="text-pink">LIVE</span>
    </Link>
  )
}
