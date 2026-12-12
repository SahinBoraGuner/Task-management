# Task Management API – From Code to Production

ESOF401 Individual Term Project. A small Spring Boot (Java 25) REST API for users and tasks, packaged with **Docker**, built and shipped with **GitHub Actions**, monitored with **Prometheus + Grafana**, and logged with **Grafana Loki** (bonus tool).

| Phase | Tool | Config file(s) |
|---|---|---|
| Packaging | Docker + Docker Compose | `Dockerfile`, `docker-compose.yml`, `.dockerignore` |
| Deployment (CI/CD) | GitHub Actions (+ GHCR) | `.github/workflows/ci.yml` |
| Monitoring | Prometheus + Grafana | `monitoring/prometheus/*.yml`, `monitoring/grafana/**` |
| Logging (bonus) | Grafana Loki + Grafana Alloy | `monitoring/loki/loki-config.yml`, `monitoring/alloy/config.alloy` |

## Architecture

```mermaid
flowchart LR
    dev[Developer] -- git push --> gh[GitHub repo]
    gh -- triggers --> ci[GitHub Actions<br/>build → test → package]
    ci -- docker push --> ghcr[(GHCR image registry)]

    subgraph compose[docker compose]
        app[Task Management API<br/>Spring Boot :8080]
        db[(PostgreSQL)]
        prom[Prometheus :9090]
        loki[Loki :3100]
        alloy[Grafana Alloy]
        graf[Grafana :3000]
    end

    user[User / traffic script] -- HTTP --> app
    app -- JPA --> db
    prom -- scrape /metrics every 5s --> app
    app -- JSON logs on stdout --> alloy
    alloy -- push --> loki
    graf -- PromQL --> prom
    graf -- LogQL --> loki
```

## API endpoints

| Method | Path | Description |
|---|---|---|
| POST | `/users/add` | Create a user `{"name","email","userType":"USER|ADMIN"}` |
| GET | `/users/all`, `/users/search?name=` | List / search users |
| POST | `/tasks/add` | Create a task `{"userId","title","description","dueDate","status"}` |
| GET | `/tasks/all`, `/tasks/{id}`, `/tasks/searched?title=` | List / get / search tasks |
| GET | `/health` | Health of the app and the database |
| GET | `/metrics` | Prometheus metrics |

Logs are written as one JSON object per line (Spring Boot structured logging, logstash format). Each HTTP request produces an `INFO` (2xx), `WARN` (4xx) or `ERROR` (5xx) log line.

## Run everything

Requirements: Docker Desktop (8 GB RAM is enough).

1. Create a file named `.env` in the project root (it is git-ignored, never commit it):

   ```dotenv
   STUDENT_NAME=Name Surname
   STUDENT_ID=00000000
   DB_USERNAME=postgres
   DB_PASSWORD=choose-a-password
   GRAFANA_ADMIN_USER=admin
   GRAFANA_ADMIN_PASSWORD=choose-a-password
   ```

2. Start the whole system:

   ```bash
   docker compose up -d --build
   ```

3. Generate traffic (normal requests and some errors):

   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\generate-traffic.ps1     # Windows
   ```
   ```bash
   sh scripts/generate-traffic.sh                                            # Linux / macOS
   ```

4. Open the tools:

   | Tool | URL |
   |---|---|
   | API health | http://localhost:8080/health |
   | Metrics | http://localhost:8080/metrics |
   | Prometheus (targets / alerts) | http://localhost:9090/targets, http://localhost:9090/alerts |
   | Grafana (dashboard "Task Management API") | http://localhost:3000 |
   | Alloy UI (log pipeline) | http://localhost:12345 |

5. Logs in Grafana → **Explore** → data source **Loki**:
   - All app logs: `{app="task-management"}`
   - Only errors: `{app="task-management", level="ERROR"}`
   - Search text: `{app="task-management"} |= "Student"`

6. Stop: `docker compose down` (add `-v` to also delete the database and Grafana data).

### Using an existing local PostgreSQL instead of the container

Add this line to `.env` (and use your local database's username/password there):

```dotenv
DB_URL=jdbc:postgresql://host.docker.internal:5432/taskManagement
```

## Run the app without Docker

```bash
# needs JDK 25 and a running PostgreSQL with database "taskManagement"
export DB_PASSWORD=your-password      # PowerShell: $env:DB_PASSWORD="your-password"
./mvnw spring-boot:run
```

## Tests

`./mvnw test` runs the tests (they need a PostgreSQL database, configured via `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`). In GitHub Actions a temporary PostgreSQL service container is started for them.

## CI/CD pipeline

`.github/workflows/ci.yml` runs on every push / pull request to `master`:

1. **Build** – `./mvnw compile` with JDK 25
2. **Test** – `./mvnw test` against a PostgreSQL service container; test reports are uploaded as an artifact
3. **Package** – builds the Docker image and pushes it to `ghcr.io/<owner>/<repo>` (tags `latest` and `sha-…`)

## Secrets

No passwords are stored in the repository. The app reads `DB_PASSWORD` from the environment, Docker Compose reads it from `.env`, and the pipeline uses the automatic `GITHUB_TOKEN` to push to GHCR.
