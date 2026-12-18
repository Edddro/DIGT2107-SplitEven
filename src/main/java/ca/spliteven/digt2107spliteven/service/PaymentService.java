package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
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

        groupService.addPayment(group, createPayment(group, input));
        return result;
    }

    public PaymentValidation update(GroupModel group, PaymentModel original, PaymentInput input) {
        requirePayment(group, original);
        Objects.requireNonNull(input, "input");
        PaymentValidation result = validator.validate(group, input, original);
        if (result.isValid()) {
            groupService.updatePayment(group, original, createPayment(group, input));
        }
        return result;
    }

    public void delete(GroupModel group, PaymentModel payment) {
        requirePayment(group, payment);
        groupService.deletePayment(group, payment);
    }

    private void requirePayment(GroupModel group, PaymentModel payment) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(payment, "payment");
        if (!groupService.getGroups().contains(group)
                || !groupService.getPayments(group).contains(payment)) {
            throw new IllegalArgumentException("Payment is not in this group");
        }
        if (payment.hasRemovedMember()) {
            throw new IllegalArgumentException("Payments involving removed members cannot be edited or deleted.");
        }
    }

    private PaymentModel createPayment(GroupModel group, PaymentInput input) {
        return new PaymentModel(memberInGroup(group, input.getPaidBy()),
                memberInGroup(group, input.getPaidTo()),
                Money.parseToCents(input.getAmountText()), input.getPaymentMethod());
    }

    private MemberModel memberInGroup(GroupModel group, MemberModel member) {
        for (MemberModel candidate : group.getMembers()) {
            if (candidate.getId().equals(member.getId())) {
                return candidate;
            }
        }
        throw new IllegalArgumentException("Member is not in group");
    }
}
