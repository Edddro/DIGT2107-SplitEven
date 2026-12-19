package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;
import ca.spliteven.digt2107spliteven.service.BalanceService;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.GroupService;
import ca.spliteven.digt2107spliteven.service.PaymentService;
import ca.spliteven.digt2107spliteven.service.SpendingSummaryService;
import javafx.scene.layout.BorderPane;

public class Navigator {
    private final BorderPane shell;
    private final GroupService service;
    private final ExpenseService expenseService;
    private final BalanceService balanceService;
    private final PaymentService paymentService;
    private final MainView mainView;

    public Navigator(GroupService service, ExpenseService expenseService, BorderPane shell) {
        this.shell = shell;
        this.service = service;
        this.expenseService = expenseService;
        this.balanceService = new BalanceService(expenseService);
        this.paymentService = new PaymentService(service, balanceService);
        this.mainView = new MainView(balanceService);
        service.addObserver(mainView);
        new MainController(service, mainView, this); // add this?
    }

    public void showMain() {
        showMain(null);
    }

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

    public void showEditGroup(GroupModel group) {
        EditGroupView view = new EditGroupView(group);
        new EditGroupController(service, view, this, group);
        shell.setCenter(view.getRoot());
    }

    public void showAddExpense(GroupModel group) {    // built fresh each time: an empty form
        AddExpenseView view = new AddExpenseView(group);
        new AddExpenseController(expenseService, view, this, group);
        shell.setCenter(view.getRoot());
    }

    public void showSettleUp(GroupModel group) {
        SettleUpView view = new SettleUpView(group);
        new SettleUpController(paymentService, view, this, group);
        shell.setCenter(view.getRoot());
    }

    public void showSpendingSummary(GroupModel group) {
        SpendingSummaryView view = new SpendingSummaryView(group);
        new SpendingSummaryController(new SpendingSummaryService(expenseService), view, this, group);
        shell.setCenter(view.getRoot());
    }

    public void showPaymentHistory(GroupModel group, String confirmation) {
        PaymentHistoryView view = new PaymentHistoryView(group, service.getPayments(group));
        new PaymentHistoryController(paymentService, service, view, this, group);
        if (confirmation != null) {
            view.showConfirmation(confirmation);
        }
        shell.setCenter(view.getRoot());
    }

    public void showEditPayment(GroupModel group, PaymentModel payment) {
        SettleUpView view = new SettleUpView(group, payment);
        new SettleUpController(paymentService, view, this, group, payment);
        shell.setCenter(view.getRoot());
    }

    public void showExpenseHistory(GroupModel group) {
        ExpenseHistoryView view = new ExpenseHistoryView(group);
        new ExpenseHistoryController(expenseService, view, this, group);
        shell.setCenter(view.getRoot());
    }
}
