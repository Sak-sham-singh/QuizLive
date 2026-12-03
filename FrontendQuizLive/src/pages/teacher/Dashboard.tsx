import { BookOpen, ListChecks, Play, Plus, School } from 'lucide-react'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { errorMessage } from '../../api/client'
import { teacherApi } from '../../api/endpoints'
import { useAuth } from '../../auth/AuthContext'
import { LoadError, Loading } from '../../components/LoadState'
import { useToast } from '../../components/Toast'
import { Badge, Button, ButtonLink, Card, EmptyState, PageHeader } from '../../components/ui'
import { useLoad } from '../../lib/useLoad'
import { startHosting } from './hostQuiz'

export default function Dashboard() {
  const { user } = useAuth()
  const toast = useToast()
  const navigate = useNavigate()
  const [hosting, setHosting] = useState<string | null>(null)
  const { data, error, loading, reload } = useLoad(async () => {
    const [classrooms, questions, quizzes] = await Promise.all([teacherApi.classrooms(), teacherApi.questions(), teacherApi.quizzes()])
    return { classrooms, questions, quizzes }
  })

  const host = async (quizId: string) => {
    setHosting(quizId)
    try {
      navigate(await startHosting(quizId))
    } catch (err) {
      toast.error(errorMessage(err))
      setHosting(null)
    }
  }

  if (loading && !data) return <Loading />
  if (error || !data) return <LoadError message={error ?? 'Could not load'} onRetry={reload} />

  const ready = data.quizzes.filter((q) => q.status === 'READY')
  const stats = [
    { label: 'Classrooms', value: data.classrooms.length, icon: <School className="size-5" />, tone: 'text-cyan', to: '/teacher/classrooms' },
    { label: 'Questions', value: data.questions.length, icon: <BookOpen className="size-5" />, tone: 'text-pink', to: '/teacher/questions' },
    { label: 'Quizzes', value: data.quizzes.length, icon: <ListChecks className="size-5" />, tone: 'text-gold', to: '/teacher/quizzes' },
  ]

  return (
    <>
      <PageHeader
        title={`Hi, ${user?.name ?? 'there'}!`}
        subtitle="Ready for tonight's show?"
        actions={<ButtonLink to="/teacher/quizzes/new"><Plus className="size-5" /> New quiz</ButtonLink>}
      />

      <div className="grid gap-3 sm:grid-cols-3">
        {stats.map((s) => (
          <button key={s.label} onClick={() => navigate(s.to)} className="text-left">
            <Card className="transition hover:border-night-400">
              <div className={`mb-2 ${s.tone}`}>{s.icon}</div>
              <p className="font-display text-3xl text-white">{s.value}</p>
              <p className="text-sm text-night-300">{s.label}</p>
            </Card>
          </button>
        ))}
      </div>

      <h2 className="mt-10 mb-4 font-display text-xl text-white">Ready to host</h2>
      {ready.length === 0 ? (
        <EmptyState icon={<ListChecks className="size-8" />} title="No quizzes ready yet">
          {data.classrooms.length === 0
            ? 'Start by creating a classroom, then add questions and build a quiz.'
            : data.questions.length === 0
              ? 'Add some questions to your bank, then build a quiz from them.'
              : 'Build a quiz from your question bank to host it.'}
          <div className="mt-4">
            <ButtonLink
              to={data.classrooms.length === 0 ? '/teacher/classrooms' : data.questions.length === 0 ? '/teacher/questions' : '/teacher/quizzes/new'}
              size="sm"
            >
              Get started
            </ButtonLink>
          </div>
        </EmptyState>
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {ready.map((quiz) => (
            <Card key={quiz.id} className="flex items-center gap-4">
              <div className="min-w-0 flex-1">
                <p className="truncate text-lg font-semibold text-white">{quiz.title}</p>
                <div className="mt-1 flex flex-wrap gap-2">
                  <Badge tone="cyan">{quiz.classroomName}</Badge>
                  <Badge>{quiz.questions.length} questions</Badge>
                  <Badge>{quiz.timePerQuestion}s each</Badge>
                </div>
              </div>
              <Button variant="pink" busy={hosting === quiz.id} onClick={() => void host(quiz.id)}>
                <Play className="size-4 fill-current" /> Host
              </Button>
            </Card>
          ))}
        </div>
      )}
    </>
  )
}
