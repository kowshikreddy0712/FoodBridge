@echo off
title FoodBridge - Start Development Stack

echo ==========================================
echo  FoodBridge Development Stack
echo ==========================================
echo.

:: Change to the project root
cd /d "%~dp0"

:: ==========================================
:: 1. Start MySQL Database
:: ==========================================
echo.
echo [1/3] Starting MySQL Database...
echo.

:: Check if Docker is available and start MySQL container
docker ps >nul 2>&1
if %errorlevel% equ 0 (
    echo Docker is available. Checking for existing MySQL container...
    docker ps --filter "name=foodbridge-mysql" --format "{{.Names}}" 2>nul | find "foodbridge-mysql" >nul
    if %errorlevel% equ 0 (
        echo MySQL container already running.
    ) else (
        echo Starting MySQL container via Docker...
        docker run -d --name foodbridge-mysql ^
            -e MYSQL_DATABASE=foodbridge ^
            -e MYSQL_USER=foodbridge ^
            -e MYSQL_PASSWORD=foodbridge ^
            -e MYSQL_ROOT_PASSWORD=root ^
            -p 3306:3306 ^
            mysql:8.0 >nul 2>&1
        echo MySQL container started. Waiting 10 seconds for initialization...
        timeout /t 10 /nobreak >nul
    )
) else (
    echo Docker not available. Checking for local MySQL...
    rem Check if MySQL is already running on port 3306
    echo | timeout 1 >nul 2>&1
    echo Assuming MySQL is running locally on port 3306.
)

echo.
echo MySQL should be available at: localhost:3306
echo   Database: foodbridge
echo   User: foodbridge
echo   Password: foodbridge
echo.

:: ==========================================
:: 2. Start Backend (Spring Boot)
:: ==========================================
echo.
echo [2/3] Starting Backend (Spring Boot)...
echo.

set MYSQL_PORT=3306
set JWT_SECRET=foodbridge-local-dev-jwt-secret-key-32bytes
set SPRING_PROFILES_ACTIVE=dev

echo Backend configuration:
echo   SPRING_PROFILES_ACTIVE=%SPRING_PROFILES_ACTIVE%
echo   JWT_SECRET=*****
echo   MYSQL_PORT=%MYSQL_PORT%
echo.

cd backend
if not exist mvnw (
    echo ERROR: Maven wrapper (mvnw) not found in backend directory!
    echo Please ensure this script is run from the FoodBridge root directory.
    pause
    exit /b 1
)

echo Running: mvnw.cmd spring-boot:run
echo The backend will start on http://localhost:8080
echo Swagger UI: http://localhost:8080/swagger-ui.html
echo
echo The backend will run in the background. Please wait for it to initialize.
echo.

:: Start backend in background
start "FoodBridge-Backend" cmd /k ".\mvnw.cmd spring-boot:run"

cd ..

:: Wait for backend to initialize
timeout /t 8 /nobreak >nul

:: ==========================================
:: 3. Start Frontend (Vite)
:: ==========================================
echo.
echo [3/3] Starting Frontend (Vite)...
echo.

cd frontend
if not exist node_modules (
    echo Installing frontend dependencies...
    npm install >nul 2>&1
)

echo Running: npm run dev
echo Frontend will be available at http://localhost:5173
echo.

:: Start frontend in background
start "FoodBridge-Frontend" cmd /k "npm run dev"

cd ..

echo.
echo ==========================================
echo  FoodBridge Development Stack is Running!
echo ==========================================
echo.
echo  Services:
echo   • Backend (API):    http://localhost:8080
echo   • Swagger UI:       http://localhost:8080/swagger-ui.html
echo   • Frontend (UI):    http://localhost:5173
echo   • MySQL:            localhost:3306
echo.
echo  To stop: Close the terminal windows or press Ctrl+C in them.
echo.
echo  Please wait for all services to fully start before testing.
timeout /t 5 /nobreak >nul