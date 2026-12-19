package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.service.ExpenseField;
import ca.spliteven.digt2107spliteven.service.ExpenseInput;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.Money;
import ca.spliteven.digt2107spliteven.service.SplitCalculator;
import ca.spliteven.digt2107spliteven.service.SplitMethod;
import ca.spliteven.digt2107spliteven.service.ValidationResult;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The Add Expense form
 *
 *
 * This class only collects input and displays what it is told to display.
 */
public class AddExpenseView {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy");

    private static final List<String> CATEGORIES = new ArrayList<>(java.util.Arrays.asList(
            "Food", "Groceries", "Rent", "Utilities", "Transport", "Entertainment", "Other"));

    private final GroupModel group;
    private final BorderPane root = new BorderPane();

    private final TextField amountField = new TextField();
    private final ComboBox<MemberModel> paidByBox = new ComboBox<>();
    private final ComboBox<PaymentMethod> paymentMethodBox = new ComboBox<>();
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final ComboBox<String> categoryBox = new ComboBox<>();
    private final TextField noteField = new TextField();
    private final List<CheckBox> sharedByBoxes = new ArrayList<>();
    private final ComboBox<SplitMethod> splitMethodBox = new ComboBox<>();
    private final Map<MemberModel, TextField> splitFields = new LinkedHashMap<>();
    private final VBox splitValues = new VBox(4);

    private final Map<ExpenseField, Label> errorLabels = new EnumMap<>(ExpenseField.class);
    private final Label title = new Label();
    private final Button saveButton = new Button("Save");
    private final Button cancelEditButton = new Button("Cancel edit");
    private final Button cancelButton = new Button("Cancel");
    private final Label messageLabel = new Label();
    private final ListView<ExpenseModel> historyList = new ListView<>();

    private final Button editButton = new Button("Edit");
    private final Button deleteButton = new Button("Delete");
    private final Label lockedNote = new Label();
    private final Label deleteQuestion = new Label();
    private final Button confirmDeleteButton = new Button("Delete expense");
    private final Button keepButton = new Button("Keep");
    private final VBox deletePrompt = new VBox(6);

    public AddExpenseView(GroupModel group) {
        this.group = group;

        title.setText("Add Expense - " + group.getName());
        title.setFont(Font.font(18));
        title.setPadding(new Insets(12, 12, 0, 12));

        paidByBox.setItems(FXCollections.observableArrayList(group.getActiveMembers()));
        paymentMethodBox.setItems(FXCollections.observableArrayList(PaymentMethod.values()));
        categoryBox.setItems(FXCollections.observableArrayList(CATEGORIES));
        splitMethodBox.setItems(FXCollections.observableArrayList(SplitMethod.values()));
        splitMethodBox.setValue(SplitMethod.EQUAL);
        splitMethodBox.valueProperty().addListener(new ChangeListener<SplitMethod>() {
            @Override
            public void changed(ObservableValue<? extends SplitMethod> observable, SplitMethod previous,
                    SplitMethod current) {
                clearSplitFields();
                updateSplitFields();
            }
        });
        amountField.setPromptText("12.34");
        noteField.setPromptText("optional");

        final VBox form = new VBox(2);
        form.setPadding(new Insets(12));
        form.getChildren().addAll(
                field("Amount", amountField, ExpenseField.AMOUNT),
                field("Paid by", paidByBox, ExpenseField.PAID_BY),
                field("Payment method", paymentMethodBox, ExpenseField.PAYMENT_METHOD),
                field("Date", datePicker, ExpenseField.DATE),
                field("Category", categoryBox, ExpenseField.CATEGORY),
                field("Note", noteField, null),
                field("Shared by", sharedByControl(), ExpenseField.SHARED_BY),
                field("Split method", splitMethodBox, ExpenseField.SPLIT),
                splitValues);
        updateSplitFields();

        final ScrollPane formScroll = new ScrollPane(form);
        formScroll.setFitToWidth(true);

        final Label historyTitle = new Label("Expense history");
        historyTitle.setFont(Font.font(14));
        historyList.setCellFactory(list -> new ListCell<ExpenseModel>() {
            @Override
            protected void updateItem(ExpenseModel expense, boolean empty) {
                super.updateItem(expense, empty);
                setText(expense == null || empty ? null : describe(expense));
            }
        });
        lockedNote.setWrapText(true);
        lockedNote.setStyle("-fx-text-fill: #6b6b6b;");
        showLocked(null);
        historyList.getSelectionModel().selectedItemProperty().addListener(
                new ChangeListener<ExpenseModel>() {
                    @Override
                    public void changed(ObservableValue<? extends ExpenseModel> observable,
                            ExpenseModel previous, ExpenseModel current) {
                        hideDeleteConfirmation();
                        showLocked(current);
                    }
                });
        deleteQuestion.setWrapText(true);
        deletePrompt.getChildren().addAll(deleteQuestion,
                new HBox(8, confirmDeleteButton, keepButton));
        hideDeleteConfirmation();
        final VBox history = new VBox(6, historyTitle, historyList,
                new HBox(8, editButton, deleteButton), lockedNote, deletePrompt);
        history.setPadding(new Insets(12));
        VBox.setVgrow(historyList, Priority.ALWAYS);
        historyList.setPlaceholder(new Label("No expenses yet."));

        final HBox columns = new HBox(formScroll, history);
        HBox.setHgrow(formScroll, Priority.ALWAYS);
        HBox.setHgrow(history, Priority.ALWAYS);
        formScroll.setPrefWidth(360);
        history.setPrefWidth(360);

        saveButton.setDefaultButton(true);
        cancelButton.setCancelButton(true);
        cancelEditButton.setVisible(false);
        cancelEditButton.setManaged(false);
        final ToolBar actions = new ToolBar(saveButton, cancelEditButton, cancelButton, messageLabel);

        root.setTop(title);
        root.setCenter(columns);
        root.setBottom(actions);
    }

    /** One labelled control, with the space for its error message underneath. */
    private VBox field(String labelText, Node control, ExpenseField field) {
        final Label label = new Label(labelText);
        final VBox box = new VBox(2, label, control);
        box.setPadding(new Insets(6, 0, 6, 0));
        if (control instanceof ComboBox) {
            ((ComboBox<?>) control).setMaxWidth(Double.MAX_VALUE);
        }
        if (field != null) {
            final Label error = new Label();
            error.setStyle("-fx-text-fill: #b3261e;");
            error.setWrapText(true);
            error.setVisible(false);
            error.setManaged(false);
            errorLabels.put(field, error);
            box.getChildren().add(error);
        }
        return box;
    }

    /** A tick box per member, because an expense can be shared by any of them. */
    private Node sharedByControl() {
        final VBox box = new VBox(2);
        for (MemberModel member : group.getActiveMembers()) {
            final CheckBox checkBox = new CheckBox(member.getName());
            checkBox.setUserData(member);
            checkBox.setSelected(true);
            TextField shareField = new TextField();
            shareField.setPromptText("Share");
            splitFields.put(member, shareField);
            checkBox.selectedProperty().addListener(new ChangeListener<Boolean>() {
                @Override
                public void changed(ObservableValue<? extends Boolean> observable, Boolean previous,
                        Boolean current) {
                    updateSplitFields();
                }
            });
            sharedByBoxes.add(checkBox);
            box.getChildren().add(checkBox);
        }
        return box;
    }

    private void updateSplitFields() {
        splitValues.getChildren().clear();
        SplitMethod method = splitMethodBox.getValue();
        if (method == null || method == SplitMethod.EQUAL) {
            return;
        }

        for (CheckBox checkBox : sharedByBoxes) {
            if (checkBox.isSelected()) {
                MemberModel member = (MemberModel) checkBox.getUserData();
                TextField shareField = splitFields.get(member);
                shareField.setPromptText(method == SplitMethod.AMOUNT ? "Amount" : "Percentage");
                splitValues.getChildren().add(new HBox(8, new Label(member.getName()), shareField));
            }
        }
    }

    private void clearSplitFields() {
        for (TextField field : splitFields.values()) {
            field.clear();
        }
    }

    /** What the user has entered right now, untouched and unchecked. */
    public ExpenseInput readValues() {
        final List<MemberModel> sharedBy = new ArrayList<>();
        for (CheckBox checkBox : sharedByBoxes) {
            if (checkBox.isSelected()) {
                sharedBy.add((MemberModel) checkBox.getUserData());
            }
        }
        Map<MemberModel, String> values = new LinkedHashMap<>();
        for (Map.Entry<MemberModel, TextField> entry : splitFields.entrySet()) {
            values.put(entry.getKey(), entry.getValue().getText());
        }
        return new ExpenseInput(
                amountField.getText(),
                paidByBox.getValue(),
                paymentMethodBox.getValue(),
                datePicker.getValue(),
                categoryBox.getValue(),
                noteField.getText(),
                sharedBy, splitMethodBox.getValue(), values);
    }

    /** Puts each message beside the field that caused it. */
    public void showErrors(ValidationResult result) {
        for (Map.Entry<ExpenseField, Label> entry : errorLabels.entrySet()) {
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

    /** Empties the form so the next expense can be typed straight in. */
    public void clearForm() {
        amountField.clear();
        paidByBox.getSelectionModel().clearSelection();
        paymentMethodBox.getSelectionModel().clearSelection();
        categoryBox.getSelectionModel().clearSelection();
        noteField.clear();
        datePicker.setValue(LocalDate.now());
        splitMethodBox.setValue(SplitMethod.EQUAL);
        clearSplitFields();
        for (CheckBox checkBox : sharedByBoxes) {
            checkBox.setSelected(true);
        }
        amountField.requestFocus();
    }

    /** Shows the group's saved expenses, newest first. */
    public void setHistory(List<ExpenseModel> expenses) {
        final List<ExpenseModel> newestFirst = new ArrayList<>(expenses);
        Collections.reverse(newestFirst);
        historyList.setItems(FXCollections.observableArrayList(newestFirst));
    }

    public ExpenseModel getSelectedExpense() {
        return historyList.getSelectionModel().getSelectedItem();
    }

    /**
     * Greys out Edit and Delete when nothing is selected, or when the selected expense
     * involves a removed member, and then says why (GE-004, GE-005).
     */
    private void showLocked(ExpenseModel selected) {
        final MemberModel removed = selected == null
                ? null
                : ExpenseService.removedMemberIn(group, selected);
        editButton.setDisable(selected == null || removed != null);
        deleteButton.setDisable(selected == null || removed != null);
        lockedNote.setText(removed == null ? "" : ExpenseService.lockedMessage(removed));
        lockedNote.setVisible(removed != null);
        lockedNote.setManaged(removed != null);
    }

    public String getLockedNoteText() {
        return lockedNote.isVisible() ? lockedNote.getText() : "";
    }

    /** Loads a saved expense into the form so it can be edited (GE-004). */
    public void startEditing(ExpenseModel expense) {
        clearMessages();
        hideDeleteConfirmation();
        title.setText("Edit Expense - " + group.getName());
        saveButton.setText("Update expense");
        cancelEditButton.setVisible(true);
        cancelEditButton.setManaged(true);
        fillForm(expense);
    }

    /** Empties the form and goes back to adding a new expense. */
    public void stopEditing() {
        title.setText("Add Expense - " + group.getName());
        saveButton.setText("Save");
        cancelEditButton.setVisible(false);
        cancelEditButton.setManaged(false);
        clearForm();
    }

    /** Asks the user to confirm before an expense is deleted (GE-004). */
    public void showDeleteConfirmation(ExpenseModel expense) {
        deleteQuestion.setText("Delete the expense of $"
                + Money.format(expense.getAmountCents()) + " from "
                + expense.getDate().format(DATE_FORMAT) + "? This cannot be undone.");
        deletePrompt.setVisible(true);
        deletePrompt.setManaged(true);
    }

    public void hideDeleteConfirmation() {
        deleteQuestion.setText("");
        deletePrompt.setVisible(false);
        deletePrompt.setManaged(false);
    }

    public boolean isDeleteConfirmationShowing() {
        return deletePrompt.isVisible();
    }

    private void fillForm(ExpenseModel expense) {
        amountField.setText(Money.format(expense.getAmountCents()));
        paidByBox.setValue(expense.getPaidBy());
        paymentMethodBox.setValue(expense.getPaymentMethod());
        datePicker.setValue(expense.getDate());
        categoryBox.setValue(expense.getCategory());
        noteField.setText(expense.getNote());
        for (CheckBox checkBox : sharedByBoxes) {
            checkBox.setSelected(shareFor(expense, (MemberModel) checkBox.getUserData()) != null);
        }
        // An equal split shows as equal; any other split shows as the saved amounts.
        splitMethodBox.setValue(isEqualSplit(expense) ? SplitMethod.EQUAL : SplitMethod.AMOUNT);
        clearSplitFields();
        if (splitMethodBox.getValue() == SplitMethod.AMOUNT) {
            for (CheckBox checkBox : sharedByBoxes) {
                final MemberModel member = (MemberModel) checkBox.getUserData();
                final Long share = shareFor(expense, member);
                if (share != null) {
                    splitFields.get(member).setText(Money.format(share));
                }
            }
        }
        updateSplitFields();
    }

    private boolean isEqualSplit(ExpenseModel expense) {
        final Map<MemberModel, Long> equalShares = SplitCalculator.calculate(
                expense.getAmountCents(), expense.getSharedBy(), SplitMethod.EQUAL,
                Collections.<MemberModel, String>emptyMap());
        for (Map.Entry<MemberModel, Long> share : expense.getShares().entrySet()) {
            if (!share.getValue().equals(equalShares.get(share.getKey()))) {
                return false;
            }
        }
        return true;
    }

    /** What a member owes on an expense, or null when they do not share it. */
    private static Long shareFor(ExpenseModel expense, MemberModel member) {
        for (Map.Entry<MemberModel, Long> share : expense.getShares().entrySet()) {
            if (share.getKey().getId().equals(member.getId())) {
                return share.getValue();
            }
        }
        return null;
    }

    private String describe(ExpenseModel expense) {
        final StringBuilder row = new StringBuilder();
        row.append(expense.getDate().format(DATE_FORMAT))
                .append("  ·  $").append(Money.format(expense.getAmountCents()))
                .append("  ·  ").append(expense.getCategory())
                .append("  ·  paid by ").append(expense.getPaidBy().getName())
                .append(" (").append(expense.getPaymentMethod().getLabel()).append(")")
                .append("  ·  shared by ").append(expense.getSharedBy().size());
        if (!expense.getNote().isEmpty()) {
            row.append("  ·  ").append(expense.getNote());
        }
        return row.toString();
    }

    public TextField getAmountField() {
        return amountField;
    }

    /** The message beside a field, or an empty string when it passed. */
    public String errorMessageFor(ExpenseField field) {
        final Label label = errorLabels.get(field);
        return label == null ? "" : label.getText();
    }

    public String getMessageText() {
        return messageLabel.getText();
    }

    public Button getSaveButton() {
        return saveButton;
    }

    public Button getCancelButton() {
        return cancelButton;
    }

    public Button getCancelEditButton() {
        return cancelEditButton;
    }

    public Button getEditButton() {
        return editButton;
    }

    public Button getDeleteButton() {
        return deleteButton;
    }

    public Button getConfirmDeleteButton() {
        return confirmDeleteButton;
    }

    public Button getKeepButton() {
        return keepButton;
    }

    public ListView<ExpenseModel> getHistoryList() {
        return historyList;
    }

    public BorderPane getRoot() {
        return root;
    }
}
