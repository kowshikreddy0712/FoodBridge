# Start the FoodBridge Development Stack

From the repository root, start the database, backend, and frontend together:

```powershell
npm run dev
```

Prerequisites: Node.js/npm, JDK 25, and either Docker Desktop or locally installed MySQL Server. MySQL runs on port 13306 by default to avoid conflicts with a local MySQL service. If Docker is unavailable, the launcher creates a separate loopback-only MySQL instance and stores its data under `%LOCALAPPDATA%\FoodBridge\mysql-data`. The command can also be run from the `frontend` directory.

Install frontend dependencies once if needed:

```powershell
npm install --prefix frontend
```

To use an existing local MySQL instead of Docker or the private instance, set `SKIP_DB_CONTAINER=true` and configure `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_USER`, and `MYSQL_PASSWORD` in the same PowerShell session before running the command.

Development defaults:
- `MYSQL_DATABASE=foodbridge`
- `MYSQL_USER=foodbridge`, `MYSQL_PASSWORD=foodbridge`
- `JWT_SECRET=foodbridge-local-dev-jwt-secret-key-32bytes`
- `SPRING_PROFILES_ACTIVE=dev`

Open the frontend at http://localhost:5173. The backend API is at http://localhost:8080, with Swagger UI at http://localhost:8080/swagger-ui.html.

Press Ctrl+C to stop the backend and frontend. The database data is retained for the next run.

## Demo Credentials (dev profile)

| Role | Email | Password | Organization Status |
|---|---|---|---|
| Donor | donor@foodbridge.local | Donor123! | APPROVED |
| Recipient | recipient@foodbridge.local | Recipient123! | APPROVED |
| Volunteer | volunteer@foodbridge.local | Volunteer123! | Active |
