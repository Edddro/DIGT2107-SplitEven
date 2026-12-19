package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;
import ca.spliteven.digt2107spliteven.service.BalanceService;
import ca.spliteven.digt2107spliteven.service.BalanceSummaryService;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.GroupService;
import ca.spliteven.digt2107spliteven.service.PaymentService;
import ca.spliteven.digt2107spliteven.service.SpendingSummaryService;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;

public class Navigator {
    private final BorderPane shell;
    private final GroupService service;
    private final ExpenseService expenseService;
    private final BalanceService balanceService;
    private final BalanceSummaryService balanceSummary;
    private final PaymentService paymentService;
    private final MainView mainView;

    public Navigator(GroupService service, ExpenseService expenseService, BorderPane shell) {
        this.shell = shell;
        this.service = service;
        this.expenseService = expenseService;
        this.balanceService = new BalanceService(expenseService);
        this.balanceSummary = new BalanceSummaryService(balanceService);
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

    public void showAddExpense(GroupModel group) { // built fresh each time: an empty form
        AddExpenseView view = new AddExpenseView(group);
        new AddExpenseController(expenseService, view, this, group);
        shell.setCenter(view.getRoot());
    }

    public void showSettleUp(GroupModel group) {
        SettleUpView view = new SettleUpView(group);
        new SettleUpController(paymentService, view, this, group);
        shell.setCenter(view.getRoot());
    }

    public void saveBalanceSummary(GroupModel group) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Balances");
        chooser.setInitialFileName(summaryFileName(group));
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Text files", "*.txt"));
        Window owner = shell.getScene() == null ? null : shell.getScene().getWindow();
        File chosen = chooser.showSaveDialog(owner);
        try {
            if (!balanceSummary.save(group, LocalDate.now(),
                    chosen == null ? null : chosen.toPath())) {
                return;
            }
        } catch (IOException error) {
            mainView.update(service);
            mainView.showProblem("Could not save balances: " + error.getMessage());
            shell.setCenter(mainView.getRoot());
            return;
        }
        showMain("Balances saved to " + chosen.getAbsolutePath());
    }

    public void showSpendingSummary(GroupModel group) {
        SpendingSummaryView view = new SpendingSummaryView(group);
        new SpendingSummaryController(new SpendingSummaryService(expenseService), view, this, group);
        shell.setCenter(view.getRoot());
    }

    private static String summaryFileName(GroupModel group) {
        String name = group.getName().trim().replaceAll("[\\\\/:*?\"<>|\\r\\n]", " ");
        name = name.replaceAll(" +", " ").trim();
        if (name.isEmpty()) {
            name = "balances";
        }
        return name + " balances.txt";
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
