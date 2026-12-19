package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.model.PaymentModel;
import ca.spliteven.digt2107spliteven.service.Money;
import ca.spliteven.digt2107spliteven.service.PaymentField;
import ca.spliteven.digt2107spliteven.service.PaymentInput;
import ca.spliteven.digt2107spliteven.service.PaymentValidation;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.util.EnumMap;
import java.util.Map;

public class SettleUpView {

    private final BorderPane root = new BorderPane();

    private final ComboBox<MemberModel> paidByBox = new ComboBox<>();
    private final ComboBox<MemberModel> paidToBox = new ComboBox<>();
    private final ComboBox<PaymentMethod> paymentMethodBox = new ComboBox<>();
    private final TextField amountField = new TextField();

    private final Map<PaymentField, Label> errorLabels = new EnumMap<>(PaymentField.class);
    private final Button saveButton = new Button("Save");
    private final Button cancelButton = new Button("Cancel");
    private final Label messageLabel = new Label();

    public SettleUpView(GroupModel group) {
        this(group, null);
    }

    public SettleUpView(GroupModel group, PaymentModel payment) {
        final Label title = new Label((payment == null ? "Settle Up - " : "Edit Payment - ") + group.getName());
        title.setPadding(new Insets(12, 12, 0, 12));

        paidByBox.setItems(FXCollections.observableArrayList(group.getActiveMembers()));
        paidToBox.setItems(FXCollections.observableArrayList(group.getActiveMembers()));
        paymentMethodBox.setItems(FXCollections.observableArrayList(PaymentMethod.values()));
        amountField.setPromptText("12.34");
        if (payment != null) {
            paidByBox.setValue(payment.getPaidBy());
            paidToBox.setValue(payment.getPaidTo());
            paymentMethodBox.setValue(payment.getPaymentMethod());
            amountField.setText(Money.format(payment.getAmountCents()));
        }

        final VBox form = new VBox(2,
                title,
                field("Paid by", paidByBox, PaymentField.PAID_BY),
                field("Paid to", paidToBox, PaymentField.PAID_TO),
                field("Payment method", paymentMethodBox, PaymentField.PAYMENT_METHOD),
                field("Amount", amountField, PaymentField.AMOUNT));
        form.setPadding(new Insets(12));

        saveButton.setDefaultButton(true);
        cancelButton.setCancelButton(true);
        final ToolBar actions = new ToolBar(saveButton, cancelButton, messageLabel);
        root.setCenter(form);
        root.setBottom(actions);
    }

    private VBox field(String labelText, Node control, PaymentField field) {
        final Label label = new Label(labelText);
        final VBox box = new VBox(2, label, control);
        box.setPadding(new Insets(6, 0, 6, 0));
        if (control instanceof ComboBox) {
            ((ComboBox<?>) control).setMaxWidth(Double.MAX_VALUE);
        } else if (control instanceof TextField) {
            ((TextField) control).setMaxWidth(Double.MAX_VALUE);
        }
        final Label error = new Label();
        error.setStyle("-fx-text-fill: #b3261e;");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);
        errorLabels.put(field, error);
        box.getChildren().add(error);
        return box;
    }

    public PaymentInput readValues() {
        return new PaymentInput(
                paidByBox.getValue(),
                paidToBox.getValue(),
                paymentMethodBox.getValue(),
                amountField.getText());
    }

    public void showErrors(PaymentValidation result) {
        for (Map.Entry<PaymentField, Label> entry : errorLabels.entrySet()) {
            final String message = result.messageFor(entry.getKey());
            final Label label = entry.getValue();
            label.setText(message == null ? "" : message);
            label.setVisible(message != null);
            label.setManaged(message != null);
        }
        messageLabel.setStyle("-fx-text-fill: #b3261e;");
        messageLabel.setText(result.isValid() ? "" : "Nothing was saved. Fix the fields marked above.");
    }

    public void showConfirmation(String message) {
        messageLabel.setStyle("-fx-text-fill: #1b6b32;");
        messageLabel.setText(message);
    }

    public void showSaveError(String message) {
        messageLabel.setStyle("-fx-text-fill: #b3261e;");
        messageLabel.setText(message);
    }

    public void clearMessages() {
        for (Label label : errorLabels.values()) {
            label.setText("");
            label.setVisible(false);
            label.setManaged(false);
        }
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
