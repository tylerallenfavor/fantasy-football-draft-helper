# Deploying to a Proxmox host

The whole stack (Postgres + backend + frontend) runs via `docker compose`, so any container/VM
with Docker installed can host it. This doc covers the LXC path, which is the lightest-weight
option for a personal tool like this.

## 1. Create the LXC

On the Proxmox host, create an **unprivileged** Debian 12 LXC (2 vCPU / 2GB RAM / 8GB disk is
plenty). Then enable the two features Docker needs to run inside an unprivileged container:

```bash
# on the Proxmox host, replace 105 with your container ID
pct set 105 --features nesting=1,keyctl=1
pct reboot 105
```

(If you'd rather not touch LXC features at all, a small VM runs Docker natively with no extra
config — trade a bit more RAM/disk for one less step.)

## 2. Install Docker inside the container

```bash
# inside the LXC
curl -fsSL https://get.docker.com | sh
```

## 3. Get the code and configure it

```bash
git clone <your-repo-url> fantasy-football-draft-helper
cd fantasy-football-draft-helper
cp .env.example .env
# edit .env — at minimum set a real POSTGRES_PASSWORD
```

## 4. Build and start

```bash
docker compose up -d --build
```

This builds the backend jar and frontend bundle from source (no local JDK/Node needed — it all
happens inside the build containers), then starts three services:

- `db` — Postgres, with a named volume so data survives restarts
- `backend` — Spring Boot API + WebSocket, exposed on `:8080`
- `frontend` — nginx serving the built React app on `:80`, reverse-proxying `/api` and `/ws`
  to the backend so the browser only ever talks to one origin

Check status and logs:

```bash
docker compose ps
docker compose logs -f backend
```

## 5. Use it

From any device on your LAN: `http://<container-ip>/`. Find the IP with `pct exec 105 -- ip a`
or from the Proxmox UI's container summary.

## Updating

```bash
git pull
docker compose up -d --build
```

## Notes

- `docker-compose.yml` reads `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` /
  `CORS_ALLOWED_ORIGINS` from `.env` — see `.env.example` for defaults.
- The frontend is built with `VITE_API_BASE_URL=""` so it calls the API via relative paths
  through the nginx proxy — same-origin, so CORS isn't in the request path for normal use.
  `CORS_ALLOWED_ORIGINS` only matters if you call the backend directly from a different origin.
- If you want it reachable outside your LAN, put it behind a reverse proxy you already trust
  (e.g. Caddy/Traefik/nginx on the Proxmox host or another box) rather than exposing `:80`/`:8080`
  directly to the internet — this app has no authentication.
