import { School, UserPlus } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { studentApi } from '../../api/endpoints'
import { useAuth } from '../../auth/AuthContext'
import { LoadError, Loading } from '../../components/LoadState'
import { Stage } from '../../components/Stage'
import { useToast } from '../../components/Toast'
import { Button, Card, EmptyState } from '../../components/ui'
import { useLoad } from '../../lib/useLoad'

const UUID = /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/i

export default function StudentHome() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const toast = useToast()
  const { data, error, loading, reload } = useLoad(() => studentApi.classrooms())
  const [pin, setPin] = useState('')
  const [invite, setInvite] = useState('')

  const play = (e: FormEvent) => {
    e.preventDefault()
    if (pin.length === 6) navigate(`/play?code=${pin}`)
  }

  const joinClass = (e: FormEvent) => {
    e.preventDefault()
    const id = invite.match(UUID)?.[0]
    if (!id) {
      toast.error('Paste the invite link your teacher shared (or the class code inside it).')
      return
    }
    navigate(`/join-class/${id}`)
  }

  return (
    <div className="flex flex-col gap-10">
      <div className="text-center">
        <h1 className="font-display text-3xl text-white sm:text-4xl">Hey {user?.name.split(' ')[0]}!</h1>
        <p className="mt-2 text-night-300">Your teacher will show a PIN on the big screen.</p>
      </div>

      <Stage className="mx-auto w-full max-w-md">
        <form onSubmit={play} className="flex flex-col gap-4 p-6 sm:p-8">
          <label htmlFor="pin" className="text-center font-display text-lg text-gold">Game PIN</label>
          <input
            id="pin"
            value={pin}
            onChange={(e) => setPin(e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 6))}
            placeholder="ABC123"
            autoComplete="off"
            autoCapitalize="characters"
            className="h-16 rounded-2xl border-2 border-night-500 bg-night-950/70 text-center font-display text-3xl tracking-[0.3em] text-white placeholder:text-night-600 outline-none focus:border-gold"
          />
          <Button type="submit" size="lg" disabled={pin.length < 6}>Join game</Button>
        </form>
      </Stage>

      <section>
        <h2 className="mb-4 font-display text-xl text-white">My classrooms</h2>
        {loading && !data ? (
          <Loading />
        ) : error ? (
          <LoadError message={error} onRetry={reload} />
        ) : data!.length === 0 ? (
          <EmptyState icon={<School className="size-8" />} title="You’re not in a classroom yet">
            You need to join your teacher’s classroom before you can play their games. Scan their invite QR code, or paste the invite link below.
          </EmptyState>
        ) : (
          <div className="grid gap-3 sm:grid-cols-2">
            {data!.map((c) => (
              <Card key={c.id} className="!p-4">
                <p className="font-semibold text-white">{c.name}</p>
                <p className="text-sm text-night-300">with {c.teacherName}</p>
              </Card>
            ))}
          </div>
        )}
        <Card className="mt-4">
          <form onSubmit={joinClass} className="flex flex-col gap-3 sm:flex-row sm:items-end">
            <div className="flex-1">
              <label htmlFor="invite" className="mb-1.5 block text-sm font-medium text-night-300">Join another classroom</label>
              <input
                id="invite"
                value={invite}
                onChange={(e) => setInvite(e.target.value)}
                placeholder="Paste invite link"
                className="h-12 w-full rounded-xl border border-night-600 bg-night-900/80 px-4 outline-none focus:border-gold"
              />
            </div>
            <Button type="submit" variant="cyan" disabled={!invite.trim()}><UserPlus className="size-4" /> Join</Button>
          </form>
        </Card>
      </section>
    </div>
  )
}
