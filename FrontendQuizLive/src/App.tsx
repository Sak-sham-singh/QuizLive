import { BookOpen, GraduationCap, LayoutDashboard, ListChecks, School, UserPlus } from 'lucide-react'
import { Route, Routes } from 'react-router-dom'
import { RequireRole } from './auth/RequireRole'
import { AppShell, type NavItem } from './components/AppShell'
import AdminHome from './pages/admin/AdminHome'
import Landing from './pages/Landing'
import Login from './pages/Login'
import NotFound from './pages/NotFound'
import Register from './pages/Register'
import JoinClass from './pages/student/JoinClass'
import JoinGame from './pages/student/JoinGame'
import Play from './pages/student/Play'
import StudentHome from './pages/student/StudentHome'
import Classrooms from './pages/teacher/Classrooms'
import Dashboard from './pages/teacher/Dashboard'
import Host from './pages/teacher/Host'
import Questions from './pages/teacher/Questions'
import QuizDetail from './pages/teacher/QuizDetail'
import QuizEditor from './pages/teacher/QuizEditor'
import Quizzes from './pages/teacher/Quizzes'
import Results from './pages/teacher/Results'

const icon = 'size-4'

const teacherNav: NavItem[] = [
  { to: '/teacher', label: 'Dashboard', icon: <LayoutDashboard className={icon} />, end: true },
  { to: '/teacher/classrooms', label: 'Classrooms', icon: <School className={icon} /> },
  { to: '/teacher/questions', label: 'Question bank', icon: <BookOpen className={icon} /> },
  { to: '/teacher/quizzes', label: 'Quizzes', icon: <ListChecks className={icon} /> },
]

const studentNav: NavItem[] = [{ to: '/student', label: 'Home', icon: <GraduationCap className={icon} />, end: true }]
const adminNav: NavItem[] = [{ to: '/admin', label: 'Teachers', icon: <UserPlus className={icon} />, end: true }]

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />

      <Route element={<RequireRole role="TEACHER"><AppShell nav={teacherNav} /></RequireRole>}>
        <Route path="/teacher" element={<Dashboard />} />
        <Route path="/teacher/classrooms" element={<Classrooms />} />
        <Route path="/teacher/questions" element={<Questions />} />
        <Route path="/teacher/quizzes" element={<Quizzes />} />
        <Route path="/teacher/quizzes/new" element={<QuizEditor />} />
        <Route path="/teacher/quizzes/:quizId" element={<QuizDetail />} />
        <Route path="/teacher/quizzes/:quizId/edit" element={<QuizEditor />} />
        <Route path="/teacher/sessions/:sessionId/results" element={<Results />} />
      </Route>
      {/* Full-screen stage for the projector: no app chrome. */}
      <Route path="/host/:sessionId" element={<RequireRole role="TEACHER"><Host /></RequireRole>} />

      <Route element={<RequireRole role="STUDENT"><AppShell nav={studentNav} /></RequireRole>}>
        <Route path="/student" element={<StudentHome />} />
        <Route path="/join-class/:classroomId" element={<JoinClass />} />
      </Route>
      <Route path="/play" element={<RequireRole role="STUDENT"><JoinGame /></RequireRole>} />
      <Route path="/play/:sessionId" element={<RequireRole role="STUDENT"><Play /></RequireRole>} />

      <Route element={<RequireRole role="ADMIN"><AppShell nav={adminNav} /></RequireRole>}>
        <Route path="/admin" element={<AdminHome />} />
      </Route>

      <Route path="*" element={<NotFound />} />
    </Routes>
  )
}
