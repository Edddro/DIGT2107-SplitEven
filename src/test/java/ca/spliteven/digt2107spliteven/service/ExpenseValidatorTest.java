package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpenseValidatorTest {

    private ExpenseService expenseService;
    private GroupModel group;
    private MemberModel claire;
    private MemberModel adam;
    private MemberModel francis;
    private List<MemberModel> members;

    @BeforeEach
    void setUp() {
        group = new GroupModel("Apartment 4B");
        GroupService groupService = new GroupService();
        groupService.addGroup(group);
        expenseService = new ExpenseService(groupService);
        claire = new MemberModel("Claire");
        adam = new MemberModel("Adam");
        francis = new MemberModel("Francis");
        members = Arrays.asList(claire, adam, francis);
        members.forEach(group::addMember);
    }

    private ExpenseInput validInput(String amount, PaymentMethod paymentMethod, LocalDate date,
            List<MemberModel> sharedBy) {
        return new ExpenseInput(amount, claire, paymentMethod, date, "Groceries", "No Frills run",
                sharedBy);
    }

    @Test
    @DisplayName("TC-011 Missing payment method is refused")
    void tc011_missingPaymentMethodIsRefused() {
        ValidationResult result = expenseService.add(group,
                validInput("25.00", null, LocalDate.of(2026, 10, 20), members));

        assertFalse(result.isValid());
        assertEquals("Choose a payment method",
                result.messageFor(ExpenseField.PAYMENT_METHOD));
        assertNull(result.messageFor(ExpenseField.AMOUNT));
        assertEquals(0, expenseService.countFor(group));
    }

    @Test
    @DisplayName("TC-012 Missing or impossible date is refused")
    void tc012_missingDateIsRefused() {
        ValidationResult result = expenseService.add(group,
                validInput("25.00", PaymentMethod.DEBIT, null, members));

        assertFalse(result.isValid());
        assertEquals("Enter a valid date", result.messageFor(ExpenseField.DATE));
        assertNull(result.messageFor(ExpenseField.AMOUNT));
        assertEquals(0, expenseService.countFor(group));
    }

    @Test
    @DisplayName("TC-013 No sharers is refused")
    void tc013_noSharersIsRefused() {
        ValidationResult result = expenseService.add(group,
                validInput("25.00", PaymentMethod.DEBIT, LocalDate.of(2026, 10, 20),
                        Collections.<MemberModel>emptyList()));

        assertFalse(result.isValid());
        assertEquals("Select at least one member", result.messageFor(ExpenseField.SHARED_BY));
        assertEquals(0, expenseService.countFor(group));
    }

    @Test
    @DisplayName("TC-015 Error messages on the Add Expense form")
    void tc015_errorMessagesAppearForOnlyInvalidFields() {
        ExpenseInput input = validInput("", null, LocalDate.of(2026, 10, 20), members);

        ValidationResult result = expenseService.add(group, input);

        assertFalse(result.isValid());
        assertEquals(2, result.getErrors().size());
        assertEquals("Enter an amount", result.messageFor(ExpenseField.AMOUNT));
        assertEquals("Choose a payment method",
                result.messageFor(ExpenseField.PAYMENT_METHOD));
        assertNull(result.messageFor(ExpenseField.PAID_BY));
        assertNull(result.messageFor(ExpenseField.DATE));
        assertNull(result.messageFor(ExpenseField.CATEGORY));
        assertNull(result.messageFor(ExpenseField.SHARED_BY));
        assertEquals(0, expenseService.countFor(group));
    }

    @Test
    @DisplayName("TC-082 Validation returns the amount and shares it already calculated")
    void tc082_validationReturnsCalculatedAmountAndShares() {
        ExpenseInput input = validInput("10.00", PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), members);

        ValidationResult result = new ExpenseValidator().validate(group, input);

        assertTrue(result.isValid());
        assertEquals(1000L, result.getCalculatedAmountCents().getAsLong());
        assertEquals(Map.of(claire, 334L, adam, 333L, francis, 333L),
                result.getCalculatedShares().get());
    }

    @Test
    @DisplayName("TC-083 Invalid split does not return calculated shares")
    void tc083_invalidSplitDoesNotReturnCalculatedShares() {
        ExpenseInput input = new ExpenseInput("10.00", claire, PaymentMethod.DEBIT,
                LocalDate.of(2026, 10, 20), "Groceries", "No Frills run", members,
                SplitMethod.AMOUNT, Map.of(claire, "2", adam, "3", francis, "4"));

        ValidationResult result = new ExpenseValidator().validate(group, input);

        assertFalse(result.isValid());
        assertEquals("Shares are $1.00 below the total",
                result.messageFor(ExpenseField.SPLIT));
        assertFalse(result.getCalculatedShares().isPresent());
    }
}
