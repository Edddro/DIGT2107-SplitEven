package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpenseServiceTest {

    private GroupService groupService;
    private ExpenseService expenseService;
    private GroupModel group;
    private MemberModel claire;
    private MemberModel adam;
    private MemberModel francis;
    private List<MemberModel> members;

    @BeforeEach
    void setUp() {
        groupService = new GroupService();
        expenseService = new ExpenseService(groupService);
        group = new GroupModel("Apartment 4B");
        claire = new MemberModel("Claire");
        adam = new MemberModel("Adam");
        francis = new MemberModel("Francis");
        members = Arrays.asList(claire, adam, francis);
        members.forEach(group::addMember);
        groupService.addGroup(group);
    }

    private ExpenseInput standardExpense(String amount, String note, List<MemberModel> sharedBy) {
        return new ExpenseInput(amount, claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Groceries", note, sharedBy);
    }

    @Test
    @DisplayName("TC-007 Save an expense with every detail")
    void tc007_saveExpenseWithEveryDetail() {
        ExpenseInput input = standardExpense("45.00", "No Frills run", members);

        assertTrue(expenseService.add(group, input).isValid());

        List<ExpenseModel> expenses = expenseService.expensesFor(group);
        assertEquals(1, expenses.size());
        ExpenseModel saved = expenses.get(0);
        assertEquals(4500L, saved.getAmountCents());
        assertEquals(claire, saved.getPaidBy());
        assertEquals(PaymentMethod.DEBIT, saved.getPaymentMethod());
        assertEquals(LocalDate.of(2026, 10, 20), saved.getDate());
        assertEquals("Groceries", saved.getCategory());
        assertEquals("No Frills run", saved.getNote());
        assertEquals(members, saved.getSharedBy());
    }

    @Test
    @DisplayName("TC-008 The note is optional")
    void tc008_noteIsOptional() {
        assertTrue(expenseService.add(group, standardExpense("45.00", null, members)).isValid());

        assertEquals("", expenseService.expensesFor(group).get(0).getNote());
    }

    @Test
    @DisplayName("TC-009 Amount of zero or less is refused")
    void tc009_amountOfZeroOrLessIsRefused() {
        for (String amount : Arrays.asList("0.00", "-5.00")) {
            ValidationResult result = expenseService.add(
                    group, standardExpense(amount, "No Frills run", members));

            assertFalse(result.isValid());
            assertEquals("Amount must be greater than $0.00",
                    result.messageFor(ExpenseField.AMOUNT));
            assertEquals(0, expenseService.countFor(group));
        }
    }

    @Test
    @DisplayName("TC-010 Amount must be in whole cents")
    void tc010_amountMustBeInWholeCents() {
        ValidationResult invalidResult = expenseService.add(
                group, standardExpense("12.345", "No Frills run", members));

        assertFalse(invalidResult.isValid());
        assertEquals("Use at most two decimal places",
                invalidResult.messageFor(ExpenseField.AMOUNT));
        assertEquals(0, expenseService.countFor(group));

        ExpenseInput oneCentExpense = standardExpense("0.01", "", Arrays.asList(claire));
        assertTrue(expenseService.add(group, oneCentExpense).isValid());
        assertEquals(1L, expenseService.expensesFor(group).get(0).getAmountCents());
    }

    @Test
    @DisplayName("TC-014 A refused expense changes nothing")
    void tc014_refusedExpenseChangesNothing() {
        expenseService.add(group, standardExpense("30.00", "", members));
        BalanceService balanceService = new BalanceService(expenseService);
        Map<MemberModel, Long> balancesBefore = balanceService.balancesFor(group);

        ValidationResult result = expenseService.add(
                group, standardExpense("0.00", "", members));

        assertFalse(result.isValid());
        assertEquals(1, expenseService.countFor(group));
        assertEquals(balancesBefore, balanceService.balancesFor(group));
        assertEquals(2000L, balancesBefore.get(claire));
        assertEquals(-1000L, balancesBefore.get(adam));
        assertEquals(-1000L, balancesBefore.get(francis));
    }

    @Test
    @DisplayName("TC-040 Save an expense split by custom amounts")
    void tc040_saveCustomAmountSplit() {
        ExpenseInput valid = new ExpenseInput("10.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Groceries", "", members,
                SplitMethod.AMOUNT, Map.of(claire, "2", adam, "3", francis, "5"));
        assertTrue(expenseService.add(group, valid).isValid());
        assertEquals(Map.of(claire, 200L, adam, 300L, francis, 500L),
                expenseService.expensesFor(group).get(0).getShares());
        assertEquals(Map.of(claire, 800L, adam, -300L, francis, -500L),
                new BalanceService(expenseService).balancesFor(group));
    }

    @Test
    @DisplayName("TC-041 Custom amounts must add up to the expense total")
    void tc041_customAmountsMustMatchTotal() {
        for (String amount : Arrays.asList("4", "6")) {
            ExpenseInput invalid = new ExpenseInput("10.00", claire, PaymentMethod.DEBIT,
                    LocalDate.of(2026, 10, 20), "Groceries", "", members,
                    SplitMethod.AMOUNT, Map.of(claire, "2", adam, "3", francis, amount));
            ValidationResult result = expenseService.add(group, invalid);
            assertFalse(result.isValid());
            assertEquals(amount.equals("4") ? "Shares are $1.00 below the total"
                    : "Shares are $1.00 above the total", result.messageFor(ExpenseField.SPLIT));
        }
        assertEquals(0, expenseService.countFor(group));
    }

    @Test
    @DisplayName("TC-042 Invalid custom amounts are refused")
    void tc042_invalidCustomAmountsAreRefused() {
        for (String value : Arrays.asList("-1", "abc", "1.234")) {
            ExpenseInput invalid = new ExpenseInput("10.00", claire, PaymentMethod.DEBIT,
                    LocalDate.of(2026, 10, 20), "Groceries", "", members,
                    SplitMethod.AMOUNT, Map.of(claire, value, adam, "0", francis, "0"));
            ValidationResult result = expenseService.add(group, invalid);
            assertFalse(result.isValid());
            assertEquals("Enter a valid amount for each selected member",
                    result.messageFor(ExpenseField.SPLIT));
        }
        assertEquals(0, expenseService.countFor(group));
    }

    @Test
    @DisplayName("TC-043 Save an expense split by percentage")
    void tc043_savePercentageSplit() {
        ExpenseInput valid = new ExpenseInput("10.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Groceries", "", members,
                SplitMethod.PERCENTAGE, Map.of(claire, "50", adam, "30", francis, "20"));
        assertTrue(expenseService.add(group, valid).isValid());
        assertEquals(Map.of(claire, 500L, adam, 300L, francis, 200L),
                expenseService.expensesFor(group).get(0).getShares());
    }

    @Test
    @DisplayName("TC-044 Percentages must add up to 100")
    void tc044_percentagesMustTotal100() {
        for (String value : Arrays.asList("33", "35")) {
            ExpenseInput invalid = new ExpenseInput("10.00", claire, PaymentMethod.DEBIT,
                    LocalDate.of(2026, 10, 20), "Groceries", "", members,
                    SplitMethod.PERCENTAGE, Map.of(claire, "33", adam, "33", francis, value));
            ValidationResult result = expenseService.add(group, invalid);
            assertFalse(result.isValid());
            assertEquals("Percentages must add up to 100%", result.messageFor(ExpenseField.SPLIT));
        }
        assertEquals(0, expenseService.countFor(group));
    }

    @Test
    @DisplayName("TC-045 Percentage shares round to the expense total")
    void tc045_percentageSharesRoundToTotal() {
        ExpenseInput valid = new ExpenseInput("10.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Groceries", "", members,
                SplitMethod.PERCENTAGE, Map.of(claire, "33.33", adam, "33.33", francis, "33.34"));
        assertTrue(expenseService.add(group, valid).isValid());
        assertEquals(Map.of(claire, 333L, adam, 333L, francis, 334L),
                expenseService.expensesFor(group).get(0).getShares());

        ExpenseInput tied = new ExpenseInput("0.01", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Groceries", "", Arrays.asList(claire, adam),
                SplitMethod.PERCENTAGE, Map.of(claire, "50", adam, "50"));
        assertTrue(expenseService.add(group, tied).isValid());
        assertEquals(Map.of(claire, 1L, adam, 0L),
                expenseService.expensesFor(group).get(1).getShares());
    }

    @Test
    @DisplayName("TC-046 Invalid percentages are refused")
    void tc046_invalidPercentagesAreRefused() {
        for (String value : Arrays.asList("-1", "abc", "101")) {
            ExpenseInput invalid = new ExpenseInput("10.00", claire, PaymentMethod.DEBIT,
                    LocalDate.of(2026, 10, 20), "Groceries", "", members,
                    SplitMethod.PERCENTAGE, Map.of(claire, value, adam, "0", francis, "0"));
            assertFalse(expenseService.add(group, invalid).isValid());
        }
        assertEquals(0, expenseService.countFor(group));
    }

    @Test
    @DisplayName("TC-074 Duplicate sharers are refused")
    void tc074_duplicateSharersAreRefused() {
        ValidationResult result = expenseService.add(group,
                standardExpense("10.00", "", Arrays.asList(claire, claire)));
        assertFalse(result.isValid());
        assertEquals(0, expenseService.countFor(group));
    }

    @Test
    @DisplayName("An expense amount with commas is saved at the same value")
    void expenseAmountWithCommasIsSaved() {
        ValidationResult result = expenseService.add(group,
                standardExpense("1,200.00", "Rent", members));

        assertTrue(result.isValid());
        assertEquals(120000L, expenseService.expensesFor(group).get(0).getAmountCents());
    }

    @Test
    @DisplayName("An expense amount with misplaced commas is refused")
    void expenseAmountWithMisplacedCommasIsRefused() {
        ValidationResult result = expenseService.add(group,
                standardExpense("12,00.00", "Rent", members));

        assertFalse(result.isValid());
        assertEquals("Put commas between groups of three digits, like 1,000.00",
                result.messageFor(ExpenseField.AMOUNT));
        assertEquals(0, expenseService.countFor(group));
    }

    @Test
    @DisplayName("Custom share amounts with commas are saved at the same value")
    void customSharesWithCommasAreSaved() {
        ExpenseInput rent = new ExpenseInput("3,000.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 12, 1), "Rent", "", members, SplitMethod.AMOUNT,
                Map.of(claire, "1,500.00", adam, "1,000.00", francis, "500"));

        assertTrue(expenseService.add(group, rent).isValid());
        assertEquals(Map.of(claire, 150000L, adam, 100000L, francis, 50000L),
                expenseService.expensesFor(group).get(0).getShares());
    }

    @Test
    @DisplayName("A custom share with misplaced commas gets the comma hint, not a generic error")
    void customShareWithMisplacedCommasIsExplained() {
        for (String value : Arrays.asList("1,00", "10,00.00")) {
            ExpenseInput invalid = new ExpenseInput("10.00", claire, PaymentMethod.DEBIT,
                    LocalDate.of(2026, 10, 20), "Groceries", "", members,
                    SplitMethod.AMOUNT, Map.of(claire, value, adam, "0", francis, "0"));
            ValidationResult result = expenseService.add(group, invalid);

            assertFalse(result.isValid());
            assertEquals("Put commas between groups of three digits, like 1,000.00",
                    result.messageFor(ExpenseField.SPLIT), value + " should get the comma hint");
        }
        assertEquals(0, expenseService.countFor(group));
    }

    @Test
    @DisplayName("An expense of exactly $1,000,000.00 is allowed")
    void expenseAtTheMaximumIsSaved() {
        ValidationResult result = expenseService.add(group,
                standardExpense("1,000,000.00", "Rent", members));

        assertTrue(result.isValid());
        assertEquals(100000000L, expenseService.expensesFor(group).get(0).getAmountCents());
    }

    @Test
    @DisplayName("An expense over $1,000,000.00 is refused, however large")
    void expenseOverTheMaximumIsRefused() {
        for (String amount : Arrays.asList("1,000,000.01", "99999999999999999999")) {
            ValidationResult result = expenseService.add(group,
                    standardExpense(amount, "Rent", members));

            assertFalse(result.isValid(), amount + " should be refused");
            assertEquals("Amount cannot be more than $1,000,000.00",
                    result.messageFor(ExpenseField.AMOUNT));
        }
        assertEquals(0, expenseService.countFor(group));
    }
}
