import { request } from './client'
import type {
  AnswerResult,
  AuthResponse,
  Classroom,
  ClassroomMembership,
  CurrentQuestion,
  Leaderboard,
  OptionKey,
  Question,
  QuestionInput,
  Quiz,
  QuizInput,
  QuizResult,
  QuizSession,
  TeacherResults,
  User,
} from './types'

export const authApi = {
  login: (email: string, password: string) => request<AuthResponse>('POST', '/api/auth/login', { email, password }),
  register: (name: string, email: string, password: string) =>
    request<AuthResponse>('POST', '/api/auth/register', { name, email, password }),
  me: () => request<User>('GET', '/api/auth/me'),
}

export const adminApi = {
  createTeacher: (name: string, email: string, password: string) =>
    request<User>('POST', '/api/admin/teachers', { name, email, password }),
}

export const teacherApi = {
  classrooms: () => request<Classroom[]>('GET', '/api/teacher/classrooms'),
  createClassroom: (name: string, description: string) =>
    request<Classroom>('POST', '/api/teacher/classrooms', { name, description }),

  questions: () => request<Question[]>('GET', '/api/teacher/questions'),
  createQuestion: (input: QuestionInput) => request<Question>('POST', '/api/teacher/questions', input),
  updateQuestion: (id: string, input: QuestionInput) => request<Question>('PUT', `/api/teacher/questions/${id}`, input),
  deleteQuestion: (id: string) => request<void>('DELETE', `/api/teacher/questions/${id}`),

  quizzes: () => request<Quiz[]>('GET', '/api/teacher/quizzes'),
  quiz: (id: string) => request<Quiz>('GET', `/api/teacher/quizzes/${id}`),
  createQuiz: (input: QuizInput) => request<Quiz>('POST', '/api/teacher/quizzes', input),
  updateQuiz: (id: string, input: QuizInput) => request<Quiz>('PUT', `/api/teacher/quizzes/${id}`, input),

  quizSessions: (quizId: string) => request<QuizSession[]>('GET', `/api/teacher/quizzes/${quizId}/sessions`),
  createSession: (quizId: string) => request<QuizSession>('POST', `/api/teacher/quizzes/${quizId}/sessions`),
  session: (id: string) => request<QuizSession>('GET', `/api/teacher/sessions/${id}`),
  currentQuestion: (id: string) => request<CurrentQuestion | undefined>('GET', `/api/teacher/sessions/${id}/current-question`),
  start: (id: string) => request<QuizSession>('POST', `/api/teacher/sessions/${id}/start`),
  pause: (id: string) => request<QuizSession>('POST', `/api/teacher/sessions/${id}/pause`),
  resume: (id: string) => request<QuizSession>('POST', `/api/teacher/sessions/${id}/resume`),
  next: (id: string) => request<QuizSession>('POST', `/api/teacher/sessions/${id}/next`),
  end: (id: string) => request<QuizSession>('POST', `/api/teacher/sessions/${id}/end`),
  results: (id: string) => request<TeacherResults>('GET', `/api/teacher/sessions/${id}/results`),
}

export const studentApi = {
  classrooms: () => request<Classroom[]>('GET', '/api/student/classrooms'),
  joinClassroom: (classroomId: string) =>
    request<ClassroomMembership>('POST', `/api/student/classrooms/${classroomId}/join`),

  joinSession: (joinCode: string) => request<QuizSession>('POST', '/api/student/sessions/join', { joinCode }),
  session: (id: string) => request<QuizSession>('GET', `/api/student/sessions/${id}`),
  currentQuestion: (id: string) => request<CurrentQuestion | undefined>('GET', `/api/student/sessions/${id}/current-question`),
  answer: (sessionId: string, questionId: string, selectedOption: OptionKey) =>
    request<AnswerResult>('POST', `/api/student/sessions/${sessionId}/answers`, { questionId, selectedOption }),
  result: (id: string) => request<QuizResult>('GET', `/api/student/sessions/${id}/result`),
}

export const leaderboardApi = {
  get: (sessionId: string) => request<Leaderboard>('GET', `/api/leaderboard/${sessionId}`),
}
