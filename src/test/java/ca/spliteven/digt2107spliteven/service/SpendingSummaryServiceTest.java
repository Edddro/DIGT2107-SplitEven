package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.model.PaymentModel;
import ca.spliteven.digt2107spliteven.storage.CsvStorage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigInteger;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SpendingSummaryServiceTest {
    @TempDir Path directory;

    @Test
    @DisplayName("TC-060 Totals by category and by member")
    void tc060_summarizesInclusivePeriodUsingPersistedSharesAndOnlySelectedGroup() throws Exception {
        GroupService groups = new GroupService(new CsvStorage(directory));
        GroupModel group = new GroupModel("Home");
        MemberModel claire = new MemberModel("Claire");
        MemberModel adam = new MemberModel("Adam");
        MemberModel francis = new MemberModel("Francis");
        for (MemberModel member : List.of(claire, adam, francis)) {
            group.addMember(member);
        }
        groups.addGroup(group);
        add(groups, group, 3000, "2026-11-01", "Groceries", claire,
                List.of(claire, adam, francis), null);
        add(groups, group, 1200, "2026-11-10", "Transport", adam,
                List.of(adam, francis), null);
        add(groups, group, 4500, "2026-11-30", "Groceries", claire,
                List.of(claire, adam, francis), null);
        add(groups, group, 100, "2026-12-01", "Other", claire, List.of(claire), null);
        groups.addPayment(group, new PaymentModel(adam, claire, 500, PaymentMethod.CASH));
        GroupModel other = new GroupModel("Other");
        other.addMember(new MemberModel("Edward"));
        groups.addGroup(other);
        add(groups, other, 900, "2026-11-10", "Other", other.getMembers().get(0),
                other.getMembers(), null);

        GroupService reloaded = new GroupService(new CsvStorage(directory));
        GroupModel loaded = reloaded.getGroups().get(0);
        SpendingSummaryService.Summary summary = new SpendingSummaryService(new ExpenseService(reloaded))
                .summarize(loaded, LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30")).getSummary();
        assertEquals(BigInteger.valueOf(8700), summary.getTotalCents());
        assertEquals(Map.of("Groceries", BigInteger.valueOf(7500), "Transport", BigInteger.valueOf(1200)),
                summary.getCategoryCents());
        assertEquals(List.of(BigInteger.valueOf(2500), BigInteger.valueOf(3100), BigInteger.valueOf(3100)),
                List.copyOf(summary.getMemberCents().values()));
        assertEquals(4, new ExpenseService(reloaded).countFor(loaded));
    }

    @Test
    @DisplayName("TC-079 Summary handles custom shares, empty periods, and large totals")
    void tc079_handlesCustomSharesEmptyPeriodsAndLargeTotals() {
        GroupService groups = new GroupService();
        GroupModel group = new GroupModel("Home");
        MemberModel claire = new MemberModel("Claire");
        MemberModel adam = new MemberModel("Adam");
        group.addMember(claire);
        group.addMember(adam);
        groups.addGroup(group);
        add(groups, group, Long.MAX_VALUE, "2026-01-01", "Food", claire, List.of(claire, adam),
                Map.of(claire, 1L, adam, Long.MAX_VALUE - 1));
        add(groups, group, 2, "2026-01-01", "Food", claire, List.of(claire), null);
        SpendingSummaryService service = new SpendingSummaryService(new ExpenseService(groups));
        LocalDate day = LocalDate.parse("2026-01-01");
        SpendingSummaryService.Summary summary = service.summarize(group, day, day).getSummary();
        assertEquals(BigInteger.valueOf(Long.MAX_VALUE).add(BigInteger.TWO), summary.getTotalCents());
        assertEquals(summary.getTotalCents(), summary.getCategoryCents().get("Food"));
        assertEquals(BigInteger.valueOf(3), summary.getMemberCents().get(claire));
        assertEquals(BigInteger.valueOf(Long.MAX_VALUE - 1), summary.getMemberCents().get(adam));
        SpendingSummaryService.Summary empty = service.summarize(group, day.plusDays(1), day.plusDays(1)).getSummary();
        assertEquals(BigInteger.ZERO, empty.getTotalCents());
        assertTrue(empty.getCategoryCents().isEmpty());
        assertEquals(Map.of(claire, BigInteger.ZERO, adam, BigInteger.ZERO), empty.getMemberCents());
    }

    @Test
    @DisplayName("TC-061 A period that ends before it starts is refused")
    void tc061_reversedDateRangeIsRefused() {
        SpendingSummaryService service = new SpendingSummaryService(new ExpenseService(new GroupService()));
        GroupModel group = new GroupModel("Home");
        LocalDate day = LocalDate.parse("2026-01-01");
        SpendingSummaryService.SummaryResult result = service.summarize(group, day, day.minusDays(1));
        assertFalse(result.isValid());
        assertNull(result.getStartError());
        assertEquals("End date must be on or after start date.", result.getEndError());
    }

    @Test
    @DisplayName("TC-080 Missing summary dates are refused")
    void tc080_missingSummaryDatesAreRefused() {
        SpendingSummaryService service = new SpendingSummaryService(new ExpenseService(new GroupService()));
        GroupModel group = new GroupModel("Home");
        LocalDate day = LocalDate.parse("2026-01-01");
        SpendingSummaryService.SummaryResult missingStart = service.summarize(group, null, day);
        SpendingSummaryService.SummaryResult missingEnd = service.summarize(group, day, null);
        SpendingSummaryService.SummaryResult missingBoth = service.summarize(group, null, null);
        assertFalse(missingStart.isValid());
        assertFalse(missingEnd.isValid());
        assertFalse(missingBoth.isValid());
        assertEquals("Choose a start date.", missingStart.getStartError());
        assertNull(missingStart.getEndError());
        assertNull(missingEnd.getStartError());
        assertEquals("Choose an end date.", missingEnd.getEndError());
        assertEquals(missingStart.getStartError(), missingBoth.getStartError());
        assertEquals(missingEnd.getEndError(), missingBoth.getEndError());
    }

    private static void add(GroupService groups, GroupModel group, long amount, String date,
            String category, MemberModel payer, List<MemberModel> sharers, Map<MemberModel, Long> shares) {
        ExpenseModel expense = shares == null
                ? new ExpenseModel(amount, PaymentMethod.CASH, LocalDate.parse(date), category, "", payer, sharers)
                : new ExpenseModel(amount, PaymentMethod.CASH, LocalDate.parse(date), category, "", payer, sharers, shares);
        groups.addExpense(group, expense);
    }
}
