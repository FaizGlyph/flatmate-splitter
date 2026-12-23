# Flatmate

Flatmate is a flatmate expense-splitting and household financial-management
application. The repository contains a Java/Spring Boot modular-monolith
backend, a React/TypeScript frontend scaffold, PostgreSQL persistence, and
project documentation.

The product vision is to help household members record shared expenses,
calculate balances, propose settlements, and preserve the history of
financial activity.

## Current verified state

- **Phase 0 - Foundation:** completed
- **Phase 1 - Domain Foundation:** completed
- **Database persistence and runtime verification:** completed
- **PostgreSQL verification:** 69 tests passed, 0 failed, 0 errors, 0 skipped
- **Database integration tests:** all 10 tests executed and passed
- **Flyway V1 migration:** succeeded against PostgreSQL 16
- **JPA schema validation:** succeeded with `ddl-auto=validate`

The backend currently implements exact money rules, financial invariants,
equal/exact/percentage/share splitting, household and membership persistence,
expense creation/read/history, settlement persistence, and domain-level
balance/settlement calculations.

The following are not implemented as application workflows:

- Expense update and soft-delete workflows
- Persistence-backed household balance calculation
- Settlement-suggestion orchestration
- Applying confirmed settlements to balances
- Authentication and authorization
- REST APIs
- Frontend product screens

The frontend directory is a scaffold only; it does not currently provide
Flatmate product screens.

## Repository layout

```text
.
├── backend/                 Spring Boot modular monolith
├── frontend/                React and TypeScript scaffold
├── docs/                    Architecture, database and roadmap documents
├── data/                    Local private runtime data; intentionally ignored
├── docker-compose.yml       Local PostgreSQL and application services
├── .env.example             Non-secret local configuration template
└── .gitignore               Generated files, secrets and private data exclusions
```

## Technology

- Java 17
- Maven
- Spring Boot 3.x
- Spring Data JPA
- Bean Validation
- PostgreSQL 16
- Flyway
- Spring Boot Actuator
- Testcontainers
- React and TypeScript
- Vite

The backend dependencies include Spring Web and Spring Security, but no REST
controllers or authentication/authorization configuration currently exist.

## Prerequisites

- Java 17 or a supported LTS release
- Maven 3.9+
- Node.js 20+ and npm
- Docker and Docker Compose

See [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) for setup commands.

## Local database verification

The project has a verified PostgreSQL runtime:

```powershell
docker compose up -d database
.\mvnw.cmd -f backend/pom.xml verify
```

The Maven verification currently executes 69 tests. Database integration tests
use Testcontainers and PostgreSQL 16 Alpine. When Docker is unavailable,
`disabledWithoutDocker=true` allows the integration test class to be skipped,
but the verified current environment has Docker available and executed all
10 database integration tests.

## Documentation

- [Roadmap](docs/ROADMAP.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Database architecture](docs/DATABASE.md)
- [Development](docs/DEVELOPMENT.md)

## Private data and secrets

The original `data/` directory is preserved and intentionally ignored by Git.
No private application data or credentials should be committed.
