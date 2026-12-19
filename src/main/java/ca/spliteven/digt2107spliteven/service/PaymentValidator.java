package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class PaymentValidator {

    private final BalanceService balanceService;

    public PaymentValidator(BalanceService balanceService) {
        this.balanceService = Objects.requireNonNull(balanceService);
    }

    public PaymentValidation validate(GroupModel group, PaymentInput input) {
        return validate(group, input, null);
    }

    PaymentValidation validate(GroupModel group, PaymentInput input, PaymentModel excluded) {
        List<PaymentError> errors = new ArrayList<>();
        boolean peopleOk = checkPeople(group, input, errors);
        checkPaymentMethod(input, errors);
        boolean amountOk = checkAmount(input, errors);
        if (peopleOk && amountOk) {
            checkWithinDebt(group, input, excluded, errors);
        }
        return new PaymentValidation(errors);
    }

    private boolean checkPeople(GroupModel group, PaymentInput input, List<PaymentError> errors) {
        MemberModel paidBy = input.getPaidBy();
        MemberModel paidTo = input.getPaidTo();
        boolean payerOk = true;
        boolean receiverOk = true;

        if (paidBy == null) {
            errors.add(new PaymentError(PaymentField.PAID_BY, "Choose who paid."));
            payerOk = false;
        } else if (!isInGroup(group, paidBy)) {
            errors.add(new PaymentError(PaymentField.PAID_BY,
                    "That person is not a member of this group."));
            payerOk = false;
        }

        if (paidTo == null) {
            errors.add(new PaymentError(PaymentField.PAID_TO, "Choose who received the payment."));
            receiverOk = false;
        } else if (!isInGroup(group, paidTo)) {
            errors.add(new PaymentError(PaymentField.PAID_TO,
                    "That person is not a member of this group."));
            receiverOk = false;
        }

        if (payerOk && receiverOk && paidBy.getId().equals(paidTo.getId())) {
            errors.add(new PaymentError(PaymentField.PAID_TO, "A member cannot pay themselves."));
            return false;
        }
        return payerOk && receiverOk;
    }

    private void checkPaymentMethod(PaymentInput input, List<PaymentError> errors) {
        if (input.getPaymentMethod() == null) {
            errors.add(new PaymentError(PaymentField.PAYMENT_METHOD, "Choose a payment method"));
        }
    }

    private boolean checkAmount(PaymentInput input, List<PaymentError> errors) {
        String amountText = input.getAmountText();
        if (amountText == null || amountText.trim().isEmpty()) {
            errors.add(new PaymentError(PaymentField.AMOUNT, "Enter an amount"));
            return false;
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
            errors.add(new PaymentError(PaymentField.AMOUNT, message));
            return false;
        }
        long cents;
        try {
            cents = Money.parseToCents(amountText);
        } catch (ArithmeticException tooBig) {
            cents = Long.MAX_VALUE;   // too big for a long, so certainly over the maximum
        }
        if (cents > Money.MAX_AMOUNT_CENTS) {
            errors.add(new PaymentError(PaymentField.AMOUNT,
                    "Amount cannot be more than $" + Money.format(Money.MAX_AMOUNT_CENTS)));
            return false;
        }
        if (cents <= 0) {
            errors.add(new PaymentError(PaymentField.AMOUNT, "Amount must be greater than $0.00"));
            return false;
        }
        return true;
    }

    private void checkWithinDebt(GroupModel group, PaymentInput input, PaymentModel excluded,
            List<PaymentError> errors) {
        long cents = Money.parseToCents(input.getAmountText());
        long maximum = balanceService.amountOwed(group, input.getPaidBy(), input.getPaidTo(), excluded);
        if (cents > maximum) {
            errors.add(new PaymentError(PaymentField.AMOUNT,
                    "Amount cannot be more than $" + Money.format(maximum)));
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
