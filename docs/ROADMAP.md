# Roadmap

## Verified completed stages

### Phase 0 - Foundation

Status: **completed**

- Clean repository and ignore rules established
- Original private runtime data preserved
- Backend and frontend foundations created
- Package-level modular-monolith boundaries established
- Architecture and development documentation created
- Development tools verified

### Phase 1 - Domain Foundation

Status: **completed**

- Exact `BigDecimal`-based money representation
- Currency policy, scale and rounding rules
- Financial invariants and validation
- Characterization tests
- Flyway V1 database schema and migrations
- Household, expense, payer, allocation and settlement persistence

### Database persistence and runtime verification

Status: **completed**

- PostgreSQL 16 Compose service validated and started
- Flyway V1 migration executed successfully
- Hibernate/JPA schema validation succeeded
- Testcontainers PostgreSQL integration ran with Docker available
- Full Maven verification: **69 tests passed, 0 failed, 0 errors, 0 skipped**
- Database integration test class: **10/10 tests executed and passed**

## Current development state

### Phase 2 - Authentication and Household

Status: **partially implemented**

Implemented:

- Household creation and retrieval
- Household membership creation
- Membership roles and lifecycle status
- Duplicate membership rejection
- Historical membership preservation
- User persistence

Incomplete:

- Registration and login
- Secure password handling
- Session management
- Authentication and authorization
- Invitations
- Full household application workflows

### Phase 3 - Expense and Financial Core

Status: **partially implemented**

Implemented:

- Exact money and currency policies
- Equal, exact, percentage and share split calculations
- Multiple payer contributions
- Expense creation, detail retrieval and household history
- Payer/allocation reconciliation
- Database integrity constraints and deferred triggers
- Domain-level balance calculation
- Domain-level settlement suggestions
- Settlement validation and persistence

Incomplete:

- Expense update and soft-delete workflows
- Persistence-backed household balance calculation
- Settlement-suggestion orchestration
- Confirmed settlement effects on balances
- Duplicate/excessive settlement prevention
- Complete application workflows around the existing domain services

## Upcoming development stages

1. **Settlement design implementation**
   - Define confirmed versus pending settlement semantics
   - Apply only confirmed settlements to outstanding balances
   - Preserve expense and settlement history
   - Prevent duplicate and excessive settlements
   - Preserve household isolation

2. **Expense lifecycle completion**
   - Add update and soft-delete workflows
   - Preserve optimistic locking and database reconciliation
   - Add focused lifecycle tests

3. **Persistence-backed financial workflows**
   - Map persisted expenses into domain expenses
   - Calculate household balances from database state
   - Produce settlement suggestions from calculated balances
   - Integrate confirmed settlement effects

4. **Authentication and REST APIs**
   - Add secure password handling and sessions
   - Add authorization for household operations
   - Add thin REST controllers over stable application services

5. **Frontend product workflows**
   - Build household, expense, balance and settlement screens
   - Connect the frontend to the REST API

6. **Product expansion**
   - Recurring expenses
   - Receipts
   - Comments and history
   - Budgets
   - Dashboard and reports

7. **Production hardening**
   - Security testing
   - Accessibility
   - Observability
   - Backup and recovery
   - CI/CD
   - Deployment documentation

The roadmap intentionally does not claim that authentication, REST APIs or
frontend screens currently exist.
