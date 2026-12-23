# Architecture

## Current implementation state

Phase 0 and Phase 1 are complete, and PostgreSQL persistence/runtime
verification is complete.

The backend is a Spring Boot modular monolith with package-level module
boundaries. The current source contains:

- Exact money and financial domain rules
- Expense splitting and reconciliation
- Household and membership persistence
- Expense persistence and history queries
- Settlement persistence
- Domain-level balance calculation
- Domain-level settlement suggestions

The following target capabilities are not implemented:

- Authentication and authorization
- REST controllers
- Frontend product screens
- Persistence-backed balance workflows
- Complete expense update/delete workflows
- Settlement effects on balances

## Target architecture

```text
React / TypeScript frontend
            |
            v
Spring Boot REST application
            |
            +-- identity
            +-- household
            +-- expense
            +-- financial
            +-- recurring
            +-- dashboard
            +-- notification
            +-- audit
            +-- shared
            |
            v
PostgreSQL
```

The backend remains one deployable application. Modules are package-level
boundaries, not independently deployed services.

## Backend module boundaries

| Module | Responsibility | Current state |
|---|---|---|
| `identity` | Users, credentials, sessions and profile | User persistence exists; authentication does not |
| `household` | Household membership, invitations and roles | Household/membership persistence exists; invitations do not |
| `expense` | Expense records, categories, splits and history | Create/read/history exists; update/delete workflows do not |
| `financial` | Money rules, balances, settlements and reconciliation | Domain rules and persistence exist; workflow integration is incomplete |
| `recurring` | Recurring expense schedules and generation | Not implemented |
| `dashboard` | Household summary and reporting queries | Not implemented |
| `notification` | Notification delivery and preferences | Not implemented |
| `audit` | Append-only change history | Not implemented |
| `shared` | Cross-module primitives and infrastructure | Limited shared package structure |

Architecture tests will enforce module boundaries in a later stage.

## Technology choices

- Java 17 remains the backend target.
- Spring Boot provides persistence, validation and operational foundations.
- PostgreSQL provides relational integrity and transaction support.
- Flyway owns schema creation and evolution.
- Hibernate uses `ddl-auto=validate`.
- React and TypeScript provide the intended frontend, but no product screens
  currently exist.
- Docker Compose provides PostgreSQL and application deployment paths.

## Data and money

Financial calculations use exact `BigDecimal`-based money. The current domain
defines:

- Currency policies
- Currency scale
- Rounding behavior
- Allocation reconciliation
- Payer reconciliation
- Known-member validation

The current database monetary columns are `NUMERIC(19,2)`, while the domain
currency policy supports up to four fractional digits. This mismatch is
documented in [DATABASE.md](DATABASE.md). A future migration and mapping
change are required before claiming multi-scale currency support.

## Settlement design

The intended settlement behavior is:

- Expense creation establishes obligations.
- Settlement suggestions are informational and do not modify balances.
- A confirmed settlement reduces the outstanding balance.
- Original expenses and settlement history remain preserved.
- Repeated suggestions exclude already-settled amounts.
- Partial settlements are supported.
- Duplicate or excessive settlement recording is rejected.
- Household isolation is enforced.

The current schema stores settlement history and status, but the existing
service records a settlement as `RECORDED` and does not apply it to balances.
The smallest safe future design is to:

1. Treat `CONFIRMED` as the applied settlement status.
2. Keep `RECORDED` as pending and non-impacting.
3. Keep `DISPUTED` and `CANCELLED` as non-impacting status transitions.
4. Extend balance calculation to consume confirmed settlements.
5. Validate the proposed amount against the current outstanding payer-to-
   recipient balance inside a household-locking transaction.
6. Add an idempotency key to the settlement command and a future database
   unique constraint so retries cannot create duplicate settlements.

No settlement logic or schema change is implemented by this documentation
update.

## Security

The future application will use Spring Security, server-side sessions, CSRF
protection, authorization checks, input validation and secure file handling.

Authentication and authorization are intentionally not implemented. The
current `app_user.password_hash` column is a placeholder and must not be
treated as a working authentication system.

## Migration

The old serialized `.dat` files remain preserved in the local `data/`
directory and ignored by Git. No migration of those files is implemented.

The old source and configuration were inspected and backed up outside the
project before the new architecture was established.
