package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.service.PaymentError;
import ca.spliteven.digt2107spliteven.service.PaymentInput;
import ca.spliteven.digt2107spliteven.service.PaymentValidation;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

public class SettleUpView {

    private final BorderPane root = new BorderPane();

    private final ComboBox<MemberModel> paidByBox = new ComboBox<>();
    private final ComboBox<MemberModel> paidToBox = new ComboBox<>();
    private final ComboBox<PaymentMethod> paymentMethodBox = new ComboBox<>();
    private final TextField amountField = new TextField();

    private final Button saveButton = new Button("Save");
    private final Button cancelButton = new Button("Cancel");
    private final Label messageLabel = new Label();

    public SettleUpView(GroupModel group) {
        final Label title = new Label("Settle Up - " + group.getName());
        title.setPadding(new Insets(12, 12, 0, 12));

        paidByBox.setItems(FXCollections.observableArrayList(group.getMembers()));
        paidToBox.setItems(FXCollections.observableArrayList(group.getMembers()));
        paymentMethodBox.setItems(FXCollections.observableArrayList(PaymentMethod.values()));
        paidByBox.setMaxWidth(Double.MAX_VALUE);
        paidToBox.setMaxWidth(Double.MAX_VALUE);
        paymentMethodBox.setMaxWidth(Double.MAX_VALUE);
        amountField.setMaxWidth(Double.MAX_VALUE);

        final VBox form = new VBox(8,
                title,
                new Label("Paid by"),
                paidByBox,
                new Label("Paid to"),
                paidToBox,
                new Label("Payment method"),
                paymentMethodBox,
                new Label("Amount"),
                amountField);
        form.setPadding(new Insets(12));

        final ToolBar actions = new ToolBar(saveButton, cancelButton, messageLabel);
        root.setCenter(form);
        root.setBottom(actions);
    }

    public PaymentInput readValues() {
        return new PaymentInput(
                paidByBox.getValue(),
                paidToBox.getValue(),
                paymentMethodBox.getValue(),
                amountField.getText());
    }

    public void showErrors(PaymentValidation result) {
        StringBuilder text = new StringBuilder();
        for (PaymentError error : result.getErrors()) {
            if (text.length() > 0) {
                text.append(' ');
            }
            text.append(error.getMessage());
        }
        messageLabel.setText(text.toString());
    }

    public void showConfirmation(String message) {
        messageLabel.setText(message);
    }

    public void clearMessages() {
        messageLabel.setText("");
    }

    public void clearForm() {
        paidByBox.getSelectionModel().clearSelection();
        paidToBox.getSelectionModel().clearSelection();
        paymentMethodBox.getSelectionModel().clearSelection();
        amountField.clear();
    }

    public Button getSaveButton() {
        return saveButton;
    }

    public Button getCancelButton() {
        return cancelButton;
    }

    public BorderPane getRoot() {
        return root;
    }
}
