# Deploying QuizLive on Railway

QuizLive runs as one app on Railway: the [Dockerfile](Dockerfile) builds the website (`FrontendQuizLive`) and
packages it inside the Spring Boot backend, so the site, the API and live game updates all share one address.
Railway adds HTTPS, and a MySQL database runs next to it in the same project.

Cost: Railway's Hobby plan is about $5/month, which covers a small app and database like this one.

## 1. Put the code on GitHub

Railway deploys from a GitHub repository and redeploys on every push to the branch you choose.

## 2. Create the project

1. Sign in at [railway.com](https://railway.com) with GitHub.
2. **New Project → Deploy from GitHub repo**, pick the QuizLive repository. Railway finds the `Dockerfile` and
   `railway.json` and starts building. The first build fails or keeps restarting until step 4 is done; that is
   expected.
3. In the same project: **+ Create → Database → MySQL**.

## 3. Choose the branch

Open the app service → **Settings → Source** and set the branch Railway deploys (for example `main`).

## 4. Set the app's variables

Open the app service → **Variables → Raw Editor**, paste this, and fill in the last four values:

```
MYSQLHOST=${{MySQL.MYSQLHOST}}
MYSQLPORT=${{MySQL.MYSQLPORT}}
MYSQLDATABASE=${{MySQL.MYSQLDATABASE}}
MYSQLUSER=${{MySQL.MYSQLUSER}}
MYSQLPASSWORD=${{MySQL.MYSQLPASSWORD}}
JWT_SECRET=
ADMIN_EMAIL=
ADMIN_PASSWORD=
ADMIN_NAME=
```

- The `${{MySQL...}}` lines link the app to the database; Railway fills them in. If your database service has
  another name than `MySQL`, use that name.
- `JWT_SECRET` signs everyone's sign-in. Make one on your Mac and paste the output:

  ```bash
  openssl rand -base64 48
  ```

- `ADMIN_EMAIL` / `ADMIN_PASSWORD` (at least 8 characters) / `ADMIN_NAME` create your admin account on the first
  start. Once you have signed in you can delete `ADMIN_PASSWORD`; it is never used again while an admin exists.

Railway redeploys after you save. The tables are created automatically on the first start.

## 5. Open it

App service → **Settings → Networking → Generate Domain**. Railway gives an address like
`quizlive-production.up.railway.app`. Open it, sign in with your admin email, and create teacher accounts on the
Admin page.

## 6. Use your own domain

1. App service → **Settings → Networking → Custom Domain**, enter e.g. `quiz.yourdomain.com`.
2. Railway shows a **CNAME** record (and sometimes a TXT record for verification). Add exactly those records in
   your domain registrar's DNS settings:
   - Type `CNAME`, name `quiz`, value: the target Railway shows.
3. Wait until Railway shows the domain as active (minutes, sometimes up to a few hours). HTTPS is set up
   automatically.

A subdomain such as `quiz.` or `www.` works with every registrar. To use the bare domain (`yourdomain.com`), the
registrar must support CNAME flattening or ALIAS records (Cloudflare does).

## Day to day

- **Updates:** push to the deployed branch; Railway rebuilds and switches over when the new version is healthy.
- **Logs:** app service → **Deployments → View logs**.
- **Database:** the MySQL service's **Data** tab shows the tables; Railway also takes care of its storage.
- **QR codes and join links** use the address the host page was opened with, so open the host screen on your own
  domain when students join.

## Settings reference

| Variable | Needed | What it does |
| --- | --- | --- |
| `JWT_SECRET` | yes | Signs sign-in tokens. At least 32 random bytes. Changing it signs everyone out. |
| `MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, `MYSQLPASSWORD` | yes | Database connection (references to the MySQL service). |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME` | first start | Create the first admin when none exists. |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | no | A full JDBC address and login, instead of the `MYSQL*` variables (other hosts). |
| `ALLOWED_ORIGINS` | no | Extra websites allowed to call the API. Not needed: the site and API share one address. |
| `JWT_EXPIRATION_MS` | no | How long a sign-in lasts, default 24 hours. |

To try the production image on your own computer (needs Docker running):

```bash
docker build -t quizlive .
```
