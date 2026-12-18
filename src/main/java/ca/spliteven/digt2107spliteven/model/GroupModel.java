package ca.spliteven.digt2107spliteven.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Used to create a group that holds Member Expenses.*/
public class GroupModel {

    private final UUID id;
    private final long creationTime;
    private String name;
    private final List<MemberModel> members = new ArrayList<>();
    // TODO To be linked from ExpenseService:
    private final List<ExpenseModel> expenses = new ArrayList<>();

    public GroupModel(String name) {
        this(UUID.randomUUID(), name);
    }

    public GroupModel(UUID id, String name) {
        if (id == null) {
            throw new IllegalArgumentException("ID cannot be null");
        }
        this.id = id;
        this.creationTime = Instant.now().toEpochMilli();
        this.name = cleanName(name);
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    /** Gives the group a new name. The ID, members and expenses stay the same (FR-020). */
    public void rename(String newName) {
        this.name = cleanName(newName);
    }

    /** Refuses a blank name and drops the spaces around it, so new and renamed groups match. */
    private static String cleanName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Group name cannot be blank");
        }
        return name.strip();
    }

    /** Everyone who has ever been in the group, for balances and past expenses. */
    public List<MemberModel> getMembers() {
        return members;
    }

    /** Only the members who have not been removed (GE-005). */
    public List<MemberModel> getActiveMembers() {
        final List<MemberModel> active = new ArrayList<>();
        for (MemberModel member : members) {
            if (!member.isRemoved()) {
                active.add(member);
            }
        }
        return active;
    }

    public List<ExpenseModel> getExpenses() {
        return expenses;
    }

    public void addMember(MemberModel member) {
        this.members.add(member);
    }

    public void addExpenses(ExpenseModel expenses) {
        this.expenses.add(expenses);
    }

}
