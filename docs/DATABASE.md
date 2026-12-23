# Database Architecture

## Overview

PostgreSQL persistence and runtime verification are complete.

The database is the source of truth for:

- Users
- Households
- Household memberships
- Expenses
- Expense payer contributions
- Expense allocations
- Settlements

Flyway owns schema creation and evolution. Hibernate uses `ddl-auto=validate`.

## Verified runtime state

The current PostgreSQL runtime verification has succeeded:

- PostgreSQL 16 Compose service started and became healthy
- Flyway V1 migration applied successfully
- JPA schema validation succeeded
- Testcontainers PostgreSQL integration ran with Docker available
- Full Maven verification: **69 tests passed, 0 failed, 0 errors, 0 skipped**
- Database integration test class: **10/10 tests executed and passed**

The database integration test class uses `disabledWithoutDocker=true`. If Docker
is unavailable, the class is skipped; the verified current environment has
Docker available and executed all database tests.

## Entity relationships

```mermaid
erDiagram
    APP_USER ||--o{ HOUSEHOLD_MEMBERSHIP : "has memberships"
    HOUSEHOLD ||--o{ HOUSEHOLD_MEMBERSHIP : "contains"
    HOUSEHOLD ||--o{ EXPENSE : "contains"
    HOUSEHOLD_MEMBERSHIP ||--o{ EXPENSE : "creates"
    EXPENSE ||--o{ EXPENSE_PAYER : "has"
    HOUSEHOLD_MEMBERSHIP ||--o{ EXPENSE_PAYER : "pays"
    EXPENSE ||--o{ EXPENSE_ALLOCATION : "has"
    HOUSEHOLD_MEMBERSHIP ||--o{ EXPENSE_ALLOCATION : "receives"
    HOUSEHOLD ||--o{ SETTLEMENT : "contains"
    HOUSEHOLD_MEMBERSHIP ||--o{ SETTLEMENT : "pays"
    HOUSEHOLD_MEMBERSHIP ||--o{ SETTLEMENT : "receives"
```

## Tables and integrity

### App user

The user table contains identity fields and an optional password hash
placeholder. Authentication is not implemented.

### Household and membership

A household has a name, description, default currency and timezone.

A membership links one user to one household and stores role, status and
lifecycle timestamps. The unique constraint `(household_id, user_id)` prevents
duplicate membership. Memberships are not physically deleted.

### Expense

An expense belongs to one household and has:

- A creator membership
- Exact `NUMERIC(19,2)` amount
- Currency
- Category
- Expense date
- Status
- Optimistic-lock version

### Expense payer and allocation

Payers and allocations reference an expense and household membership.

The unique constraints prevent duplicate payer/allocation entries for the same
expense and membership. Positive payer amounts and nonnegative allocation
amounts are enforced.

### Settlement

A settlement belongs to a household and references payer and recipient
memberships. The database requires different memberships.

The current service records a settlement as `RECORDED`. It does not alter
balances.

## Flyway migration

The initial schema is:

```text
db/migration/V1__initial_schema.sql
```

It creates:

- Tables and primary keys
- Foreign keys
- Unique constraints
- Check constraints
- Indexes
- Deferred expense reconciliation triggers
- Household-reference triggers

Flyway is the source of truth. Hibernate is configured with
`ddl-auto=validate`.

## Financial integrity

Database constraints enforce:

- Positive expense and payer amounts
- Nonnegative allocation amounts
- Uppercase three-letter currency codes
- Restricted membership roles/statuses
- Restricted expense categories
- Positive settlement amounts
- Distinct settlement payer/recipient
- Duplicate membership/payer/allocation rejection

Deferred constraint triggers validate that payer and allocation sums equal the
expense amount. Cross-household triggers verify that expense and settlement
memberships belong to the referenced household.

The application persistence services also validate household existence,
membership status and household, exact reconciliation, currency policy,
duplicate references and unknown references.

## Transaction handling

Expense creation is transactional:

1. Validate household and memberships.
2. Resolve currency policy.
3. Convert domain money values.
4. Build and validate the domain expense.
5. Save expense.
6. Save payer records.
7. Save allocation records.
8. Flush so database constraints execute.

If any operation fails, the transaction rolls back.

## Optimistic locking

The expense table has a Hibernate `@Version` column. Concurrent expense updates
will fail optimistically rather than silently overwrite changes.

No expense update service or API exists yet.

## Repository strategy

Repositories provide:

- User lookup by email
- Household lookup
- Membership lookup and active membership query
- Expense detail graph loading
- Paginated household expense history
- Payer and allocation queries
- Paginated household settlement history

Expense detail queries use entity graphs. Payer/allocation queries fetch
membership references.

## Settlement design proposal

The intended behavior is:

- Expense creation establishes obligations.
- Settlement suggestions are informational and do not alter balances.
- Confirmed settlements reduce outstanding balances.
- Original expenses and settlement history remain preserved.
- Partial settlements are supported.
- Duplicate or excessive settlement recording is rejected.
- Household isolation is enforced.

The smallest safe future design is:

1. Define `CONFIRMED` as the balance-affecting status.
2. Keep `RECORDED` as pending and non-impacting.
3. Treat `DISPUTED` and `CANCELLED` as non-impacting status transitions.
4. Extend the balance calculation to consume confirmed settlements.
5. Validate a settlement amount against the current outstanding payer-to-
   recipient balance in a transaction that locks the household row.
6. Add an idempotency key to the settlement command and future database schema,
   with a unique constraint scoped to the household.

This design keeps expenses and settlement rows append/history-preserving.
Status transitions, rather than deletion, should represent reversal or dispute.

No settlement logic or schema change is implemented by this documentation
update.

## Currency consistency recommendation

The current domain supports currencies with 0–4 fractional digits, but all
monetary database columns use `NUMERIC(19,2)`.

The smallest safe database change is a future migration from
`NUMERIC(19,2)` to `NUMERIC(19,4)` for:

- Expense amount
- Expense payer amount
- Expense allocation amount
- Settlement amount

This fixed four-decimal storage supports the domain's full 0–4 scale range,
while preserving INR's two-decimal correctness. JPA entity precision/scale
mapping must be changed with the migration.

Application reads must normalize database values to the currency-specific
policy scale before constructing `Money`. The current `Money.of` rejects
values whose scale exceeds the policy scale, so a future mapping layer must
remove only insignificant trailing zeros or update the money constructor
deliberately.

The database alone cannot enforce a different scale for each currency.
Application policy validation remains required. A future schema with
`NUMERIC(19,4)` should be treated as a storage precision choice, not as a
replacement for currency-policy validation.

No migration or financial business-logic change is implemented by this
documentation update.

## Local database setup

Docker Compose provides PostgreSQL:

```bash
docker compose up -d database
```

Copy `.env.example` to `.env` and replace example values. The application uses:

- `DATABASE_URL`
- `DATABASE_USERNAME`
- `DATABASE_PASSWORD`

No real credential is stored in source control.

## Test database setup

Database integration tests use Testcontainers and PostgreSQL 16 Alpine.

The tests are configured with `disabledWithoutDocker=true`. The current
verified environment has Docker available, and all 10 database integration
tests executed and passed.

No real user database is contacted.

## Current limitations

- Authentication and authorization are not implemented.
- REST APIs are not implemented.
- Expense update/delete workflows are not implemented.
- Persistence-backed balances and settlement-suggestion orchestration are not
  implemented.
- Confirmed settlements do not yet affect balances.
- The database uses `NUMERIC(19,2)` while domain currency policies support up to
  four fractional digits.
- Receipt, revision and audit tables are not implemented.
- No production database is connected.
