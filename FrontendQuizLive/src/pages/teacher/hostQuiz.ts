import { teacherApi } from '../../api/endpoints'

/** Opens a new game for a quiz and returns the host-screen path. */
export async function startHosting(quizId: string): Promise<string> {
  const session = await teacherApi.createSession(quizId)
  return `/host/${session.id}`
}
