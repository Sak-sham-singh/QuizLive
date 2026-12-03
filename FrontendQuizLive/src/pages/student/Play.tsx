import { CheckCircle2, Clock, Lock, Pause, Sparkles, Wifi, WifiOff, XCircle } from 'lucide-react'
import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ApiError, errorMessage } from '../../api/client'
import { leaderboardApi, studentApi } from '../../api/endpoints'
import {
  OPTION_KEYS,
  type CurrentQuestion,
  type LeaderboardEntry,
  type OptionKey,
  type QuestionStartedEvent,
  type QuizResult,
  type QuizSession,
} from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { AnswerTile, type TileState } from '../../components/AnswerTile'
import { CountdownBar } from '../../components/CountdownRing'
import { Logo } from '../../components/Logo'
import { Stage } from '../../components/Stage'
import { useToast } from '../../components/Toast'
import { ButtonLink, FullPageSpinner } from '../../components/ui'
import { celebrate } from '../../lib/confetti'
import { ordinal, percent, seconds } from '../../lib/format'
import { useCountdown } from '../../live/useCountdown'
import { useSessionSocket } from '../../live/useSessionSocket'

interface LiveQuestion {
  questionId: string
  number: number
  total: number
  text: string
  options: Record<OptionKey, string>
  totalMs: number
  endsAt: number
  frozenMs: number | null
}

interface MyAnswer {
  questionId: string
  option: OptionKey
  /** null while sending, or after a reload (the server only tells us the choice, not the outcome). */
  correct: boolean | null
}

function toLive(q: CurrentQuestion | QuestionStartedEvent, paused: boolean): LiveQuestion {
  return {
    questionId: q.questionId,
    number: q.questionNumber,
    total: q.totalQuestions,
    text: q.questionText,
    options: q.options,
    totalMs: q.timeLimitSeconds * 1000,
    endsAt: Date.now() + q.remainingMs,
    frozenMs: paused ? q.remainingMs : null,
  }
}

export default function Play() {
  const { sessionId = '' } = useParams()
  const { user, token } = useAuth()
  const toast = useToast()

  const [session, setSession] = useState<QuizSession | null>(null)
  const [question, setQuestion] = useState<LiveQuestion | null>(null)
  const [answer, setAnswer] = useState<MyAnswer | null>(null)
  const [entries, setEntries] = useState<LeaderboardEntry[]>([])
  const [result, setResult] = useState<QuizResult | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)
  const celebrated = useRef(false)

  const loadResult = useCallback(async () => {
    try {
      setResult(await studentApi.result(sessionId))
    } catch (err) {
      toast.error(errorMessage(err))
    }
  }, [sessionId, toast])

  const sync = useCallback(async () => {
    try {
      const [s, current, board] = await Promise.all([
        studentApi.session(sessionId),
        studentApi.currentQuestion(sessionId),
        leaderboardApi.get(sessionId),
      ])
      setSession(s)
      setEntries(board.entries)
      if (current) {
        setQuestion(toLive(current, current.status === 'PAUSED'))
        setAnswer((prev) =>
          prev?.questionId === current.questionId
            ? prev
            : current.selectedOption
              ? { questionId: current.questionId, option: current.selectedOption, correct: null }
              : null,
        )
      } else {
        setQuestion(null)
      }
      if (s.status === 'COMPLETED') void loadResult()
      setLoadError(null)
    } catch (err) {
      setLoadError(errorMessage(err))
    }
  }, [sessionId, loadResult])

  useEffect(() => {
    void sync()
  }, [sync])

  const socket = useSessionSocket(sessionId, token, {
    onConnected: () => void sync(),
    onQuestion: (event) => {
      setQuestion(toLive(event, false))
      setAnswer((prev) => (prev?.questionId === event.questionId ? prev : null))
      setSession((s) => (s ? { ...s, status: 'LIVE', currentQuestionIndex: event.questionNumber - 1 } : s))
    },
    onState: (event) => {
      if (event.eventType === 'QUIZ_STARTED') setSession((s) => (s ? { ...s, status: 'LIVE' } : s))
      if (event.eventType === 'QUIZ_PAUSED') {
        setSession((s) => (s ? { ...s, status: 'PAUSED' } : s))
        setQuestion((q) => (q ? { ...q, frozenMs: event.remainingMs } : q))
      }
      if (event.eventType === 'QUIZ_RESUMED') setSession((s) => (s ? { ...s, status: 'LIVE' } : s))
      if (event.eventType === 'QUIZ_COMPLETED') {
        setSession((s) => (s ? { ...s, status: 'COMPLETED' } : s))
        setEntries(event.leaderboard.entries)
        void loadResult()
      }
    },
    onLeaderboard: (event) => setEntries(event.leaderboard.entries),
  })

  const remaining = useCountdown(question?.endsAt ?? null, question?.frozenMs ?? null)
  const me = entries.find((e) => e.studentId === user?.id)

  useEffect(() => {
    if (result && !celebrated.current && result.rank > 0 && result.rank <= 3 && result.score > 0) {
      celebrated.current = true
      celebrate()
    }
  }, [result])

  const submit = async (option: OptionKey) => {
    if (!question || answer?.questionId === question.questionId) return
    const questionId = question.questionId
    setAnswer({ questionId, option, correct: null })
    try {
      const response = await studentApi.answer(sessionId, questionId, option)
      setAnswer({ questionId, option, correct: response.correct })
      if ('vibrate' in navigator) navigator.vibrate?.(30)
    } catch (err) {
      const alreadyAnswered = err instanceof ApiError && err.message.toLowerCase().includes('already answered')
      if (!alreadyAnswered) setAnswer(null)
      toast.error(err instanceof ApiError && err.message.includes('deadline') ? 'Too late! Time was up.' : errorMessage(err))
    }
  }

  if (!session) {
    return loadError ? (
      <div className="grid min-h-dvh place-items-center px-6 text-center">
        <div className="flex flex-col items-center gap-4">
          <p className="text-night-100">{loadError}</p>
          <ButtonLink to="/student" variant="ghost">Back home</ButtonLink>
        </div>
      </div>
    ) : (
      <FullPageSpinner label="Finding your seat…" />
    )
  }

  const status = session.status
  const answeredThis = answer && question && answer.questionId === question.questionId ? answer : null
  const phase =
    status === 'WAITING'
      ? 'lobby'
      : status === 'COMPLETED'
        ? 'final'
        : status === 'PAUSED'
          ? 'paused'
          : question && remaining > 0
            ? answeredThis
              ? 'locked'
              : 'question'
            : 'reveal'

  return (
    <div className="flex h-dvh flex-col overflow-hidden">
      <header className="flex shrink-0 items-center gap-3 px-4 pt-[max(0.75rem,env(safe-area-inset-top))] pb-3">
        <Logo to="/student" />
        <div className="ml-auto flex items-center gap-2">
          {me && (
            <span className="rounded-full bg-night-800 px-3 py-1 text-sm">
              <span className="text-night-300">{ordinal(me.rank)}</span> · <span className="font-display text-gold">{me.score}</span>
            </span>
          )}
          <span className={socket === 'live' ? 'text-lime' : 'animate-pulse text-pink'} title={socket === 'live' ? 'Connected' : 'Reconnecting…'}>
            {socket === 'live' ? <Wifi className="size-5" /> : <WifiOff className="size-5" />}
          </span>
        </div>
      </header>

      <main className="spotlight flex min-h-0 flex-1 flex-col px-4 pb-[max(1rem,env(safe-area-inset-bottom))]">
        {phase === 'lobby' && (
          <Centered>
            <Stage className="w-full max-w-sm">
              <div className="flex flex-col items-center gap-3 px-6 py-10 text-center">
                <Sparkles className="size-10 text-gold" />
                <p className="font-display text-2xl text-white">You’re in!</p>
                <p className="text-lg font-semibold text-cyan">{user?.name}</p>
                <p className="text-night-300">Watch the big screen. The show starts soon.</p>
                <span className="mt-2 flex gap-1.5" aria-hidden>
                  {[0, 1, 2].map((i) => (
                    <span key={i} className="size-2.5 animate-bounce rounded-full bg-gold" style={{ animationDelay: `${i * 150}ms` }} />
                  ))}
                </span>
              </div>
            </Stage>
            <p className="text-sm text-night-400">{session.quizTitle}</p>
          </Centered>
        )}

        {(phase === 'question' || phase === 'locked') && question && (
          <div className="flex min-h-0 flex-1 flex-col gap-3">
            <div className="flex items-center justify-between text-sm">
              <span className="font-display text-pink">Q{question.number}<span className="text-night-400">/{question.total}</span></span>
              <span className="flex items-center gap-1 font-display text-white"><Clock className="size-4 text-night-400" />{Math.ceil(remaining / 1000)}</span>
            </div>
            <CountdownBar remainingMs={remaining} totalMs={question.totalMs} />
            <p className="rounded-2xl bg-night-800/80 px-4 py-3 text-lg font-semibold leading-snug text-white sm:text-xl">{question.text}</p>
            {phase === 'question' ? (
              <div className="grid min-h-0 flex-1 grid-cols-1 gap-3 min-[420px]:grid-cols-2">
                {OPTION_KEYS.map((k) => (
                  <AnswerTile key={k} letter={k} text={question.options[k]} size="phone" onClick={() => void submit(k)} />
                ))}
              </div>
            ) : (
              <Centered>
                <div className="flex animate-pop flex-col items-center gap-4 text-center">
                  <span className="grid size-20 place-items-center rounded-full bg-night-700"><Lock className="size-9 text-gold" /></span>
                  <p className="font-display text-2xl text-white">Answer locked in</p>
                  <div className="w-44"><AnswerTile letter={answeredThis!.option} size="phone" state="selected" /></div>
                  <p className="text-night-300">Hold tight until time’s up…</p>
                </div>
              </Centered>
            )}
          </div>
        )}

        {phase === 'reveal' && (
          <Centered>
            <RevealCard answer={answeredThis} rank={me?.rank} score={me?.score} hasQuestion={Boolean(question)} />
          </Centered>
        )}

        {phase === 'paused' && (
          <Centered>
            <span className="grid size-20 place-items-center rounded-full bg-night-700"><Pause className="size-9 text-gold" /></span>
            <p className="font-display text-3xl text-gold">Paused</p>
            <p className="text-night-300">Your teacher paused the game. The clock is stopped.</p>
          </Centered>
        )}

        {phase === 'final' && (
          <Centered>
            {result ? <FinalCard result={result} /> : <FullPageSpinner label="Adding up scores…" />}
          </Centered>
        )}
      </main>
    </div>
  )
}

function Centered({ children }: { children: React.ReactNode }) {
  return <div className="flex min-h-0 flex-1 flex-col items-center justify-center gap-5 overflow-y-auto py-4 text-center">{children}</div>
}

function RevealCard({ answer, rank, score, hasQuestion }: { answer: MyAnswer | null; rank?: number; score?: number; hasQuestion: boolean }) {
  let icon = <Clock className="size-16 text-night-300" />
  let title = hasQuestion ? 'Time’s up!' : 'Get ready…'
  let line = hasQuestion ? 'No answer this round. You’ll get the next one!' : 'Waiting for the next question.'
  let tone = 'border-night-600'
  if (answer?.correct === true) {
    icon = <CheckCircle2 className="size-16 text-lime" />
    title = 'Correct!'
    line = '+10 points'
    tone = 'border-lime/60 shadow-[0_0_60px_-10px_var(--color-lime)]'
  } else if (answer?.correct === false) {
    icon = <XCircle className="size-16 text-pink" />
    title = 'Not quite'
    line = 'Check the big screen for the right answer.'
    tone = 'border-pink/60'
  } else if (answer) {
    icon = <Lock className="size-16 text-gold" />
    title = 'Answer in'
    line = `You picked ${answer.option}. Check the big screen!`
  }
  const tileState: TileState = answer?.correct === true ? 'correct' : answer?.correct === false ? 'wrong' : 'selected'
  return (
    <div className={`flex w-full max-w-sm animate-pop flex-col items-center gap-3 rounded-3xl border-2 bg-night-800/80 px-6 py-10 ${tone}`}>
      {icon}
      <p className="font-display text-3xl text-white">{title}</p>
      <p className={answer?.correct ? 'font-display text-xl text-lime' : 'text-night-300'}>{line}</p>
      {answer && <div className="mt-2 w-40"><AnswerTile letter={answer.option} size="phone" state={tileState} /></div>}
      {rank !== undefined && (
        <p className="mt-3 text-night-300">
          You’re <span className="font-display text-gold">{ordinal(rank)}</span> with <span className="font-display text-white">{score}</span> points
        </p>
      )}
    </div>
  )
}

function FinalCard({ result }: { result: QuizResult }) {
  const answered = result.correctAnswers + result.wrongAnswers
  const headline = result.rank === 1 ? 'Champion!' : result.rank > 0 && result.rank <= 3 ? 'On the podium!' : 'Great game!'
  return (
    <div className="flex w-full max-w-sm flex-col items-center gap-6">
      <Stage className="w-full">
        <div className="flex flex-col items-center gap-2 px-6 py-8 text-center">
          <p className="font-display text-xl text-pink">{headline}</p>
          {result.rank > 0 ? (
            <p className="font-display text-7xl leading-none text-gold text-shadow-pop">{ordinal(result.rank)}</p>
          ) : (
            <p className="font-display text-4xl text-night-300">—</p>
          )}
          <p className="text-night-300">place</p>
          <p className="mt-3 font-display text-4xl text-white">{result.score} <span className="text-lg text-night-300">pts</span></p>
        </div>
      </Stage>
      <div className="grid w-full grid-cols-3 gap-2 text-center">
        <Stat label="Correct" value={`${result.correctAnswers}/${result.totalQuestions}`} tone="text-lime" />
        <Stat label="Accuracy" value={percent(result.accuracy)} tone="text-cyan" />
        <Stat label="Avg. time" value={answered > 0 ? seconds(result.averageResponseTime) : '—'} tone="text-gold" />
      </div>
      <Link to="/student" className="font-semibold text-gold hover:underline">Back to my home</Link>
    </div>
  )
}

function Stat({ label, value, tone }: { label: string; value: string; tone: string }) {
  return (
    <div className="rounded-2xl bg-night-800/80 px-2 py-3">
      <p className={`font-display text-xl ${tone}`}>{value}</p>
      <p className="text-xs text-night-400">{label}</p>
    </div>
  )
}
