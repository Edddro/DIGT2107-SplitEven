package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.MemberModel;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class DebtCalculator {

    private DebtCalculator() {
    }

    public static List<Debt> debtsFor(Map<MemberModel, Long> balances) {
        Objects.requireNonNull(balances, "balances");

        final List<MemberModel> order = new ArrayList<>(balances.keySet());
        final List<Position> owing = new ArrayList<>();
        final List<Position> owed = new ArrayList<>();
        // BigInteger, so very large balances cannot overflow the total or a negated balance.
        BigInteger total = BigInteger.ZERO;
        for (Map.Entry<MemberModel, Long> entry : balances.entrySet()) {
            final BigInteger cents = BigInteger.valueOf(entry.getValue());
            total = total.add(cents);
            if (cents.signum() < 0) {
                owing.add(new Position(entry.getKey(), cents.negate()));
            } else if (cents.signum() > 0) {
                owed.add(new Position(entry.getKey(), cents));
            }
        }
        if (total.signum() != 0) {
            throw new IllegalArgumentException(
                    "Balances must add up to zero, but they add up to " + total + " cents");
        }

        final Comparator<Position> largestFirst =
                Comparator.comparing((Position position) -> position.remaining).reversed();
        owing.sort(largestFirst);
        owed.sort(largestFirst);

        final List<Debt> debts = new ArrayList<>();
        int payer = 0;
        int receiver = 0;
        while (payer < owing.size() && receiver < owed.size()) {
            final Position from = owing.get(payer);
            final Position to = owed.get(receiver);
            // Never more than one member's balance, so it always fits back in a long.
            final BigInteger amount = from.remaining.min(to.remaining);
            debts.add(new Debt(from.member, to.member, amount.longValueExact()));
            from.remaining = from.remaining.subtract(amount);
            to.remaining = to.remaining.subtract(amount);
            if (from.remaining.signum() == 0) {
                payer++;
            }
            if (to.remaining.signum() == 0) {
                receiver++;
            }
        }

        debts.sort(Comparator
                .comparingInt((Debt debt) -> order.indexOf(debt.getFrom()))
                .thenComparingInt(debt -> order.indexOf(debt.getTo())));
        return debts;
    }

    private static final class Position {
        private final MemberModel member;
        private BigInteger remaining;

        private Position(MemberModel member, BigInteger remaining) {
            this.member = member;
            this.remaining = remaining;
        }
    }
}
