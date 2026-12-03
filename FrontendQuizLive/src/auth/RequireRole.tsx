import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import type { Role } from '../api/types'
import { FullPageSpinner } from '../components/ui'
import { homeFor, useAuth } from './AuthContext'

/** Sends signed-out visitors to login (and back afterwards), and other roles to their own home. */
export function RequireRole({ role, children }: { role: Role; children: ReactNode }) {
  const { user, loading } = useAuth()
  const location = useLocation()
  if (loading) return <FullPageSpinner />
  if (!user) {
    const next = encodeURIComponent(location.pathname + location.search)
    return <Navigate to={`/login?next=${next}`} replace />
  }
  if (user.role !== role) return <Navigate to={homeFor(user)} replace />
  return <>{children}</>
}
