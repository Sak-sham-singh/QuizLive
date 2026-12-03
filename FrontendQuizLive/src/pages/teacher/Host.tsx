import { ArrowLeft, Expand, Pause, Play, Shrink, SkipForward, Square, Users, Wifi, WifiOff } from 'lucide-react'
import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { errorMessage } from '../../api/client'
import { leaderboardApi, teacherApi } from '../../api/endpoints'
import {
  OPTION_KEYS,
  type CurrentQuestion,
  type LeaderboardEntry,
  type OptionKey,
  type QuestionStartedEvent,
  type QuizSession,
  type StateEvent,
} from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { AnswerTile } from '../../components/AnswerTile'
import { CountdownRing } from '../../components/CountdownRing'
import { LeaderboardList } from '../../components/Leaderboard'
import { Logo } from '../../components/Logo'
import { Modal } from '../../components/Modal'
import { QrPanel } from '../../components/QrPanel'
import { Stage } from '../../components/Stage'
import { useToast } from '../../components/Toast'
import { Button, FullPageSpinner } from '../../components/ui'
import { celebrate } from '../../lib/confetti'
import { initials } from '../../lib/format'
import { useCountdown } from '../../live/useCountdown'
import { useSessionSocket } from '../../live/useSessionSocket'

interface LiveQuestion {
  questionId: string
  number: number
  total: number
  text: string
  options: Record<OptionKey, string>
  totalMs: number
  /** Date.now() timestamp when time runs out (while live). */
  endsAt: number
  /** Time left while paused; null while the clock runs. */
  frozenMs: number | null
}

function fromCurrent(q: CurrentQuestion | QuestionStartedEvent, paused: boolean): LiveQuestion {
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

export default function Host() {
  const { sessionId = '' } = useParams()
  const { token } = useAuth()
  const toast = useToast()

  const [session, setSession] = useState<QuizSession | null>(null)
  const [question, setQuestion] = useState<LiveQuestion | null>(null)
  const [entries, setEntries] = useState<LeaderboardEntry[]>([])
  const [players, setPlayers] = useState<Map<string, string>>(new Map())
  const [answers, setAnswers] = useState(0)
  const [correctById, setCorrectById] = useState<Map<string, OptionKey>>(new Map())
  const [loadError, setLoadError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [confirmEnd, setConfirmEnd] = useState(false)
  const [fullscreen, setFullscreen] = useState(false)
  const celebrated = useRef(false)

  const addPlayers = useCallback((list: { studentId: string; studentName: string }[]) => {
    setPlayers((prev) => {
      const next = new Map(prev)
      list.forEach((p) => next.set(p.studentId, p.studentName))
      return next
    })
  }, [])

  /** Full re-sync from REST: on load and after every socket reconnect. */
  const sync = useCallback(async () => {
    try {
      const [s, current, board, bank] = await Promise.all([
        teacherApi.session(sessionId),
        teacherApi.currentQuestion(sessionId),
        leaderboardApi.get(sessionId),
        teacherApi.questions(),
      ])
      setSession(s)
      setQuestion(current ? fromCurrent(current, current.status === 'PAUSED') : null)
      setEntries(board.entries)
      addPlayers(board.entries)
      setCorrectById(new Map(bank.map((q) => [q.id, q.correctOption])))
      setLoadError(null)
    } catch (err) {
      setLoadError(errorMessage(err))
    }
  }, [sessionId, addPlayers])

  useEffect(() => {
    void sync()
  }, [sync])

  const socket = useSessionSocket(sessionId, token, {
    onConnected: () => void sync(),
    onQuestion: (event) => {
      setQuestion(fromCurrent(event, false))
      setAnswers(0)
      setSession((s) => (s ? { ...s, status: 'LIVE', currentQuestionIndex: event.questionNumber - 1 } : s))
    },
    onState: (event: StateEvent) => {
      switch (event.eventType) {
        case 'STUDENT_JOINED':
          addPlayers([event])
          break
        case 'QUIZ_STARTED':
          setSession((s) => (s ? { ...s, status: 'LIVE', startedAt: event.startedAt } : s))
          break
        case 'QUIZ_PAUSED':
          setSession((s) => (s ? { ...s, status: 'PAUSED' } : s))
          setQuestion((q) => (q ? { ...q, frozenMs: event.remainingMs } : q))
          break
        case 'QUIZ_RESUMED':
          setSession((s) => (s ? { ...s, status: 'LIVE' } : s))
          break
        case 'QUIZ_COMPLETED':
          setSession((s) => (s ? { ...s, status: 'COMPLETED', endedAt: event.endedAt } : s))
          setEntries(event.leaderboard.entries)
          break
        case 'QUESTION_ENDED':
          break
      }
    },
    onLeaderboard: (event) => {
      setEntries(event.leaderboard.entries)
      addPlayers(event.leaderboard.entries)
      setAnswers((n) => n + 1)
    },
  })

  const remaining = useCountdown(question?.endsAt ?? null, question?.frozenMs ?? null)
  const status = session?.status
  const phase: 'lobby' | 'question' | 'reveal' | 'finale' =
    status === 'WAITING' ? 'lobby' : status === 'COMPLETED' ? 'finale' : question && (remaining > 0 || status === 'PAUSED') ? 'question' : 'reveal'

  useEffect(() => {
    if (phase === 'finale' && !celebrated.current && entries.length > 0) {
      celebrated.current = true
      celebrate()
    }
  }, [phase, entries.length])

  const act = useCallback(
    async (action: 'start' | 'pause' | 'resume' | 'next' | 'end') => {
      if (busy) return
      setBusy(true)
      try {
        const updated = await teacherApi[action](sessionId)
        setSession(updated)
        if (action === 'pause') setQuestion((q) => (q ? { ...q, frozenMs: Math.max(0, q.endsAt - Date.now()) } : q))
        if (action === 'resume') setQuestion((q) => (q ? { ...q, endsAt: Date.now() + (q.frozenMs ?? 0), frozenMs: null } : q))
        if (action === 'end') setConfirmEnd(false)
      } catch (err) {
        toast.error(errorMessage(err))
      } finally {
        setBusy(false)
      }
    },
    [busy, sessionId, toast],
  )

  const toggleFullscreen = useCallback(() => {
    if (document.fullscreenElement) void document.exitFullscreen()
    else void document.documentElement.requestFullscreen?.()
  }, [])

  useEffect(() => {
    const onChange = () => setFullscreen(Boolean(document.fullscreenElement))
    document.addEventListener('fullscreenchange', onChange)
    return () => document.removeEventListener('fullscreenchange', onChange)
  }, [])

  // Clicker / keyboard control from the front of the room.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.target instanceof HTMLInputElement || e.target instanceof HTMLTextAreaElement || confirmEnd) return
      const key = e.key.toLowerCase()
      if (key === 'f') toggleFullscreen()
      else if (key === 'p' && status === 'LIVE') void act('pause')
      else if (key === 'p' && status === 'PAUSED') void act('resume')
      else if ([' ', 'enter', 'arrowright', 'pagedown'].includes(key)) {
        e.preventDefault()
        if (phase === 'lobby') void act('start')
        // Mid-question the key is ignored so a stray press can't skip a running question.
        else if (phase === 'reveal') void act('next')
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [act, phase, status, toggleFullscreen, confirmEnd])

  const joinUrl = useMemo(() => (session ? `${window.location.origin}/play?code=${session.joinCode}` : ''), [session])

  if (!session) {
    return loadError ? (
      <div className="grid min-h-dvh place-items-center px-4 text-center">
        <div className="flex flex-col items-center gap-4">
          <p className="text-lg text-night-100">{loadError}</p>
          <Link to="/teacher/quizzes" className="font-semibold text-gold hover:underline">Back to quizzes</Link>
        </div>
      </div>
    ) : (
      <FullPageSpinner label="Setting the stage…" />
    )
  }

  const isLast = question ? question.number >= question.total : false
  const correct = question ? correctById.get(question.questionId) : undefined

  return (
    <div className="flex h-dvh flex-col overflow-hidden">
      {/* Control bar: small enough to ignore on the projector, big enough to tap on a laptop. */}
      <header className="flex shrink-0 items-center gap-3 border-b border-night-700/70 bg-night-950/70 px-4 py-2.5 backdrop-blur sm:px-6">
        <Link to={`/teacher/quizzes/${session.quizId}`} className="rounded-lg p-1.5 text-night-300 hover:bg-white/5 hover:text-white" aria-label="Leave stage" title="Leave stage">
          <ArrowLeft className="size-5" />
        </Link>
        <Logo to="/teacher" />
        <span className="hidden truncate text-night-300 md:inline">{session.quizTitle}</span>
        <div className="ml-auto flex items-center gap-2">
          {phase !== 'lobby' && phase !== 'finale' && (
            <span className="hidden rounded-xl bg-night-800 px-3 py-1.5 text-sm text-night-300 sm:inline">
              PIN <span className="font-display tracking-widest text-gold">{session.joinCode}</span>
            </span>
          )}
          <span className="flex items-center gap-1.5 rounded-xl bg-night-800 px-3 py-1.5 text-sm text-night-300" title="Players">
            <Users className="size-4" /> {players.size}
          </span>
          <span title={socket === 'live' ? 'Live connection' : 'Reconnecting…'} className={socket === 'live' ? 'text-lime' : 'animate-pulse text-pink'}>
            {socket === 'live' ? <Wifi className="size-5" /> : <WifiOff className="size-5" />}
          </span>
          {(status === 'LIVE' || status === 'PAUSED') && (
            <>
              {status === 'LIVE' ? (
                <Button variant="subtle" size="sm" onClick={() => void act('pause')} disabled={busy} title="Pause (P)">
                  <Pause className="size-4" /> <span className="hidden sm:inline">Pause</span>
                </Button>
              ) : (
                <Button variant="cyan" size="sm" onClick={() => void act('resume')} disabled={busy} title="Resume (P)">
                  <Play className="size-4" /> <span className="hidden sm:inline">Resume</span>
                </Button>
              )}
              <Button variant="danger" size="sm" onClick={() => setConfirmEnd(true)} title="End game">
                <Square className="size-4" /> <span className="hidden sm:inline">End</span>
              </Button>
            </>
          )}
          <button onClick={toggleFullscreen} className="rounded-lg p-1.5 text-night-300 hover:bg-white/5 hover:text-white" aria-label="Toggle full screen" title="Full screen (F)">
            {fullscreen ? <Shrink className="size-5" /> : <Expand className="size-5" />}
          </button>
        </div>
      </header>

      <main className="spotlight relative flex min-h-0 flex-1 flex-col p-4 sm:p-6 lg:p-8">
        {phase === 'lobby' && <Lobby session={session} joinUrl={joinUrl} players={players} busy={busy} onStart={() => void act('start')} />}

        {phase === 'question' && question && (
          <div className="flex min-h-0 flex-1 flex-col gap-[2vh] overflow-y-auto">
            <div className="flex items-start gap-4 sm:gap-6">
              <div className="min-w-0 flex-1">
                <p className="mb-2 font-display text-[clamp(0.9rem,1.4vw,1.4rem)] text-pink">
                  Question {question.number} <span className="text-night-400">of {question.total}</span>
                </p>
                <h1 className="animate-rise text-[clamp(1.5rem,3.6vw,4rem)] font-bold leading-tight text-white">{question.text}</h1>
              </div>
              <div className="flex shrink-0 flex-col items-center gap-2">
                <CountdownRing remainingMs={remaining} totalMs={question.totalMs} size={Math.round(Math.min(150, Math.max(84, window.innerWidth * 0.08)))} />
                <p className="text-center text-sm text-night-300">
                  <span className="font-display text-xl text-white">{answers}</span>
                  {players.size > 0 && <span> / {players.size}</span>} answered
                </p>
              </div>
            </div>
            <div className="grid min-h-0 flex-1 grid-cols-1 gap-3 sm:grid-cols-2 sm:gap-5">
              {OPTION_KEYS.map((k) => (
                <AnswerTile key={k} letter={k} text={question.options[k]} size="projector" />
              ))}
            </div>
            {status === 'LIVE' && (
              <div className="flex justify-end">
                <Button variant="ghost" size="sm" onClick={() => void act('next')} disabled={busy} title="Skip (→)">
                  <SkipForward className="size-4" /> {isLast ? 'Finish game' : 'Skip question'}
                </Button>
              </div>
            )}
            {status === 'PAUSED' && (
              <div className="absolute inset-0 z-10 grid place-items-center bg-night-950/75 backdrop-blur-sm">
                <div className="flex flex-col items-center gap-6 text-center">
                  <p className="font-display text-[clamp(3rem,9vw,8rem)] text-gold text-shadow-pop">PAUSED</p>
                  <Button variant="cyan" size="xl" onClick={() => void act('resume')} busy={busy}>
                    <Play className="size-6" /> Resume
                  </Button>
                </div>
              </div>
            )}
          </div>
        )}

        {phase === 'reveal' && question && (
          <div className="grid flex-1 gap-6 overflow-y-auto lg:min-h-0 lg:grid-cols-[1.6fr_1fr] lg:overflow-visible">
            <div className="flex flex-col gap-4 lg:min-h-0">
              <p className="font-display text-[clamp(0.9rem,1.4vw,1.4rem)] text-gold">Time’s up! Question {question.number} of {question.total}</p>
              <h1 className="text-[clamp(1.25rem,2.6vw,2.75rem)] font-bold leading-tight text-white">{question.text}</h1>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 sm:gap-4 lg:min-h-0 lg:flex-1">
                {OPTION_KEYS.map((k) => (
                  <AnswerTile key={k} letter={k} text={question.options[k]} size="projector" state={correct ? (k === correct ? 'correct' : 'dimmed') : 'idle'} />
                ))}
              </div>
            </div>
            <div className="flex flex-col gap-4 lg:min-h-0">
              <div className="rounded-3xl border border-night-700 bg-night-800/70 p-4 sm:p-5 lg:min-h-0 lg:flex-1 lg:overflow-hidden">
                <h2 className="mb-3 font-display text-xl text-white">Standings</h2>
                <LeaderboardList entries={entries} limit={6} big />
              </div>
              <Button size="xl" onClick={() => void act('next')} busy={busy} className="animate-glow" title="Next (→ or Space)">
                {isLast ? 'Final results' : 'Next question'} <SkipForward className="size-6" />
              </Button>
            </div>
          </div>
        )}

        {phase === 'reveal' && !question && (
          <div className="grid flex-1 place-items-center">
            <Button size="xl" onClick={() => void act('next')} busy={busy}>Continue</Button>
          </div>
        )}

        {phase === 'finale' && <Finale entries={entries} sessionId={session.id} quizId={session.quizId} />}
      </main>

      <Modal open={confirmEnd} onClose={() => setConfirmEnd(false)} title="End the game now?">
        <p className="text-night-300">Remaining questions are skipped and the final standings are shown to everyone.</p>
        <div className="mt-6 flex justify-end gap-2">
          <Button variant="ghost" onClick={() => setConfirmEnd(false)}>Keep playing</Button>
          <Button variant="pink" busy={busy} onClick={() => void act('end')}>End game</Button>
        </div>
      </Modal>
    </div>
  )
}

function Lobby({ session, joinUrl, players, busy, onStart }: { session: QuizSession; joinUrl: string; players: Map<string, string>; busy: boolean; onStart: () => void }) {
  const onLocalhost = ['localhost', '127.0.0.1'].includes(window.location.hostname)
  return (
    <div className="grid min-h-0 flex-1 items-center gap-8 overflow-y-auto lg:grid-cols-[1.3fr_1fr]">
      <div className="flex flex-col items-center gap-8">
        <Stage className="w-full max-w-3xl">
          <div className="flex flex-col items-center gap-2 px-6 py-8 text-center sm:py-12">
            <p className="font-display text-[clamp(1rem,1.8vw,1.75rem)] text-night-200">Join at <span className="text-cyan">{window.location.host}</span> with PIN</p>
            <p className="font-display text-[clamp(3.5rem,11vw,10rem)] leading-none tracking-[0.12em] text-gold text-shadow-pop">{session.joinCode}</p>
            <p className="mt-2 text-[clamp(1rem,1.6vw,1.5rem)] text-night-300">{session.quizTitle} · {session.totalQuestions} questions</p>
          </div>
        </Stage>
        <Button size="xl" variant="pink" onClick={onStart} busy={busy} className="animate-glow">
          <Play className="size-6 fill-current" /> Start the show
        </Button>
        {onLocalhost && (
          <p className="max-w-xl text-center text-sm text-night-400">
            Phones can’t open “localhost”. Open this stage using your computer’s network address (Vite prints it as “Network”) so the QR code works for students.
          </p>
        )}
      </div>
      <div className="flex min-h-0 flex-col items-center gap-6">
        <QrPanel url={joinUrl} size={Math.round(Math.min(260, Math.max(170, window.innerWidth * 0.14)))} caption="Scan to join" />
        <div className="w-full max-w-md">
          <p className="mb-3 text-center font-display text-lg text-white">
            {players.size === 0 ? 'Waiting for players…' : `${players.size} player${players.size === 1 ? '' : 's'} in`}
          </p>
          <div className="flex flex-wrap justify-center gap-2">
            {[...players.entries()].map(([id, name]) => (
              <span key={id} className="flex animate-pop items-center gap-2 rounded-full bg-night-700 py-1 pl-1 pr-3 text-night-100">
                <span className="grid size-7 place-items-center rounded-full bg-violet text-xs font-bold text-white">{initials(name)}</span>
                {name}
              </span>
            ))}
          </div>
        </div>
      </div>
    </div>
  )
}

function Finale({ entries, sessionId, quizId }: { entries: LeaderboardEntry[]; sessionId: string; quizId: string }) {
  const podium = [entries[1], entries[0], entries[2]]
  const heights = ['h-[22vh]', 'h-[30vh]', 'h-[16vh]']
  const colors = ['bg-night-200 text-night-950', 'bg-gold text-night-950', 'bg-[#e08a4c] text-night-950']
  return (
    <div className="flex min-h-0 flex-1 flex-col items-center gap-6 overflow-y-auto">
      <h1 className="font-display text-[clamp(2rem,5vw,4.5rem)] text-white text-shadow-pop">And the winner is…</h1>
      {entries.length === 0 ? (
        <p className="text-night-300">Nobody answered this time.</p>
      ) : (
        <div className="flex w-full max-w-4xl items-end justify-center gap-3 sm:gap-6">
          {podium.map((entry, i) =>
            entry ? (
              <div key={entry.studentId} className="flex flex-1 animate-rise flex-col items-center gap-3" style={{ animationDelay: `${[400, 900, 0][i]}ms` }}>
                <span className="grid size-[clamp(3rem,6vw,5rem)] place-items-center rounded-full bg-violet text-[clamp(1rem,2vw,1.75rem)] font-bold text-white ring-4 ring-night-950">
                  {initials(entry.studentName)}
                </span>
                <p className="max-w-full truncate text-center text-[clamp(1rem,2vw,1.75rem)] font-semibold text-white">{entry.studentName}</p>
                <p className="font-display text-[clamp(1rem,2vw,1.75rem)] text-gold">{entry.score} pts</p>
                <div className={`flex w-full items-start justify-center rounded-t-3xl pt-4 font-display text-[clamp(2rem,5vw,4.5rem)] ${heights[i]} ${colors[i]}`}>{entry.rank}</div>
              </div>
            ) : (
              <div key={i} className="flex-1" />
            ),
          )}
        </div>
      )}
      {entries.length > 3 && (
        <div className="w-full max-w-2xl">
          <LeaderboardList entries={entries.slice(3)} limit={7} />
        </div>
      )}
      <div className="flex flex-wrap justify-center gap-3 pb-4">
        <Link to={`/teacher/sessions/${sessionId}/results`} className="font-semibold text-gold hover:underline">Full results →</Link>
        <Link to={`/teacher/quizzes/${quizId}`} className="font-semibold text-night-300 hover:text-white">Back to quiz</Link>
      </div>
    </div>
  )
}
