package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.storage.CsvStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests editing and deleting an expense (GE-004, FR-009). */
class ExpenseEditTest {

    @TempDir
    Path dataDirectory;

    private GroupService groupService;
    private ExpenseService expenseService;
    private BalanceService balanceService;
    private GroupModel group;
    private MemberModel claire;
    private MemberModel adam;
    private MemberModel francis;
    private List<MemberModel> members;

    @BeforeEach
    void setUp() throws Exception {
        groupService = new GroupService(new CsvStorage(dataDirectory));
        expenseService = new ExpenseService(groupService);
        balanceService = new BalanceService(expenseService);
        group = new GroupModel("Apartment 4B");
        groupService.addGroup(group);
        claire = new MemberModel("Claire");
        adam = new MemberModel("Adam");
        francis = new MemberModel("Francis");
        members = Arrays.asList(claire, adam, francis);
        for (MemberModel member : members) {
            groupService.addMember(group, member);
        }
        // Claire paid $30.00, shared by all three.
        assertTrue(expenseService.add(group, expenseOf("30.00")).isValid());
    }

    private ExpenseInput expenseOf(String amount) {
        return new ExpenseInput(amount, claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 11, 20), "Groceries", "No Frills run", members);
    }

    private ExpenseModel onlyExpense() {
        final List<ExpenseModel> expenses = expenseService.expensesFor(group);
        assertEquals(1, expenses.size(), "the group should hold exactly one expense");
        return expenses.get(0);
    }

    private Map<MemberModel, Long> balances() {
        return balanceService.balancesFor(group);
    }

    /** The expenses as a restart would load them from the CSV files. */
    private List<ExpenseModel> reloadedExpenses() throws Exception {
        final GroupService reloaded = new GroupService(new CsvStorage(dataDirectory));
        final ExpenseService expenses = new ExpenseService(reloaded);
        return expenses.expensesFor(reloaded.getGroups().get(0));
    }

    @Test
    @DisplayName("TC-039 Edit an expense and balances update")
    void tc039_editAnExpenseAndBalancesUpdate() throws Exception {
        assertEquals(Map.of(claire, 2000L, adam, -1000L, francis, -1000L), balances());

        assertTrue(expenseService.update(group, onlyExpense(), expenseOf("60.00")).isValid());

        assertEquals(6000L, onlyExpense().getAmountCents(), "one expense of $60.00 is listed");
        assertEquals(Map.of(claire, 4000L, adam, -2000L, francis, -2000L), balances());
        assertEquals(6000L, reloadedExpenses().get(0).getAmountCents(),
                "the edit should still be there after a reload");
    }

    @Test
    @DisplayName("TC-039 An edited expense keeps its place in the history")
    void tc039_editedExpenseKeepsItsIdentity() {
        final ExpenseModel before = onlyExpense();

        assertTrue(expenseService.update(group, before, expenseOf("60.00")).isValid());

        final ExpenseModel after = onlyExpense();
        assertEquals(before.getId(), after.getId());
        assertEquals(before.getCreationTime(), after.getCreationTime());
    }

    @Test
    @DisplayName("TC-049 Delete an expense and balances update")
    void tc049_deleteAnExpenseAndBalancesUpdate() throws Exception {
        expenseService.delete(group, onlyExpense());

        assertEquals(0, expenseService.countFor(group), "no expenses should remain");
        assertEquals(Map.of(claire, 0L, adam, 0L, francis, 0L), balances());
        assertTrue(reloadedExpenses().isEmpty(), "the delete should still hold after a reload");
    }

    @Test
    @DisplayName("TC-050 An invalid expense edit is refused")
    void tc050_invalidEditIsRefused() {
        final ValidationResult result = expenseService.update(group, onlyExpense(), expenseOf("0.00"));

        assertFalse(result.isValid());
        assertEquals("Amount must be greater than $0.00", result.messageFor(ExpenseField.AMOUNT));
        assertEquals(3000L, onlyExpense().getAmountCents(), "the expense should still show $30.00");
        assertEquals(Map.of(claire, 2000L, adam, -1000L, francis, -1000L), balances(),
                "balances should be unchanged");
    }

    @Test
    @DisplayName("TC-050 An edit is checked by the same rules as a new expense")
    void tc050_editUsesTheSameChecksAsANewExpense() {
        final ExpenseInput noSharers = new ExpenseInput("30.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 11, 20), "Groceries", "", List.of());

        final ValidationResult result = expenseService.update(group, onlyExpense(), noSharers);

        assertFalse(result.isValid());
        assertEquals("Select at least one member", result.messageFor(ExpenseField.SHARED_BY));
        assertEquals(1, expenseService.countFor(group));
    }

    @Test
    @DisplayName("TC-039 Editing the split moves the shares without changing the total")
    void tc039_editingTheSplitUpdatesTheShares() {
        final ExpenseInput byAmount = new ExpenseInput("30.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 11, 20), "Groceries", "", members,
                SplitMethod.AMOUNT, Map.of(claire, "10.00", adam, "15.00", francis, "5.00"));

        assertTrue(expenseService.update(group, onlyExpense(), byAmount).isValid());

        assertEquals(Map.of(claire, 1000L, adam, 1500L, francis, 500L), onlyExpense().getShares());
        assertEquals(Map.of(claire, 2000L, adam, -1500L, francis, -500L), balances());
    }
}
