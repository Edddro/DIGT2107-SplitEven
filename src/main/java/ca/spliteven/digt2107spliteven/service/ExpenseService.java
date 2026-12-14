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

    /** Every expense recorded against a group, oldest first. */
    public List<ExpenseModel> expensesFor(GroupModel group) {
        Objects.requireNonNull(group, "group");
        return groupService.expensesFor(group);
    }

    public List<ExpenseModel> expensesFor(GroupModel group, ExpenseFilter filter) {
        Objects.requireNonNull(filter, "filter");
        return filter.apply(expensesFor(group));
    }

    public int countFor(GroupModel group) {
        return expensesFor(group).size();
    }

    public List<PaymentModel> paymentsFor(GroupModel group) {
        Objects.requireNonNull(group, "group");
        return groupService.getPayments(group);
    }
}
