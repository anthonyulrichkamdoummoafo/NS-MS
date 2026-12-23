# Deploy NS-MS online (free tiers)

This app can run as **one Docker service** (API + React UI) plus a **MySQL** database.

## Privacy note

Pupil/parent data is sensitive. Prefer a **private** GitHub repo and strong admin password.
Free hosts may sleep, log traffic, or be less durable than paid plans.

## 1. Free MySQL

Create a free MySQL-compatible database, for example:

- [TiDB Cloud Serverless](https://tidbcloud.com/) (MySQL protocol, free tier)
- [Aiven](https://aiven.io/) MySQL free trial
- [Railway](https://railway.app/) MySQL plugin (trial credits)

Copy the JDBC URL, username, and password.

Example JDBC URL:

`jdbc:mysql://HOST:3306/nsms?useSSL=true&allowPublicKeyRetrieval=true&serverTimezone=UTC`

## 2. Deploy on Render (free web service)

1. Push this repo to GitHub.
2. In [Render](https://render.com/) → New → Blueprint → select the repo (`render.yaml`).
3. Set env vars:

| Variable | Example |
|----------|---------|
| `SPRING_DATASOURCE_URL` | JDBC URL from step 1 |
| `SPRING_DATASOURCE_USERNAME` | db user |
| `SPRING_DATASOURCE_PASSWORD` | db password |
| `NSMS_ADMIN_PASSWORD` | strong password |
| `NSMS_CORS_ORIGINS` | `https://YOUR-SERVICE.onrender.com` |

4. After deploy, open `https://YOUR-SERVICE.onrender.com` and login (`admin` / your password).

Free Render web services **sleep after idle**; first request may take ~1 minute.

## 3. Deploy on Railway (alternative)

```bash
railway login
railway init
railway add --database mysql
railway up
railway variables set NSMS_ADMIN_PASSWORD=...
```

Link `MYSQL*` / datasource variables to `SPRING_DATASOURCE_*`.

## Local production-like run

```bash
docker build -t nsms .
docker run -p 8080:8080 ^
  -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3306/nsms?allowPublicKeyRetrieval=true&serverTimezone=UTC ^
  -e SPRING_DATASOURCE_USERNAME=root ^
  -e SPRING_DATASOURCE_PASSWORD= ^
  -e NSMS_JWT_SECRET=local-dev-secret-at-least-32-characters-long ^
  nsms
```

## Free public HTTPS tunnel (Cloudflare)

Builds UI into the JAR, serves one origin (best for online), then publishes HTTPS:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\update-online.ps1
```

The script prints a `https://*.trycloudflare.com` URL. Keep the PC on while the tunnel runs.

