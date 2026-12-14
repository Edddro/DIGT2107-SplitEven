package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;

import java.math.BigInteger;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Summarizes expense amounts and individual shares, without changing stored data. */
public class SpendingSummaryService {
    private final ExpenseService expenses;

    public SpendingSummaryService(ExpenseService expenses) {
        this.expenses = Objects.requireNonNull(expenses);
    }

    public SummaryResult summarize(GroupModel group, LocalDate start, LocalDate end) {
        Objects.requireNonNull(group, "group");
        if (start == null || end == null) {
            return new SummaryResult(null, "Choose both a start and an end date.");
        }
        if (end.isBefore(start)) {
            return new SummaryResult(null, "End date must be on or after start date.");
        }

        Map<String, BigInteger> categories = new LinkedHashMap<>();
        Map<MemberModel, BigInteger> members = new LinkedHashMap<>();
        for (MemberModel member : group.getMembers()) {
            members.put(member, BigInteger.ZERO);
        }
        BigInteger total = BigInteger.ZERO;
        for (ExpenseModel expense : expenses.expensesFor(group)) {
            if (expense.getDate().isBefore(start) || expense.getDate().isAfter(end)) {
                continue;
            }
            BigInteger amount = BigInteger.valueOf(expense.getAmountCents());
            total = total.add(amount);
            String category = expense.getCategory();
            categories.put(category, categories.getOrDefault(category, BigInteger.ZERO).add(amount));
            for (Map.Entry<MemberModel, Long> share : expense.getShares().entrySet()) {
                MemberModel member = share.getKey();
                BigInteger value = BigInteger.valueOf(share.getValue());
                members.put(member, members.getOrDefault(member, BigInteger.ZERO).add(value));
            }
        }
        return new SummaryResult(new Summary(total, categories, members), null);
    }

    public static final class SummaryResult {
        private final Summary summary;
        private final String errorMessage;

        private SummaryResult(Summary summary, String errorMessage) {
            this.summary = summary;
            this.errorMessage = errorMessage;
        }

        public boolean isValid() {
            return errorMessage == null;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public Summary getSummary() {
            if (!isValid()) {
                throw new IllegalStateException("Cannot get an invalid summary.");
            }
            return summary;
        }
    }

    public static final class Summary {
        private final BigInteger totalCents;
        private final Map<String, BigInteger> categoryCents;
        private final Map<MemberModel, BigInteger> memberCents;

        private Summary(BigInteger totalCents, Map<String, BigInteger> categories,
                Map<MemberModel, BigInteger> members) {
            this.totalCents = totalCents;
            this.categoryCents = Collections.unmodifiableMap(new LinkedHashMap<>(categories));
            this.memberCents = Collections.unmodifiableMap(new LinkedHashMap<>(members));
        }

        public BigInteger getTotalCents() {
            return totalCents;
        }

        public Map<String, BigInteger> getCategoryCents() {
            return categoryCents;
        }

        public Map<MemberModel, BigInteger> getMemberCents() {
            return memberCents;
        }
    }
}
