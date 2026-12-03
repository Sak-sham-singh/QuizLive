import { ArrowLeft, Users } from 'lucide-react'
import { useNavigate, useParams } from 'react-router-dom'
import { teacherApi } from '../../api/endpoints'
import { LoadError, Loading } from '../../components/LoadState'
import { Card, EmptyState, PageHeader } from '../../components/ui'
import { percent, seconds } from '../../lib/format'
import { useLoad } from '../../lib/useLoad'

export default function Results() {
  const { sessionId = '' } = useParams()
  const navigate = useNavigate()
  const { data, error, loading, reload } = useLoad(async () => {
    const [results, session] = await Promise.all([teacherApi.results(sessionId), teacherApi.session(sessionId)])
    return { results, session }
  }, [sessionId])

  if (loading && !data) return <Loading />
  if (error || !data) return <LoadError message={error ?? 'Could not load'} onRetry={reload} />
  const { results, session } = data

  const stats = [
    { label: 'Players', value: results.participants, tone: 'text-cyan' },
    { label: 'Average score', value: Math.round(results.averageScore), tone: 'text-gold' },
    { label: 'Top score', value: results.highestScore, tone: 'text-lime' },
    { label: 'Lowest score', value: results.lowestScore, tone: 'text-pink' },
  ]

  return (
    <>
      <button onClick={() => navigate(-1)} className="mb-4 flex items-center gap-1 text-sm text-night-300 hover:text-white">
        <ArrowLeft className="size-4" /> Back
      </button>
      <PageHeader title="Results" subtitle={`${session.quizTitle} · PIN ${session.joinCode}`} />

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {stats.map((s) => (
          <Card key={s.label}>
            <p className={`font-display text-3xl ${s.tone}`}>{s.value}</p>
            <p className="text-sm text-night-300">{s.label}</p>
          </Card>
        ))}
      </div>

      <h2 className="mt-10 mb-4 font-display text-xl text-white">Every player</h2>
      {results.studentResults.length === 0 ? (
        <EmptyState icon={<Users className="size-8" />} title="Nobody played this game" />
      ) : (
        <>
          {/* Table on wide screens, cards on phones. */}
          <div className="hidden overflow-hidden rounded-3xl border border-night-700 md:block">
            <table className="w-full text-left">
              <thead className="bg-night-800 text-sm text-night-300">
                <tr>
                  {['Rank', 'Player', 'Score', 'Correct', 'Wrong', 'Accuracy', 'Avg. time'].map((h) => (
                    <th key={h} className="px-4 py-3 font-medium">{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {results.studentResults.map((r) => (
                  <tr key={r.studentId} className="border-t border-night-700/70 odd:bg-night-900/40">
                    <td className="px-4 py-3 font-display text-gold">{r.rank}</td>
                    <td className="px-4 py-3 font-semibold text-night-100">{r.studentName}</td>
                    <td className="px-4 py-3 font-display text-white">{r.score}</td>
                    <td className="px-4 py-3 text-lime">{r.correctAnswers}</td>
                    <td className="px-4 py-3 text-pink">{r.wrongAnswers}</td>
                    <td className="px-4 py-3">{percent(r.accuracy)}</td>
                    <td className="px-4 py-3 text-night-300">{r.correctAnswers + r.wrongAnswers > 0 ? seconds(r.averageResponseTime) : '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="flex flex-col gap-2 md:hidden">
            {results.studentResults.map((r) => (
              <Card key={r.studentId} className="!p-4">
                <div className="flex items-center gap-3">
                  <span className="font-display text-xl text-gold">#{r.rank}</span>
                  <span className="flex-1 font-semibold text-night-100">{r.studentName}</span>
                  <span className="font-display text-xl text-white">{r.score}</span>
                </div>
                <p className="mt-2 text-sm text-night-300">
                  <span className="text-lime">{r.correctAnswers} right</span> · <span className="text-pink">{r.wrongAnswers} wrong</span> · {percent(r.accuracy)}
                  {r.correctAnswers + r.wrongAnswers > 0 && ` · ${seconds(r.averageResponseTime)} avg`}
                </p>
              </Card>
            ))}
          </div>
        </>
      )}
    </>
  )
}
