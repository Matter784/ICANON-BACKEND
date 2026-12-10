# Deploying ICANON on Render

Everything is described in [`render.yaml`](render.yaml) (a Render Blueprint). One deploy creates:

| Render service          | Type            | What it is                                   |
|-------------------------|-----------------|----------------------------------------------|
| `icanon-backend`        | Web (Docker)    | Spring Boot API: `backend/icanon-backend`    |
| `icanon-image-workers`  | Worker (Docker) | Python image scoring: `python_api`           |
| `icanon-ai-agent`       | Worker (Docker) | AI search agent: `ai_agent`                  |
| `icanon-mysql`          | Private service | MySQL 8.4 with a 10 GB disk                  |
| `icanon-rabbitmq`       | Private service | RabbitMQ with a 1 GB disk                    |
| `icanon-redis`          | Key Value       | Redis-compatible cache                       |
| `icanon-storage`        | Web (image)     | MinIO image storage (S3-compatible) with a 10 GB disk |
| `icanon-app`            | Static site     | Customer frontend: *icanon-frontend* repo, `app/` |
| `icanon-admin`          | Static site     | Admin console: *icanon-frontend* repo, `admin/` |

> Disks and private services need paid instance types, so this blueprint uses
> `starter` and `standard` plans. Change `plan:` in `render.yaml` if you want something else.

## 1. Two repositories, two Blueprints

The app is split across two GitHub repositories, each with its own `render.yaml`:

| Repository | Blueprint creates |
|---|---|
| [`Matter784/ICANON-BACKEND`](https://github.com/Matter784/ICANON-BACKEND) | backend, image-workers, ai-agent, MySQL, RabbitMQ, Redis, storage |
| [`Matter784/ICANO-Frontend`](https://github.com/Matter784/ICANO-Frontend) | `icanon-app` and `icanon-admin` static sites (free) |

Deploy the **backend Blueprint first**, so its URL exists before the frontends are built.
Render deploys the `main` branch and redeploys on every push to it.

## 2. Create the Blueprints

1. Go to Render Dashboard → **New** → **Blueprint**.
2. Connect `Matter784/ICANON-BACKEND` and pick the `main` branch.
3. Render reads `render.yaml` and asks for each `sync: false` secret:

| Variable | Used by | Value |
|---|---|---|
| `STRIPE_KEY` | backend | Stripe secret key (`sk_live_…` / `sk_test_…`) |
| `STRIPE_WEBHOOK_SECRET` | backend | Stripe webhook signing secret (`whsec_…`) |
| `OPENAI_API_KEY` | ai-agent | OpenAI API key |

Render generates the DB, RabbitMQ, storage and JWT secrets itself, and wires up the hostnames
between services.

Images are stored on Render, in `icanon-storage` (MinIO), so no AWS account is needed. The
backend creates the `icanon-images` bucket on its first start. Browsers load images straight
from `https://icanon-storage.onrender.com` through short-lived signed links. To use AWS S3
instead, remove `STORAGE_ENDPOINT` / `STORAGE_PUBLIC_ENDPOINT` and set real AWS keys.

4. Click **Apply**. The first build takes a while: the Python image installs ML libraries.
5. When `icanon-backend` is live, repeat steps 1–4 with `Matter784/ICANO-Frontend`.
   It has no secrets to fill in.

## 3. Check the public URLs

The blueprint assumes these URLs:

- API: `https://icanon-backend.onrender.com`
- App: `https://icanon-app.onrender.com`
- Admin: `https://icanon-admin.onrender.com`
- Storage: `https://icanon-storage.onrender.com`

If a name was already taken, Render adds a random suffix (for example `icanon-backend-x7k2`).
Look at the real URLs in the dashboard. If any of them differ, update them in `render.yaml` (or
in the dashboard):

- `icanon-backend`: `FRONTEND_URL`, `ADMIN_URL`, `ALLOWED_ORIGINS`, `STORAGE_PUBLIC_ENDPOINT`
- `icanon-app`: `VITE_BACKEND_URL`, `VITE_WS_URL`
- `icanon-admin`: `VITE_API_BASE_URL`

The frontends read `VITE_*` values **at build time**. After you change them, use
**Manual Deploy → Clear build cache & deploy** on the static site.

## 4. Stripe webhook

In the Stripe dashboard, point the webhook at:

```
https://icanon-backend.onrender.com/api/subscriptions/webhook
```

Put its signing secret into `STRIPE_WEBHOOK_SECRET`.

## 5. (Optional) Load the existing data

`docker/db/backups/latest.sql` holds a dump of the `icanon` database. To load it, open
**icanon-mysql → Shell** and run this (the root password is in that service's Environment tab):

```bash
mysql -u root -p icanon < latest.sql
```

You'll need to upload or paste the file into the shell first. If you skip this step,
Hibernate (`ddl-auto: update`) creates an empty schema on first start.

## Custom domain

Add the domain under each service's **Settings → Custom Domains**, then update the URL
variables listed in step 3.

## Troubleshooting

- **Backend health check fails**: `/actuator/health` returns DOWN when MySQL, Redis or
  RabbitMQ can't be reached. Check that those three services are running and in the same region.
- **Python worker keeps restarting at boot**: it waits for queues the backend creates. Once the
  backend is healthy, the worker recovers by itself.
- **Out of memory**: raise the `plan` of the service involved (`standard` = 2 GB, `pro` = 4 GB).
