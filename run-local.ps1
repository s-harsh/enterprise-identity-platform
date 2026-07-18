# Enterprise Distributed Identity Platform — Local Runner
# Usage: .\run-local.ps1 [infra|build|up|down|logs|status|push]

param([string]$Action = "help")

$ROOT = $PSScriptRoot

function Write-Header($msg) {
    Write-Host "`n==> $msg" -ForegroundColor Cyan
}

function Check-Docker {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        Write-Host "ERROR: Docker not found. Install Docker Desktop." -ForegroundColor Red
        exit 1
    }
}

switch ($Action) {

    "infra" {
        Write-Header "Starting infrastructure only (Postgres, Redis, Kafka, Kafka-UI)"
        Check-Docker
        cd $ROOT
        docker compose up -d postgres redis zookeeper kafka kafka-ui
        Write-Host "`nWaiting for services to be ready..." -ForegroundColor Yellow
        Start-Sleep -Seconds 15
        docker compose ps postgres redis kafka
        Write-Host "`nPorts:" -ForegroundColor Green
        Write-Host "  PostgreSQL : localhost:5432  (user: postgres / pass: postgres / db: identity_db)"
        Write-Host "  Redis      : localhost:6379"
        Write-Host "  Kafka      : localhost:9092"
        Write-Host "  Kafka UI   : http://localhost:8090"
    }

    "build" {
        Write-Header "Building all service Docker images (first build takes ~5-10 min)"
        Check-Docker
        cd $ROOT
        docker compose build --progress=plain
        Write-Host "`nImages built successfully." -ForegroundColor Green
    }

    "up" {
        Write-Header "Starting all services"
        Check-Docker
        cd $ROOT
        docker compose up -d
        Write-Host "`nWaiting 30s for services to start..." -ForegroundColor Yellow
        Start-Sleep -Seconds 30
        docker compose ps
        Write-Host "`nEndpoints:" -ForegroundColor Green
        Write-Host "  API Gateway  : http://localhost:8080"
        Write-Host "  Auth Service : http://localhost:8081/swagger-ui.html"
        Write-Host "  User Service : http://localhost:8082/swagger-ui.html"
        Write-Host "  Policy Svc   : http://localhost:8083/swagger-ui.html"
        Write-Host "  Audit Svc    : http://localhost:8085/swagger-ui.html"
        Write-Host "  Notif Svc    : http://localhost:8086/swagger-ui.html"
        Write-Host "  Kafka UI     : http://localhost:8090"
    }

    "down" {
        Write-Header "Stopping all services"
        cd $ROOT
        docker compose down
        Write-Host "All services stopped." -ForegroundColor Green
    }

    "down-clean" {
        Write-Header "Stopping all services AND removing volumes (fresh start)"
        cd $ROOT
        docker compose down -v
        Write-Host "All services and data removed." -ForegroundColor Yellow
    }

    "logs" {
        Write-Header "Tailing logs (Ctrl+C to stop)"
        cd $ROOT
        docker compose logs -f auth-service user-service gateway-service
    }

    "status" {
        Write-Header "Service health check"
        cd $ROOT
        docker compose ps
        Write-Host "`nHealth endpoints:" -ForegroundColor Cyan
        $services = @(
            @{name="Gateway";  url="http://localhost:8080/actuator/health"},
            @{name="Auth";     url="http://localhost:8081/actuator/health"},
            @{name="User";     url="http://localhost:8082/actuator/health"},
            @{name="Policy";   url="http://localhost:8083/actuator/health"},
            @{name="Audit";    url="http://localhost:8085/actuator/health"},
            @{name="Notif";    url="http://localhost:8086/actuator/health"}
        )
        foreach ($svc in $services) {
            try {
                $r = Invoke-WebRequest -Uri $svc.url -TimeoutSec 3 -ErrorAction Stop
                Write-Host "  [$($svc.name)] UP   - $($svc.url)" -ForegroundColor Green
            } catch {
                Write-Host "  [$($svc.name)] DOWN - $($svc.url)" -ForegroundColor Red
            }
        }
    }

    "test" {
        Write-Header "Quick smoke test via Gateway"
        Write-Host "1. Signup..."
        $body = '{"email":"test@example.com","password":"Password123!","firstName":"Test","lastName":"User"}'
        try {
            $r = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/signup" -Method POST `
                -ContentType "application/json" -Body $body
            Write-Host "   Signup OK - accessToken: $($r.accessToken.Substring(0,20))..." -ForegroundColor Green
            $token = $r.accessToken

            Write-Host "2. Login..."
            $loginBody = '{"email":"test@example.com","password":"Password123!"}'
            $r2 = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" -Method POST `
                -ContentType "application/json" -Body $loginBody
            Write-Host "   Login OK" -ForegroundColor Green

            Write-Host "`nAll smoke tests PASSED" -ForegroundColor Green
        } catch {
            Write-Host "   FAILED: $_" -ForegroundColor Red
            Write-Host "   Make sure services are running: .\run-local.ps1 status" -ForegroundColor Yellow
        }
    }

    "push" {
        Write-Header "Push to GitHub"
        cd $ROOT
        Write-Host "Enter your GitHub repo URL (e.g. https://github.com/s-harsh/enterprise-identity-platform.git):"
        $repoUrl = Read-Host
        git remote remove origin 2>$null
        git remote add origin $repoUrl
        git branch -M main
        git push -u origin main
        Write-Host "`nPushed! View at: $($repoUrl -replace '\.git$','')" -ForegroundColor Green
    }

    default {
        Write-Host @"

Enterprise Distributed Identity Platform — Local Runner

Usage: .\run-local.ps1 <action>

Actions:
  infra      Start only infrastructure (Postgres, Redis, Kafka) — fast
  build      Build all Docker images (first time: ~5-10 min)
  up         Start everything (infra + all services)
  down       Stop all containers
  down-clean Stop all containers AND wipe data (fresh start)
  logs       Tail logs for core services
  status     Check health of all services
  test       Run smoke tests (signup + login via gateway)
  push       Add GitHub remote and push

Recommended first run:
  1. .\run-local.ps1 build    # build images once
  2. .\run-local.ps1 up       # start everything
  3. .\run-local.ps1 status   # verify all green
  4. .\run-local.ps1 test     # smoke test
"@
    }
}
