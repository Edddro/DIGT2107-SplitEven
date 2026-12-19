package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.storage.AppData;
import ca.spliteven.digt2107spliteven.storage.CsvStorage;
import ca.spliteven.digt2107spliteven.storage.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    @Test
    @DisplayName("A failed save restores the expense that was replaced, not the caller's copy")
    void failedSaveRestoresTheExpenseActuallyReplaced() throws Exception {
        final FailingStorage storage = new FailingStorage();
        final GroupService service = new GroupService(storage);
        final ExpenseService expenses = new ExpenseService(service);
        final GroupModel flat = new GroupModel("Apartment 4B");
        service.addGroup(flat);
        for (MemberModel member : members) {
            service.addMember(flat, member);
        }
        assertTrue(expenses.add(flat, expenseOf("30.00")).isValid());
        final ExpenseModel stale = expenses.expensesFor(flat).get(0);
        assertTrue(expenses.update(flat, stale, expenseOf("60.00")).isValid());

        storage.failNextSave = true;
        assertThrows(UncheckedIOException.class,
                () -> expenses.update(flat, stale, expenseOf("90.00")));

        final List<ExpenseModel> after = expenses.expensesFor(flat);
        assertEquals(1, after.size());
        assertEquals(6000L, after.get(0).getAmountCents(),
                "the $60.00 edit should come back, not the stale $30.00 copy");
    }

    @Test
    @DisplayName("TC-039 An edit saves the shares the validator calculated, not a second calculation")
    void editReusesTheValidatedShares() {
        // A validator that reports a different split from the equal one the input asks for,
        // so the saved shares show which calculation update used.
        final Map<MemberModel, Long> validatedShares = Map.of(claire, 1200L, adam, 900L, francis, 900L);
        final ExpenseValidator validator = new ExpenseValidator() {
            @Override
            public ValidationResult validate(GroupModel group, ExpenseInput input) {
                final ValidationResult checked = super.validate(group, input);
                return new ValidationResult(checked.getErrors(), 3000L, validatedShares);
            }
        };
        final ExpenseService service = new ExpenseService(groupService, validator);

        assertTrue(service.update(group, onlyExpense(), expenseOf("30.00")).isValid());

        assertEquals(validatedShares, onlyExpense().getShares());
    }

    /** Settles a member's debt to Claire with a payment, then removes them (GE-005). */
    private void settleAndRemove(MemberModel member) {
        final PaymentService payments = new PaymentService(groupService, balanceService);
        final long owed = -balances().get(member);
        if (owed > 0) {
            assertTrue(payments.add(group, new PaymentInput(member, claire,
                    PaymentMethod.E_TRANSFER, Money.format(owed))).isValid());
        }
        groupService.saveGroupChanges(group, group.getName(), List.of(), List.of(member));
        assertTrue(member.isRemoved(), member.getName() + " should be removed");
    }

    @Test
    @DisplayName("GE-005 An expense shared by a removed member cannot be edited")
    void expenseSharedByARemovedMemberCannotBeEdited() {
        settleAndRemove(francis);
        final Map<MemberModel, Long> before = balances();

        final ValidationResult result = expenseService.update(group, onlyExpense(),
                new ExpenseInput("30.00", claire, PaymentMethod.DEBIT, LocalDate.of(2026, 11, 20),
                        "Groceries", "No Frills run", Arrays.asList(claire, adam)));

        assertFalse(result.isValid());
        assertEquals("Francis was removed from this group, so this expense can't be edited"
                + " or deleted.", result.messageFor(ExpenseField.SHARED_BY));
        assertEquals(List.of(claire, adam, francis), onlyExpense().getSharedBy(),
                "Francis should still share the expense");
        assertEquals(before, balances(), "Francis's hidden balance should stay at zero");
        assertEquals(0L, balances().get(francis));
    }

    @Test
    @DisplayName("GE-005 An expense paid by a removed member cannot be edited")
    void expensePaidByARemovedMemberCannotBeEdited() {
        // Francis paid $30.00 too, so Adam owes him $10.00 and Claire $10.00.
        assertTrue(expenseService.add(group, new ExpenseInput("30.00", francis, PaymentMethod.DEBIT,
                LocalDate.of(2026, 11, 21), "Food", "", members)).isValid());
        assertTrue(new PaymentService(groupService, balanceService).add(group, new PaymentInput(
                adam, francis, PaymentMethod.E_TRANSFER, "10.00")).isValid());
        assertEquals(0L, balances().get(francis));
        groupService.saveGroupChanges(group, group.getName(), List.of(), List.of(francis));
        final ExpenseModel paidByFrancis = expenseService.expensesFor(group).get(1);

        final ValidationResult result = expenseService.update(group, paidByFrancis,
                new ExpenseInput("60.00", francis, PaymentMethod.DEBIT, LocalDate.of(2026, 11, 21),
                        "Food", "", members));

        assertFalse(result.isValid());
        assertEquals("Francis was removed from this group, so this expense can't be edited"
                + " or deleted.", result.messageFor(ExpenseField.PAID_BY));
        assertEquals(3000L, expenseService.expensesFor(group).get(1).getAmountCents());
    }

    @Test
    @DisplayName("GE-005 An expense with a removed member cannot be deleted")
    void expenseWithARemovedMemberCannotBeDeleted() {
        settleAndRemove(francis);
        final Map<MemberModel, Long> before = balances();

        assertFalse(expenseService.delete(group, onlyExpense()));

        assertEquals(1, expenseService.countFor(group), "the expense should stay in the history");
        assertEquals(before, balances(), "Francis's hidden balance should stay at zero");
    }

    @Test
    @DisplayName("GE-005 Expenses without the removed member can still be edited and deleted")
    void expensesWithoutTheRemovedMemberAreUnaffected() {
        assertTrue(expenseService.add(group, new ExpenseInput("20.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 11, 21), "Food", "", Arrays.asList(claire, adam))).isValid());
        settleAndRemove(francis);
        final ExpenseModel withoutFrancis = expenseService.expensesFor(group).get(1);

        assertNull(ExpenseService.removedMemberIn(group, withoutFrancis));
        assertTrue(expenseService.update(group, withoutFrancis, new ExpenseInput("40.00", claire,
                PaymentMethod.DEBIT, LocalDate.of(2026, 11, 21), "Food", "",
                Arrays.asList(claire, adam))).isValid());
        assertTrue(expenseService.delete(group, expenseService.expensesFor(group).get(1)));
        assertEquals(1, expenseService.countFor(group));
    }

    @Test
    @DisplayName("GE-005 The block still holds after a restart")
    void removedMemberIsStillFoundAfterAReload() throws Exception {
        settleAndRemove(francis);

        final GroupService reloaded = new GroupService(new CsvStorage(dataDirectory));
        final ExpenseService expenses = new ExpenseService(reloaded);
        final GroupModel reloadedGroup = reloaded.getGroups().get(0);
        final ExpenseModel expense = expenses.expensesFor(reloadedGroup).get(0);

        assertEquals(francis.getId(),
                ExpenseService.removedMemberIn(reloadedGroup, expense).getId());
        assertFalse(expenses.delete(reloadedGroup, expense));
    }

    /** Loads nothing and refuses to save when told to, so rollback can be checked. */
    private static class FailingStorage implements Storage {
        boolean failNextSave;

        @Override
        public AppData load() {
            return AppData.empty();
        }

        @Override
        public void save(AppData appData) throws IOException {
            if (failNextSave) {
                throw new IOException("disk full");
            }
        }
    }
}
