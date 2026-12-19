package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Checks an Add Expense submission before anything is saved.
 *
 * The rules:
 * 
 * the amount is greater than zero, and is money this app can store exactly
 * 
 * a payment method is chosen
 * the date is filled in
 * at least one member shares the expense
 * a payer is chosen, and both the payer and the sharers belong to the
 * group
 * a category is chosen, which RS-002 later totals spending by
 * 
 */
public class ExpenseValidator {

    /**
     * Checks one submission against the group it would be saved into.
     *
     * @return every failed check, or an empty result when the expense is good to
     *         save
     */
    public ValidationResult validate(GroupModel group, ExpenseInput input) {
        List<ValidationError> errors = new ArrayList<>();

        Long amountCents = checkAmount(input, errors);
        checkPaidBy(group, input, errors);
        checkPaymentMethod(input, errors);
        checkDate(input, errors);
        checkCategory(input, errors);
        checkSharedBy(group, input, errors);

        Map<MemberModel, Long> shares = null;
        boolean canCheckSplit = true;
        for (ValidationError error : errors) {
            if (error.getField() == ExpenseField.AMOUNT || error.getField() == ExpenseField.SHARED_BY) {
                canCheckSplit = false;
                break;
            }
        }
        if (canCheckSplit) {
            try {
                shares = SplitCalculator.calculate(amountCents,
                        input.getSharedBy(), input.getSplitMethod(), input.getSplitValues());
            } catch (IllegalArgumentException invalidSplit) {
                errors.add(new ValidationError(ExpenseField.SPLIT, invalidSplit.getMessage()));
            }
        }
        return new ValidationResult(errors, amountCents, shares);
    }

    private Long checkAmount(ExpenseInput input, List<ValidationError> errors) {
        String amountText = input.getAmountText();
        if (amountText == null || amountText.trim().isEmpty()) {
            errors.add(new ValidationError(ExpenseField.AMOUNT, "Enter an amount"));
            return null;
        }
        if (!Money.isValidAmount(amountText)) {
            String message;
            if (Money.isNegative(amountText)) {
                message = "Amount must be greater than $0.00";
            } else if (Money.hasTooManyDecimals(amountText)) {
                message = "Use at most two decimal places";
            } else if (Money.hasMisplacedComma(amountText)) {
                message = "Put commas between groups of three digits, like 1,000.00";
            } else {
                message = "Enter a valid amount";
            }
            errors.add(new ValidationError(ExpenseField.AMOUNT, message));
            return null;
        }
        long cents;
        try {
            cents = Money.parseToCents(amountText);
        } catch (ArithmeticException tooBig) {
            cents = Long.MAX_VALUE; // too big for a long, so certainly over the maximum
        }
        if (cents > Money.MAX_AMOUNT_CENTS) {
            errors.add(new ValidationError(ExpenseField.AMOUNT,
                    "Amount cannot be more than $" + Money.format(Money.MAX_AMOUNT_CENTS)));
            return null;
        }
        if (cents <= 0) {
            errors.add(new ValidationError(ExpenseField.AMOUNT,
                    "Amount must be greater than $0.00"));
            return null;
        }
        return cents;
    }

    private void checkPaidBy(GroupModel group, ExpenseInput input, List<ValidationError> errors) {
        MemberModel paidBy = input.getPaidBy();
        if (paidBy == null) {
            errors.add(new ValidationError(ExpenseField.PAID_BY, "Choose who paid."));
        } else if (!isInGroup(group, paidBy)) {
            errors.add(new ValidationError(ExpenseField.PAID_BY,
                    "That person is not a member of this group."));
        }
    }

    private void checkPaymentMethod(ExpenseInput input, List<ValidationError> errors) {
        if (input.getPaymentMethod() == null) {
            errors.add(new ValidationError(ExpenseField.PAYMENT_METHOD, "Choose a payment method"));
        }
    }

    private void checkDate(ExpenseInput input, List<ValidationError> errors) {
        if (input.getDate() == null) {
            errors.add(new ValidationError(ExpenseField.DATE, "Enter a valid date"));
        }
    }

    private void checkCategory(ExpenseInput input, List<ValidationError> errors) {
        String category = input.getCategory();
        if (category == null || category.trim().isEmpty()) {
            errors.add(new ValidationError(ExpenseField.CATEGORY, "Choose a category."));
        }
    }

    private void checkSharedBy(GroupModel group, ExpenseInput input, List<ValidationError> errors) {
        List<MemberModel> sharedBy = input.getSharedBy();
        if (sharedBy == null || sharedBy.isEmpty()) {
            errors.add(new ValidationError(ExpenseField.SHARED_BY, "Select at least one member"));
            return;
        }
        Set<UUID> memberIds = new HashSet<>();
        for (MemberModel member : sharedBy) {
            if (member == null || !isInGroup(group, member)) {
                errors.add(new ValidationError(ExpenseField.SHARED_BY,
                        "Everyone sharing the expense must be a member of this group."));
                return;
            }
            if (!memberIds.add(member.getId())) {
                errors.add(new ValidationError(ExpenseField.SHARED_BY,
                        "A member can only be selected once."));
                return;
            }
        }
    }

    private boolean isInGroup(GroupModel group, MemberModel member) {
        if (group == null) {
            return false;
        }
        for (MemberModel candidate : group.getActiveMembers()) {
            if (candidate.getId().equals(member.getId())) {
                return true;
            }
        }
        return false;
    }
}
