package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.service.GroupService;
import javafx.event.ActionEvent;

public class MainController {

    private final GroupService groupService;
    private final Navigator navigator;

    public MainController(GroupService groupService, MainView view, Navigator navigator) {
        groupService.addObserver(view);
        this.groupService = groupService;
        this.navigator = navigator;

        view.getAddGroup().setOnAction(event -> {
            navigator.showAddGroup();
        });

        view.getEditGroup().setOnAction(event -> {
            final GroupModel group = view.getSelectedGroup();
            if (group != null) {
                navigator.showEditGroup(group);
            }
        });

        view.getAddExpense().setOnAction(event -> {
            final GroupModel group = view.getSelectedGroup();
            if (group != null) {
                navigator.showAddExpense(group);
            }
        });

        view.getSettleUp().setOnAction(event -> {
            final GroupModel group = view.getSelectedGroup();
            if (group != null) {
                navigator.showSettleUp(group);
            }
        });

        view.getSaveSummary().setOnAction(event -> {
            final GroupModel group = view.getSelectedGroup();
            if (group != null) {
                navigator.saveBalanceSummary(group);
            }
        });

        view.getSummary().setOnAction(event -> {
            final GroupModel group = view.getSelectedGroup();
            if (group != null) {
                navigator.showSpendingSummary(group);
            }
        });

        view.getPaymentHistory().setOnAction(event -> {
            final GroupModel group = view.getSelectedGroup();
            if (group != null) {
                navigator.showPaymentHistory(group, null);
            }
        });

        view.getExpenseHistory().setOnAction(event -> {
            final GroupModel group = view.getSelectedGroup();
            if (group != null) {
                navigator.showExpenseHistory(group);
            }
        });
    }

}}

}
