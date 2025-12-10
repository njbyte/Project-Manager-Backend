#Run this to bulk bootRun
#powershell -ExecutionPolicy Bypass -File projectRunnerScript.ps1

@echo off
set ROOT_DIR=%~dp0

echo Starting Service Discovery...
start cmd /k "cd /d %ROOT_DIR% && gradlew :service-discovery:bootRun"

timeout /t 5 >nul

echo Starting User Service...
start cmd /k "cd /d %ROOT_DIR% && gradlew :user-service:bootRun"

timeout /t 2 >nul

echo Starting Project Service...
start cmd /k "cd /d %ROOT_DIR% && gradlew :project-service:bootRun"

timeout /t 2 >nul

echo Starting Task Service...
start cmd /k "cd /d %ROOT_DIR% && gradlew :task-service:bootRun"

timeout /t 2 >nul

echo Starting API Gateway...
start cmd /k "cd /d %ROOT_DIR% && gradlew :api-gateway:bootRun"

echo.
echo ============================================
echo ✔ All services started in new CMD terminals.
echo ============================================
