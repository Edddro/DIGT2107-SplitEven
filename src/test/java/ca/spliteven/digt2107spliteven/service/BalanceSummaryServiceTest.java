package ca.spliteven.digt2107spliteven.service;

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
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    @DisplayName("TC-062 Save a balance summary")
    void tc062_saveBalanceSummary() throws IOException {
        assertTrue(expenseService.add(group, new ExpenseInput("30.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Rent", "",
                Arrays.asList(claire, adam, francis))).isValid());
        LocalDate date = LocalDate.of(2026, 12, 14);
        Path file = folder.resolve("Apartment 4B balances.txt");

        String text = summary.textFor(group, date);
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
        assertDebtsMatchTheMainScreen();

        assertTrue(summary.save(group, date, file));
        assertEquals(text, Files.readString(file));
    }

    @Test
    @DisplayName("TC-063 Cancelling writes no file")
    void tc063_cancellingWritesNoFile() throws IOException {
        Path file = folder.resolve("Apartment 4B balances.txt");

        assertFalse(summary.save(group, LocalDate.of(2026, 12, 14), null));
        assertFalse(Files.exists(file));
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
        for (Debt debt : debts()) {
            assertFalse(debt.getFrom().getId().equals(francis.getId()));
            assertFalse(debt.getTo().getId().equals(francis.getId()));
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
        assertTrue(debts().isEmpty());
    }

    @Test
    @DisplayName("RS-003 removed members are left out of the saved balances")
    void removedMembersAreLeftOutOfTheSummary() {
        groupService.saveGroupChanges(group, group.getName(), List.of(), List.of(francis));

        String text = summary.textFor(group, LocalDate.of(2026, 12, 14));

        assertTrue(francis.isRemoved());
        assertFalse(text.contains("Francis"));
        assertTrue(text.contains("Claire is settled up\n"));
        assertTrue(text.contains("Adam is settled up\n"));
    }

    @Test
    @DisplayName("RS-003 a failed save leaves the existing file unchanged")
    void failedSaveLeavesTheExistingFile() throws IOException {
        Path file = folder.resolve("Apartment 4B balances.txt");
        Files.writeString(file, "keep me");
        assertTrue(folder.toFile().setWritable(false));
        try {
            assertThrows(IOException.class,
                    () -> summary.save(group, LocalDate.of(2026, 12, 14), file));
            assertEquals("keep me", Files.readString(file));
        } finally {
            assertTrue(folder.toFile().setWritable(true));
        }
    }

    private List<Debt> debts() {
        return DebtCalculator.debtsFor(balanceService.balancesFor(group));
    }

    private void assertDebtsMatchTheMainScreen() {
        Map<MemberModel, Long> remaining =
                new java.util.LinkedHashMap<>(balanceService.balancesFor(group));
        for (Debt debt : debts()) {
            remaining.merge(debt.getFrom(), debt.getAmountCents(), Long::sum);
            remaining.merge(debt.getTo(), -debt.getAmountCents(), Long::sum);
        }
        for (long cents : remaining.values()) {
            assertEquals(0L, cents);
        }
    }
}
