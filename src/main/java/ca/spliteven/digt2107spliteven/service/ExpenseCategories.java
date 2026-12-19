package ca.spliteven.digt2107spliteven.service;

import java.util.List;

/** The expense categories offered when recording and filtering expenses. */
public final class ExpenseCategories {

    private static final List<String> ALL = List.of(
            "Food", "Groceries", "Rent", "Utilities", "Transport", "Entertainment", "Other");

    private ExpenseCategories() {
    }

    public static List<String> all() {
        return ALL;
    }
}
