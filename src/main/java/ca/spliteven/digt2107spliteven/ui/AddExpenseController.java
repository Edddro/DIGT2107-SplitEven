package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.ValidationResult;

import java.io.UncheckedIOException;

/**
 * Wires the Add Expense form to the expense service.
 *
 * 
 */
public class AddExpenseController {

    private final ExpenseService expenseService;
    private final AddExpenseView view;
    private final GroupModel group;

    private ExpenseModel editing;

    private ExpenseModel pendingDelete;

    public AddExpenseController(ExpenseService expenseService,
            AddExpenseView view,
            Navigator navigator,
            GroupModel group) {
        this.expenseService = expenseService;
        this.view = view;
        this.group = group;

        view.setHistory(expenseService.expensesFor(group));

        view.getSaveButton().setOnAction(event -> save());
        view.getCancelButton().setOnAction(event -> navigator.showMain());
        view.getEditButton().setOnAction(event -> startEditing());
        view.getCancelEditButton().setOnAction(event -> stopEditing());
        view.getDeleteButton().setOnAction(event -> askToDelete());
        view.getConfirmDeleteButton().setOnAction(event -> delete());
        view.getKeepButton().setOnAction(event -> cancelDelete());
    }

    private void save() {
        view.clearMessages();

        final boolean wasEditing = editing != null;
        final ValidationResult result;
        try {
            result = wasEditing
                    ? expenseService.update(group, editing, view.readValues())
                    : expenseService.add(group, view.readValues());
        } catch (UncheckedIOException error) {
            view.showSaveError("Could not save expense: " + error.getCause().getMessage());
            return;
        }
        if (!result.isValid()) {
            view.showErrors(result);
            return;
        }

        stopEditing();
        view.setHistory(expenseService.expensesFor(group));
        view.showConfirmation(wasEditing ? "Expense updated." : "Expense saved.");
    }

    private void startEditing() {
        final ExpenseModel selected = view.getSelectedExpense();
        if (selected == null) {
            return;
        }
        editing = selected;
        view.startEditing(selected);
    }

    private void stopEditing() {
        editing = null;
        view.stopEditing();
    }

    private void askToDelete() {
        final ExpenseModel selected = view.getSelectedExpense();
        if (selected == null) {
            return;
        }
        pendingDelete = selected;
        view.clearMessages();
        view.showDeleteConfirmation(selected);
    }

    private void cancelDelete() {
        pendingDelete = null;
        view.hideDeleteConfirmation();
    }

    private void delete() {
        final ExpenseModel expense = pendingDelete;
        cancelDelete();
        if (expense == null) {
            return;
        }
        try {
            if (!expenseService.delete(group, expense)) {
                view.showSaveError(ExpenseService.lockedMessage(
                        ExpenseService.removedMemberIn(group, expense)));
                return;
            }
        } catch (UncheckedIOException error) {
            view.showSaveError("Could not delete expense: " + error.getCause().getMessage());
            return;
        }
        if (editing != null && editing.getId().equals(expense.getId())) {
            stopEditing();
        }
        view.setHistory(expenseService.expensesFor(group));
        view.showConfirmation("Expense deleted.");
    }
}
