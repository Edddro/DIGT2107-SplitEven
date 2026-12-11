package ca.spliteven.digt2107spliteven.storage;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.model.PaymentModel;
import ca.spliteven.digt2107spliteven.service.BalanceService;
import ca.spliteven.digt2107spliteven.service.ExpenseInput;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.GroupService;
import ca.spliteven.digt2107spliteven.service.ValidationResult;
import ca.spliteven.digt2107spliteven.service.SplitMethod;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvStorageTest {
    @TempDir
    Path temporaryDirectory;

    private GroupModel createStandardGroup(GroupService groupService) {
        GroupModel group = new GroupModel("Apartment 4B");
        group.addMember(new MemberModel("Claire"));
        group.addMember(new MemberModel("Adam"));
        group.addMember(new MemberModel("Francis"));
        groupService.addGroup(group);
        return group;
    }

    private ExpenseModel addStandardExpense(GroupService groupService, GroupModel group) {
        List<MemberModel> members = group.getMembers();
        ExpenseInput input = new ExpenseInput(
                "45.00",
                members.get(0),
                PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20),
                "Groceries",
                "No Frills run",
                members);
        ExpenseService expenseService = new ExpenseService(groupService);
        ValidationResult result = expenseService.add(group, input);
        assertTrue(result.isValid());
        return expenseService.expensesFor(group).get(0);
    }

    @org.junit.jupiter.api.Test
    @DisplayName("TC-019 Changes are saved straight away")
    void tc019_changesAreSavedStraightAway() throws IOException {
        CsvStorage storage = new CsvStorage(temporaryDirectory);
        GroupService groupService = new GroupService(storage);
        GroupModel group = createStandardGroup(groupService);
        addStandardExpense(groupService, group);

        assertTrue(Files.exists(temporaryDirectory.resolve("groups.csv")));
        assertTrue(Files.exists(temporaryDirectory.resolve("members.csv")));
        assertTrue(Files.exists(temporaryDirectory.resolve("expenses.csv")));
        assertTrue(Files.exists(temporaryDirectory.resolve("payments.csv")));
        GroupService reloadedGroupService = new GroupService(storage);
        GroupModel reloadedGroup = reloadedGroupService.getGroups().get(0);
        assertEquals(1, reloadedGroupService.getGroups().size());
        assertEquals(3, reloadedGroup.getMembers().size());
        assertEquals(1, new ExpenseService(reloadedGroupService).countFor(reloadedGroup));
        assertEquals(4500L, new ExpenseService(reloadedGroupService)
                .expensesFor(reloadedGroup).get(0).getAmountCents());
    }

    @org.junit.jupiter.api.Test
    @DisplayName("TC-020 Data reloads exactly")
    void tc020_dataReloadsExactly() throws IOException {
        CsvStorage storage = new CsvStorage(temporaryDirectory);
        GroupService originalGroupService = new GroupService(storage);
        GroupModel originalGroup = createStandardGroup(originalGroupService);
        List<MemberModel> originalMembers = originalGroup.getMembers();
        ExpenseInput expenseInput = new ExpenseInput(
                "45.00",
                originalMembers.get(0),
                PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20),
                "Groceries",
                "No Frills, \"weekly\" run",
                Arrays.asList(originalMembers.get(0), originalMembers.get(2)));
        assertTrue(new ExpenseService(originalGroupService).add(originalGroup, expenseInput).isValid());
        PaymentModel originalPayment = new PaymentModel(
                originalMembers.get(1), originalMembers.get(0), 1500, PaymentMethod.E_TRANSFER);
        originalGroupService.addPayment(originalGroup, originalPayment);
        ExpenseModel originalExpense = new ExpenseService(originalGroupService)
                .expensesFor(originalGroup).get(0);

        GroupService reloadedGroupService = new GroupService(storage);
        GroupModel reloadedGroup = reloadedGroupService.getGroups().get(0);
        ExpenseModel reloadedExpense = new ExpenseService(reloadedGroupService)
                .expensesFor(reloadedGroup).get(0);
        PaymentModel reloadedPayment = reloadedGroupService
                .getPayments(reloadedGroup).get(0);

        assertEquals(originalGroup.getId(), reloadedGroup.getId());
        assertEquals(originalGroup.getName(), reloadedGroup.getName());
        assertEquals(originalMembers.size(), reloadedGroup.getMembers().size());
        for (int memberIndex = 0; memberIndex < originalMembers.size(); memberIndex++) {
            assertEquals(originalMembers.get(memberIndex).getId(),
                    reloadedGroup.getMembers().get(memberIndex).getId());
            assertEquals(originalMembers.get(memberIndex).getName(),
                    reloadedGroup.getMembers().get(memberIndex).getName());
        }
        assertEquals(originalExpense.getId(), reloadedExpense.getId());
        assertEquals(originalExpense.getCreationTime(), reloadedExpense.getCreationTime());
        assertEquals(originalExpense.getAmountCents(), reloadedExpense.getAmountCents());
        assertEquals(originalExpense.getPaymentMethod(), reloadedExpense.getPaymentMethod());
        assertEquals(originalExpense.getDate(), reloadedExpense.getDate());
        assertEquals(originalExpense.getCategory(), reloadedExpense.getCategory());
        assertEquals(originalExpense.getNote(), reloadedExpense.getNote());
        assertEquals(originalExpense.getPaidBy().getId(), reloadedExpense.getPaidBy().getId());
        assertEquals(2, reloadedExpense.getSharedBy().size());
        assertEquals(originalExpense.getSharedBy().get(0).getId(),
                reloadedExpense.getSharedBy().get(0).getId());
        assertEquals(originalExpense.getSharedBy().get(1).getId(),
                reloadedExpense.getSharedBy().get(1).getId());
        assertEquals(originalPayment.getPaidBy().getId(), reloadedPayment.getPaidBy().getId());
        assertEquals(originalPayment.getPaidTo().getId(), reloadedPayment.getPaidTo().getId());
        assertEquals(originalPayment.getAmountCents(), reloadedPayment.getAmountCents());
        assertEquals(originalPayment.getPaymentMethod(), reloadedPayment.getPaymentMethod());
    }

    @org.junit.jupiter.api.Test
    @DisplayName("TC-064 and TC-075 Saved group changes reload")
    void tc064_tc075_savedGroupChangesReload() throws IOException {
        CsvStorage storage = new CsvStorage(temporaryDirectory);
        GroupService groupService = new GroupService(storage);
        GroupModel group = createStandardGroup(groupService);
        MemberModel edward = new MemberModel("Edward");

        groupService.saveGroupChanges(group, "Unit 12", List.of(edward), List.of());

        GroupModel reloadedGroup = new GroupService(storage).getGroups().get(0);
        assertEquals(group.getId(), reloadedGroup.getId());
        assertEquals("Unit 12", reloadedGroup.getName());
        assertEquals(4, reloadedGroup.getMembers().size());
        assertEquals(edward.getId(), reloadedGroup.getMembers().get(3).getId());
        assertEquals("Edward", reloadedGroup.getMembers().get(3).getName());
    }

    @org.junit.jupiter.api.Test
    @DisplayName("TC-076 A removed member's past expenses stay in the history")
    void tc076_removedMembersPastExpensesStay() throws IOException {
        CsvStorage storage = new CsvStorage(temporaryDirectory);
        GroupService groupService = new GroupService(storage);
        GroupModel group = createStandardGroup(groupService);
        MemberModel claire = group.getMembers().get(0);
        MemberModel adam = group.getMembers().get(1);
        assertTrue(new ExpenseService(groupService).add(group, new ExpenseInput(
                "30.00", claire, PaymentMethod.DEBIT, LocalDate.of(2026, 12, 1),
                "Groceries", "", group.getMembers())).isValid());
        groupService.addPayment(group, new PaymentModel(adam, claire, 1000, PaymentMethod.CASH));

        groupService.saveGroupChanges(group, "Apartment 4B", List.of(), List.of(adam));

        GroupService reloaded = new GroupService(storage);
        GroupModel reloadedGroup = reloaded.getGroups().get(0);
        assertEquals(List.of("Claire", "Francis"), names(reloadedGroup.getActiveMembers()));
        ExpenseService expenses = new ExpenseService(reloaded);
        assertEquals(1, expenses.countFor(reloadedGroup));
        assertEquals(3000L, expenses.expensesFor(reloadedGroup).get(0).getAmountCents());
        assertEquals(List.of("Claire", "Adam", "Francis"),
                names(expenses.expensesFor(reloadedGroup).get(0).getSharedBy()));
        // The calculation keeps Adam at zero; the main screen leaves removed members out.
        assertEquals(List.of(1000L, 0L, -1000L),
                List.copyOf(new BalanceService(expenses).balancesFor(reloadedGroup).values()));
    }

    private static List<String> names(List<MemberModel> members) {
        return members.stream().map(MemberModel::getName).collect(Collectors.toList());
    }

    @org.junit.jupiter.api.Test
    @DisplayName("TC-021 First start with no data")
    void tc021_firstStartWithNoData() throws IOException {
        Path emptyDataDirectory = temporaryDirectory.resolve("empty");
        GroupService groupService = new GroupService(new CsvStorage(emptyDataDirectory));

        assertTrue(groupService.getGroups().isEmpty());
        assertFalse(Files.exists(emptyDataDirectory));
    }

    @org.junit.jupiter.api.Test
    @DisplayName("TC-047 Unequal shares survive reload")
    void tc047_unequalSharesSurviveReload() throws IOException {
        CsvStorage storage = new CsvStorage(temporaryDirectory);
        GroupService service = new GroupService(storage);
        GroupModel group = createStandardGroup(service);
        List<MemberModel> members = group.getMembers();
        ExpenseInput input = new ExpenseInput("10.00", members.get(0), PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Groceries", "", members, SplitMethod.AMOUNT,
                Map.of(members.get(0), "2", members.get(1), "3", members.get(2), "5"));
        assertTrue(new ExpenseService(service).add(group, input).isValid());
        ExpenseInput percentageInput = new ExpenseInput("10.00", members.get(0),
                PaymentMethod.DEBIT, LocalDate.of(2026, 10, 20), "Groceries", "", members,
                SplitMethod.PERCENTAGE,
                Map.of(members.get(0), "50", members.get(1), "30", members.get(2), "20"));
        assertTrue(new ExpenseService(service).add(group, percentageInput).isValid());

        GroupService reloaded = new GroupService(storage);
        GroupModel loadedGroup = reloaded.getGroups().get(0);
        Map<MemberModel, Long> shares = new ExpenseService(reloaded)
                .expensesFor(loadedGroup).get(0).getShares();
        assertEquals(200L, shares.get(loadedGroup.getMembers().get(0)));
        assertEquals(300L, shares.get(loadedGroup.getMembers().get(1)));
        assertEquals(500L, shares.get(loadedGroup.getMembers().get(2)));
        Map<MemberModel, Long> percentageShares = new ExpenseService(reloaded)
                .expensesFor(loadedGroup).get(1).getShares();
        assertEquals(500L, percentageShares.get(loadedGroup.getMembers().get(0)));
        assertEquals(300L, percentageShares.get(loadedGroup.getMembers().get(1)));
        assertEquals(200L, percentageShares.get(loadedGroup.getMembers().get(2)));
    }

    @org.junit.jupiter.api.Test
    @DisplayName("TC-048 Older expenses load as equal splits")
    void tc048_olderExpensesLoadAsEqualSplits() throws IOException {
        CsvStorage storage = new CsvStorage(temporaryDirectory);
        GroupService service = new GroupService(storage);
        GroupModel group = createStandardGroup(service);
        addStandardExpense(service, group);
        Path expenses = temporaryDirectory.resolve("expenses.csv");
        List<String> rows = Files.readAllLines(expenses);
        Files.write(expenses, Arrays.asList(
                rows.get(0).substring(0, rows.get(0).lastIndexOf(',')),
                rows.get(1).substring(0, rows.get(1).lastIndexOf(','))));

        GroupService reloaded = new GroupService(storage);
        GroupModel loadedGroup = reloaded.getGroups().get(0);
        assertEquals(1500L, new ExpenseService(reloaded).expensesFor(loadedGroup).get(0)
                .getShares().get(loadedGroup.getMembers().get(0)));
        assertEquals(1500L, new ExpenseService(reloaded).expensesFor(loadedGroup).get(0)
                .getShares().get(loadedGroup.getMembers().get(1)));
        assertEquals(1500L, new ExpenseService(reloaded).expensesFor(loadedGroup).get(0)
                .getShares().get(loadedGroup.getMembers().get(2)));
    }
}
