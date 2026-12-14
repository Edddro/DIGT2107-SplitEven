package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;

import java.util.*;

/** Records expenses against a group and retrieves its saved expense history. */
public class ExpenseService {
    private final GroupService groupService;
    private final ExpenseValidator validator;

    public ExpenseService(GroupService groupService) {
        this(groupService, new ExpenseValidator());
    }

    public ExpenseService(GroupService groupService, ExpenseValidator validator) {
        this.groupService = Objects.requireNonNull(groupService);
        this.validator = Objects.requireNonNull(validator);
    }

    public ValidationResult add(GroupModel group, ExpenseInput input) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(input, "input");

        ValidationResult result = validator.validate(group, input);
        if (!result.isValid()) {
            return result;
        }

        final long amountCents = Money.parseToCents(input.getAmountText());
        ExpenseModel expense = new ExpenseModel(
                amountCents,
                input.getPaymentMethod(),
                input.getDate(),
                input.getCategory(),
                input.getNote(),
                input.getPaidBy(),
                input.getSharedBy(),
                SplitCalculator.calculate(amountCents,
                        input.getSharedBy(), input.getSplitMethod(), input.getSplitValues()));

        groupService.addExpense(group, expense);
        return result;
    }

    /**
     * Replaces an expense with an edited version, checked by the same rules as a
     * new one (GE-004, FR-009). The expense keeps its id.
     *
     * @return every failed check, or an empty result once the edit is saved
     */
    public ValidationResult update(GroupModel group, ExpenseModel existing, ExpenseInput input) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(existing, "existing");
        Objects.requireNonNull(input, "input");

        ValidationResult result = validator.validate(group, input);
        if (!result.isValid()) {
            return result;
        }

        final long amountCents = Money.parseToCents(input.getAmountText());
        ExpenseModel edited = new ExpenseModel(
                existing.getId(),
                existing.getCreationTime(),
                amountCents,
                input.getPaymentMethod(),
                input.getDate(),
                input.getCategory(),
                input.getNote(),
                input.getPaidBy(),
                input.getSharedBy(),
                SplitCalculator.calculate(amountCents,
                        input.getSharedBy(), input.getSplitMethod(), input.getSplitValues()));

        groupService.updateExpense(group, existing, edited);
        return result;
    }

    /** Deletes an expense (GE-004, FR-009). The caller confirms with the user first. */
    public void delete(GroupModel group, ExpenseModel expense) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(expense, "expense");
        groupService.deleteExpense(group, expense);
    }

    /** Every expense recorded against a group, oldest first. */
    public List<ExpenseModel> expensesFor(GroupModel group) {
        Objects.requireNonNull(group, "group");
        return groupService.expensesFor(group);
    }

    public int countFor(GroupModel group) {
        return expensesFor(group).size();
    }

    public List<PaymentModel> paymentsFor(GroupModel group) {
        Objects.requireNonNull(group, "group");
        return groupService.getPayments(group);
    }
}
