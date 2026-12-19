package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ExpenseFilter {

    private final MemberModel member;
    private final String category;
    private final LocalDate from;
    private final LocalDate to;

    public ExpenseFilter(MemberModel member, String category, LocalDate from, LocalDate to) {
        this.member = member;
        this.category = category == null ? "" : category.trim();
        this.from = from;
        this.to = to;
    }

    public boolean isRangeInverted() {
        return from != null && to != null && from.isAfter(to);
    }

    public List<ExpenseModel> apply(List<ExpenseModel> expenses) {
        Objects.requireNonNull(expenses, "expenses");
        List<ExpenseModel> matches = new ArrayList<>();
        for (ExpenseModel expense : expenses) {
            if (matches(expense)) {
                matches.add(expense);
            }
        }
        return List.copyOf(matches);
    }

    public static long totalCents(List<ExpenseModel> expenses) {
        Objects.requireNonNull(expenses, "expenses");
        long total = 0L;
        for (ExpenseModel expense : expenses) {
            total += expense.getAmountCents();
        }
        return total;
    }

    public boolean matches(ExpenseModel expense) {
        Objects.requireNonNull(expense, "expense");
        if (member != null && !involves(expense, member)) {
            return false;
        }
        if (!category.isEmpty() && !category.equals(expense.getCategory())) {
            return false;
        }
        // An inverted range is refused by the screen, so it is not used as a date bound.
        if (isRangeInverted()) {
            return true;
        }
        LocalDate date = expense.getDate();
        if (from != null && date.isBefore(from)) {
            return false;
        }
        if (to != null && date.isAfter(to)) {
            return false;
        }
        return true;
    }

    private static boolean involves(ExpenseModel expense, MemberModel member) {
        if (samePerson(expense.getPaidBy(), member)) {
            return true;
        }
        for (MemberModel sharer : expense.getSharedBy()) {
            if (samePerson(sharer, member)) {
                return true;
            }
        }
        return false;
    }

    private static boolean samePerson(MemberModel left, MemberModel right) {
        return left.getId().equals(right.getId());
    }
}
