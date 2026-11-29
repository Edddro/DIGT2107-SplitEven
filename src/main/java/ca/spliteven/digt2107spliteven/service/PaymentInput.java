package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;

public class PaymentInput {

    private final MemberModel paidBy;
    private final MemberModel paidTo;
    private final PaymentMethod paymentMethod;
    private final String amountText;

    public PaymentInput(MemberModel paidBy, MemberModel paidTo,
            PaymentMethod paymentMethod, String amountText) {
        this.paidBy = paidBy;
        this.paidTo = paidTo;
        this.paymentMethod = paymentMethod;
        this.amountText = amountText;
    }

    public MemberModel getPaidBy() {
        return paidBy;
    }

    public MemberModel getPaidTo() {
        return paidTo;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public String getAmountText() {
        return amountText;
    }
}
