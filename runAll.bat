@echo off
setlocal enabledelayedexpansion

set ROOT_DIR=%~dp0
set DOCKER_COMPOSE_FILE=%ROOT_DIR%docker-compose.yml

echo ============================================
echo Microservices Startup Script
echo ============================================
echo.

REM Check if Docker is running
docker info >nul 2>&1
if errorlevel 1 (
    echo ERROR: Docker is not running!
    echo Please start Docker Desktop and try again.
    pause
    exit /b 1
)

echo ✔ Docker is running
echo.

REM Check if docker-compose file exists
if not exist "%DOCKER_COMPOSE_FILE%" (
    echo ERROR: docker-compose.yml not found at %DOCKER_COMPOSE_FILE%
    echo Please ensure the file exists in the project root.
    pause
    exit /b 1
)

echo ✔ docker-compose.yml found
echo.

echo ============================================
echo Checking for First-Time Setup...
echo ============================================
echo.

REM Check if postgres volume exists (indicates previous run)
docker volume ls -q | findstr "project-manager_postgres-data" >nul 2>&1
if errorlevel 1 (
    echo First-time setup detected. Databases will be initialized.
    echo.
) else (
    REM Check if databases exist in the volume
    docker-compose -f "%DOCKER_COMPOSE_FILE%" up -d postgres >nul 2>&1
    timeout /t 5 >nul
    docker exec postgres psql -U postgres_admin -d postgres -c "\l" 2>nul | findstr "user_db" >nul 2>&1
    if errorlevel 1 (
        echo WARNING: Database volume exists but databases are missing!
        echo Removing corrupted volume and reinitializing...
        docker-compose -f "%DOCKER_COMPOSE_FILE%" down -v >nul 2>&1
        echo Volume removed. Fresh initialization will occur.
        echo.
    ) else (
        docker-compose -f "%DOCKER_COMPOSE_FILE%" down >nul 2>&1
        echo ✔ Existing databases found and verified.
        echo.
    )
)

echo ============================================
echo Checking Docker Images...
echo ============================================
echo.

REM Check if postgres image exists locally
docker images postgres:15-alpine -q | findstr . >nul
if errorlevel 1 (
    echo postgres:15-alpine image not found locally
    echo Pulling image from Docker Hub...
    echo This may take a few minutes on first run...
    echo.
    docker pull postgres:15-alpine
    if errorlevel 1 (
        echo ERROR: Failed to pull postgres:15-alpine image
        echo Please check your internet connection
        pause
        exit /b 1
    )
    echo.
    echo ✔ Image pulled successfully
) else (
    echo ✔ postgres:15-alpine image already exists locally
)

echo.
echo ============================================
echo Starting Database Containers...
echo ============================================
echo.

REM Start docker compose services
docker-compose -f "%DOCKER_COMPOSE_FILE%" up -d

if errorlevel 1 (
    echo ERROR: Failed to start database containers
    echo Please check docker-compose logs for details
    pause
    exit /b 1
)

echo.
echo ✔ Containers started
echo.
echo Waiting for databases to be healthy...
echo This process checks health status every 2 seconds
echo.

REM Wait for all databases to be healthy
set MAX_WAIT=120
set ELAPSED=0
set ALL_HEALTHY=0

:CHECK_HEALTH
if %ELAPSED% GEQ %MAX_WAIT% (
    echo.
    echo ERROR: Databases did not become healthy within %MAX_WAIT% seconds
    echo.
    echo Checking container status...
    docker-compose -f "%DOCKER_COMPOSE_FILE%" ps
    echo.
    echo Recent logs:
    docker-compose -f "%DOCKER_COMPOSE_FILE%" logs --tail=20
    echo.
    echo Please check the logs above for errors
    pause
    exit /b 1
)

REM Check health status of all containers
set ALL_HEALTHY=1
for %%c in (postgres) do (
    docker inspect --format="{{.State.Health.Status}}" %%c >nul 2>&1
    if errorlevel 1 (
        echo [%ELAPSED%s] Container %%c not found or not running
        set ALL_HEALTHY=0
        timeout /t 2 >nul
        set /a ELAPSED+=2
        goto CHECK_HEALTH
    )

    for /f "delims=" %%i in ('docker inspect --format="{{.State.Health.Status}}" %%c') do set STATUS=%%i

    if not "!STATUS!"=="healthy" (
        if "!STATUS!"=="starting" (
            echo [%ELAPSED%s] %%c is starting...
        ) else (
            echo [%ELAPSED%s] WARNING: %%c status is !STATUS!
        )
        set ALL_HEALTHY=0
    )
)

if !ALL_HEALTHY!==0 (
    timeout /t 2 >nul
    set /a ELAPSED+=2
    goto CHECK_HEALTH
)

echo.
echo ============================================
echo ✔ All databases are healthy!
echo ============================================
echo.

echo Waiting for database initialization scripts to complete...
echo This ensures all databases (user_db, project_db, task_db, notification_db) are created...
timeout /t 10 >nul
echo ✔ Database initialization complete
echo.

echo ============================================
echo Starting Microservices...
echo ============================================
echo.

echo [1/6] Starting Service Discovery...
start "Service Discovery" cmd /k "cd /d %ROOT_DIR% && gradlew :service-discovery:bootRun --args='--spring.profiles.active=dev'"

echo Waiting 5 seconds for Service Discovery to initialize...
timeout /t 5 >nul

echo [2/6] Starting User Service...
start "User Service" cmd /k "cd /d %ROOT_DIR% && gradlew :user-service:bootRun --args='--spring.profiles.active=dev'"

timeout /t 2 >nul

echo [3/6] Starting Project Service...
start "Project Service" cmd /k "cd /d %ROOT_DIR% && gradlew :project-service:bootRun --args='--spring.profiles.active=dev'"

timeout /t 2 >nul

echo [4/6] Starting Task Service...
start "Task Service" cmd /k "cd /d %ROOT_DIR% && gradlew :task-service:bootRun --args='--spring.profiles.active=dev'"

timeout /t 2 >nul

echo [5/6] Starting Notification Service...
start "Notification Service" cmd /k "cd /d %ROOT_DIR% && gradlew :notification-service:bootRun --args='--spring.profiles.active=dev'"
timeout /t 2 >nul

echo [6/6] Starting API Gateway...
start "API Gateway" cmd /k "cd /d %ROOT_DIR% && gradlew :api-gateway:bootRun --args='--spring.profiles.active=dev'"

echo.
echo ============================================
echo ✔ All services started successfully!
echo ============================================
echo.
echo Database Container (Docker):
echo   - postgres (localhost:5433)
echo     Databases: user_db, project_db, task_db, notification_db
echo.
echo Microservices (Gradle):
echo   - Service Discovery
echo   - User Service
echo   - Project Service
echo   - Task Service
echo   - Notification Service
echo   - API Gateway
echo.
echo Useful commands:
echo   - View logs:    docker-compose -f "%DOCKER_COMPOSE_FILE%" logs -f
echo   - Stop DBs:     docker-compose -f "%DOCKER_COMPOSE_FILE%" down
echo   - Restart DBs:  docker-compose -f "%DOCKER_COMPOSE_FILE%" restart
echo.
echo Press any key to exit this window...
pause >nul
