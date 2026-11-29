package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;

import java.util.ArrayList;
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
        long owed = 0L;
        for (Debt debt : debtsFrom(balancesFor(group))) {
            if (debt.getFrom().getId().equals(payer.getId())
                    && debt.getTo().getId().equals(receiver.getId())) {
                owed += debt.getAmountCents();
            }
        }
        return owed;
    }

    private static List<Debt> debtsFrom(Map<MemberModel, Long> balances) {
        Map<MemberModel, Long> remaining = new LinkedHashMap<>();
        List<MemberModel> debtors = new ArrayList<>();
        List<MemberModel> creditors = new ArrayList<>();
        for (Map.Entry<MemberModel, Long> entry : balances.entrySet()) {
            long cents = entry.getValue();
            if (cents < 0) {
                debtors.add(entry.getKey());
                remaining.put(entry.getKey(), -cents);
            } else if (cents > 0) {
                creditors.add(entry.getKey());
                remaining.put(entry.getKey(), cents);
            }
        }

        List<Debt> debts = new ArrayList<>();
        while (true) {
            MemberModel debtor = largestRemaining(debtors, remaining);
            MemberModel creditor = largestRemaining(creditors, remaining);
            if (debtor == null || creditor == null) {
                break;
            }
            long payment = Math.min(remaining.get(debtor), remaining.get(creditor));
            debts.add(new Debt(debtor, creditor, payment));
            remaining.put(debtor, remaining.get(debtor) - payment);
            remaining.put(creditor, remaining.get(creditor) - payment);
        }
        return debts;
    }

    private static MemberModel largestRemaining(List<MemberModel> people,
            Map<MemberModel, Long> remaining) {
        MemberModel best = null;
        for (MemberModel person : people) {
            long amount = remaining.get(person);
            if (amount <= 0) {
                continue;
            }
            if (best == null
                    || amount > remaining.get(best)
                    || (amount == remaining.get(best)
                            && person.getName().compareTo(best.getName()) < 0)) {
                best = person;
            }
        }
        return best;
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

    private static final class Debt {
        private final MemberModel from;
        private final MemberModel to;
        private final long amountCents;

        private Debt(MemberModel from, MemberModel to, long amountCents) {
            this.from = from;
            this.to = to;
            this.amountCents = amountCents;
        }

        private MemberModel getFrom() {
            return from;
        }

        private MemberModel getTo() {
            return to;
        }

        private long getAmountCents() {
            return amountCents;
        }
    }
}
