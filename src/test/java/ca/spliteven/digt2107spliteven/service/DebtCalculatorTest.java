package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.model.PaymentModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebtCalculatorTest {

    private MemberModel adam;
    private MemberModel claire;
    private MemberModel francis;
    private List<MemberModel> members;

    @BeforeEach
    void setUp() {
        adam = new MemberModel("Adam");
        claire = new MemberModel("Claire");
        francis = new MemberModel("Francis");
        members = Arrays.asList(adam, claire, francis);
    }

    private ExpenseModel expense(MemberModel paidBy, long amountCents, MemberModel... sharedBy) {
        return new ExpenseModel(amountCents, PaymentMethod.DEBIT,
                LocalDate.of(2026, 12, 14), "Groceries", "",
                paidBy, Arrays.asList(sharedBy));
    }

    private static List<String> describe(List<Debt> debts) {
        List<String> lines = new ArrayList<>();
        for (Debt debt : debts) {
            lines.add(debt.describe());
        }
        return lines;
    }

    private static Map<MemberModel, Long> afterPaying(Map<MemberModel, Long> balances,
            List<Debt> debts) {
        Map<MemberModel, Long> left = new LinkedHashMap<>(balances);
        for (Debt debt : debts) {
            left.merge(debt.getFrom(), debt.getAmountCents(), Long::sum);
            left.merge(debt.getTo(), -debt.getAmountCents(), Long::sum);
        }
        return left;
    }

    @Test
    @DisplayName("TC-051 Who owes whom")
    void tc051_whoOwesWhom() {
        Map<MemberModel, Long> balances = BalanceService.calculate(members,
                Arrays.asList(
                        expense(claire, 3000L, adam, claire, francis),
                        expense(adam, 1200L, adam, francis)),
                Collections.emptyList());

        List<Debt> debts = DebtCalculator.debtsFor(balances);

        assertEquals(Arrays.asList("Adam owes Claire $4.00", "Francis owes Claire $16.00"),
                describe(debts));
        for (long left : afterPaying(balances, debts).values()) {
            assertEquals(0L, left, "paying both should bring every balance to $0.00");
        }
    }

    @Test
    @DisplayName("Members with a zero balance are left out of the list")
    void membersWithZeroBalanceAreLeftOut() {
        Map<MemberModel, Long> balances = BalanceService.calculate(members,
                Collections.singletonList(expense(claire, 2500L, adam)),
                Collections.emptyList());

        List<Debt> debts = DebtCalculator.debtsFor(balances);

        assertEquals(Collections.singletonList("Adam owes Claire $25.00"), describe(debts));
        for (Debt debt : debts) {
            assertFalse(debt.getFrom() == francis || debt.getTo() == francis,
                    "Francis is settled and should not appear");
        }
    }

    @Test
    @DisplayName("Everyone settled gives an empty list")
    void everyoneSettledGivesAnEmptyList() {
        Map<MemberModel, Long> balances = BalanceService.calculate(members,
                Collections.emptyList(), Collections.emptyList());

        assertTrue(DebtCalculator.debtsFor(balances).isEmpty());
    }

    @Test
    @DisplayName("Payments already made shrink the list")
    void paymentsShrinkTheList() {
        Map<MemberModel, Long> balances = BalanceService.calculate(members,
                Collections.singletonList(expense(claire, 3000L, adam, claire, francis)),
                Collections.singletonList(new PaymentModel(adam, claire, 1000L, PaymentMethod.CASH)));

        assertEquals(Collections.singletonList("Francis owes Claire $10.00"),
                describe(DebtCalculator.debtsFor(balances)));
    }

    @Test
    @DisplayName("A member can owe more than one person, and cents are kept exact")
    void oneDebtorCanOweSeveralPeople() {
        Map<MemberModel, Long> balances = BalanceService.calculate(members,
                Arrays.asList(expense(adam, 1001L, francis), expense(claire, 2099L, francis)),
                Collections.emptyList());

        assertEquals(Arrays.asList("Francis owes Adam $10.01", "Francis owes Claire $20.99"),
                describe(DebtCalculator.debtsFor(balances)));
    }

    @Test
    @DisplayName("Paying every listed debt always clears every balance, in at most n - 1 debts")
    void payingEveryDebtAlwaysClearsEveryBalance() {
        List<MemberModel> eight = new ArrayList<>();
        for (int index = 0; index < 8; index++) {
            eight.add(new MemberModel("Member " + index));
        }
        Random random = new Random(2107);
        List<ExpenseModel> expenses = new ArrayList<>();
        for (int round = 0; round < 300; round++) {
            List<MemberModel> sharers = new ArrayList<>();
            for (MemberModel member : eight) {
                if (random.nextBoolean()) {
                    sharers.add(member);
                }
            }
            if (sharers.isEmpty()) {
                sharers.add(eight.get(random.nextInt(eight.size())));
            }
            expenses.add(expense(eight.get(random.nextInt(eight.size())),
                    random.nextInt(50000) + 1, sharers.toArray(new MemberModel[0])));

            Map<MemberModel, Long> balances =
                    BalanceService.calculate(eight, expenses, Collections.emptyList());
            List<Debt> debts = DebtCalculator.debtsFor(balances);

            assertTrue(debts.size() <= eight.size() - 1, "too many debts after expense " + round);
            for (Map.Entry<MemberModel, Long> left : afterPaying(balances, debts).entrySet()) {
                assertEquals(0L, left.getValue(),
                        left.getKey().getName() + " not cleared after expense " + round);
            }
            for (Debt debt : debts) {
                assertTrue(balances.get(debt.getFrom()) < 0, "only members who owe should pay");
                assertTrue(balances.get(debt.getTo()) > 0, "only members who are owed should receive");
            }
        }
    }

    @Test
    @DisplayName("Balances that do not add up to zero are refused")
    void unbalancedBalancesAreRefused() {
        Map<MemberModel, Long> broken = new LinkedHashMap<>();
        broken.put(adam, -500L);
        broken.put(claire, 400L);

        assertThrows(IllegalArgumentException.class, () -> DebtCalculator.debtsFor(broken));
    }

    @Test
    @DisplayName("Very large balances that add up to zero do not overflow")
    void veryLargeBalancesDoNotOverflow() {
        MemberModel diana = new MemberModel("Diana");
        Map<MemberModel, Long> balances = new LinkedHashMap<>();
        balances.put(adam, Long.MAX_VALUE);
        balances.put(claire, Long.MAX_VALUE);
        balances.put(francis, -Long.MAX_VALUE);
        balances.put(diana, -Long.MAX_VALUE);

        List<Debt> debts = DebtCalculator.debtsFor(balances);

        assertEquals(2, debts.size());
        for (Debt debt : debts) {
            assertEquals(Long.MAX_VALUE, debt.getAmountCents());
        }
        for (long left : afterPaying(balances, debts).values()) {
            assertEquals(0L, left, "paying every debt should bring every balance to $0.00");
        }
    }

    @Test
    @DisplayName("The most negative balance a long can hold is still paid in full")
    void mostNegativeBalanceIsPaidInFull() {
        Map<MemberModel, Long> balances = new LinkedHashMap<>();
        balances.put(adam, Long.MAX_VALUE);
        balances.put(claire, Long.MIN_VALUE);
        balances.put(francis, 1L);

        List<Debt> debts = DebtCalculator.debtsFor(balances);

        assertEquals(2, debts.size());
        assertEquals(claire, debts.get(0).getFrom());
        assertEquals(adam, debts.get(0).getTo());
        assertEquals(Long.MAX_VALUE, debts.get(0).getAmountCents());
        assertEquals("Claire owes Francis $0.01", debts.get(1).describe());
    }
}
