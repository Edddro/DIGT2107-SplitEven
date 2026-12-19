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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpenseFilterTest {

    private MemberModel claire;
    private MemberModel adam;
    private MemberModel francis;
    private ExpenseModel rent;
    private ExpenseModel groceries;
    private ExpenseModel food;
    private List<ExpenseModel> expenses;

    @BeforeEach
    void setUp() {
        claire = new MemberModel("Claire");
        adam = new MemberModel("Adam");
        francis = new MemberModel("Francis");
        rent = expense(claire, Arrays.asList(adam), "Rent", LocalDate.of(2026, 10, 1));
        groceries = expense(adam, Arrays.asList(adam, francis), "Groceries", LocalDate.of(2026, 10, 15));
        food = expense(francis, Arrays.asList(claire, francis), "Food", LocalDate.of(2026, 10, 31));
        expenses = Arrays.asList(rent, groceries, food);
    }

    @Test
    @DisplayName("RS-001 a blank filter keeps every expense in order")
    void blankFilterKeepsEveryExpenseInOrder() {
        assertEquals(expenses, new ExpenseFilter(null, null, null, null).apply(expenses));
        assertEquals(expenses, new ExpenseFilter(null, "   ", null, null).apply(expenses));
    }

    @Test
    @DisplayName("RS-001 member filter keeps expenses that person paid or shares")
    void memberFilterKeepsPayerAndSharers() {
        assertEquals(Arrays.asList(rent, food), filter(claire, null, null, null).apply(expenses));
        assertEquals(Arrays.asList(rent, groceries), filter(adam, null, null, null).apply(expenses));
        assertEquals(Arrays.asList(groceries, food), filter(francis, null, null, null).apply(expenses));
    }

    @Test
    @DisplayName("RS-001 member filter matches the member id, not a same display name")
    void memberFilterMatchesId() {
        MemberModel sameFrancis = new MemberModel(francis.getId(), "Francis");
        MemberModel otherFrancis = new MemberModel(UUID.randomUUID(), "Francis");

        assertEquals(Arrays.asList(groceries, food), filter(sameFrancis, null, null, null).apply(expenses));
        assertTrue(filter(otherFrancis, null, null, null).apply(expenses).isEmpty());
    }

    @Test
    @DisplayName("RS-001 category filter keeps one category")
    void categoryFilterKeepsOneCategory() {
        assertEquals(Arrays.asList(groceries), filter(null, "  Groceries  ", null, null).apply(expenses));
        assertTrue(filter(null, "Transport", null, null).apply(expenses).isEmpty());
    }

    @Test
    @DisplayName("RS-001 date range is inclusive, and an open end still filters")
    void dateRangeIsInclusive() {
        LocalDate from = LocalDate.of(2026, 10, 15);
        LocalDate to = LocalDate.of(2026, 10, 31);

        assertEquals(Arrays.asList(groceries, food), filter(null, null, from, to).apply(expenses));
        assertEquals(Arrays.asList(groceries, food), filter(null, null, from, null).apply(expenses));
        assertEquals(Arrays.asList(rent, groceries), filter(null, null, null, from).apply(expenses));
    }

    @Test
    @DisplayName("TC-059 A reversed date range is refused")
    void tc059_reversedDateRangeIsRefused() {
        ExpenseFilter filter = filter(null, null,
                LocalDate.of(2026, 10, 31), LocalDate.of(2026, 10, 1));

        assertTrue(filter.isRangeInverted());
        assertEquals(expenses, filter.apply(expenses));
        assertEquals(3000L, ExpenseFilter.totalCents(filter.apply(expenses)));
    }

    @Test
    @DisplayName("TC-058 Filters together, then cleared")
    void tc058_filtersTogetherThenCleared() {
        ExpenseFilter filter = filter(francis, "Food",
                LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 31));

        List<ExpenseModel> matched = filter.apply(expenses);
        assertEquals(Arrays.asList(food), matched);
        assertEquals(1000L, ExpenseFilter.totalCents(matched));
        assertTrue(filter(francis, "Food", LocalDate.of(2026, 11, 1), null).apply(expenses).isEmpty());

        List<ExpenseModel> cleared = new ExpenseFilter(null, null, null, null).apply(expenses);
        assertEquals(expenses, cleared);
        assertEquals(3000L, ExpenseFilter.totalCents(cleared));
        assertFalse(new ExpenseFilter(null, null, null, null).isRangeInverted());
    }

    @Test
    @DisplayName("RS-001 filtering a group uses its saved expenses")
    void filteringAGroupUsesItsSavedExpenses() {
        GroupService groupService = new GroupService();
        ExpenseService expenseService = new ExpenseService(groupService);
        GroupModel group = new GroupModel("Apartment 4B");
        group.addMember(claire);
        group.addMember(adam);
        group.addMember(francis);
        groupService.addGroup(group);
        assertTrue(expenseService.add(group, input(claire, "Rent", LocalDate.of(2026, 10, 1))).isValid());
        assertTrue(expenseService.add(group,
                input(adam, "Groceries", LocalDate.of(2026, 10, 15))).isValid());

        List<ExpenseModel> matched = expenseService.expensesFor(group,
                filter(null, "Groceries", null, null));

        assertEquals(1, matched.size());
        assertEquals("Groceries", matched.get(0).getCategory());
        assertEquals(adam, matched.get(0).getPaidBy());
        assertThrows(NullPointerException.class, () -> expenseService.expensesFor(group, null));
    }

    private static ExpenseFilter filter(MemberModel member, String category,
            LocalDate from, LocalDate to) {
        return new ExpenseFilter(member, category, from, to);
    }

    private static ExpenseModel expense(MemberModel payer, List<MemberModel> sharers,
            String category, LocalDate date) {
        return new ExpenseModel(1000L, PaymentMethod.DEBIT, date, category, "", payer, sharers);
    }

    private ExpenseInput input(MemberModel payer, String category, LocalDate date) {
        return new ExpenseInput("10.00", payer, PaymentMethod.DEBIT, date, category, "",
                Arrays.asList(claire, adam, francis));
    }
}
