package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.Debt;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BalanceSummaryServiceTest {

    private GroupService groupService;
    private ExpenseService expenseService;
    private BalanceService balanceService;
    private BalanceSummaryService summary;
    private GroupModel group;
    private MemberModel claire;
    private MemberModel adam;
    private MemberModel francis;

    @TempDir
    Path folder;

    @BeforeEach
    void setUp() {
        groupService = new GroupService();
        expenseService = new ExpenseService(groupService);
        balanceService = new BalanceService(expenseService);
        summary = new BalanceSummaryService(balanceService);
        claire = new MemberModel("Claire");
        adam = new MemberModel("Adam");
        francis = new MemberModel("Francis");
        group = new GroupModel("Apartment 4B");
        group.addMember(claire);
        group.addMember(adam);
        group.addMember(francis);
        groupService.addGroup(group);
    }

    @Test
    @DisplayName("RS-003 the summary lists the date, each balance, and who owes whom")
    void summaryListsDateBalancesAndDebts() {
        assertTrue(expenseService.add(group, new ExpenseInput("30.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Rent", "",
                Arrays.asList(claire, adam, francis))).isValid());

        String text = summary.textFor(group, LocalDate.of(2026, 12, 14));

        assertEquals(""
                + "Apartment 4B\n"
                + "14 Dec 2026\n"
                + "\n"
                + "Claire is owed $20.00\n"
                + "Adam owes $10.00\n"
                + "Francis owes $10.00\n"
                + "\n"
                + "Adam owes Claire $10.00\n"
                + "Francis owes Claire $10.00\n", text);
        assertDebtsClearBalances();
    }

    @Test
    @DisplayName("RS-003 a settled member stays in the balances and out of the debts")
    void settledMemberIsListedButOwesNobody() {
        assertTrue(expenseService.add(group, new ExpenseInput("20.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Food", "",
                Arrays.asList(claire, adam))).isValid());

        String text = summary.textFor(group, LocalDate.of(2026, 12, 14));

        assertTrue(text.contains("Francis is settled up\n"));
        assertTrue(text.contains("Adam owes Claire $10.00\n"));
        assertFalse(text.contains("Francis owes"));
        for (Debt debt : balanceService.debtsFor(group)) {
            assertFalse(debt.getDebtor().getId().equals(francis.getId()));
            assertFalse(debt.getCreditor().getId().equals(francis.getId()));
        }
    }

    @Test
    @DisplayName("RS-003 no expenses says everyone is settled")
    void noExpensesSaysEveryoneIsSettled() {
        assertEquals(""
                + "Apartment 4B\n"
                + "14 Dec 2026\n"
                + "\n"
                + "Claire is settled up\n"
                + "Adam is settled up\n"
                + "Francis is settled up\n"
                + "\n"
                + "Everyone is settled.\n",
                summary.textFor(group, LocalDate.of(2026, 12, 14)));
        assertTrue(balanceService.debtsFor(group).isEmpty());
    }

    @Test
    @DisplayName("RS-003 debts are paid from the biggest debtor to the biggest creditor")
    void debtsGoFromBiggestDebtorToBiggestCreditor() {
        MemberModel dee = new MemberModel("Dee");
        groupService.addMember(group, dee);
        assertTrue(expenseService.add(group, new ExpenseInput("7.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Rent", "", Arrays.asList(dee, adam),
                SplitMethod.AMOUNT, Map.of(dee, "4.00", adam, "3.00"))).isValid());
        assertTrue(expenseService.add(group, new ExpenseInput("3.00", francis, PaymentMethod.CASH,
                LocalDate.of(2026, 10, 21), "Food", "", Arrays.asList(dee, adam),
                SplitMethod.AMOUNT, Map.of(dee, "2.00", adam, "1.00"))).isValid());

        List<Debt> debts = balanceService.debtsFor(group);

        assertEquals(3, debts.size());
        assertDebt(debts.get(0), dee, claire, 600L);
        assertDebt(debts.get(1), adam, claire, 100L);
        assertDebt(debts.get(2), adam, francis, 300L);
        assertDebtsClearBalances();
    }

    @Test
    @DisplayName("RS-003 tied creditors are paid in member order")
    void tiedCreditorsFollowMemberOrder() {
        assertTrue(expenseService.add(group, new ExpenseInput("5.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Rent", "", Arrays.asList(francis))).isValid());
        assertTrue(expenseService.add(group, new ExpenseInput("5.00", adam, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 21), "Food", "", Arrays.asList(francis))).isValid());

        List<Debt> debts = balanceService.debtsFor(group);

        assertEquals(2, debts.size());
        assertDebt(debts.get(0), francis, claire, 500L);
        assertDebt(debts.get(1), francis, adam, 500L);
    }

    @Test
    @DisplayName("RS-003 saving writes the summary, and cancelling writes nothing")
    void saveWritesTheFileAndCancelWritesNothing() throws IOException {
        assertTrue(expenseService.add(group, new ExpenseInput("30.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Rent", "",
                Arrays.asList(claire, adam, francis))).isValid());
        LocalDate date = LocalDate.of(2026, 12, 14);
        Path file = folder.resolve("Apartment 4B balances.txt");

        assertFalse(summary.save(group, date, null));
        assertFalse(Files.exists(file));

        assertTrue(summary.save(group, date, file));
        assertEquals(summary.textFor(group, date), Files.readString(file));
    }

    private void assertDebtsClearBalances() {
        Map<MemberModel, Long> remaining = new LinkedHashMap<>(balanceService.balancesFor(group));
        for (Debt debt : balanceService.debtsFor(group)) {
            remaining.merge(debt.getDebtor(), debt.getAmountCents(), Long::sum);
            remaining.merge(debt.getCreditor(), -debt.getAmountCents(), Long::sum);
        }
        for (long cents : remaining.values()) {
            assertEquals(0L, cents);
        }
    }

    private static void assertDebt(Debt debt, MemberModel debtor, MemberModel creditor, long cents) {
        assertEquals(debtor, debt.getDebtor());
        assertEquals(creditor, debt.getCreditor());
        assertEquals(cents, debt.getAmountCents());
    }
}
