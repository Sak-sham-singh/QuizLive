import { BookOpen, Pencil, Plus, Search, Trash2 } from 'lucide-react'
import { useMemo, useState, type FormEvent } from 'react'
import { ApiError, errorMessage } from '../../api/client'
import { teacherApi } from '../../api/endpoints'
import { OPTION_KEYS, type Difficulty, type OptionKey, type Question, type QuestionInput } from '../../api/types'
import { OPTION_STYLE } from '../../components/AnswerTile'
import { LoadError, Loading } from '../../components/LoadState'
import { Modal } from '../../components/Modal'
import { useToast } from '../../components/Toast'
import { Badge, Button, Card, EmptyState, PageHeader, SelectField, TextArea, TextField } from '../../components/ui'
import { useLoad } from '../../lib/useLoad'

const EMPTY: QuestionInput = {
  text: '', optionA: '', optionB: '', optionC: '', optionD: '', correctOption: 'A', subject: '', topic: '', difficulty: 'EASY',
}
const DIFFICULTY_TONE = { EASY: 'lime', MEDIUM: 'gold', HARD: 'pink' } as const
const optionField = (key: OptionKey) => `option${key}` as const

export default function Questions() {
  const toast = useToast()
  const { data, setData, error, loading, reload } = useLoad(() => teacherApi.questions())
  const [editing, setEditing] = useState<Question | 'new' | null>(null)
  const [deleting, setDeleting] = useState<Question | null>(null)
  const [search, setSearch] = useState('')
  const [difficulty, setDifficulty] = useState<Difficulty | ''>('')

  const filtered = useMemo(() => {
    const term = search.trim().toLowerCase()
    return (data ?? []).filter(
      (q) =>
        (!difficulty || q.difficulty === difficulty) &&
        (!term || [q.text, q.subject, q.topic].some((v) => v.toLowerCase().includes(term))),
    )
  }, [data, search, difficulty])

  const remove = async () => {
    if (!deleting) return
    try {
      await teacherApi.deleteQuestion(deleting.id)
      setData((data ?? []).filter((q) => q.id !== deleting.id))
      toast.success('Question deleted')
    } catch (err) {
      toast.error(errorMessage(err))
    } finally {
      setDeleting(null)
    }
  }

  return (
    <>
      <PageHeader
        title="Question bank"
        subtitle="Write questions once and reuse them in any quiz."
        actions={<Button onClick={() => setEditing('new')}><Plus className="size-5" /> New question</Button>}
      />

      <div className="mb-5 flex flex-col gap-3 sm:flex-row">
        <div className="relative flex-1">
          <Search className="pointer-events-none absolute left-4 top-1/2 size-4 -translate-y-1/2 text-night-400" />
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search text, subject or topic"
            aria-label="Search questions"
            className="h-12 w-full rounded-xl border border-night-600 bg-night-900/80 pl-11 pr-4 outline-none focus:border-gold"
          />
        </div>
        <select
          value={difficulty}
          onChange={(e) => setDifficulty(e.target.value as Difficulty | '')}
          aria-label="Filter by difficulty"
          className="h-12 rounded-xl border border-night-600 bg-night-900/80 px-4 outline-none focus:border-gold"
        >
          <option value="">All difficulties</option>
          <option value="EASY">Easy</option>
          <option value="MEDIUM">Medium</option>
          <option value="HARD">Hard</option>
        </select>
      </div>

      {loading && !data ? (
        <Loading />
      ) : error ? (
        <LoadError message={error} onRetry={reload} />
      ) : data!.length === 0 ? (
        <EmptyState icon={<BookOpen className="size-8" />} title="Your bank is empty">Add your first multiple-choice question.</EmptyState>
      ) : filtered.length === 0 ? (
        <EmptyState title="No matches">Try a different search or difficulty.</EmptyState>
      ) : (
        <div className="flex flex-col gap-3">
          {filtered.map((q) => (
            <Card key={q.id} className="!p-4 sm:!p-5">
              <div className="flex items-start gap-3">
                <div className="min-w-0 flex-1">
                  <div className="mb-2 flex flex-wrap gap-2">
                    <Badge tone={DIFFICULTY_TONE[q.difficulty]}>{q.difficulty.toLowerCase()}</Badge>
                    <Badge tone="violet">{q.subject}</Badge>
                    <Badge>{q.topic}</Badge>
                  </div>
                  <p className="font-semibold text-night-100">{q.text}</p>
                  <ul className="mt-3 grid gap-1.5 sm:grid-cols-2">
                    {OPTION_KEYS.map((k) => (
                      <li key={k} className={`flex items-center gap-2 text-sm ${q.correctOption === k ? 'font-semibold text-lime' : 'text-night-300'}`}>
                        <span className={`grid size-6 shrink-0 place-items-center rounded-md font-display text-xs ${OPTION_STYLE[k].tile} !shadow-none`}>{k}</span>
                        <span className="truncate">{q[optionField(k)]}</span>
                        {q.correctOption === k && <span className="text-xs">✓</span>}
                      </li>
                    ))}
                  </ul>
                </div>
                <div className="flex shrink-0 gap-1">
                  <button onClick={() => setEditing(q)} className="rounded-lg p-2 text-night-300 hover:bg-white/5 hover:text-white" aria-label="Edit question">
                    <Pencil className="size-4" />
                  </button>
                  <button onClick={() => setDeleting(q)} className="rounded-lg p-2 text-night-300 hover:bg-ruby/10 hover:text-ruby" aria-label="Delete question">
                    <Trash2 className="size-4" />
                  </button>
                </div>
              </div>
            </Card>
          ))}
        </div>
      )}

      {editing && (
        <QuestionForm
          initial={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={(saved) => {
            const list = data ?? []
            setData(list.some((q) => q.id === saved.id) ? list.map((q) => (q.id === saved.id ? saved : q)) : [saved, ...list])
            setEditing(null)
            toast.success(editing === 'new' ? 'Question added' : 'Question updated')
          }}
        />
      )}

      <Modal open={deleting !== null} onClose={() => setDeleting(null)} title="Delete question?">
        <p className="text-night-300">“{deleting?.text}” will be removed from your bank. Questions used in a quiz can’t be deleted.</p>
        <div className="mt-6 flex justify-end gap-2">
          <Button variant="ghost" onClick={() => setDeleting(null)}>Cancel</Button>
          <Button variant="pink" onClick={() => void remove()}>Delete</Button>
        </div>
      </Modal>
    </>
  )
}

function QuestionForm({ initial, onClose, onSaved }: { initial: Question | null; onClose: () => void; onSaved: (q: Question) => void }) {
  const toast = useToast()
  const [form, setForm] = useState<QuestionInput>(() => (initial ? { ...initial } : EMPTY))
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [busy, setBusy] = useState(false)
  const set = <K extends keyof QuestionInput>(key: K, value: QuestionInput[K]) => setForm((f) => ({ ...f, [key]: value }))

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true)
    setFieldErrors({})
    try {
      onSaved(initial ? await teacherApi.updateQuestion(initial.id, form) : await teacherApi.createQuestion(form))
    } catch (err) {
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length) setFieldErrors(err.fieldErrors)
      else toast.error(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal open onClose={onClose} title={initial ? 'Edit question' : 'New question'} wide>
      <form onSubmit={submit} className="flex flex-col gap-4">
        <TextArea label="Question" required maxLength={3000} value={form.text} onChange={(e) => set('text', e.target.value)} error={fieldErrors.text} autoFocus />
        <fieldset className="grid gap-3 sm:grid-cols-2">
          <legend className="mb-2 text-sm font-medium text-night-300">Answers: tap a letter to mark the correct one</legend>
          {OPTION_KEYS.map((k) => (
            <div key={k} className={`flex items-center gap-2 rounded-2xl p-2 ring-2 transition ${form.correctOption === k ? 'ring-lime' : 'ring-transparent'}`}>
              <button
                type="button"
                onClick={() => set('correctOption', k)}
                className={`grid size-11 shrink-0 place-items-center rounded-xl font-display ${OPTION_STYLE[k].tile} !shadow-none`}
                aria-pressed={form.correctOption === k}
                aria-label={`Mark ${k} as correct`}
              >
                {form.correctOption === k ? '✓' : k}
              </button>
              <input
                required
                maxLength={1000}
                value={form[optionField(k)]}
                onChange={(e) => set(optionField(k), e.target.value)}
                placeholder={`Answer ${k}`}
                aria-label={`Answer ${k}`}
                className="h-11 min-w-0 flex-1 rounded-xl border border-night-600 bg-night-900/80 px-3 outline-none focus:border-gold"
              />
            </div>
          ))}
        </fieldset>
        <div className="grid gap-4 sm:grid-cols-3">
          <TextField label="Subject" required maxLength={120} value={form.subject} onChange={(e) => set('subject', e.target.value)} error={fieldErrors.subject} placeholder="Physics" />
          <TextField label="Topic" required maxLength={120} value={form.topic} onChange={(e) => set('topic', e.target.value)} error={fieldErrors.topic} placeholder="Motion" />
          <SelectField label="Difficulty" value={form.difficulty} onChange={(e) => set('difficulty', e.target.value as Difficulty)}>
            <option value="EASY">Easy</option>
            <option value="MEDIUM">Medium</option>
            <option value="HARD">Hard</option>
          </SelectField>
        </div>
        <div className="mt-2 flex justify-end gap-2">
          <Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
          <Button type="submit" busy={busy}>{initial ? 'Save changes' : 'Add question'}</Button>
        </div>
      </form>
    </Modal>
  )
}
