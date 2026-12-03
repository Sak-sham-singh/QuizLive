import { UserPlus } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { ApiError, errorMessage } from '../../api/client'
import { adminApi } from '../../api/endpoints'
import type { User } from '../../api/types'
import { useToast } from '../../components/Toast'
import { Button, Card, PageHeader, TextField } from '../../components/ui'

export default function AdminHome() {
  const toast = useToast()
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [busy, setBusy] = useState(false)
  const [created, setCreated] = useState<User[]>([])

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true)
    setFieldErrors({})
    try {
      const teacher = await adminApi.createTeacher(name.trim(), email.trim(), password)
      setCreated((list) => [teacher, ...list])
      setName('')
      setEmail('')
      setPassword('')
      toast.success(`Teacher account created for ${teacher.name}`)
    } catch (err) {
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length) setFieldErrors(err.fieldErrors)
      else toast.error(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHeader title="Teachers" subtitle="Create accounts for the teachers who host games. Share the password with them privately." />
      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <form onSubmit={submit} className="flex flex-col gap-4">
            <TextField label="Full name" required value={name} onChange={(e) => setName(e.target.value)} error={fieldErrors.name} />
            <TextField label="Email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} error={fieldErrors.email} />
            <TextField label="Temporary password" type="password" autoComplete="new-password" required minLength={8} value={password} onChange={(e) => setPassword(e.target.value)} error={fieldErrors.password} hint="At least 8 characters." />
            <Button type="submit" busy={busy}><UserPlus className="size-4" /> Create teacher</Button>
          </form>
        </Card>
        <Card>
          <h2 className="mb-3 font-display text-lg text-white">Created this visit</h2>
          {created.length === 0 ? (
            <p className="text-sm text-night-400">New teacher accounts will appear here.</p>
          ) : (
            <ul className="flex flex-col gap-2">
              {created.map((t) => (
                <li key={t.id} className="rounded-2xl bg-night-900/60 px-4 py-3">
                  <p className="font-semibold text-night-100">{t.name}</p>
                  <p className="text-sm text-night-300">{t.email}</p>
                </li>
              ))}
            </ul>
          )}
        </Card>
      </div>
    </>
  )
}
