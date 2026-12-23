package com.flatmate.persistence;

import com.flatmate.expense.application.AllocationInput;
import com.flatmate.expense.application.CreateExpenseCommand;
import com.flatmate.expense.application.PayerInput;
import com.flatmate.expense.persistence.ExpenseCategory;
import com.flatmate.expense.persistence.ExpenseEntity;
import com.flatmate.expense.persistence.ExpenseRepository;
import com.flatmate.expense.service.ExpensePersistenceService;
import com.flatmate.financial.application.RecordSettlementCommand;
import com.flatmate.financial.domain.expense.SplitMethod;
import com.flatmate.financial.persistence.SettlementEntity;
import com.flatmate.financial.service.SettlementPersistenceService;
import com.flatmate.household.application.AddMembershipCommand;
import com.flatmate.household.application.CreateHouseholdCommand;
import com.flatmate.household.persistence.HouseholdEntity;
import com.flatmate.household.persistence.HouseholdMembershipEntity;
import com.flatmate.household.persistence.HouseholdRole;
import com.flatmate.household.persistence.MembershipStatus;
import com.flatmate.household.service.HouseholdPersistenceService;
import com.flatmate.identity.persistence.AccountStatus;
import com.flatmate.identity.persistence.UserEntity;
import com.flatmate.identity.persistence.UserRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class DatabaseIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private HouseholdPersistenceService householdService;

    @Autowired
    private ExpensePersistenceService expenseService;

    @Autowired
    private SettlementPersistenceService settlementService;

    @Autowired
    private ExpenseRepository expenseRepository;

    @BeforeEach
    void clearData() {
        jdbcTemplate.execute(
                "TRUNCATE TABLE settlement, expense_allocation, expense_payer, "
                        + "expense, household_membership, household, app_user "
                        + "CASCADE");
    }

    @Test
    void flywayRunsTheInitialMigrationAndDatabaseConnects() {
        assertThat(flyway.info().all()).hasSize(1);
        assertThat(flyway.info().current().getVersion().toString()).isEqualTo("1");
        assertThat(jdbcTemplate.queryForObject(
                "select current_database()", String.class)).isNotBlank();
    }

    @Test
    void createsAndRetrievesHousehold() {
        HouseholdEntity household = householdService.createHousehold(
                new CreateHouseholdCommand(
                        "Test House", "Shared flat", "INR", "Asia/Kolkata"));

        HouseholdEntity loaded = householdService.getHousehold(household.getId());

        assertThat(loaded.getName()).isEqualTo("Test House");
        assertThat(loaded.getDefaultCurrency()).isEqualTo("INR");
    }

    @Test
    void createsMembershipAndRejectsDuplicateMembership() {
        HouseholdEntity household = createHousehold("House");
        UserEntity user = createUser("member@example.test");

        HouseholdMembershipEntity membership =
                householdService.addMembership(new AddMembershipCommand(
                        household.getId(), user.getId(), HouseholdRole.MEMBER));

        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
        assertThatThrownBy(() -> householdService.addMembership(
                new AddMembershipCommand(
                        household.getId(), user.getId(), HouseholdRole.MEMBER)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already");
    }

    @Test
    void persistsExpenseWithMultiplePayersAndAllocations() {
        HouseholdEntity household = createHousehold("House");
        HouseholdMembershipEntity a = addMember(household, "a@example.test");
        HouseholdMembershipEntity b = addMember(household, "b@example.test");
        HouseholdMembershipEntity c = addMember(household, "c@example.test");

        ExpenseEntity expense = expenseService.createExpense(
                exactExpense(household, a, new BigDecimal("1000"),
                        List.of(payer(a, "600"), payer(b, "400")),
                        List.of(allocation(a, "333.34"),
                                allocation(b, "333.33"),
                                allocation(c, "333.33"))));

        ExpenseEntity loaded = expenseService.getExpense(expense.getId());
        assertThat(loaded.getPayers()).hasSize(2);
        assertThat(loaded.getAllocations()).hasSize(3);
        assertThat(loaded.getAmount()).isEqualByComparingTo("1000.00");
    }

    @Test
    void databaseReconciliationMatchesExpenseTotal() {
        HouseholdEntity household = createHousehold("House");
        HouseholdMembershipEntity a = addMember(household, "a@example.test");
        HouseholdMembershipEntity b = addMember(household, "b@example.test");

        ExpenseEntity expense = expenseService.createExpense(
                exactExpense(household, a, new BigDecimal("100"),
                        List.of(payer(a, "60"), payer(b, "40")),
                        List.of(allocation(a, "50"), allocation(b, "50"))));

        assertThat(jdbcTemplate.queryForObject(
                "select coalesce(sum(amount), 0) from expense_payer "
                        + "where expense_id = ?",
                BigDecimal.class, expense.getId())).isEqualByComparingTo("100");
        assertThat(jdbcTemplate.queryForObject(
                "select coalesce(sum(amount), 0) from expense_allocation "
                        + "where expense_id = ?",
                BigDecimal.class, expense.getId())).isEqualByComparingTo("100");
    }

    @Test
    void recordsAndRetrievesSettlement() {
        HouseholdEntity household = createHousehold("House");
        HouseholdMembershipEntity payer =
                addMember(household, "payer@example.test");
        HouseholdMembershipEntity recipient =
                addMember(household, "recipient@example.test");

        SettlementEntity settlement = settlementService.recordSettlement(
                new RecordSettlementCommand(
                        household.getId(), payer.getId(), recipient.getId(),
                        new BigDecimal("25.50"), "INR", "Cash"));

        assertThat(settlement.getAmount()).isEqualByComparingTo("25.50");
        assertThat(settlementService.getHouseholdSettlements(
                household.getId(), org.springframework.data.domain.PageRequest.of(0, 10))
                .getContent()).hasSize(1);
    }

    @Test
    void foreignKeyEnforcementRejectsUnknownExpense() {
        UUID unknownExpense = UUID.randomUUID();
        UUID unknownMembership = UUID.randomUUID();

        assertThatThrownBy(() -> jdbcTemplate.update(
                "insert into expense_payer(id, expense_id, membership_id, amount) "
                        + "values (?, ?, ?, ?)",
                UUID.randomUUID(), unknownExpense, unknownMembership,
                new BigDecimal("10.00")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void transactionRollsBackOnConstraintViolation() {
        assertThatThrownBy(() -> transactionTemplate.execute(status -> {
            jdbcTemplate.update(
                    "insert into app_user(id,email,display_name,password_hash,"
                            + "account_status,created_at,updated_at) "
                            + "values (?, ?, ?, ?, ?, now(), now())",
                    UUID.randomUUID(), "rollback@example.test", "Rollback",
                    null, "ACTIVE");
            jdbcTemplate.update(
                    "insert into app_user(id,email,display_name,password_hash,"
                            + "account_status,created_at,updated_at) "
                            + "values (?, ?, ?, ?, ?, now(), now())",
                    UUID.randomUUID(), "rollback@example.test", "Duplicate",
                    null, "ACTIVE");
            return null;
        })).isInstanceOf(DataIntegrityViolationException.class);

        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from app_user where email = ?",
                Integer.class, "rollback@example.test")).isZero();
    }

    @Test
    void optimisticLockVersionIncrementsOnUpdate() {
        HouseholdEntity household = createHousehold("House");
        HouseholdMembershipEntity a = addMember(household, "a@example.test");
        HouseholdMembershipEntity b = addMember(household, "b@example.test");
        ExpenseEntity expense = expenseService.createExpense(
                exactExpense(household, a, new BigDecimal("100"),
                        List.of(payer(a, "100")),
                        List.of(allocation(a, "50"), allocation(b, "50"))));

        ExpenseEntity loaded = transactionTemplate.execute(status -> {
            ExpenseEntity entity = expenseRepository.findById(expense.getId()).orElseThrow();
            entity.setDescription("Updated");
            return expenseRepository.saveAndFlush(entity);
        });

        assertThat(loaded.getVersion()).isGreaterThan(0);
    }

    @Test
    void preservesHistoricalMembershipWhenMemberLeaves() {
        HouseholdEntity household = createHousehold("House");
        HouseholdMembershipEntity a = addMember(household, "a@example.test");
        HouseholdMembershipEntity b = addMember(household, "b@example.test");
        ExpenseEntity expense = expenseService.createExpense(
                exactExpense(household, a, new BigDecimal("100"),
                        List.of(payer(a, "100")),
                        List.of(allocation(a, "50"), allocation(b, "50"))));

        transactionTemplate.execute(status -> {
            HouseholdMembershipEntity membership =
                    householdService.getMembership(a.getId());
            membership.close(MembershipStatus.LEFT, Instant.now());
            return null;
        });

        ExpenseEntity loaded = expenseService.getExpense(expense.getId());
        assertThat(loaded.getPayers()).hasSize(1);
        assertThat(householdService.getMembership(a.getId()).getStatus())
                .isEqualTo(MembershipStatus.LEFT);
    }

    private HouseholdEntity createHousehold(String name) {
        return householdService.createHousehold(new CreateHouseholdCommand(
                name, null, "INR", "Asia/Kolkata"));
    }

    private UserEntity createUser(String email) {
        return userRepository.save(new UserEntity(
                email, "Test User", null, AccountStatus.ACTIVE));
    }

    private HouseholdMembershipEntity addMember(HouseholdEntity household,
                                                String email) {
        UserEntity user = createUser(email);
        return householdService.addMembership(new AddMembershipCommand(
                household.getId(), user.getId(), HouseholdRole.MEMBER));
    }

    private CreateExpenseCommand exactExpense(
            HouseholdEntity household,
            HouseholdMembershipEntity creator,
            BigDecimal total,
            List<PayerInput> payers,
            List<AllocationInput> allocations) {
        return new CreateExpenseCommand(
                household.getId(), creator.getId(), "Test expense",
                total, "INR", ExpenseCategory.GROCERIES,
                LocalDate.of(2026, 1, 1), SplitMethod.EXACT,
                payers, allocations);
    }

    private PayerInput payer(HouseholdMembershipEntity membership,
                             String amount) {
        return new PayerInput(membership.getId(), new BigDecimal(amount));
    }

    private AllocationInput allocation(HouseholdMembershipEntity membership,
                                       String amount) {
        return new AllocationInput(
                membership.getId(), new BigDecimal(amount), null, null);
    }
}
