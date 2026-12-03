import { ArrowDown, ArrowUp, Plus, Search, X } from 'lucide-react'
import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { ApiError, errorMessage } from '../../api/client'
import { teacherApi } from '../../api/endpoints'
import type { Question } from '../../api/types'
import { LoadError, Loading } from '../../components/LoadState'
import { useToast } from '../../components/Toast'
import { Badge, Button, Card, PageHeader, SelectField, TextArea, TextField } from '../../components/ui'
import { useLoad } from '../../lib/useLoad'

export default function QuizEditor() {
  const { quizId } = useParams()
  const navigate = useNavigate()
  const toast = useToast()
  const { data, error, loading, reload } = useLoad(async () => {
    const [classrooms, questions, quiz] = await Promise.all([
      teacherApi.classrooms(),
      teacherApi.questions(),
      quizId ? teacherApi.quiz(quizId) : Promise.resolve(null),
    ])
    return { classrooms, questions, quiz }
  }, [quizId])

  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [classroomId, setClassroomId] = useState('')
  const [timePerQuestion, setTimePerQuestion] = useState(20)
  const [selected, setSelected] = useState<string[]>([])
  const [search, setSearch] = useState('')
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (!data) return
    if (data.quiz) {
      setTitle(data.quiz.title)
      setDescription(data.quiz.description ?? '')
      setClassroomId(data.quiz.classroomId)
      setTimePerQuestion(data.quiz.timePerQuestion)
      setSelected([...data.quiz.questions].sort((a, b) => a.questionOrder - b.questionOrder).map((q) => q.questionId))
    } else if (data.classrooms.length === 1) {
      setClassroomId(data.classrooms[0]!.id)
    }
  }, [data])

  const byId = useMemo(() => new Map((data?.questions ?? []).map((q) => [q.id, q])), [data])
  const available = useMemo(() => {
    const term = search.trim().toLowerCase()
    return (data?.questions ?? []).filter(
      (q) => !selected.includes(q.id) && (!term || [q.text, q.subject, q.topic].some((v) => v.toLowerCase().includes(term))),
    )
  }, [data, selected, search])

  const move = (index: number, delta: number) =>
    setSelected((list) => {
      const next = [...list]
      const target = index + delta
      if (target < 0 || target >= next.length) return list
      ;[next[index], next[target]] = [next[target]!, next[index]!]
      return next
    })

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    if (selected.length === 0) {
      toast.error('Add at least one question.')
      return
    }
    setBusy(true)
    setFieldErrors({})
    const input = { title: title.trim(), description: description.trim(), classroomId, timePerQuestion, questionIds: selected }
    try {
      const saved = quizId ? await teacherApi.updateQuiz(quizId, input) : await teacherApi.createQuiz(input)
      toast.success(quizId ? 'Quiz saved' : 'Quiz created. Ready to host!')
      navigate(`/teacher/quizzes/${saved.id}`)
    } catch (err) {
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length) setFieldErrors(err.fieldErrors)
      else toast.error(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  if (loading && !data) return <Loading />
  if (error || !data) return <LoadError message={error ?? 'Could not load'} onRetry={reload} />

  if (data.classrooms.length === 0) {
    return (
      <Card className="text-center">
        <p className="text-lg font-semibold text-white">Create a classroom first</p>
        <p className="mt-1 text-night-300">Every quiz is played by one classroom.</p>
        <Link to="/teacher/classrooms" className="mt-4 inline-block font-semibold text-gold hover:underline">Go to classrooms →</Link>
      </Card>
    )
  }

  return (
    <form onSubmit={submit}>
      <PageHeader
        title={quizId ? 'Edit quiz' : 'New quiz'}
        actions={
          <>
            <Button type="button" variant="ghost" onClick={() => navigate(-1)}>Cancel</Button>
            <Button type="submit" busy={busy}>{quizId ? 'Save quiz' : 'Create quiz'}</Button>
          </>
        }
      />

      <div className="grid gap-6 lg:grid-cols-[1fr_1.2fr]">
        <Card className="flex flex-col gap-4 self-start">
          <TextField label="Title" required maxLength={160} value={title} onChange={(e) => setTitle(e.target.value)} error={fieldErrors.title} placeholder="Friday showdown" />
          <TextArea label="Description (optional)" maxLength={1000} value={description} onChange={(e) => setDescription(e.target.value)} />
          <SelectField label="Classroom" required value={classroomId} onChange={(e) => setClassroomId(e.target.value)} error={fieldErrors.classroomId}>
            <option value="" disabled>Choose a classroom</option>
            {data.classrooms.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </SelectField>
          <div>
            <div className="mb-2 flex items-center justify-between">
              <label htmlFor="time" className="text-sm font-medium text-night-300">Time per question</label>
              <span className="font-display text-gold">{timePerQuestion}s</span>
            </div>
            <input id="time" type="range" min={5} max={120} step={5} value={timePerQuestion} onChange={(e) => setTimePerQuestion(Number(e.target.value))} className="w-full accent-[var(--color-gold)]" />
          </div>
        </Card>

        <div className="flex flex-col gap-6">
          <Card>
            <div className="mb-3 flex items-center justify-between">
              <h2 className="font-display text-lg text-white">Running order</h2>
              <Badge tone="gold">{selected.length} questions</Badge>
            </div>
            {selected.length === 0 ? (
              <p className="rounded-2xl border border-dashed border-night-600 px-4 py-8 text-center text-sm text-night-400">Add questions from your bank below.</p>
            ) : (
              <ol className="flex flex-col gap-2">
                {selected.map((id, index) => {
                  const q = byId.get(id)
                  return (
                    <li key={id} className="flex items-center gap-3 rounded-2xl bg-night-900/70 px-3 py-2.5">
                      <span className="grid size-8 shrink-0 place-items-center rounded-lg bg-night-700 font-display text-sm text-gold">{index + 1}</span>
                      <span className="min-w-0 flex-1 truncate text-sm text-night-100">{q?.text ?? 'Question no longer in bank'}</span>
                      <div className="flex shrink-0">
                        <IconButton label="Move up" disabled={index === 0} onClick={() => move(index, -1)}><ArrowUp className="size-4" /></IconButton>
                        <IconButton label="Move down" disabled={index === selected.length - 1} onClick={() => move(index, 1)}><ArrowDown className="size-4" /></IconButton>
                        <IconButton label="Remove" onClick={() => setSelected((l) => l.filter((x) => x !== id))}><X className="size-4" /></IconButton>
                      </div>
                    </li>
                  )
                })}
              </ol>
            )}
          </Card>

          <Card>
            <h2 className="mb-3 font-display text-lg text-white">Question bank</h2>
            <div className="relative mb-3">
              <Search className="pointer-events-none absolute left-4 top-1/2 size-4 -translate-y-1/2 text-night-400" />
              <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search" aria-label="Search question bank" className="h-11 w-full rounded-xl border border-night-600 bg-night-900/80 pl-11 pr-4 outline-none focus:border-gold" />
            </div>
            {data.questions.length === 0 ? (
              <p className="text-sm text-night-400">
                Your bank is empty. <Link to="/teacher/questions" className="font-semibold text-gold hover:underline">Add questions</Link> first.
              </p>
            ) : (
              <ul className="flex max-h-96 flex-col gap-2 overflow-y-auto pr-1">
                {available.map((q: Question) => (
                  <li key={q.id}>
                    <button type="button" onClick={() => setSelected((l) => [...l, q.id])} className="flex w-full items-center gap-3 rounded-2xl border border-night-700 px-3 py-2.5 text-left hover:border-gold/60 hover:bg-white/5">
                      <Plus className="size-4 shrink-0 text-gold" />
                      <span className="min-w-0 flex-1 truncate text-sm">{q.text}</span>
                      <span className="hidden shrink-0 text-xs text-night-400 sm:inline">{q.subject}</span>
                    </button>
                  </li>
                ))}
                {available.length === 0 && <li className="py-4 text-center text-sm text-night-400">Nothing left to add.</li>}
              </ul>
            )}
          </Card>
        </div>
      </div>
    </form>
  )
}

function IconButton({ label, children, ...rest }: React.ButtonHTMLAttributes<HTMLButtonElement> & { label: string }) {
  return (
    <button type="button" aria-label={label} title={label} className="rounded-lg p-1.5 text-night-300 hover:bg-white/5 hover:text-white disabled:opacity-30" {...rest}>
      {children}
    </button>
  )
}
