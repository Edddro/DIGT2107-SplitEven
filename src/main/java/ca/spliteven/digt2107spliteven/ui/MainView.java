package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.service.BalanceService;
import ca.spliteven.digt2107spliteven.service.Debt;
import ca.spliteven.digt2107spliteven.service.DebtCalculator;
import ca.spliteven.digt2107spliteven.service.GroupService;
import ca.spliteven.digt2107spliteven.service.Money;
import ca.spliteven.digt2107spliteven.service.Observer;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Map;

public class MainView implements Observer {

    private final Button addGroup = new Button("Add Group");
    private final Button editGroup = new Button("Edit Group");
    private final Button addExpense = new Button("Add Expense");
    private final Button settleUp = new Button("Settle Up");
    private final Button saveSummary = new Button("Save Balances");
    private final Button summary = new Button("Summary");
    private final Button paymentHistory = new Button("Payment History");
    private final Button expenseHistory = new Button("Expense History");
    private final ObservableList<GroupModel> groups = FXCollections.observableArrayList();
    private final ListView<GroupModel> listView = createListView(groups);
    private final VBox balances = new VBox(12);
    private final VBox whoOwesWhom = new VBox(6);
    private final Label message = new Label();
    private final BalanceService balanceService;
    private final BorderPane root;

    public MainView(BalanceService balanceService) {
        this.balanceService = balanceService;
        final ToolBar toolBar = new ToolBar(
                addGroup,
                editGroup,
                addExpense,
                settleUp,
                saveSummary,
                summary,
                paymentHistory,
                expenseHistory,
                message);

        editGroup.disableProperty().bind(
                listView.getSelectionModel().selectedItemProperty().isNull());
        addExpense.disableProperty().bind(
                listView.getSelectionModel().selectedItemProperty().isNull());
        settleUp.disableProperty().bind(
                listView.getSelectionModel().selectedItemProperty().isNull());
        saveSummary.disableProperty().bind(
                listView.getSelectionModel().selectedItemProperty().isNull());
        summary.disableProperty().bind(
                listView.getSelectionModel().selectedItemProperty().isNull());
        paymentHistory.disableProperty().bind(
                listView.getSelectionModel().selectedItemProperty().isNull());
        expenseHistory.disableProperty().bind(
                listView.getSelectionModel().selectedItemProperty().isNull());
        listView.setPlaceholder(new Label("No groups yet."));
        listView.getSelectionModel().selectedItemProperty().addListener(
                (obs, previous, current) -> showBalances());

        balances.setPadding(new Insets(12));
        whoOwesWhom.setPadding(new Insets(0, 12, 12, 12));

        final BorderPane root = new BorderPane();
        this.root = root;
        root.setTop(toolBar);
        root.setCenter(listView);
        // Scrolls once a big group's balances and debts no longer fit under the group list.
        final ScrollPane balancesScroll = new ScrollPane(new VBox(balances, whoOwesWhom));
        balancesScroll.setFitToWidth(true);
        balancesScroll.setPrefViewportHeight(220);
        root.setBottom(balancesScroll);
    }

    private static ListView<GroupModel> createListView(ObservableList<GroupModel> groups) {
        ListView<GroupModel> listView = new ListView<GroupModel>(groups);
        listView.setCellFactory(p -> new ListCell<GroupModel>() {

                @Override
                protected void updateItem(GroupModel groupModel, boolean empty) {
                    super.updateItem(groupModel, empty);

                    if (groupModel == null || empty) {
                        setText(null);
                    } else {
                        setText(groupModel.getName()
                                + "  (" + groupModel.getActiveMembers().size() + " members)");
                    }
                }
        });
        return listView;
    }

    public Button getAddGroup() {
        return addGroup;
    }

    public Button getEditGroup() {
        return editGroup;
    }

    public Button getAddExpense() {
        return addExpense;
    }

    public Button getSettleUp() {
        return settleUp;
    }

    public Button getSaveSummary() {
        return saveSummary;
    }

    public Button getSummary() {
        return summary;
    }

    public Button getPaymentHistory() {
        return paymentHistory;
    }

    public Button getExpenseHistory() {
        return expenseHistory;
    }

    public GroupModel getSelectedGroup() {
        return listView.getSelectionModel().getSelectedItem();
    }

    public void showConfirmation(String text) {
        message.setStyle("-fx-text-fill: #1b6b32;");
        message.setText(text);
    }

    public void showProblem(String text) {
        message.setStyle("-fx-text-fill: #b3261e;");
        message.setText(text);
    }

    public void clearConfirmation() {
        message.setText("");
    }

    @Override
    public void update(GroupService service) {
        final GroupModel selected = getSelectedGroup();
        groups.setAll(service.getGroups());
        if (selected != null && groups.contains(selected)) {
            listView.getSelectionModel().select(selected);
        } else if (!groups.isEmpty()) {
            listView.getSelectionModel().selectFirst();
        }
        showBalances();
    }

    public BorderPane getRoot() {
        return root;
    }

    public VBox getWhoOwesWhom() {
        return whoOwesWhom;
    }

    /** Lists each current member of the selected group as owed, owing or settled. */
    private void showBalances() {
        balances.getChildren().clear();
        whoOwesWhom.getChildren().clear();
        final GroupModel selected = getSelectedGroup();
        if (selected == null) {
            balances.getChildren().add(new Label("Everyone is settled."));
            return;
        }

        boolean allSettled = true;
        final Map<MemberModel, Long> balancesByMember = balanceService.balancesFor(selected);
        for (Map.Entry<MemberModel, Long> entry : balancesByMember.entrySet()) {
            if (entry.getKey().isRemoved()) {
                // Only settled members can be removed, so hiding them leaves the totals unchanged.
                continue;
            }
            final String name = entry.getKey().getName();
            final long cents = entry.getValue();
            final Label line;
            if (cents > 0) {
                line = new Label(name + " is owed $" + Money.format(cents));
                allSettled = false;
            } else if (cents < 0) {
                line = new Label(name + " owes $" + Money.format(-cents));
                allSettled = false;
            } else {
                line = new Label(name + " is settled up");
            }
            balances.getChildren().add(line);
        }
        if (allSettled) {
            balances.getChildren().add(0, new Label("Everyone is settled."));
        }
        showWhoOwesWhom(balancesByMember);
    }

    private void showWhoOwesWhom(Map<MemberModel, Long> balancesByMember) {
        final List<Debt> debts = DebtCalculator.debtsFor(balancesByMember);
        if (debts.isEmpty()) {
            return;
        }
        final Label heading = new Label("Who owes whom");
        heading.setStyle("-fx-font-weight: bold;");
        whoOwesWhom.getChildren().add(heading);
        for (Debt debt : debts) {
            final Label line = new Label(debt.describe());
            line.getStyleClass().add("debt");
            whoOwesWhom.getChildren().add(line);
        }
    }
}
