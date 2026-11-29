package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;

import java.util.Objects;

public class PaymentService {

    private final GroupService groupService;
    private final PaymentValidator validator;

    public PaymentService(GroupService groupService, BalanceService balanceService) {
        this(groupService, new PaymentValidator(balanceService));
    }

    public PaymentService(GroupService groupService, PaymentValidator validator) {
        this.groupService = Objects.requireNonNull(groupService);
        this.validator = Objects.requireNonNull(validator);
    }

    public PaymentValidation add(GroupModel group, PaymentInput input) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(input, "input");

        PaymentValidation result = validator.validate(group, input);
        if (!result.isValid()) {
            return result;
        }

        PaymentModel payment = new PaymentModel(
                input.getPaidBy(),
                input.getPaidTo(),
                Money.parseToCents(input.getAmountText()),
                input.getPaymentMethod());
        groupService.addPayment(group, payment);
        return result;
    }
}
