package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.MemberModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

/**
 * The outcome of checking one Add Expense submission.
 *
 * <p>Every failed check is collected rather than stopping at the first, so the
 * user can see everything that needs fixing in one go.</p>
 */
public class ValidationResult {

    private final List<ValidationError> errors;
    private final Long amountCents;
    private final Map<MemberModel, Long> shares;

    public ValidationResult(List<ValidationError> errors) {
        this(errors, null, null);
    }

    ValidationResult(List<ValidationError> errors, Long amountCents,
            Map<MemberModel, Long> shares) {
        this.errors = Collections.unmodifiableList(new ArrayList<>(errors));
        this.amountCents = amountCents;
        if (shares == null) {
            this.shares = null;
        } else {
            this.shares = Collections.unmodifiableMap(new LinkedHashMap<>(shares));
        }
    }

    /** True when nothing failed and the expense can be saved. */
    public boolean isValid() {
        return errors.isEmpty();
    }

    public List<ValidationError> getErrors() {
        return errors;
    }

    /** The parsed amount when validation could parse it. */
    public OptionalLong getCalculatedAmountCents() {
        if (amountCents == null) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(amountCents);
    }

    /** The calculated split when validation could calculate it. */
    public Optional<Map<MemberModel, Long>> getCalculatedShares() {
        if (shares == null) {
            return Optional.empty();
        }
        return Optional.of(shares);
    }

    /** The message for a field, or null when that field passed its checks. */
    public String messageFor(ExpenseField field) {
        for (ValidationError error : errors) {
            if (error.getField() == field) {
                return error.getMessage();
            }
        }
        return null;
    }
}
