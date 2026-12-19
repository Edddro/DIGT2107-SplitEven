package ca.spliteven.digt2107spliteven.model;

/** Money paid by one member to another to settle a debt, in whole cents. */
public class PaymentModel {

    private final MemberModel paidBy;
    private final MemberModel paidTo;
    private final long amountCents;
    private final PaymentMethod paymentMethod;

    public PaymentModel(MemberModel paidBy, MemberModel paidTo, long amountCents,
            PaymentMethod paymentMethod) {
        if (paidBy == null || paidTo == null) {
            throw new IllegalArgumentException("A payment needs a payer and a receiver");
        }
        if (paidBy == paidTo) {
            throw new IllegalArgumentException("A member cannot pay themselves");
        }
        if (amountCents <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (paymentMethod == null) {
            throw new IllegalArgumentException("Payment method cannot be null");
        }
        this.paidBy = paidBy;
        this.paidTo = paidTo;
        this.amountCents = amountCents;
        this.paymentMethod = paymentMethod;
    }

    public MemberModel getPaidBy() {
        return paidBy;
    }

    public MemberModel getPaidTo() {
        return paidTo;
    }

    public boolean hasRemovedMember() {
        return paidBy.isRemoved() || paidTo.isRemoved();
    }

    public long getAmountCents() {
        return amountCents;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }
}
