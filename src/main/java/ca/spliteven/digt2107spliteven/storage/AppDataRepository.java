package ca.spliteven.digt2107spliteven.storage;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * Coordinates changes to the in-memory app data and persists each confirmed change.
 * The models hold the data; this repository handles storage and rollback.
 */
public class AppDataRepository {
    private final Storage storage;
    private final AppData appData;

    /** Creates an in-memory repository for tests that do not exercise persistence. */
    public AppDataRepository() {
        this.storage = null;
        this.appData = AppData.empty();
    }

    public AppDataRepository(Storage storage) throws IOException {
        this.storage = Objects.requireNonNull(storage);
        this.appData = storage.load();
    }

    public List<GroupModel> getGroups() {
        return appData.getGroups();
    }

    public List<ExpenseModel> getExpenses(GroupModel group) {
        return appData.getExpenses(group);
    }

    public List<PaymentModel> getPayments(GroupModel group) {
        return appData.getPayments(group);
    }

    public void addGroup(GroupModel group) throws IOException {
        appData.addGroup(Objects.requireNonNull(group));
        saveOrRollback(() -> appData.removeGroup(group));
    }

    public void addMember(GroupModel group, MemberModel member) throws IOException {
        requireKnownGroup(group);
        group.addMember(Objects.requireNonNull(member));
        saveOrRollback(() -> group.getMembers().remove(member));
    }

    /**
     * Renames a group, adds new members and removes others in one save. If the save fails,
     * all three are undone.
     */
    public void updateGroup(GroupModel group, String newName, List<MemberModel> newMembers,
            List<MemberModel> removedMembers) throws IOException {
        requireKnownGroup(group);
        final List<MemberModel> added = List.copyOf(newMembers);   // also refuses null members
        final List<MemberModel> removed = List.copyOf(removedMembers);
        final String oldName = group.getName();
        group.rename(newName);                                     // refuses a blank name before any change
        for (MemberModel member : added) {
            group.addMember(member);
        }
        for (MemberModel member : removed) {
            member.setRemoved(true);
        }
        saveOrRollback(() -> {
            for (MemberModel member : removed) {
                member.setRemoved(false);
            }
            group.getMembers().removeAll(added);
            group.rename(oldName);
        });
    }

    public void addExpense(GroupModel group, ExpenseModel expense) throws IOException {
        requireKnownGroup(group);
        List<ExpenseModel> expenses = appData.expensesFor(group);
        expenses.add(Objects.requireNonNull(expense));
        saveOrRollback(() -> expenses.remove(expense));
    }

    /** Replaces one expense with an edited version (GE-004, FR-009). */
    public void updateExpense(GroupModel group, ExpenseModel original, ExpenseModel replacement)
            throws IOException {
        requireKnownGroup(group);
        Objects.requireNonNull(replacement, "replacement");
        List<ExpenseModel> expenses = appData.expensesFor(group);
        int index = indexOf(expenses, Objects.requireNonNull(original, "original"));
        ExpenseModel replaced = expenses.set(index, replacement);
        saveOrRollback(() -> expenses.set(index, replaced));
    }

    /** Removes an expense from its group (GE-004, FR-009). */
    public void removeExpense(GroupModel group, ExpenseModel expense) throws IOException {
        requireKnownGroup(group);
        List<ExpenseModel> expenses = appData.expensesFor(group);
        int index = indexOf(expenses, Objects.requireNonNull(expense, "expense"));
        ExpenseModel removed = expenses.remove(index);
        saveOrRollback(() -> expenses.add(index, removed));
    }

    private int indexOf(List<ExpenseModel> expenses, ExpenseModel expense) {
        for (int i = 0; i < expenses.size(); i++) {
            if (expenses.get(i).getId().equals(expense.getId())) {
                return i;
            }
        }
        throw new IllegalArgumentException("Expense is not recorded against this group");
    }

    public void addPayment(GroupModel group, PaymentModel payment) throws IOException {
        requireKnownGroup(group);
        List<PaymentModel> payments = appData.paymentsFor(group);
        payments.add(Objects.requireNonNull(payment));
        saveOrRollback(() -> payments.remove(payment));
    }

    public void updatePayment(GroupModel group, PaymentModel original, PaymentModel replacement)
            throws IOException {
        requireKnownGroup(group);
        List<PaymentModel> payments = appData.paymentsFor(group);
        int index = payments.indexOf(Objects.requireNonNull(original));
        if (index < 0) {
            throw new IllegalArgumentException("Payment is not in this group");
        }
        payments.set(index, Objects.requireNonNull(replacement));
        saveOrRollback(new Runnable() {
            @Override
            public void run() {
                payments.set(index, original);
            }
        });
    }

    public void deletePayment(GroupModel group, PaymentModel payment) throws IOException {
        requireKnownGroup(group);
        List<PaymentModel> payments = appData.paymentsFor(group);
        int index = payments.indexOf(Objects.requireNonNull(payment));
        if (index < 0) {
            throw new IllegalArgumentException("Payment is not in this group");
        }
        payments.remove(index);
        saveOrRollback(new Runnable() {
            @Override
            public void run() {
                payments.add(index, payment);
            }
        });
    }

    private void saveOrRollback(Runnable rollback) throws IOException {
        if (storage == null) {
            return;
        }
        try {
            storage.save(appData);
        } catch (IOException error) {
            rollback.run();
            throw error;
        }
    }

    private void requireKnownGroup(GroupModel group) {
        if (!appData.getGroups().contains(Objects.requireNonNull(group))) {
            throw new IllegalArgumentException("Group is not loaded by this controller");
        }
    }
}
