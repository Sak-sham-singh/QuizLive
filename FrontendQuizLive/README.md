# QuizLive frontend

The game-show web app for QuizLive: teachers host on a laptop or projector, students play from their phones.

Built with React 19, TypeScript, Vite and Tailwind CSS. Live updates use STOMP over SockJS (`/ws`).

## Run it

1. Start the backend (from the repository root), with your MySQL login:

   ```bash
   DB_USERNAME=root DB_PASSWORD='your-mysql-password' ./mvnw spring-boot:run
   ```

2. Start the frontend (from this folder):

   ```bash
   npm install
   npm run dev
   ```

Vite prints two addresses:

- **Local** (`http://localhost:5173`): use this on the computer itself.
- **Network** (e.g. `http://192.168.1.48:5173`): open the teacher's host screen with this address when students
  join from phones. The QR code and the join link on the projector use whatever address the page was opened with,
  and phones cannot reach `localhost`. Phones must be on the same Wi-Fi.

The dev server forwards `/api` and `/ws` to the backend (`BACKEND_URL`, default `http://localhost:8080`), so no CORS
setup is needed while developing.

## How a game works

1. **Teacher** creates a classroom and shows its invite QR code; students scan it and join the class once.
2. Teacher writes questions in the **Question bank** and builds a **Quiz** for the classroom.
3. **Host** opens the stage: a big PIN and QR code. Press **F** for full screen on the projector.
4. Students scan or enter the PIN on their phones and appear in the lobby.
5. **Start the show**. Each question runs on a countdown; when time is up the stage reveals the answer and standings.
   Press **→**, **Space** or **Enter** (or a presentation clicker) for the next question, **P** to pause.
6. The finale shows the podium; full results stay under the quiz's **Games played**.

## Screens

| Path | Who | What |
| --- | --- | --- |
| `/` | everyone | Landing page with PIN entry |
| `/login`, `/register` | everyone | Sign in; student sign-up |
| `/teacher` … | teacher | Dashboard, classrooms, question bank, quizzes, results |
| `/host/:sessionId` | teacher | Projector stage: lobby, questions, reveal, podium |
| `/student`, `/join-class/:id` | student | PIN entry, classrooms, joining a class |
| `/play`, `/play/:sessionId` | student | Phone game screen |
| `/admin` | admin | Create teacher accounts |

## First admin and teacher accounts

Sign-up creates student accounts only. Teachers are created by an admin on the **Admin** page (`/admin`).

On a fresh database, create the first admin by starting the backend with these environment variables:

```bash
ADMIN_EMAIL=you@school.org ADMIN_PASSWORD='a-strong-password' ADMIN_NAME='Your Name' \
DB_USERNAME=root DB_PASSWORD='your-mysql-password' ./mvnw spring-boot:run
```

The admin is created only if no admin exists yet; the password must be at least 8 characters, and an email that
already belongs to a student is never promoted. Once an admin exists the variables are ignored, so you can remove
them. Then sign in as the admin, open `/admin`, and create teacher accounts.

## Local demo accounts

Created in the local development database only. All use the password `showtime123`.

| Role | Email |
| --- | --- |
| Admin | `admin@quizlive.test` |
| Teacher | `teacher@quizlive.test` (classroom “Science 8B”, quiz “Space Showdown”) |
| Students | `maya@quizlive.test`, `arjun@quizlive.test`, `leo@quizlive.test` |

To try teacher and student side by side in one browser, open one at `http://localhost:5173` and the other at
`http://127.0.0.1:5173`: they are separate sites to the browser, so each keeps its own sign-in.

## Production build

To put the site online, see [DEPLOY.md](../DEPLOY.md): the Docker image builds this app and serves it from the
backend on Railway, so nothing below is needed there.

```bash
npm run build   # outputs dist/
```

Serve `dist/` from the same domain as the backend (a reverse proxy routing `/api` and `/ws` to Spring Boot), or set
`VITE_API_URL` to the backend URL at build time and add the frontend's origin to the backend's `ALLOWED_ORIGINS`.
