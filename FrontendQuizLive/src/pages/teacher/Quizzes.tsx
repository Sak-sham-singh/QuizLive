import { ListChecks, Pencil, Play, Plus } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { errorMessage } from '../../api/client'
import { teacherApi } from '../../api/endpoints'
import { LoadError, Loading } from '../../components/LoadState'
import { useToast } from '../../components/Toast'
import { Badge, Button, ButtonLink, Card, EmptyState, PageHeader } from '../../components/ui'
import { useLoad } from '../../lib/useLoad'
import { startHosting } from './hostQuiz'

export default function Quizzes() {
  const toast = useToast()
  const navigate = useNavigate()
  const { data, error, loading, reload } = useLoad(() => teacherApi.quizzes())
  const [hosting, setHosting] = useState<string | null>(null)

  const host = async (quizId: string) => {
    setHosting(quizId)
    try {
      navigate(await startHosting(quizId))
    } catch (err) {
      toast.error(errorMessage(err))
      setHosting(null)
    }
  }

  return (
    <>
      <PageHeader
        title="Quizzes"
        subtitle="Each quiz belongs to one classroom. Host it as many times as you like."
        actions={<ButtonLink to="/teacher/quizzes/new"><Plus className="size-5" /> New quiz</ButtonLink>}
      />
      {loading && !data ? (
        <Loading />
      ) : error ? (
        <LoadError message={error} onRetry={reload} />
      ) : data!.length === 0 ? (
        <EmptyState icon={<ListChecks className="size-8" />} title="No quizzes yet">Pick questions from your bank to build one.</EmptyState>
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {data!.map((quiz) => (
            <Card key={quiz.id} className="flex flex-col gap-4">
              <Link to={`/teacher/quizzes/${quiz.id}`} className="group flex-1">
                <p className="text-lg font-semibold text-white group-hover:text-gold">{quiz.title}</p>
                {quiz.description && <p className="mt-1 line-clamp-2 text-sm text-night-300">{quiz.description}</p>}
                <div className="mt-3 flex flex-wrap gap-2">
                  <Badge tone="cyan">{quiz.classroomName}</Badge>
                  <Badge>{quiz.questions.length} questions</Badge>
                  <Badge>{quiz.timePerQuestion}s each</Badge>
                  {quiz.status === 'DRAFT' && <Badge tone="pink">draft</Badge>}
                </div>
              </Link>
              <div className="flex gap-2">
                <Button variant="pink" size="sm" busy={hosting === quiz.id} disabled={quiz.status !== 'READY'} onClick={() => void host(quiz.id)}>
                  <Play className="size-4 fill-current" /> Host
                </Button>
                <ButtonLink to={`/teacher/quizzes/${quiz.id}/edit`} variant="ghost" size="sm"><Pencil className="size-4" /> Edit</ButtonLink>
                <ButtonLink to={`/teacher/quizzes/${quiz.id}`} variant="subtle" size="sm">Games</ButtonLink>
              </div>
            </Card>
          ))}
        </div>
      )}
    </>
  )
}
