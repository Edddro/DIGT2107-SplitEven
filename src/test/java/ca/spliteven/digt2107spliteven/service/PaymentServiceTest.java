package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.model.PaymentModel;
import ca.spliteven.digt2107spliteven.storage.CsvStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentServiceTest {

    private GroupService groupService;
    private ExpenseService expenseService;
    private PaymentService paymentService;
    private BalanceService balanceService;
    private GroupModel group;
    private MemberModel claire;
    private MemberModel adam;
    private MemberModel francis;

    @BeforeEach
    void setUp() {
        groupService = new GroupService();
        expenseService = new ExpenseService(groupService);
        balanceService = new BalanceService(expenseService);
        paymentService = new PaymentService(groupService, balanceService);
        group = new GroupModel("Apartment 4B");
        claire = new MemberModel("Claire");
        adam = new MemberModel("Adam");
        francis = new MemberModel("Francis");
        group.addMember(claire);
        group.addMember(adam);
        group.addMember(francis);
        groupService.addGroup(group);
    }

    private void addSharedExpense() {
        ExpenseInput input = new ExpenseInput("30.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Groceries", "",
                Arrays.asList(claire, adam, francis));
        assertTrue(expenseService.add(group, input).isValid());
    }

    private PaymentInput payment(MemberModel paidBy, MemberModel paidTo,
            PaymentMethod method, String amount) {
        return new PaymentInput(paidBy, paidTo, method, amount);
    }

    @Test
    @DisplayName("TC-052 Record a payment")
    void tc052_recordAPayment() {
        addSharedExpense();

        PaymentValidation result = paymentService.add(group,
                payment(adam, claire, PaymentMethod.E_TRANSFER, "10.00"));

        assertTrue(result.isValid());
        List<PaymentModel> payments = groupService.getPayments(group);
        assertEquals(1, payments.size());
        assertEquals(adam, payments.get(0).getPaidBy());
        assertEquals(claire, payments.get(0).getPaidTo());
        assertEquals(1000L, payments.get(0).getAmountCents());
        assertEquals(PaymentMethod.E_TRANSFER, payments.get(0).getPaymentMethod());

        Map<MemberModel, Long> balances = balanceService.balancesFor(group);
        assertEquals(1000L, balances.get(claire));
        assertEquals(0L, balances.get(adam));
        assertEquals(-1000L, balances.get(francis));
        assertEquals(0L, balanceService.amountOwed(group, adam, claire));
    }

    @Test
    @DisplayName("Paying every debt in full leaves every balance at zero")
    void payingTheExactAmountClearsThatDebt() {
        addSharedExpense();

        assertTrue(paymentService.add(group,
                payment(adam, claire, PaymentMethod.CASH, "10.00")).isValid());
        assertTrue(paymentService.add(group,
                payment(francis, claire, PaymentMethod.CASH, "10.00")).isValid());

        Map<MemberModel, Long> balances = balanceService.balancesFor(group);
        assertEquals(0L, balances.get(claire));
        assertEquals(0L, balances.get(adam));
        assertEquals(0L, balances.get(francis));
    }

    @Test
    @DisplayName("TC-053 A payment above the amount owed is refused")
    void tc053_paymentAboveTheAmountOwedIsRefused() {
        addSharedExpense();
        Map<MemberModel, Long> before = balanceService.balancesFor(group);

        PaymentValidation result = paymentService.add(group,
                payment(adam, claire, PaymentMethod.DEBIT, "15.00"));

        assertFalse(result.isValid());
        assertEquals("Amount cannot be more than $10.00", result.messageFor(PaymentField.AMOUNT));
        assertNull(result.messageFor(PaymentField.PAID_BY));
        assertEquals(0, groupService.getPayments(group).size());
        assertEquals(before, balanceService.balancesFor(group));
    }

    @Test
    @DisplayName("A payment to someone who is not owed is refused")
    void paymentToSomeoneNotOwedIsRefused() {
        addSharedExpense();

        PaymentValidation result = paymentService.add(group,
                payment(adam, francis, PaymentMethod.CASH, "1.00"));

        assertFalse(result.isValid());
        assertEquals("Amount cannot be more than $0.00", result.messageFor(PaymentField.AMOUNT));
        assertEquals(0, groupService.getPayments(group).size());
    }

    @Test
    @DisplayName("The limit follows the debt between that pair")
    void limitFollowsThePair() {
        assertTrue(expenseService.add(group, new ExpenseInput("30.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Groceries", "",
                Arrays.asList(claire, adam, francis))).isValid());
        assertTrue(expenseService.add(group, new ExpenseInput("50.00", adam, PaymentMethod.CREDIT,
                LocalDate.of(2026, 10, 21), "Rent", "",
                Arrays.asList(adam, francis))).isValid());
        assertTrue(expenseService.add(group, new ExpenseInput("12.00", francis, PaymentMethod.CASH,
                LocalDate.of(2026, 10, 22), "Transport", "",
                Arrays.asList(claire, francis))).isValid());

        assertEquals(1500L, balanceService.amountOwed(group, francis, adam));
        assertEquals(1400L, balanceService.amountOwed(group, francis, claire));

        PaymentValidation overAna = paymentService.add(group,
                payment(francis, claire, PaymentMethod.E_TRANSFER, "14.01"));
        assertEquals("Amount cannot be more than $14.00", overAna.messageFor(PaymentField.AMOUNT));
        assertEquals(0, groupService.getPayments(group).size());

        assertTrue(paymentService.add(group,
                payment(francis, claire, PaymentMethod.E_TRANSFER, "14.00")).isValid());
        assertEquals(0L, balanceService.amountOwed(group, francis, claire));
        assertEquals(1500L, balanceService.amountOwed(group, francis, adam));
        assertEquals(0L, balanceService.balancesFor(group).get(claire));
        assertEquals(1500L, balanceService.balancesFor(group).get(adam));
        assertEquals(-1500L, balanceService.balancesFor(group).get(francis));
    }

    @Test
    @DisplayName("A payment needs a method, a receiver, and an amount greater than zero")
    void requiredFieldsAreRefused() {
        addSharedExpense();

        PaymentValidation missingMethod = paymentService.add(group,
                payment(adam, claire, null, "10.00"));
        assertEquals("Choose a payment method", missingMethod.messageFor(PaymentField.PAYMENT_METHOD));

        PaymentValidation missingReceiver = paymentService.add(group,
                payment(adam, null, PaymentMethod.CASH, "10.00"));
        assertEquals("Choose who received the payment.",
                missingReceiver.messageFor(PaymentField.PAID_TO));

        PaymentValidation missingPayer = paymentService.add(group,
                payment(null, claire, PaymentMethod.CASH, "10.00"));
        assertEquals("Choose who paid.", missingPayer.messageFor(PaymentField.PAID_BY));

        PaymentValidation zero = paymentService.add(group,
                payment(adam, claire, PaymentMethod.CASH, "0.00"));
        assertEquals("Amount must be greater than $0.00", zero.messageFor(PaymentField.AMOUNT));

        PaymentValidation blank = paymentService.add(group,
                payment(adam, claire, PaymentMethod.CASH, "  "));
        assertEquals("Enter an amount", blank.messageFor(PaymentField.AMOUNT));

        MemberModel outsider = new MemberModel("Edward");
        PaymentValidation outside = paymentService.add(group,
                payment(outsider, claire, PaymentMethod.CASH, "1.00"));
        assertEquals("That person is not a member of this group.",
                outside.messageFor(PaymentField.PAID_BY));

        assertEquals(0, groupService.getPayments(group).size());
        assertEquals(-1000L, balanceService.balancesFor(group).get(adam));
    }

    @Test
    @DisplayName("A member cannot pay themselves")
    void paymentToSelfIsRefused() {
        addSharedExpense();

        PaymentValidation result = paymentService.add(group,
                payment(adam, adam, PaymentMethod.CASH, "1.00"));

        assertFalse(result.isValid());
        assertEquals("A member cannot pay themselves.", result.messageFor(PaymentField.PAID_TO));
        assertNull(result.messageFor(PaymentField.AMOUNT));
        assertEquals(0, groupService.getPayments(group).size());
    }

    @Test
    @DisplayName("An amount with too many decimal places is refused")
    void amountWithTooManyDecimalPlacesIsRefused() {
        addSharedExpense();

        PaymentValidation tooManyDecimals = paymentService.add(group,
                payment(adam, claire, PaymentMethod.CASH, "1.234"));
        assertEquals("Use at most two decimal places",
                tooManyDecimals.messageFor(PaymentField.AMOUNT));

        PaymentValidation negative = paymentService.add(group,
                payment(adam, claire, PaymentMethod.CASH, "-5.00"));
        assertEquals("Amount must be greater than $0.00", negative.messageFor(PaymentField.AMOUNT));

        PaymentValidation notANumber = paymentService.add(group,
                payment(adam, claire, PaymentMethod.CASH, "abc"));
        assertEquals("Enter a valid amount", notANumber.messageFor(PaymentField.AMOUNT));

        assertEquals(0, groupService.getPayments(group).size());
    }

    @Test
    @DisplayName("A partial payment can still be finished with the same person")
    void partialPaymentCanStillBeFinishedWithTheSamePerson() {
        MemberModel edward = new MemberModel("Edward");
        groupService.addMember(group, edward);

        assertTrue(expenseService.add(group, new ExpenseInput("10.00", francis, PaymentMethod.CASH,
                LocalDate.of(2026, 10, 20), "Groceries", "",
                Arrays.asList(claire))).isValid());
        assertTrue(expenseService.add(group, new ExpenseInput("8.00", edward, PaymentMethod.CASH,
                LocalDate.of(2026, 10, 21), "Rent", "",
                Arrays.asList(adam))).isValid());
        assertTrue(expenseService.add(group, new ExpenseInput("1.00", claire, PaymentMethod.CASH,
                LocalDate.of(2026, 10, 22), "Transport", "",
                Arrays.asList(edward))).isValid());

        assertEquals(900L, balanceService.amountOwed(group, claire, francis));
        assertEquals(700L, balanceService.amountOwed(group, claire, edward));

        PaymentValidation overEdward = paymentService.add(group,
                payment(claire, edward, PaymentMethod.CASH, "7.01"));
        assertEquals("Amount cannot be more than $7.00", overEdward.messageFor(PaymentField.AMOUNT));
        assertEquals(0, groupService.getPayments(group).size());

        assertTrue(paymentService.add(group,
                payment(claire, francis, PaymentMethod.E_TRANSFER, "2.00")).isValid());
        assertEquals(700L, balanceService.amountOwed(group, claire, francis));

        PaymentValidation overRemainder = paymentService.add(group,
                payment(claire, francis, PaymentMethod.E_TRANSFER, "7.01"));
        assertEquals("Amount cannot be more than $7.00",
                overRemainder.messageFor(PaymentField.AMOUNT));

        assertTrue(paymentService.add(group,
                payment(claire, francis, PaymentMethod.E_TRANSFER, "7.00")).isValid());

        Map<MemberModel, Long> balances = balanceService.balancesFor(group);
        assertEquals(0L, balances.get(claire));
        assertEquals(-800L, balances.get(adam));
        assertEquals(100L, balances.get(francis));
        assertEquals(700L, balances.get(edward));
    }

    @Test
    @DisplayName("TC-068 A payment is saved and reloads")
    void tc068_paymentIsSavedAndReloads(@TempDir Path directory) throws IOException {
        GroupService originalGroups = new GroupService(new CsvStorage(directory));
        GroupModel originalGroup = new GroupModel("Apartment 4B");
        MemberModel payer = new MemberModel("Adam");
        MemberModel receiver = new MemberModel("Claire");
        originalGroup.addMember(receiver);
        originalGroup.addMember(payer);
        originalGroup.addMember(new MemberModel("Francis"));
        originalGroups.addGroup(originalGroup);

        ExpenseService originalExpenses = new ExpenseService(originalGroups);
        assertTrue(originalExpenses.add(originalGroup, new ExpenseInput(
                "30.00", receiver, PaymentMethod.DEBIT, LocalDate.of(2026, 10, 20),
                "Groceries", "", originalGroup.getMembers())).isValid());
        BalanceService originalBalances = new BalanceService(originalExpenses);
        PaymentService originalPayments = new PaymentService(originalGroups, originalBalances);
        assertTrue(originalPayments.add(originalGroup,
                new PaymentInput(payer, receiver, PaymentMethod.E_TRANSFER, "10.00")).isValid());

        GroupService reloadedGroups = new GroupService(new CsvStorage(directory));
        GroupModel reloadedGroup = reloadedGroups.getGroups().get(0);
        PaymentModel reloadedPayment = reloadedGroups.getPayments(reloadedGroup).get(0);
        BalanceService reloadedBalances = new BalanceService(new ExpenseService(reloadedGroups));
        Map<MemberModel, Long> balances = reloadedBalances.balancesFor(reloadedGroup);

        assertEquals(payer.getId(), reloadedPayment.getPaidBy().getId());
        assertEquals(receiver.getId(), reloadedPayment.getPaidTo().getId());
        assertEquals(1000L, reloadedPayment.getAmountCents());
        assertEquals(PaymentMethod.E_TRANSFER, reloadedPayment.getPaymentMethod());
        assertEquals(1000L, balances.get(reloadedPayment.getPaidTo()));
        assertEquals(0L, balances.get(reloadedPayment.getPaidBy()));
        assertEquals(-1000L, balanceOf(reloadedGroup, "Francis", balances));
    }

    private long balanceOf(GroupModel group, String name, Map<MemberModel, Long> balances) {
        for (MemberModel member : group.getMembers()) {
            if (member.getName().equals(name)) {
                return balances.get(member);
            }
        }
        throw new AssertionError("missing member " + name);
    }
}
