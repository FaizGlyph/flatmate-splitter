# Development

## Prerequisites

- Java 17 or later
- Maven 3.9+
- Node.js 20+ and npm
- Docker and Docker Compose, optional for containerized development

## Environment

Copy `.env.example` to `.env` and provide local values.

The backend reads database configuration through environment variables:

- `DATABASE_URL`
- `DATABASE_USERNAME`
- `DATABASE_PASSWORD`
- `SERVER_PORT`

No real credentials are stored in the repository.

## Backend

From the repository root:

```bash
cd backend
../mvnw -f pom.xml clean verify
../mvnw -f pom.xml spring-boot:run
```

The backend defaults to port `8080`.

## Frontend

From the repository root:

```bash
cd frontend
npm install
npm run dev
```

The Vite development server proxies `/api` requests to the backend.

## Docker Compose

```bash
docker compose up --build
```

Docker Compose requires the environment variables described in `.env.example`.

## Validation

The following commands are intended for later use:

```bash
cd backend
../mvnw -f pom.xml clean verify

cd ../frontend
npm run typecheck
npm run build
```

Do not claim these commands passed unless they were executed successfully in the current environment.
