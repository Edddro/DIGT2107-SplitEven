package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;
import ca.spliteven.digt2107spliteven.service.GroupService;
import ca.spliteven.digt2107spliteven.service.PaymentService;

import java.io.UncheckedIOException;
import java.util.function.BooleanSupplier;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;

public class PaymentHistoryController {
    public PaymentHistoryController(PaymentService payments, GroupService groups,
            PaymentHistoryView view, Navigator navigator, GroupModel group) {
        this(payments, groups, view, navigator, group, new BooleanSupplier() {
            @Override
            public boolean getAsBoolean() {
                return view.confirmDelete();
            }
        });
    }

    PaymentHistoryController(PaymentService payments, GroupService groups,
            PaymentHistoryView view, Navigator navigator, GroupModel group, BooleanSupplier confirmDelete) {
        view.getBackButton().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                navigator.showMain();
            }
        });
        view.getEditButton().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                PaymentModel selected = view.getSelectedPayment();
                if (selected != null) {
                    navigator.showEditPayment(group, selected);
                }
            }
        });
        view.getDeleteButton().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                PaymentModel selected = view.getSelectedPayment();
                if (selected == null || !confirmDelete.getAsBoolean()) {
                    return;
                }
                try {
                    payments.delete(group, selected);
                    view.setPayments(groups.getPayments(group));
                    view.showConfirmation("Payment deleted.");
                } catch (UncheckedIOException error) {
                    view.showError("Could not delete payment: " + error.getCause().getMessage());
                } catch (IllegalArgumentException error) {
                    view.showError(error.getMessage());
                }
            }
        });
    }
}
