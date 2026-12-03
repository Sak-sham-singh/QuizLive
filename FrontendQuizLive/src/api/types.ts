export type Role = 'ADMIN' | 'TEACHER' | 'STUDENT'
export type OptionKey = 'A' | 'B' | 'C' | 'D'
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD'
export type QuizStatus = 'DRAFT' | 'READY'
export type SessionStatus = 'WAITING' | 'LIVE' | 'PAUSED' | 'COMPLETED'

export const OPTION_KEYS: OptionKey[] = ['A', 'B', 'C', 'D']

export interface User {
  id: string
  name: string
  email: string
  role: Role
  createdAt: string
}

export interface AuthResponse {
  token: string
  user: User
}

export interface Classroom {
  id: string
  name: string
  description: string | null
  teacherId: string
  teacherName: string
  createdAt: string
}

export interface ClassroomMembership {
  classroomId: string
  classroomName: string
  studentId: string
  studentName: string
  joinedAt: string
}

export interface Question {
  id: string
  text: string
  optionA: string
  optionB: string
  optionC: string
  optionD: string
  correctOption: OptionKey
  subject: string
  topic: string
  difficulty: Difficulty
  createdById: string
}

export type QuestionInput = Omit<Question, 'id' | 'createdById'>

export interface QuizQuestionRef {
  questionId: string
  questionOrder: number
  text: string
}

export interface Quiz {
  id: string
  title: string
  description: string | null
  classroomId: string
  classroomName: string
  timePerQuestion: number
  status: QuizStatus
  createdAt: string
  questions: QuizQuestionRef[]
}

export interface QuizInput {
  title: string
  description: string
  classroomId: string
  timePerQuestion: number
  questionIds: string[]
}

export interface QuizSession {
  id: string
  quizId: string
  quizTitle: string
  joinCode: string
  status: SessionStatus
  currentQuestionIndex: number
  totalQuestions: number
  startedAt: string | null
  endedAt: string | null
}

export interface CurrentQuestion {
  sessionId: string
  status: SessionStatus
  questionNumber: number
  totalQuestions: number
  questionId: string
  questionText: string
  options: Record<OptionKey, string>
  timeLimitSeconds: number
  remainingMs: number
  selectedOption: OptionKey | null
}

export interface AnswerResult {
  id: string
  sessionId: string
  questionId: string
  studentId: string
  correct: boolean
  responseTime: number
  answeredAt: string
}

export interface LeaderboardEntry {
  rank: number
  studentId: string
  studentName: string
  score: number
}

export interface Leaderboard {
  sessionId: string
  entries: LeaderboardEntry[]
}

export interface QuizResult {
  sessionId: string
  studentId: string
  studentName: string
  score: number
  rank: number
  totalQuestions: number
  correctAnswers: number
  wrongAnswers: number
  accuracy: number
  averageResponseTime: number
}

export interface TeacherResults {
  sessionId: string
  participants: number
  averageScore: number
  highestScore: number
  lowestScore: number
  studentResults: QuizResult[]
}

// ---- live events (STOMP topics under /topic/sessions/{id}/...) ----

export interface QuestionStartedEvent {
  eventType: 'QUESTION_STARTED'
  sessionId: string
  questionNumber: number
  totalQuestions: number
  questionId: string
  questionText: string
  options: Record<OptionKey, string>
  timeLimitSeconds: number
  remainingMs: number
}

export type StateEvent =
  | { eventType: 'QUIZ_STARTED'; sessionId: string; startedAt: string }
  | { eventType: 'QUESTION_ENDED'; sessionId: string; questionId: string }
  | { eventType: 'QUIZ_COMPLETED'; sessionId: string; endedAt: string; leaderboard: Leaderboard }
  | { eventType: 'STUDENT_JOINED'; sessionId: string; studentId: string; studentName: string; joinedAt: string }
  | { eventType: 'QUIZ_PAUSED'; sessionId: string; remainingMs: number }
  | { eventType: 'QUIZ_RESUMED'; sessionId: string; remainingMs: number }

export interface LeaderboardUpdatedEvent {
  eventType: 'LEADERBOARD_UPDATED'
  leaderboard: Leaderboard
}
