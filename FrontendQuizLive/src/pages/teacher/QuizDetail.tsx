import { BarChart3, MonitorPlay, Pencil, Play } from 'lucide-react'
import { useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { errorMessage } from '../../api/client'
import { teacherApi } from '../../api/endpoints'
import type { SessionStatus } from '../../api/types'
import { LoadError, Loading } from '../../components/LoadState'
import { useToast } from '../../components/Toast'
import { Badge, Button, ButtonLink, Card, EmptyState, PageHeader } from '../../components/ui'
import { shortDate } from '../../lib/format'
import { useLoad } from '../../lib/useLoad'
import { startHosting } from './hostQuiz'

export const STATUS_BADGE: Record<SessionStatus, { tone: 'gold' | 'pink' | 'cyan' | 'muted'; label: string }> = {
  WAITING: { tone: 'cyan', label: 'lobby open' },
  LIVE: { tone: 'pink', label: 'live' },
  PAUSED: { tone: 'gold', label: 'paused' },
  COMPLETED: { tone: 'muted', label: 'finished' },
}

export default function QuizDetail() {
  const { quizId = '' } = useParams()
  const navigate = useNavigate()
  const toast = useToast()
  const [hosting, setHosting] = useState(false)
  const { data, error, loading, reload } = useLoad(async () => {
    const [quiz, sessions] = await Promise.all([teacherApi.quiz(quizId), teacherApi.quizSessions(quizId)])
    return { quiz, sessions }
  }, [quizId])

  const host = async () => {
    setHosting(true)
    try {
      navigate(await startHosting(quizId))
    } catch (err) {
      toast.error(errorMessage(err))
      setHosting(false)
    }
  }

  if (loading && !data) return <Loading />
  if (error || !data) return <LoadError message={error ?? 'Could not load'} onRetry={reload} />
  const { quiz, sessions } = data
  const running = sessions.filter((s) => s.status !== 'COMPLETED')

  return (
    <>
      <PageHeader
        title={quiz.title}
        subtitle={
          <span className="flex flex-wrap gap-2 pt-1">
            <Badge tone="cyan">{quiz.classroomName}</Badge>
            <Badge>{quiz.questions.length} questions</Badge>
            <Badge>{quiz.timePerQuestion}s each</Badge>
          </span>
        }
        actions={
          <>
            <ButtonLink to={`/teacher/quizzes/${quiz.id}/edit`} variant="ghost"><Pencil className="size-4" /> Edit</ButtonLink>
            <Button variant="pink" busy={hosting} disabled={quiz.status !== 'READY'} onClick={() => void host()}>
              <Play className="size-4 fill-current" /> Host new game
            </Button>
          </>
        }
      />

      {running.length > 0 && (
        <Card className="mb-6 border-pink/40">
          <p className="mb-3 font-semibold text-white">A game is still open. Editing is locked until it ends.</p>
          {running.map((s) => (
            <div key={s.id} className="flex flex-wrap items-center gap-3">
              <Badge tone={STATUS_BADGE[s.status].tone}>{STATUS_BADGE[s.status].label}</Badge>
              <span className="font-display tracking-widest text-gold">{s.joinCode}</span>
              <ButtonLink to={`/host/${s.id}`} size="sm" className="ml-auto"><MonitorPlay className="size-4" /> Back to stage</ButtonLink>
            </div>
          ))}
        </Card>
      )}

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <h2 className="mb-3 font-display text-lg text-white">Running order</h2>
          <ol className="flex flex-col gap-2">
            {[...quiz.questions].sort((a, b) => a.questionOrder - b.questionOrder).map((q) => (
              <li key={q.questionId} className="flex gap-3 rounded-2xl bg-night-900/60 px-3 py-2.5">
                <span className="font-display text-gold">{q.questionOrder}</span>
                <span className="text-sm text-night-100">{q.text}</span>
              </li>
            ))}
          </ol>
        </Card>
        <Card>
          <h2 className="mb-3 font-display text-lg text-white">Games played</h2>
          {sessions.length === 0 ? (
            <EmptyState title="Not hosted yet">Hit “Host new game” to open a lobby with a PIN.</EmptyState>
          ) : (
            <ul className="flex flex-col gap-2">
              {sessions.map((s) => (
                <li key={s.id} className="flex flex-wrap items-center gap-3 rounded-2xl bg-night-900/60 px-3 py-2.5">
                  <Badge tone={STATUS_BADGE[s.status].tone}>{STATUS_BADGE[s.status].label}</Badge>
                  <span className="font-mono text-sm text-night-300">{s.joinCode}</span>
                  <span className="text-sm text-night-400">{shortDate(s.startedAt)}</span>
                  {s.status === 'COMPLETED' ? (
                    <ButtonLink to={`/teacher/sessions/${s.id}/results`} variant="ghost" size="sm" className="ml-auto"><BarChart3 className="size-4" /> Results</ButtonLink>
                  ) : (
                    <ButtonLink to={`/host/${s.id}`} variant="subtle" size="sm" className="ml-auto"><MonitorPlay className="size-4" /> Stage</ButtonLink>
                  )}
                </li>
              ))}
            </ul>
          )}
        </Card>
      </div>
    </>
  )
}
