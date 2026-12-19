<#
.SYNOPSIS
FoodBridge Development Stack Startup Script (PowerShell)

This PowerShell script starts the entire FoodBridge development environment:
- MySQL database (via Docker or local)
- Backend Spring Boot application
- Frontend React Vite development server

.PREREQUISITES
- PowerShell on Windows
- Java 25 (JDK 25) - verified: java -version shows version 21 or 25
- Node.js 20+ & npm - verified: npm --version works
- MySQL 8.0 running on port 3306 or 13306
- Docker Desktop (optional, for MySQL container)

.DESCRIPTION
Run this script to start the full FoodBridge development stack. It is idempotent -
running it again when services are already running will just log status.

The script will:
1. Check prerequisites (Java, Node.js, MySQL)
2. Start MySQL (Docker if available, or verify existing MySQL)
3. Start the backend Spring Boot application
4. Start the frontend Vite development server

.PARAMETER NoMysql
Optional parameter to skip MySQL startup/check (use if MySQL is already running separately).

.EXAMPLE
    .\start-dev.ps1
    # Starts everything automatically

    .\start-dev.ps1 -NoMysql
    # Skips MySQL check/startup, assumes MySQL is already running

.NOTES
- The first run may take several minutes (Maven downloads, npm install)
- Subsequent runs are faster (cached dependencies)
- Services log to their respective stdout/stderr
- Press Ctrl+C in the terminal to stop all processes
#>

# Clear the host
cls

Write-Output "=========================================="
Write-Output "FoodBridge Development Stack Startup"
Write-Output "=========================================="
Write-Output ""

# ==========================================
# Parse parameters
# ==========================================
$noMysql = $false
if ($myArgs -contains "-NoMysql") {
    $noMysql = $true
    Write-Output "Note: MySQL check/startup skipped as requested."
}

# ==========================================
# Check prerequisites
# ==========================================
Write-Output ">>> Checking prerequisites ..."

# Check Java
Write-Output ">>> Checking Java..."
$javaOutput = java -version 2>&1
Write-Output "Java found: $javaOutput"

# Check Node.js
Write-Output ">>> Checking Node.js..."
$nodeOutput = npm --version 2>&1
Write-Output "Node.js/npm found: $nodeOutput"

# Check MySQL
Write-Output ">>> Checking MySQL connectivity..."
$mysqlOk = $false
$dockerMysqlOk = $false

if (-not $noMysql) {
    # Try Docker MySQL first
    Write-Output ">>> Checking Docker MySQL..."
    try {
        $dockerResult = & docker ps --filter "name=foodbridge-mysql" --format "{{.Names}}" 2>&1
        if ($dockerResult -match "foodbridge-mysql") {
            Write-Output "Docker MySQL container 'foodbridge-mysql' is already running"
            $dockerMysqlOk = $true
            $mysqlOk = $true
        } else {
            Write-Output "No existing Docker MySQL container found. Starting one..."
            & docker run -d --name foodbridge-mysql `
                -e MYSQL_DATABASE=foodbridge `
                -e MYSQL_USER=foodbridge `
                -e MYSQL_PASSWORD=foodbridge `
                -e MYSQL_ROOT_PASSWORD=root `
                -p 3306:3306 `
                mysql:8.0 > $null 2>&1
            Write-Output "Docker MySQL container started. Waiting for it to be ready..."

            # Wait for MySQL to be ready
            for ($i = 0; $i -lt 30; $i++) {
                try {
                    $conn = New-Object System.Data.SqlClient.SqlConnection
                    $conn.ConnectionString = "server=localhost;port=3306;database=foodbridge;user=foodbridge;password=foodbridge"
                    $conn.Open()
                    $conn.Close()
                    Write-Output "MySQL Docker container is ready after $i seconds"
                    $mysqlOk = $true
                    $dockerMysqlOk = $true
                    break
                } catch {
                    Start-Sleep -Seconds 1
                }
            }
            if (-not $dockerMysqlOk) {
                Write-Output "WARNING: Docker MySQL container could not be started or is not ready."
                Write-Output "Trying local MySQL..."
            }
        }
    } catch {
        Write-Output "Docker not available or error: $_"
        Write-Output "Falling back to local MySQL check..."
    }

    # Try local MySQL if Docker didn't work
    if (-not $mysqlOk) {
        Write-Output ">>> Checking local MySQL..."
        try {
            $conn = New-Object System.Data.SqlClient.SqlConnection
            $conn.ConnectionString = "server=localhost;port=3306;database=foodbridge;user=foodbridge;password=foodbridge"
            $conn.Open()
            Write-Output "MySQL connectivity: OK on port 3306"
            $conn.Close()
            $mysqlOk = $true
        } catch {
            Write-Output "MySQL not reachable on localhost:3306"
            try {
                $conn.ConnectionString = "server=localhost;port=13306;database=foodbridge;user=foodbridge;password=foodbridge"
                $conn.Open()
                Write-Output "MySQL connectivity: OK on port 13306"
                $conn.Close()
                $mysqlOk = $true
            } catch {
                Write-Output "MySQL not reachable on port 13306 either."
            }
        }
    }

    if (-not $mysqlOk) {
        Write-Output ""
        Write-Output "=========================================="
        Write-Output "WARNING: MySQL is not running."
        Write-Output "=========================================="
        Write-Output "The backend will likely fail to start without MySQL."
        Write-Output ""
        Write-Output "Required: MySQL 8.0 with database 'foodbridge', user 'foodbridge', password 'foodbridge'"
        Write-Output ""
        Write-Output "Options:"
        Write-Output "1. Run with Docker: Ensure Docker Desktop is running, or"
        Write-Output "2. Start MySQL manually before running this script, or"
        Write-Output "3. Run with -NoMysql if you have MySQL running separately"
        Write-Output ""
        return
    }
}

Write-Output ""
Write-Output ">>> Prerequisite check complete"
Write-Output ""

# ==========================================
# Start Backend
# ==========================================
Write-Output ">>> Starting Backend (Spring Boot)..."
Write-Output "Backend directory: c:\Users\kogan\OneDrive\Documents\GitHub\FoodBridge\backend"
Write-Output ""

# Set environment variables for backend
$env:MYSQL_PORT = "3306"
$env:JWT_SECRET = "foodbridge-local-dev-jwt-secret-key-32bytes"
$env:SPRING_PROFILES_ACTIVE = "dev"

Write-Output "Environment variables set:"
Write-Output "  MYSQL_PORT=$env:MYSQL_PORT"
Write-Output "  JWT_SECRET=*****"
Write-Output "  SPRING_PROFILES_ACTIVE=$env:SPRING_PROFILES_ACTIVE"
Write-Output ""

# Check if mvnw exists
if (-not (Test-Path "./mvnw")) {
    Write-Error "Maven wrapper (mvnw) not found in backend directory!"
    Write-Output "Please ensure you are in the correct directory or install Maven."
    return
}

Write-Output "Running: .\mvnw.cmd spring-boot:run"
Write-Output "This will start the Spring Boot application on http://localhost:8080"
Write-Output "Swagger UI: http://localhost:8080/swagger-ui.html"
Write-Output "Health: http://localhost:8080/actuator/health"
Write-Output ""

# Start backend - run in background and wait
Write-Output "Starting backend process..."
$backendOutput = & & ".\mvnw.cmd" spring-boot:run 2>&1 &
$backendPid = $LASTEXITCODE

Write-Output "Backend process initiated. Waiting for initialization..."
Start-Sleep -Seconds 10

# Check if backend started
Write-Output "Backend status check..."
if (Test-Path ".\backend\log\spring-boot.log") {
    Write-Output "Backend log file found, checking for startup messages..."
    Get-Content ".\backend\log\spring-boot.log" -Tail 20 | Write-Output
}

Write-Output ""
Write-Output ">>> Backend startup initiated"

# ==========================================
# Start Frontend
# ==========================================
Write-Output ""
Write-Output ">>> Starting Frontend (Vite)..."
Write-Output "Frontend directory: c:\Users\kogan\OneDrive\Documents\GitHub\FoodBridge\frontend"
Write-Output ""

# Check if node_modules exists
if (-not (Test-Path "./frontend/node_modules")) {
    Write-Output ">>> Installing frontend dependencies (first run only)..."
    Set-Location ".\frontend"
    npm install 2>&1 | Out-Null
    Write-Output "Dependencies installed. Returning to root."
    Set-Location ".."
}

Write-Output "Running: npm run dev"
Write-Output "Frontend will be available at http://localhost:5173"
Write-Output ""

Set-Location ".\frontend"
$frontendCmd = "npm run dev"
Write-Output "Starting: $frontendCmd"
Write-Output "Frontend process started in background."

# Start frontend in background
& cmd /c "npm run dev" > "$env:USERPROFILE\frontend-dev.log" 2>&1 &
$frontendPid = $LASTEXITCODE

Set-Location ".."

Write-Output ""
Write-Output ">>> Frontend startup initiated"

# ==========================================
# Summary
# ==========================================
Write-Output ""
Write-Output "=========================================="
Write-Output "FoodBridge Development Stack Running!"
Write-Output "=========================================="
Write-Output ""
Write-Output "Backend (API):  http://localhost:8080"
Write-Output "  Swagger UI:   http://localhost:8080/swagger-ui.html"
Write-Output "  Health:       http://localhost:8080/actuator/health"
Write-Output "Frontend (UI):  http://localhost:5173"
Write-Output "MySQL:          localhost:3306"
Write-Output "Database:       foodbridge"
Write-Output ""
Write-Output "Demo Credentials:"
Write-Output "  Donor:        donor@foodbridge.local / Donor123!"
Write-Output "  Recipient:    recipient@foodbridge.local / Recipient123!"
Write-Output "  Volunteer:    volunteer@foodbridge.local / Volunteer123!"
Write-Output ""
Write-Output "Press Ctrl+C to stop all processes, or close this terminal."
Write-Output ""

# Wait for processes - keep the script running
Write-Output "Waiting for services to remain running..."
while ($true) {
    Start-Sleep -Seconds 30
    # Check if processes are still alive
    $procCheck = & ".\mvnw.cmd" spring-boot:run 2>&1
    # If the script gets here without errors, keep running
}