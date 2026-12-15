package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.Debt;
import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Works out what each member owes (negative) or is owed (positive) (BS-001, FR-011). */
public class BalanceService {

    private final ExpenseService expenseService;

    public BalanceService(ExpenseService expenseService) {
        this.expenseService = Objects.requireNonNull(expenseService);
    }

    /** The current balance, in cents, of every member of the group. */
    public Map<MemberModel, Long> balancesFor(GroupModel group) {
        Objects.requireNonNull(group, "group");
        return calculate(group.getMembers(),
                expenseService.expensesFor(group),
                expenseService.paymentsFor(group));
    }

    public long amountOwed(GroupModel group, MemberModel payer, MemberModel receiver) {
        Objects.requireNonNull(payer, "payer");
        Objects.requireNonNull(receiver, "receiver");
        if (payer.getId().equals(receiver.getId())) {
            return 0L;
        }
        Map<MemberModel, Long> balances = balancesFor(group);
        long payerBalance = balanceOf(balances, payer);
        long receiverBalance = balanceOf(balances, receiver);
        if (payerBalance >= 0 || receiverBalance <= 0) {
            return 0L;
        }
        return Math.min(-payerBalance, receiverBalance);
    }

    public List<Debt> debtsFor(GroupModel group) {
        Objects.requireNonNull(group, "group");
        List<Party> creditors = new ArrayList<>();
        List<Party> debtors = new ArrayList<>();
        int order = 0;
        for (Map.Entry<MemberModel, Long> entry : balancesFor(group).entrySet()) {
            long cents = entry.getValue();
            if (cents > 0) {
                creditors.add(new Party(entry.getKey(), cents, order));
            } else if (cents < 0) {
                debtors.add(new Party(entry.getKey(), cents, order));
            }
            order++;
        }
        creditors.sort(Comparator.comparingLong(Party::remaining).reversed()
                .thenComparingInt(Party::order));
        debtors.sort(Comparator.comparingLong(Party::remaining)
                .thenComparingInt(Party::order));

        List<Debt> debts = new ArrayList<>();
        int creditorIndex = 0;
        int debtorIndex = 0;
        while (creditorIndex < creditors.size() && debtorIndex < debtors.size()) {
            Party creditor = creditors.get(creditorIndex);
            Party debtor = debtors.get(debtorIndex);
            long payment = Math.min(creditor.remaining, -debtor.remaining);
            debts.add(new Debt(debtor.member, creditor.member, payment));
            creditor.remaining -= payment;
            debtor.remaining += payment;
            if (creditor.remaining == 0) {
                creditorIndex++;
            }
            if (debtor.remaining == 0) {
                debtorIndex++;
            }
        }
        return List.copyOf(debts);
    }

    private static long balanceOf(Map<MemberModel, Long> balances, MemberModel member) {
        for (Map.Entry<MemberModel, Long> entry : balances.entrySet()) {
            if (entry.getKey().getId().equals(member.getId())) {
                return entry.getValue();
            }
        }
        return 0L;
    }

    /** Credits each payer, debits each sharer, and applies payments; balances sum to zero. */
    public static Map<MemberModel, Long> calculate(List<MemberModel> members,
            List<ExpenseModel> expenses,
            List<PaymentModel> payments) {
        Map<MemberModel, Long> balances = new LinkedHashMap<>();
        for (MemberModel member : members) {
            balances.put(member, 0L);
        }

        for (ExpenseModel expense : expenses) {
            balances.merge(expense.getPaidBy(), expense.getAmountCents(), Long::sum);
            for (Map.Entry<MemberModel, Long> share : expense.getShares().entrySet()) {
                balances.merge(share.getKey(), -share.getValue(), Long::sum);
            }
        }

        for (PaymentModel payment : payments) {
            balances.merge(payment.getPaidBy(), payment.getAmountCents(), Long::sum);
            balances.merge(payment.getPaidTo(), -payment.getAmountCents(), Long::sum);
        }

        return balances;
    }

    private static final class Party {
        private final MemberModel member;
        private long remaining;
        private final int order;

        private Party(MemberModel member, long remaining, int order) {
            this.member = member;
            this.remaining = remaining;
            this.order = order;
        }

        private long remaining() {
            return remaining;
        }

        private int order() {
            return order;
        }
    }
}
