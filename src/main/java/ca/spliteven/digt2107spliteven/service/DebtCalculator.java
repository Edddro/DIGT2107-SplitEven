package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.MemberModel;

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
        long total = 0L;
        for (Map.Entry<MemberModel, Long> entry : balances.entrySet()) {
            final long cents = entry.getValue();
            total = Math.addExact(total, cents);
            if (cents < 0) {
                owing.add(new Position(entry.getKey(), -cents));
            } else if (cents > 0) {
                owed.add(new Position(entry.getKey(), cents));
            }
        }
        if (total != 0L) {
            throw new IllegalArgumentException(
                    "Balances must add up to zero, but they add up to " + total + " cents");
        }

        final Comparator<Position> largestFirst =
                Comparator.comparingLong((Position position) -> position.remaining).reversed();
        owing.sort(largestFirst);
        owed.sort(largestFirst);

        final List<Debt> debts = new ArrayList<>();
        int payer = 0;
        int receiver = 0;
        while (payer < owing.size() && receiver < owed.size()) {
            final Position from = owing.get(payer);
            final Position to = owed.get(receiver);
            final long amount = Math.min(from.remaining, to.remaining);
            debts.add(new Debt(from.member, to.member, amount));
            from.remaining -= amount;
            to.remaining -= amount;
            if (from.remaining == 0) {
                payer++;
            }
            if (to.remaining == 0) {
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
        private long remaining;

        private Position(MemberModel member, long remaining) {
            this.member = member;
            this.remaining = remaining;
        }
    }
}
