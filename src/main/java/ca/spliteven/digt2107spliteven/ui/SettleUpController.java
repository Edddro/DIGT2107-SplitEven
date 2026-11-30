package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.service.PaymentService;
import ca.spliteven.digt2107spliteven.service.PaymentValidation;

import java.io.UncheckedIOException;

public class SettleUpController {

    private final PaymentService paymentService;
    private final SettleUpView view;
    private final GroupModel group;

    public SettleUpController(PaymentService paymentService,
            SettleUpView view,
            Navigator navigator,
            GroupModel group) {
        this.paymentService = paymentService;
        this.view = view;
        this.group = group;

        view.getSaveButton().setOnAction(event -> save());
        view.getCancelButton().setOnAction(event -> navigator.showMain());
    }

    private void save() {
        view.clearMessages();
        final PaymentValidation result;
        try {
            result = paymentService.add(group, view.readValues());
        } catch (UncheckedIOException error) {
            view.showSaveError("Could not save payment: " + error.getCause().getMessage());
            return;
        }
        if (!result.isValid()) {
            view.showErrors(result);
            return;
        }
        view.clearForm();
        view.showConfirmation("Payment saved.");
    }
}
