# How to Start the Full FoodBridge Development Stack

To start the entire FoodBridge application (frontend, backend, and database), follow these steps:

## Prerequisites

- **Java 25** (JDK 25) - already installed on this system
- **Node.js 20+ & npm** - already installed
- **MySQL 8.0** - must be running

## Option 1: Using the Startup Script (Recommended)

Run the included batch script to start everything at once:

```powershell
.\start-dev.bat
```

This script will:
1. **Start MySQL** - Checks for Docker and starts a MySQL container if available, otherwise assumes MySQL is already running locally
2. **Start the Backend** (Spring Boot) - Runs `mvnw.cmd spring-boot:run` with proper environment variables
3. **Start the Frontend** (Vite) - Runs `npm run dev` on port 5173

The script sets these environment variables automatically:
- `MYSQL_PORT=3306`
- `JWT_SECRET=foodbridge-local-dev-jwt-secret-key-32bytes`
- `SPRING_PROFILES_ACTIVE=dev`

After running the script, access the application at:
- **Frontend UI**: http://localhost:5173
- **Backend API**: http://localhost:8080
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **MySQL**: localhost:3306

## Option 2: Manual Setup

If you prefer to start services manually:

### 1. Start MySQL

Ensure MySQL 8.0 is running on port 3306 (or 13306):

```powershell
# Using Docker (if available):
docker run -d --name foodbridge-mysql \
    -e MYSQL_DATABASE=foodbridge \
    -e MYSQL_USER=foodbridge \
    -e MYSQL_PASSWORD=foodbridge \
    -e MYSQL_ROOT_PASSWORD=root \
    -p 3306:3306 \
    mysql:8.0

# Or if MySQL is already installed locally, just start the MySQL service
```

### 2. Start the Backend

```powershell
# Set environment variables
$env:MYSQL_PORT = "3306"
$env:JWT_SECRET = "foodbridge-local-dev-jwt-secret-key-32bytes"
$env:SPRING_PROFILES_ACTIVE = "dev"

# From the FoodBridge root directory
.\backend\.mvnw.cmd spring-boot:run
```

The backend will start on http://localhost:8080 with Swagger UI at http://localhost:8080/swagger-ui.html

### 3. Start the Frontend

```powershell
cd frontend
npm install          # Run once to install dependencies
npm run dev          # Start the development server
```

The frontend will be available at http://localhost:5173

## Demo Credentials (dev profile)

| Role | Email | Password | Organization Status |
|---|---|---|---|
| Donor | donor@foodbridge.local | Donor123! | APPROVED |
| Recipient | recipient@foodbridge.local | Recipient123! | APPROVED |
| Volunteer | volunteer@foodbridge.local | Volunteer123! | Active |

## Troubleshooting

- **Backend won't start**: Check that MySQL is running and accessible on port 3306
- **Frontend can't connect to API**: Ensure the backend is running and CORS is configured
- **Docker not available**: Install Docker Desktop or ensure MySQL is running locally
- **Port conflicts**: The scripts use port 3306 for MySQL and 8080/5173 for backend/frontend; adjust if needed

## Stopping the Stack

Close the terminal windows that were started by the startup script, or press Ctrl+C in each window.