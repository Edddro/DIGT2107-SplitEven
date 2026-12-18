package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;
import ca.spliteven.digt2107spliteven.service.PaymentService;
import ca.spliteven.digt2107spliteven.service.PaymentValidation;

import java.io.UncheckedIOException;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;

public class SettleUpController {

    private final PaymentService paymentService;
    private final SettleUpView view;
    private final GroupModel group;
    private final PaymentModel payment;
    private final Navigator navigator;

    public SettleUpController(PaymentService paymentService,
            SettleUpView view,
            Navigator navigator,
            GroupModel group) {
        this(paymentService, view, navigator, group, null);
    }

    public SettleUpController(PaymentService paymentService, SettleUpView view,
            Navigator navigator, GroupModel group, PaymentModel payment) {
        this.paymentService = paymentService;
        this.view = view;
        this.group = group;
        this.payment = payment;
        this.navigator = navigator;

        view.getSaveButton().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                save();
            }
        });
        view.getCancelButton().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                if (payment == null) {
                    navigator.showMain();
                } else {
                    navigator.showPaymentHistory(group, null);
                }
            }
        });
    }

    private void save() {
        view.clearMessages();
        final PaymentValidation result;
        try {
            result = payment == null ? paymentService.add(group, view.readValues())
                    : paymentService.update(group, payment, view.readValues());
        } catch (UncheckedIOException error) {
            view.showSaveError("Could not save payment: " + error.getCause().getMessage());
            return;
        } catch (IllegalArgumentException error) {
            view.showSaveError(error.getMessage());
            return;
        }
        if (!result.isValid()) {
            view.showErrors(result);
            return;
        }
        if (payment == null) {
            view.clearForm();
            view.showConfirmation("Payment saved.");
        } else {
            navigator.showPaymentHistory(group, "Payment updated.");
        }
    }
}
