package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;
import ca.spliteven.digt2107spliteven.storage.AppDataRepository;
import ca.spliteven.digt2107spliteven.storage.Storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class GroupService {
    private final List<Observer> observers = new ArrayList<>();
    private final AppDataRepository dataRepository;

    /** Creates an in-memory service for tests that do not exercise persistence. */
    public GroupService() {
        this.dataRepository = new AppDataRepository();
    }

    public GroupService(Storage storage) throws IOException {
        this.dataRepository = new AppDataRepository(storage);
    }

    public void addObserver(Observer observer) {
        observers.add(Objects.requireNonNull(observer));
    }

    public void addGroup(GroupModel group) {
        try {
            dataRepository.addGroup(Objects.requireNonNull(group));
        } catch (IOException error) {
            throw new UncheckedIOException("Could not save group", error);
        }
        notifyObservers();
    }

    public void addMember(GroupModel group, MemberModel member) {
        try {
            if (member.getId() == null) {
                throw new IllegalArgumentException("ID cannot be null");
            }
            if (member.getName() == null || member.getName().trim().isEmpty()) {
                throw new IllegalArgumentException("Member name cannot be blank");
            }
            dataRepository.addMember(group, member);
        } catch (IOException error) {
            throw new UncheckedIOException("Could not save group member", error);
        } catch (IllegalArgumentException error) {
            throw error;
        }
        notifyObservers();
    }

    /**
     * Saves the Edit Group screen: the new name, any new members and any removed members,
     * together (FR-020, FR-002, FR-003).
     */
    public void saveGroupChanges(GroupModel group, String newName, List<MemberModel> newMembers,
            List<MemberModel> removedMembers) {
        for (MemberModel member : removedMembers) {
            requireSettled(group, member);
        }
        try {
            dataRepository.updateGroup(group, newName, newMembers, removedMembers);
        } catch (IOException error) {
            throw new UncheckedIOException("Could not save group", error);
        }
        notifyObservers();
    }

    /** Refuses a member who owes or is owed money, and says how much (FR-003). */
    public void requireSettled(GroupModel group, MemberModel member) {
        // The static method, because BalanceService is built on top of this class.
        final long cents = BalanceService.calculate(group.getMembers(), expensesFor(group),
                paymentsFor(group)).getOrDefault(member, 0L);
        if (cents != 0) {
            throw new IllegalArgumentException(member.getName()
                    + (cents < 0 ? " still owes $" : " is still owed $")
                    + Money.format(Math.abs(cents)));
        }
    }

    void addExpense(GroupModel group, ExpenseModel expense) {
        try {
            dataRepository.addExpense(group, expense);
        } catch (IOException error) {
            throw new UncheckedIOException("Could not save expense", error);
        }
        notifyObservers();
    }

    void updateExpense(GroupModel group, ExpenseModel original, ExpenseModel replacement) {
        try {
            dataRepository.updateExpense(group, original, replacement);
        } catch (IOException error) {
            throw new UncheckedIOException("Could not save the edited expense", error);
        }
        notifyObservers();
    }

    void deleteExpense(GroupModel group, ExpenseModel expense) {
        try {
            dataRepository.removeExpense(group, expense);
        } catch (IOException error) {
            throw new UncheckedIOException("Could not delete expense", error);
        }
        notifyObservers();
    }

    public void addPayment(GroupModel group, PaymentModel payment) {
        try {
            dataRepository.addPayment(group, payment);
        } catch (IOException error) {
            throw new UncheckedIOException("Could not save payment", error);
        }
        notifyObservers();
    }

    void updatePayment(GroupModel group, PaymentModel original, PaymentModel replacement) {
        try {
            dataRepository.updatePayment(group, original, replacement);
        } catch (IOException error) {
            throw new UncheckedIOException("Could not save payment", error);
        }
        notifyObservers();
    }

    void deletePayment(GroupModel group, PaymentModel payment) {
        try {
            dataRepository.deletePayment(group, payment);
        } catch (IOException error) {
            throw new UncheckedIOException("Could not delete payment", error);
        }
        notifyObservers();
    }

    /** Every group, in the order they were created. The list cannot be modified. */
    public List<GroupModel> getGroups() {
        return dataRepository.getGroups();
    }

    List<ExpenseModel> expensesFor(GroupModel group) {
        return dataRepository.getExpenses(group);
    }

    List<PaymentModel> paymentsFor(GroupModel group) {
        return dataRepository.getPayments(group);
    }

    public List<PaymentModel> getPayments(GroupModel group) {
        return dataRepository.getPayments(group);
    }

    private void notifyObservers() {
        for (Observer observer : observers) {
            observer.update(this);
        }
    }
}
