package ca.spliteven.digt2107spliteven.model;

public final class Debt {

    private final MemberModel debtor;
    private final MemberModel creditor;
    private final long amountCents;

    public Debt(MemberModel debtor, MemberModel creditor, long amountCents) {
        if (debtor == null || creditor == null) {
            throw new IllegalArgumentException("A debt needs a debtor and a creditor");
        }
        if (debtor.getId().equals(creditor.getId())) {
            throw new IllegalArgumentException("A member cannot owe themselves");
        }
        if (amountCents <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        this.debtor = debtor;
        this.creditor = creditor;
        this.amountCents = amountCents;
    }

    public MemberModel getDebtor() {
        return debtor;
    }

    public MemberModel getCreditor() {
        return creditor;
    }

    public long getAmountCents() {
        return amountCents;
    }
}
