import { CheckCircle2, CircleAlert } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { useParams } from 'react-router-dom'
import { ApiError, errorMessage } from '../../api/client'
import { studentApi } from '../../api/endpoints'
import { Card, ButtonLink, Spinner } from '../../components/ui'

type State = { kind: 'joining' } | { kind: 'joined'; name: string } | { kind: 'already' } | { kind: 'error'; message: string }

export default function JoinClass() {
  const { classroomId = '' } = useParams()
  const [state, setState] = useState<State>({ kind: 'joining' })
  const started = useRef(false)

  useEffect(() => {
    if (started.current) return
    started.current = true
    studentApi
      .joinClassroom(classroomId)
      .then((m) => setState({ kind: 'joined', name: m.classroomName }))
      .catch((err) => {
        if (err instanceof ApiError && err.status === 409) setState({ kind: 'already' })
        else if (err instanceof ApiError && (err.status === 404 || err.status === 400)) setState({ kind: 'error', message: 'This invite link doesn’t match any classroom. Ask your teacher for a fresh one.' })
        else setState({ kind: 'error', message: errorMessage(err) })
      })
  }, [classroomId])

  return (
    <div className="mx-auto max-w-md pt-6">
      <Card className="flex flex-col items-center gap-4 text-center">
        {state.kind === 'joining' && (
          <>
            <Spinner className="size-10 text-gold" />
            <p className="text-night-200">Joining classroom…</p>
          </>
        )}
        {(state.kind === 'joined' || state.kind === 'already') && (
          <>
            <CheckCircle2 className="size-14 text-lime" />
            <p className="font-display text-2xl text-white">{state.kind === 'joined' ? 'You’re in!' : 'Already a member'}</p>
            <p className="text-night-300">
              {state.kind === 'joined' ? <>Welcome to <span className="font-semibold text-white">{state.name}</span>. </> : null}
              When your teacher starts a game, enter the PIN from the big screen.
            </p>
            <ButtonLink to="/student" size="lg">Go to my home</ButtonLink>
          </>
        )}
        {state.kind === 'error' && (
          <>
            <CircleAlert className="size-14 text-ruby" />
            <p className="text-night-100">{state.message}</p>
            <ButtonLink to="/student" variant="ghost">Back</ButtonLink>
          </>
        )}
      </Card>
    </div>
  )
}
