package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.service.BalanceService;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.GroupService;
import javafx.scene.layout.BorderPane;

public class Navigator {
    private final BorderPane shell;
    private final GroupService service;
    private final ExpenseService expenseService;
    private final MainView mainView;

    public Navigator(GroupService service, ExpenseService expenseService, BorderPane shell) {
        this.shell = shell;
        this.service = service;
        this.expenseService = expenseService;
        this.mainView = new MainView(new BalanceService(expenseService));
        service.addObserver(mainView);
        new MainController(service, mainView, this); // add this?
    }

    public void showMain() {
        showMain(null);
    }

    /**
     * Returns to the main screen, optionally confirming what just happened
     * (UI-002). Arriving without a confirmation clears any previous one, so a
     * message never outlives the action it describes.
     */
    public void showMain(String confirmation) {
        mainView.update(service);
        if (confirmation == null || confirmation.isEmpty()) {
            mainView.clearConfirmation();
        } else {
            mainView.showConfirmation(confirmation);
        }
        shell.setCenter(mainView.getRoot());
    }

    public void showAddGroup() {
        CreateGroupView view = new CreateGroupView();
        CreateGroupController controller = new CreateGroupController(service, view, this);
        shell.setCenter(view.getRoot());
    }

    public void showAddExpense(GroupModel group) {    // built fresh each time: an empty form
        AddExpenseView view = new AddExpenseView(group);
        new AddExpenseController(expenseService, view, this, group);
        shell.setCenter(view.getRoot());
    }
}
