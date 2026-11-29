# SecureTasks: a DevSecOps lab

A small task-manager REST API (Spring Boot 4, Java 21) protected by a full DevSecOps pipeline and monitored with Prometheus and Grafana.

## The application

| Endpoint | Auth | Purpose |
|---|---|---|
| `POST /api/auth/register` | public | create an account |
| `POST /api/auth/login` | public | returns a JWT |
| `GET/POST /api/tasks` | JWT | list (`?q=` search) / create your tasks |
| `GET/PUT/DELETE /api/tasks/{id}` | JWT | read / update / delete one of your tasks |
| `/actuator/health`, `/actuator/prometheus` | public (lab) | health and metrics |

Security built in: BCrypt password hashing, signed JWTs (HS256), stateless sessions, bean validation on every input,
ownership checks on every task query (no IDOR), parameterized queries (no SQL injection), restricted actuator
endpoints, a CSP header, non-root container.

## Pipeline (`.github/workflows/ci.yml`)

| Stage | Tool | Detects |
|---|---|---|
| Secrets | Gitleaks | API keys / tokens committed to git |
| Dockerfile | Hadolint | insecure Dockerfile practices |
| Dependencies | Trivy `fs` | vulnerable libraries in `pom.xml` |
| Build + tests | Maven + JaCoCo | broken code, coverage |
| SAST | SonarCloud | bugs, vulnerabilities, hotspots, code smells |
| Image | Trivy image | CVEs in OS and Java layers (blocks the push) |
| DAST | OWASP ZAP baseline | issues in the running app |
| Reports | GitHub Security tab, DefectDojo | one place for all findings |

## Run locally

```powershell
$env:JWT_SECRET = "replace-with-a-random-string-of-32-or-more-characters"
mvn spring-boot:run
```

```powershell
$body = @{ username = "alice"; password = "S3cure-pass!" } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/register -ContentType application/json -Body $body
$token = (Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType application/json -Body $body).token
$h = @{ Authorization = "Bearer $token" }
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/tasks -Headers $h -ContentType application/json `
  -Body (@{ title = "Learn DevSecOps"; description = "Gitleaks, Trivy, Sonar" } | ConvertTo-Json)
Invoke-RestMethod -Uri http://localhost:8080/api/tasks -Headers $h
```

## Monitoring

```powershell
cd monitoring
copy .env.example .env     # then edit the password
docker compose up -d
```
Grafana: http://localhost:3001 (import dashboard 11378). Custom metrics: `login_failed_total`, `login_success_total`, `tasks_created_total`.
