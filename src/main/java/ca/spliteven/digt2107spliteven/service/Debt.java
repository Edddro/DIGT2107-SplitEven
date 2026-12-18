package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.MemberModel;

import java.util.Objects;

public final class Debt {

    private final MemberModel from;
    private final MemberModel to;
    private final long amountCents;

    public Debt(MemberModel from, MemberModel to, long amountCents) {
        this.from = Objects.requireNonNull(from, "from");
        this.to = Objects.requireNonNull(to, "to");
        if (amountCents <= 0) {
            throw new IllegalArgumentException("A debt must be greater than zero");
        }
        this.amountCents = amountCents;
    }

    public MemberModel getFrom() {
        return from;
    }

    public MemberModel getTo() {
        return to;
    }

    public long getAmountCents() {
        return amountCents;
    }

    public String describe() {
        return from.getName() + " owes " + to.getName() + " $" + Money.format(amountCents);
    }

    @Override
    public String toString() {
        return describe();
    }
}
