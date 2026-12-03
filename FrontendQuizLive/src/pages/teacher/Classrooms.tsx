import { Copy, Plus, QrCode, School } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { errorMessage } from '../../api/client'
import { teacherApi } from '../../api/endpoints'
import type { Classroom } from '../../api/types'
import { LoadError, Loading } from '../../components/LoadState'
import { Modal } from '../../components/Modal'
import { QrPanel } from '../../components/QrPanel'
import { useToast } from '../../components/Toast'
import { Button, Card, EmptyState, PageHeader, TextArea, TextField } from '../../components/ui'
import { shortDate } from '../../lib/format'
import { useLoad } from '../../lib/useLoad'

export function inviteLink(classroomId: string) {
  return `${window.location.origin}/join-class/${classroomId}`
}

export default function Classrooms() {
  const toast = useToast()
  const { data, setData, error, loading, reload } = useLoad(() => teacherApi.classrooms())
  const [creating, setCreating] = useState(false)
  const [inviteFor, setInviteFor] = useState<Classroom | null>(null)
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [busy, setBusy] = useState(false)

  const create = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true)
    try {
      const created = await teacherApi.createClassroom(name.trim(), description.trim())
      setData([...(data ?? []), created])
      setCreating(false)
      setName('')
      setDescription('')
      toast.success(`“${created.name}” created. Share the invite with your students.`)
      setInviteFor(created)
    } catch (err) {
      toast.error(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHeader
        title="Classrooms"
        subtitle="Students join a classroom once; then they can play any quiz you host for it."
        actions={<Button onClick={() => setCreating(true)}><Plus className="size-5" /> New classroom</Button>}
      />

      {loading && !data ? (
        <Loading />
      ) : error ? (
        <LoadError message={error} onRetry={reload} />
      ) : data!.length === 0 ? (
        <EmptyState icon={<School className="size-8" />} title="No classrooms yet">
          Create one, then show its invite QR code on the projector so students can join.
        </EmptyState>
      ) : (
        <div className="grid gap-3 md:grid-cols-2 lg:grid-cols-3">
          {data!.map((c) => (
            <Card key={c.id} className="flex flex-col gap-4">
              <div className="flex-1">
                <p className="text-lg font-semibold text-white">{c.name}</p>
                {c.description && <p className="mt-1 line-clamp-2 text-sm text-night-300">{c.description}</p>}
                <p className="mt-2 text-xs text-night-400">Created {shortDate(c.createdAt)}</p>
              </div>
              <div className="flex gap-2">
                <Button variant="cyan" size="sm" onClick={() => setInviteFor(c)}><QrCode className="size-4" /> Invite</Button>
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => void navigator.clipboard?.writeText(inviteLink(c.id)).then(() => toast.success('Invite link copied'))}
                >
                  <Copy className="size-4" /> Copy link
                </Button>
              </div>
            </Card>
          ))}
        </div>
      )}

      <Modal open={creating} onClose={() => setCreating(false)} title="New classroom">
        <form onSubmit={create} className="flex flex-col gap-4">
          <TextField label="Name" required maxLength={120} value={name} onChange={(e) => setName(e.target.value)} placeholder="Grade 10 · Physics" autoFocus />
          <TextArea label="Description (optional)" maxLength={1000} value={description} onChange={(e) => setDescription(e.target.value)} />
          <Button type="submit" busy={busy} disabled={!name.trim()}>Create classroom</Button>
        </form>
      </Modal>

      <Modal open={inviteFor !== null} onClose={() => setInviteFor(null)} title={`Join “${inviteFor?.name ?? ''}”`}>
        {inviteFor && (
          <div className="flex flex-col items-center gap-2 py-2">
            <QrPanel url={inviteLink(inviteFor.id)} size={240} caption="Students scan this, sign in, and they're in the class." />
          </div>
        )}
      </Modal>
    </>
  )
}
