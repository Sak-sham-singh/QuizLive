import { LogOut } from 'lucide-react'
import type { ReactNode } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { homeFor, useAuth } from '../auth/AuthContext'
import { initials } from '../lib/format'
import { Logo } from './Logo'

export interface NavItem {
  to: string
  label: string
  icon: ReactNode
  end?: boolean
}

/** Page frame for the dashboard areas: top bar with role navigation, scrollable tabs on phones. */
export function AppShell({ nav }: { nav: NavItem[] }) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `flex shrink-0 items-center gap-2 rounded-xl px-3.5 py-2 text-sm font-semibold transition ${
      isActive ? 'bg-gold text-night-950' : 'text-night-300 hover:bg-white/5 hover:text-white'
    }`

  return (
    <div className="flex min-h-dvh flex-col">
      <header className="sticky top-0 z-30 border-b border-night-700/80 bg-night-950/80 backdrop-blur-lg">
        <div className="mx-auto flex h-16 max-w-6xl items-center gap-4 px-4 sm:px-6">
          <Logo to={homeFor(user)} />
          <nav className="hidden flex-1 items-center gap-1 md:flex" aria-label="Main">
            {nav.map((item) => (
              <NavLink key={item.to} to={item.to} end={item.end} className={linkClass}>
                {item.icon}
                {item.label}
              </NavLink>
            ))}
          </nav>
          <div className="ml-auto flex items-center gap-3">
            <div className="hidden text-right sm:block">
              <p className="text-sm font-semibold text-night-100">{user?.name}</p>
              <p className="text-xs uppercase tracking-wider text-night-400">{user?.role.toLowerCase()}</p>
            </div>
            <span className="grid size-9 place-items-center rounded-full bg-violet text-sm font-bold text-white">{initials(user?.name ?? '?')}</span>
            <button
              onClick={() => {
                logout()
                navigate('/')
              }}
              className="rounded-xl p-2 text-night-300 hover:bg-white/5 hover:text-white"
              aria-label="Sign out"
              title="Sign out"
            >
              <LogOut className="size-5" />
            </button>
          </div>
        </div>
        <nav className="flex gap-1 overflow-x-auto px-3 pb-2 md:hidden" aria-label="Main">
          {nav.map((item) => (
            <NavLink key={item.to} to={item.to} end={item.end} className={linkClass}>
              {item.icon}
              {item.label}
            </NavLink>
          ))}
        </nav>
      </header>
      <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6 sm:px-6 sm:py-10">
        <Outlet />
      </main>
    </div>
  )
}
