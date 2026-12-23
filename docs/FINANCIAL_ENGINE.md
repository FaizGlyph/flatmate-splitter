# Financial Engine

## Scope

The financial engine is a database-independent Java domain module. It does not use controllers, repositories or frontend code.

Phase 1 implements:

- Exact money values
- Equal, exact, percentage and share-based expense splits
- Multiple payer contributions
- Household balance calculation
- Deterministic settlement suggestions
- Domain-level settlement recording

No database persistence or payment processing is implemented.

## Money Representation

Money is represented by `Money`, an immutable value object containing:

- A `CurrencyPolicy`
- A `BigDecimal` amount

The engine never uses `double` or `float` for financial values.

### Currency policy

`CurrencyPolicy` defines:

- Currency code
- Decimal scale
- Maximum supported amount
- Construction rounding mode

INR is the default policy:

- Currency: INR
- Scale: 2 decimal places
- Maximum: ₹999999999999.99
- Construction rounding: `UNNECESSARY`

The policy is configurable through `CurrencyPolicy.of(...)`, so the engine is not permanently hardcoded to INR.

### Precision rules

- Values with more decimal places than the currency scale are rejected.
- Values above the configured maximum are rejected.
- `Money` construction never silently rounds.
- Operations require the same currency policy.
- Money operations are exact and deterministic.

Example:

```text
Money.inr("10.001") -> rejected
Money.inr("10.00")  -> accepted
```

## Rounding Policy

The engine uses minor units for allocation:

- INR: one minor unit is one paisa
- A currency with scale 3 uses one thousandth of the major unit

The allocation process:

1. Convert the expense to minor units.
2. Calculate each base allocation with `RoundingMode.FLOOR`.
3. Calculate the remainder cents.
4. Distribute the remaining cents to the largest fractional remainders.
5. Break equal fractional remainder ties by input order.

This policy guarantees:

- Every allocation is a valid currency minor-unit value.
- The allocations sum exactly to the expense amount.
- The result is deterministic.

Equal splits use input order for remainder distribution. Percentage and share splits use largest remainder first, then input order.

## Expense Splitting

### Equal split

An expense is divided by member count.

Example:

```text
₹100.00 between A, B and C

A: ₹33.34
B: ₹33.33
C: ₹33.33
```

The first member receives the remainder cent because equal split uses input-order remainder distribution.

### Exact/custom split

The caller supplies exact amounts by member.

Validation:

- At least one allocation
- No duplicate member
- No negative allocation
- Known member references only
- Allocation sum exactly equals expense total

Example:

```text
₹1000.00
A: ₹600.00
B: ₹400.00
```

### Percentage split

Percentages must:

- Be between 0 and 100
- Use no more than four decimal places
- Total exactly 100
- Contain no duplicate member

The allocation remainder is distributed using largest remainder.

Example:

```text
₹100.00
A: 50%
B: 30%
C: 20%

A: ₹50.00
B: ₹30.00
C: ₹20.00
```

### Share-based split

Weights must:

- Be greater than zero
- Use no more than four decimal places
- Be at most 1000000
- Contain no duplicate member

Example:

```text
₹100.00 with weights 1:2:3

A: ₹16.67
B: ₹33.33
C: ₹50.00
```

The remainder is assigned to the largest fractional remainder.

## Multiple Payers

An expense may have multiple payer contributions.

Example:

```text
Expense: ₹1000.00
A pays ₹600.00
B pays ₹400.00

Payer contributions = ₹1000.00
```

Validation requires:

- At least one payer
- No duplicate payer
- Positive payer contributions
- Known payer references
- Payer sum exactly equal to expense total

The payer and allocation beneficiaries are independent lists.

## Balance Sign Convention

For each member:

- `paid` = total payer contributions
- `allocated` = total expense allocation
- `net = paid - allocated`
- `amountOwedTo` = positive `net`
- `amountOwed` = absolute negative `net`

Sign convention:

- Positive net: other members owe this member money.
- Negative net: this member owes other members money.
- Zero net: the member is balanced.

Example:

```text
A pays ₹100.00 and is allocated ₹40.00
net = +₹60.00
amountOwedTo = ₹60.00

B pays ₹0.00 and is allocated ₹40.00
net = -₹40.00
amountOwed = ₹40.00
```

The household balance calculator validates that:

- All expenses use the same currency policy.
- All referenced members are known.
- The sum of all net balances is exactly zero.

## Settlement Algorithm

The settlement engine uses deterministic greedy matching:

1. Sort creditors by descending net balance.
2. Break equal creditor balances by member ID.
3. Sort debtors by ascending net balance, which selects the largest debt first.
4. Break equal debtor balances by member ID.
5. Match the largest creditor and debtor.
6. Transfer the smaller outstanding amount.
7. Continue until all balances are reconciled.

The suggestions do not create payment transactions.

### Limitation

The current algorithm is deterministic but greedy. It does not prove or guarantee a globally minimum number of transactions.

The engine guarantees that:

- Every suggestion uses a positive amount.
- Suggested transfers reconcile the outstanding household balances.
- The result is deterministic for the same input.

## Settlement Recording

`SettlementRecorder` creates a domain `SettlementRecord` with status `RECORDED`.

It validates:

- Known members
- Different source and destination members
- Positive amount

This domain record does not mean a payment was processed or transferred. Persistence, confirmation workflows and payment-provider integration are outside Phase 1.

## Domain Assumptions

- Member IDs are nonblank strings up to 64 characters.
- A household has at least one known member.
- A financial operation uses one currency policy.
- Expense totals are positive.
- Payer contributions are positive.
- Exact allocations may contain zero values.
- Percentage allocations may contain zero percentages.
- Share weights must be positive.
- A settlement is not a payment transaction.

## Edge Cases

- Empty member lists are rejected.
- Duplicate members are rejected.
- Unknown member references are rejected.
- Negative and zero expense totals are rejected.
- More than two decimal places in INR are rejected.
- Excessive amounts are rejected.
- Payer totals must reconcile exactly.
- Allocation totals must reconcile exactly.
- Percentage totals must be exactly 100.
- Negative and zero share weights are rejected.
- A member cannot settle with themselves.
- A household with no expenses has all-zero balances.
- A household with no outstanding balance produces no settlement suggestions.
