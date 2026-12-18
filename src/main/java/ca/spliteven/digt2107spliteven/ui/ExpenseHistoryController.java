package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.service.ExpenseFilter;
import ca.spliteven.digt2107spliteven.service.ExpenseService;

public class ExpenseHistoryController {

    private final ExpenseService expenseService;
    private final ExpenseHistoryView view;
    private final GroupModel group;

    public ExpenseHistoryController(ExpenseService expenseService,
            ExpenseHistoryView view,
            Navigator navigator,
            GroupModel group) {
        this.expenseService = expenseService;
        this.view = view;
        this.group = group;

        view.setOnFilterChanged(this::refresh);
        view.getCancelButton().setOnAction(event -> navigator.showMain());
        refresh();
    }

    private void refresh() {
        ExpenseFilter filter = view.readFilter();
        if (filter.isRangeInverted()) {
            view.showDateError("Start date must be on or before the end date.");
            view.setExpenses(expenseService.expensesFor(group));
            return;
        }
        view.showDateError("");
        view.setExpenses(expenseService.expensesFor(group, filter));
    }
}
