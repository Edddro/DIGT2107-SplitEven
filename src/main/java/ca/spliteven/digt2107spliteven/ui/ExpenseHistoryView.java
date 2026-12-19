package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.service.ExpenseCategories;
import ca.spliteven.digt2107spliteven.service.ExpenseFilter;
import ca.spliteven.digt2107spliteven.service.Money;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

public class ExpenseHistoryView {

    static final String ANY_CATEGORY = "Any category";
    private static final String ANY_MEMBER = "Any member";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy");

    private final BorderPane root = new BorderPane();
    private final ComboBox<MemberModel> memberBox = new ComboBox<>();
    private final ComboBox<String> categoryBox = new ComboBox<>();
    private final DatePicker fromPicker = new DatePicker();
    private final DatePicker toPicker = new DatePicker();
    private final Label fromError = new Label();
    private final Label toError = new Label();
    private final TableView<ExpenseModel> table = new TableView<>();
    private final Label totalLabel = new Label();
    private final Button clearFiltersButton = new Button("Clear filters");
    private final Button cancelButton = new Button("Cancel");
    private Runnable onFilterChanged = () -> {
    };

    public ExpenseHistoryView(GroupModel group) {
        Label title = new Label("Expense History - " + group.getName());
        title.setFont(Font.font(18));

        List<MemberModel> members = new ArrayList<>();
        members.add(null);
        members.addAll(group.getMembers());
        memberBox.setItems(FXCollections.observableArrayList(members));
        memberBox.setConverter(memberConverter());
        memberBox.setButtonCell(memberCell());
        memberBox.setCellFactory(list -> memberCell());
        memberBox.getSelectionModel().selectFirst();

        List<String> categories = new ArrayList<>();
        categories.add(ANY_CATEGORY);
        categories.addAll(ExpenseCategories.all());
        categoryBox.setItems(FXCollections.observableArrayList(categories));
        categoryBox.setValue(ANY_CATEGORY);

        fromPicker.setPromptText("Any");
        toPicker.setPromptText("Any");
        configureError(fromError);
        configureError(toError);

        HBox filters = new HBox(12,
                labelled("Member", memberBox, null),
                labelled("Category", categoryBox, null),
                labelled("From", fromPicker, fromError),
                labelled("To", toPicker, toError),
                clearFiltersButton);
        clearFiltersButton.setOnAction(event -> clearFilters());

        VBox header = new VBox(8, title, filters);
        header.setPadding(new Insets(12));

        table.setPlaceholder(new Label("No matching expenses."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getColumns().add(column("Date", expense -> expense.getDate().format(DATE_FORMAT)));
        table.getColumns().add(column("Amount",
                expense -> "$" + Money.format(expense.getAmountCents())));
        table.getColumns().add(column("Category", ExpenseModel::getCategory));
        table.getColumns().add(column("Paid by", expense -> expense.getPaidBy().getName()));
        table.getColumns().add(column("Shared by", this::sharedBy));
        table.getColumns().add(column("Note", ExpenseModel::getNote));

        totalLabel.setPadding(new Insets(8, 12, 8, 12));
        VBox results = new VBox(table, totalLabel);
        VBox.setVgrow(table, Priority.ALWAYS);

        cancelButton.setCancelButton(true);
        root.setTop(header);
        root.setCenter(results);
        root.setBottom(new ToolBar(cancelButton));

        watch(memberBox);
        watch(categoryBox);
        watchDate(fromPicker);
        watchDate(toPicker);
    }

    private VBox labelled(String text, Control control, Label error) {
        control.setMaxWidth(Double.MAX_VALUE);
        VBox box = error == null
                ? new VBox(4, new Label(text), control)
                : new VBox(4, new Label(text), control, error);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private void watch(ComboBoxBase<?> control) {
        control.valueProperty().addListener((obs, previous, current) -> onFilterChanged.run());
    }

    private void watchDate(DatePicker picker) {
        picker.valueProperty().addListener((obs, previous, current) -> onFilterChanged.run());
        picker.getEditor().textProperty().addListener((obs, previous, current) -> applyTypedDate(picker, current));
    }

    /** Commits a typed date as soon as it is valid, so the table does not wait for Enter. */
    private void applyTypedDate(DatePicker picker, String text) {
        if (text == null || text.isBlank()) {
            if (picker.getValue() != null) {
                picker.setValue(null);
            }
            return;
        }
        try {
            LocalDate parsed = picker.getConverter().fromString(text);
            if (parsed != null && !parsed.equals(picker.getValue())) {
                picker.setValue(parsed);
            }
        } catch (RuntimeException ignored) {
            // Still typing, or not a date yet.
        }
    }

    private TableColumn<ExpenseModel, String> column(String title,
            Function<ExpenseModel, String> value) {
        TableColumn<ExpenseModel, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new SimpleStringProperty(value.apply(cell.getValue())));
        return column;
    }

    private String sharedBy(ExpenseModel expense) {
        StringBuilder names = new StringBuilder();
        for (MemberModel member : expense.getSharedBy()) {
            if (names.length() > 0) {
                names.append(", ");
            }
            names.append(member.getName());
        }
        return names.toString();
    }

    private void clearFilters() {
        memberBox.getSelectionModel().selectFirst();
        categoryBox.setValue(ANY_CATEGORY);
        fromPicker.setValue(null);
        toPicker.setValue(null);
        fromPicker.getEditor().clear();
        toPicker.getEditor().clear();
        onFilterChanged.run();
    }

    private static StringConverter<MemberModel> memberConverter() {
        return new StringConverter<MemberModel>() {
            @Override
            public String toString(MemberModel member) {
                return member == null ? ANY_MEMBER : member.getName();
            }

            @Override
            public MemberModel fromString(String text) {
                return null;
            }
        };
    }

    private static ListCell<MemberModel> memberCell() {
        return new ListCell<MemberModel>() {
            @Override
            protected void updateItem(MemberModel member, boolean empty) {
                super.updateItem(member, empty);
                setText(empty ? null : (member == null ? ANY_MEMBER : member.getName()));
            }
        };
    }

    private static void configureError(Label label) {
        label.setStyle("-fx-text-fill: #b3261e;");
        label.setWrapText(true);
        setError(label, null);
    }

    private static void setError(Label label, String message) {
        boolean show = message != null && !message.isEmpty();
        label.setText(show ? message : "");
        label.setVisible(show);
        label.setManaged(show);
    }

    public void setOnFilterChanged(Runnable onFilterChanged) {
        this.onFilterChanged = onFilterChanged == null ? () -> {
        } : onFilterChanged;
    }

    public ExpenseFilter readFilter() {
        String category = categoryBox.getValue();
        if (ANY_CATEGORY.equals(category)) {
            category = null;
        }
        return new ExpenseFilter(
                memberBox.getValue(),
                category,
                fromPicker.getValue(),
                toPicker.getValue());
    }

    public void showDateError(String message) {
        setError(fromError, message);
        setError(toError, message);
    }

    public void setExpenses(List<ExpenseModel> expenses) {
        List<ExpenseModel> newestFirst = new ArrayList<>(expenses);
        Collections.reverse(newestFirst);
        table.setItems(FXCollections.observableArrayList(newestFirst));
        totalLabel.setText("Total: $" + Money.format(ExpenseFilter.totalCents(expenses)));
    }

    ComboBox<MemberModel> getMemberBox() {
        return memberBox;
    }

    ComboBox<String> getCategoryBox() {
        return categoryBox;
    }

    DatePicker getFromPicker() {
        return fromPicker;
    }

    DatePicker getToPicker() {
        return toPicker;
    }

    Label getFromError() {
        return fromError;
    }

    Label getToError() {
        return toError;
    }

    TableView<ExpenseModel> getTable() {
        return table;
    }

    Label getTotalLabel() {
        return totalLabel;
    }

    Button getClearFiltersButton() {
        return clearFiltersButton;
    }

    public Button getCancelButton() {
        return cancelButton;
    }

    public BorderPane getRoot() {
        return root;
    }
}
