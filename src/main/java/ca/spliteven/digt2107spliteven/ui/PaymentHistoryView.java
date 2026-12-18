package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.PaymentModel;
import ca.spliteven.digt2107spliteven.service.Money;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;

import java.util.List;
import java.util.concurrent.Callable;
import javafx.util.Callback;

public class PaymentHistoryView {
    private final BorderPane root = new BorderPane();
    private final ListView<PaymentModel> payments = new ListView<>();
    private final Button edit = new Button("Edit Payment");
    private final Button delete = new Button("Delete Payment");
    private final Button back = new Button("Back");
    private final Label message = new Label();

    public PaymentHistoryView(GroupModel group, List<PaymentModel> entries) {
        Label title = new Label("Payment History - " + group.getName());
        title.setPadding(new Insets(12));
        payments.setPlaceholder(new Label("No payments yet."));
        payments.setCellFactory(new Callback<ListView<PaymentModel>, ListCell<PaymentModel>>() {
            @Override
            public ListCell<PaymentModel> call(ListView<PaymentModel> list) {
                return new ListCell<PaymentModel>() {
                    @Override
                    protected void updateItem(PaymentModel payment, boolean empty) {
                        super.updateItem(payment, empty);
                        setText(empty || payment == null ? null : payment.getPaidBy().getName()
                                + " paid " + payment.getPaidTo().getName() + " $"
                                + Money.format(payment.getAmountCents()) + " (" + payment.getPaymentMethod() + ")");
                    }
                };
            }
        });
        setPayments(entries);
        BooleanBinding unavailable = Bindings.createBooleanBinding(new Callable<Boolean>() {
            @Override
            public Boolean call() {
                PaymentModel selected = getSelectedPayment();
                return selected == null || selected.hasRemovedMember();
            }
        }, payments.getSelectionModel().selectedItemProperty());
        edit.disableProperty().bind(unavailable);
        delete.disableProperty().bind(unavailable);
        root.setTop(title);
        root.setCenter(payments);
        root.setBottom(new ToolBar(edit, delete, back, message));
    }

    public void setPayments(List<PaymentModel> entries) {
        payments.setItems(FXCollections.observableArrayList(entries));
    }

    public boolean confirmDelete() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete this payment? Balances will be recalculated.", ButtonType.YES, ButtonType.NO);
        alert.setHeaderText("Delete payment");
        if (root.getScene() != null && root.getScene().getWindow() != null) {
            alert.initOwner(root.getScene().getWindow());
        }
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    public void showConfirmation(String text) {
        message.setStyle("-fx-text-fill: #1b6b32;");
        message.setText(text);
    }

    public void showError(String text) {
        message.setStyle("-fx-text-fill: #b3261e;");
        message.setText(text);
    }

    public PaymentModel getSelectedPayment() { return payments.getSelectionModel().getSelectedItem(); }
    public ListView<PaymentModel> getPayments() { return payments; }
    public Button getEditButton() { return edit; }
    public Button getDeleteButton() { return delete; }
    public Button getBackButton() { return back; }
    public BorderPane getRoot() { return root; }
}
