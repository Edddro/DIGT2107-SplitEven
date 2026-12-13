package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;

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
        return amountOwed(group, payer, receiver, null);
    }

    long amountOwed(GroupModel group, MemberModel payer, MemberModel receiver, PaymentModel excluded) {
        Objects.requireNonNull(payer, "payer");
        Objects.requireNonNull(receiver, "receiver");
        if (payer.getId().equals(receiver.getId())) {
            return 0L;
        }
        List<PaymentModel> payments = new java.util.ArrayList<>(expenseService.paymentsFor(group));
        if (excluded != null) {
            payments.remove(excluded);
        }
        Map<MemberModel, Long> balances = calculate(group.getMembers(),
                expenseService.expensesFor(group), payments);
        long payerBalance = balanceOf(balances, payer);
        long receiverBalance = balanceOf(balances, receiver);
        if (payerBalance >= 0 || receiverBalance <= 0) {
            return 0L;
        }
        return Math.min(-payerBalance, receiverBalance);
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
}
