@echo off
REM GETMYTIX - start all backend services, each in its own window.
REM Run this from the project root:  run-all.bat
REM First time only: builds everything once so services can start.
cd /d %~dp0backend
echo Building all services (first run takes a few minutes)...
call mvnw.cmd install -DskipTests
if errorlevel 1 (
  echo Build failed. Fix the error above and run again.
  pause
  exit /b 1
)
echo Starting services...
start "GETMYTIX user-service 8081" cmd /k mvnw.cmd -pl user-service spring-boot:run
start "GETMYTIX catalog-service 8082" cmd /k mvnw.cmd -pl catalog-service spring-boot:run
start "GETMYTIX booking-service 8083" cmd /k mvnw.cmd -pl booking-service spring-boot:run
start "GETMYTIX payment-service 8084" cmd /k mvnw.cmd -pl payment-service spring-boot:run
start "GETMYTIX notification-service 8085" cmd /k mvnw.cmd -pl notification-service spring-boot:run
start "GETMYTIX api-gateway 8080" cmd /k mvnw.cmd -pl api-gateway spring-boot:run
echo.
echo All 6 services starting in separate windows.
echo Wait for "Started ...Application" in each, then open:
echo   Frontend : http://localhost:5173  (run npm run dev in frontend folder)
echo   Swagger  : http://localhost:8082/swagger-ui.html
echo To stop everything, close the service windows.
pause
