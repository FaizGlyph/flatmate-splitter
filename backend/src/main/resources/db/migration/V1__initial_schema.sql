CREATE TABLE app_user (
    id UUID PRIMARY KEY,
    email VARCHAR(320) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255),
    account_status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_app_user_email UNIQUE (email),
    CONSTRAINT ck_app_user_account_status
        CHECK (account_status IN ('ACTIVE', 'DISABLED', 'PENDING_VERIFICATION'))
);

CREATE TABLE household (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(1000),
    default_currency VARCHAR(3) NOT NULL,
    timezone VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_household_currency CHECK (default_currency ~ '^[A-Z]{3}$')
);

CREATE TABLE household_membership (
    id UUID PRIMARY KEY,
    household_id UUID NOT NULL,
    user_id UUID NOT NULL,
    role VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    joined_at TIMESTAMPTZ NOT NULL,
    left_at TIMESTAMPTZ,
    CONSTRAINT fk_membership_household
        FOREIGN KEY (household_id) REFERENCES household(id) ON DELETE RESTRICT,
    CONSTRAINT fk_membership_user
        FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE RESTRICT,
    CONSTRAINT uq_membership_household_user UNIQUE (household_id, user_id),
    CONSTRAINT ck_membership_role
        CHECK (role IN ('OWNER', 'ADMIN', 'MEMBER', 'VIEWER')),
    CONSTRAINT ck_membership_status
        CHECK (status IN ('ACTIVE', 'LEFT', 'REMOVED')),
    CONSTRAINT ck_membership_left_at
        CHECK ((status = 'ACTIVE' AND left_at IS NULL)
            OR (status IN ('LEFT', 'REMOVED') AND left_at IS NOT NULL))
);

CREATE TABLE expense (
    id UUID PRIMARY KEY,
    household_id UUID NOT NULL,
    description VARCHAR(500) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    category VARCHAR(32) NOT NULL,
    expense_date DATE NOT NULL,
    created_by_membership_id UUID NOT NULL,
    status VARCHAR(32) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_expense_household
        FOREIGN KEY (household_id) REFERENCES household(id) ON DELETE RESTRICT,
    CONSTRAINT fk_expense_created_by_membership
        FOREIGN KEY (created_by_membership_id) REFERENCES household_membership(id)
        ON DELETE RESTRICT,
    CONSTRAINT ck_expense_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_expense_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_expense_category
        CHECK (category IN (
            'RENT', 'GROCERIES', 'UTILITIES', 'INTERNET', 'ENTERTAINMENT',
            'CLEANING', 'MAINTENANCE', 'FOOD_ORDER', 'TRANSPORT', 'OTHER'
        )),
    CONSTRAINT ck_expense_status CHECK (status IN ('ACTIVE', 'DELETED'))
);

CREATE TABLE expense_payer (
    id UUID PRIMARY KEY,
    expense_id UUID NOT NULL,
    membership_id UUID NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    CONSTRAINT fk_expense_payer_expense
        FOREIGN KEY (expense_id) REFERENCES expense(id) ON DELETE RESTRICT,
    CONSTRAINT fk_expense_payer_membership
        FOREIGN KEY (membership_id) REFERENCES household_membership(id)
        ON DELETE RESTRICT,
    CONSTRAINT uq_expense_payer_expense_membership
        UNIQUE (expense_id, membership_id),
    CONSTRAINT ck_expense_payer_amount_positive CHECK (amount > 0)
);

CREATE TABLE expense_allocation (
    id UUID PRIMARY KEY,
    expense_id UUID NOT NULL,
    membership_id UUID NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    split_method VARCHAR(32) NOT NULL,
    CONSTRAINT fk_expense_allocation_expense
        FOREIGN KEY (expense_id) REFERENCES expense(id) ON DELETE RESTRICT,
    CONSTRAINT fk_expense_allocation_membership
        FOREIGN KEY (membership_id) REFERENCES household_membership(id)
        ON DELETE RESTRICT,
    CONSTRAINT uq_expense_allocation_expense_membership
        UNIQUE (expense_id, membership_id),
    CONSTRAINT ck_expense_allocation_amount_nonnegative CHECK (amount >= 0),
    CONSTRAINT ck_expense_allocation_split_method
        CHECK (split_method IN ('EQUAL', 'EXACT', 'PERCENTAGE', 'SHARE'))
);

CREATE TABLE settlement (
    id UUID PRIMARY KEY,
    household_id UUID NOT NULL,
    payer_membership_id UUID NOT NULL,
    recipient_membership_id UUID NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    description VARCHAR(1000),
    CONSTRAINT fk_settlement_household
        FOREIGN KEY (household_id) REFERENCES household(id) ON DELETE RESTRICT,
    CONSTRAINT fk_settlement_payer_membership
        FOREIGN KEY (payer_membership_id) REFERENCES household_membership(id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_settlement_recipient_membership
        FOREIGN KEY (recipient_membership_id) REFERENCES household_membership(id)
        ON DELETE RESTRICT,
    CONSTRAINT ck_settlement_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_settlement_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_settlement_status
        CHECK (status IN ('RECORDED', 'CONFIRMED', 'DISPUTED', 'CANCELLED')),
    CONSTRAINT ck_settlement_distinct_members
        CHECK (payer_membership_id <> recipient_membership_id)
);

CREATE INDEX idx_membership_household_status
    ON household_membership(household_id, status);
CREATE INDEX idx_expense_household_date
    ON expense(household_id, expense_date DESC, created_at DESC);
CREATE INDEX idx_expense_payer_expense
    ON expense_payer(expense_id);
CREATE INDEX idx_expense_allocation_expense
    ON expense_allocation(expense_id);
CREATE INDEX idx_settlement_household_created
    ON settlement(household_id, created_at DESC);

CREATE OR REPLACE FUNCTION enforce_expense_financial_integrity()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    expense_row expense%ROWTYPE;
    expense_id UUID;
    payer_sum NUMERIC(19, 2);
    allocation_sum NUMERIC(19, 2);
BEGIN
    IF TG_TABLE_NAME = 'expense' THEN
        expense_id := CASE WHEN TG_OP = 'DELETE' THEN OLD.id ELSE NEW.id END;
    ELSE
        expense_id := CASE WHEN TG_OP = 'DELETE' THEN OLD.expense_id ELSE NEW.expense_id END;
    END IF;
    SELECT * INTO expense_row FROM expense WHERE id = expense_id;

    IF NOT FOUND THEN
        RETURN NULL;
    END IF;

    SELECT COALESCE(SUM(expense_payer.amount), 0) INTO payer_sum
    FROM expense_payer
    WHERE expense_payer.expense_id = expense_row.id;
    SELECT COALESCE(SUM(expense_allocation.amount), 0) INTO allocation_sum
    FROM expense_allocation
    WHERE expense_allocation.expense_id = expense_row.id;

    IF payer_sum <> expense_row.amount THEN
        RAISE EXCEPTION 'payer contributions do not reconcile for expense %',
            expense_row.id;
    END IF;
    IF allocation_sum <> expense_row.amount THEN
        RAISE EXCEPTION 'allocations do not reconcile for expense %',
            expense_row.id;
    END IF;
    RETURN NULL;
END;
$$;

CREATE OR REPLACE FUNCTION enforce_expense_reference_households()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    expense_household UUID;
    membership_household UUID;
BEGIN
    SELECT household_id INTO expense_household
    FROM expense WHERE id = NEW.expense_id;
    SELECT household_id INTO membership_household
    FROM household_membership WHERE id = NEW.membership_id;

    IF expense_household IS NULL OR membership_household IS NULL THEN
        RETURN NEW;
    END IF;
    IF expense_household <> membership_household THEN
        RAISE EXCEPTION 'expense and membership household references do not match';
    END IF;
    RETURN NEW;
END;
$$;

CREATE OR REPLACE FUNCTION enforce_expense_created_by_household()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    membership_household UUID;
BEGIN
    SELECT household_id INTO membership_household
    FROM household_membership WHERE id = NEW.created_by_membership_id;
    IF membership_household IS NULL THEN
        RETURN NEW;
    END IF;
    IF membership_household <> NEW.household_id THEN
        RAISE EXCEPTION 'expense creator membership does not belong to expense household';
    END IF;
    RETURN NEW;
END;
$$;

CREATE OR REPLACE FUNCTION enforce_settlement_households()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    payer_household UUID;
    recipient_household UUID;
BEGIN
    SELECT household_id INTO payer_household
    FROM household_membership WHERE id = NEW.payer_membership_id;
    SELECT household_id INTO recipient_household
    FROM household_membership WHERE id = NEW.recipient_membership_id;
    IF payer_household IS NULL OR recipient_household IS NULL THEN
        RETURN NEW;
    END IF;
    IF payer_household <> NEW.household_id
       OR recipient_household <> NEW.household_id THEN
        RAISE EXCEPTION 'settlement membership households do not match settlement household';
    END IF;
    RETURN NEW;
END;
$$;

CREATE CONSTRAINT TRIGGER trg_expense_financial_integrity
AFTER INSERT OR UPDATE OR DELETE ON expense
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW EXECUTE FUNCTION enforce_expense_financial_integrity();

CREATE CONSTRAINT TRIGGER trg_expense_payer_financial_integrity
AFTER INSERT OR UPDATE OR DELETE ON expense_payer
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW EXECUTE FUNCTION enforce_expense_financial_integrity();

CREATE CONSTRAINT TRIGGER trg_expense_allocation_financial_integrity
AFTER INSERT OR UPDATE OR DELETE ON expense_allocation
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW EXECUTE FUNCTION enforce_expense_financial_integrity();

CREATE TRIGGER trg_expense_payer_household
BEFORE INSERT OR UPDATE ON expense_payer
FOR EACH ROW EXECUTE FUNCTION enforce_expense_reference_households();

CREATE TRIGGER trg_expense_allocation_household
BEFORE INSERT OR UPDATE ON expense_allocation
FOR EACH ROW EXECUTE FUNCTION enforce_expense_reference_households();

CREATE TRIGGER trg_expense_created_by_household
BEFORE INSERT OR UPDATE ON expense
FOR EACH ROW EXECUTE FUNCTION enforce_expense_created_by_household();

CREATE TRIGGER trg_settlement_households
BEFORE INSERT OR UPDATE ON settlement
FOR EACH ROW EXECUTE FUNCTION enforce_settlement_households();
