package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;

import java.util.*;

/** Records expenses against a group and retrieves its saved expense history. */
public class ExpenseService {
    private final GroupService groupService;
    private final ExpenseValidator validator;

    public ExpenseService(GroupService groupService) {
        this(groupService, new ExpenseValidator());
    }

    public ExpenseService(GroupService groupService, ExpenseValidator validator) {
        this.groupService = Objects.requireNonNull(groupService);
        this.validator = Objects.requireNonNull(validator);
    }

    public ValidationResult add(GroupModel group, ExpenseInput input) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(input, "input");

        ValidationResult result = validator.validate(group, input);
        if (!result.isValid()) {
            return result;
        }

        if (!result.getCalculatedAmountCents().isPresent()) {
            throw new IllegalStateException("A valid expense must have a parsed amount");
        }
        final long amountCents = result.getCalculatedAmountCents().getAsLong();
        if (!result.getCalculatedShares().isPresent()) {
            throw new IllegalStateException("A valid expense must have calculated shares");
        }
        ExpenseModel expense = new ExpenseModel(
                amountCents,
                input.getPaymentMethod(),
                input.getDate(),
                input.getCategory(),
                input.getNote(),
                input.getPaidBy(),
                input.getSharedBy(),
                result.getCalculatedShares().get());

        groupService.addExpense(group, expense);
        return result;
    }

    /**
     * Replaces an expense with an edited version, checked by the same rules as a
     * new one (GE-004, FR-009). The expense keeps its id.
     *
     * @return every failed check, or an empty result once the edit is saved
     */
    public ValidationResult update(GroupModel group, ExpenseModel existing, ExpenseInput input) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(existing, "existing");
        Objects.requireNonNull(input, "input");

        final MemberModel removed = removedMemberIn(group, existing);
        if (removed != null) {
            final ExpenseField field = removed.getId().equals(existing.getPaidBy().getId())
                    ? ExpenseField.PAID_BY
                    : ExpenseField.SHARED_BY;
            return new ValidationResult(List.of(new ValidationError(field, lockedMessage(removed))));
        }

        ValidationResult result = validator.validate(group, input);
        if (!result.isValid()) {
            return result;
        }

        // Reuse what the validator already worked out, as add does (#13).
        final long amountCents = result.getCalculatedAmountCents().orElseThrow(
                () -> new IllegalStateException("A valid expense must have a parsed amount"));
        final Map<MemberModel, Long> shares = result.getCalculatedShares().orElseThrow(
                () -> new IllegalStateException("A valid expense must have calculated shares"));
        ExpenseModel edited = new ExpenseModel(
                existing.getId(),
                existing.getCreationTime(),
                amountCents,
                input.getPaymentMethod(),
                input.getDate(),
                input.getCategory(),
                input.getNote(),
                input.getPaidBy(),
                input.getSharedBy(),
                shares);

        groupService.updateExpense(group, existing, edited);
        return result;
    }

    /**
     * Deletes an expense (GE-004, FR-009). The caller confirms with the user first.
     *
     * @return false, with nothing deleted, when a member of the expense has been removed
     */
    public boolean delete(GroupModel group, ExpenseModel expense) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(expense, "expense");
        if (removedMemberIn(group, expense) != null) {
            return false;
        }
        groupService.deleteExpense(group, expense);
        return true;
    }

    /**
     * The first member of an expense (payer, then sharers) who has since been removed from
     * the group, or null when every one of them is still in it.
     *
     * Such an expense stays in the history as it is (GE-005). Editing or deleting it would
     * move money onto or off a member who no longer shows on the main screen, so their
     * hidden balance would stop being zero.
     */
    public static MemberModel removedMemberIn(GroupModel group, ExpenseModel expense) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(expense, "expense");
        final List<MemberModel> involved = new ArrayList<>();
        involved.add(expense.getPaidBy());
        involved.addAll(expense.getSharedBy());
        for (MemberModel member : involved) {
            if (isRemoved(group, member)) {
                return member;
            }
        }
        return null;
    }

    /** Why an expense with a removed member cannot be edited or deleted. */
    public static String lockedMessage(MemberModel removed) {
        return removed.getName() + " was removed from this group, so this expense can't be"
                + " edited or deleted.";
    }

    /** Looks the member up by id, so a copy loaded from the CSV files still counts. */
    private static boolean isRemoved(GroupModel group, MemberModel member) {
        for (MemberModel candidate : group.getMembers()) {
            if (candidate.getId().equals(member.getId())) {
                return candidate.isRemoved();
            }
        }
        return false;
    }

    /** Every expense recorded against a group, oldest first. */
    public List<ExpenseModel> expensesFor(GroupModel group) {
        Objects.requireNonNull(group, "group");
        return groupService.expensesFor(group);
    }

    public int countFor(GroupModel group) {
        return expensesFor(group).size();
    }

    public List<PaymentModel> paymentsFor(GroupModel group) {
        Objects.requireNonNull(group, "group");
        return groupService.getPayments(group);
    }
}
