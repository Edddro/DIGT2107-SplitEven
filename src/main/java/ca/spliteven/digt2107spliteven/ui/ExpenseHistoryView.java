package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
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
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

public class ExpenseHistoryView {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy");

    private static final List<String> CATEGORIES = Arrays.asList(
            "Food", "Groceries", "Rent", "Utilities", "Transport", "Entertainment", "Other");

    private final BorderPane root = new BorderPane();
    private final ComboBox<MemberModel> memberBox = new ComboBox<>();
    private final ComboBox<String> categoryBox = new ComboBox<>();
    private final DatePicker fromPicker = new DatePicker();
    private final DatePicker toPicker = new DatePicker();
    private final Label dateError = new Label();
    private final TableView<ExpenseModel> table = new TableView<>();
    private final Button cancelButton = new Button("Cancel");
    private Runnable onFilterChanged = () -> {
    };

    public ExpenseHistoryView(GroupModel group) {
        Label title = new Label("Expense History - " + group.getName());
        title.setFont(Font.font(18));

        memberBox.setItems(FXCollections.observableArrayList(group.getMembers()));
        memberBox.setPromptText("Any member");
        categoryBox.setItems(FXCollections.observableArrayList(CATEGORIES));
        categoryBox.setPromptText("Any category");
        fromPicker.setPromptText("Any");
        toPicker.setPromptText("Any");

        dateError.setStyle("-fx-text-fill: #b3261e;");
        dateError.setWrapText(true);
        dateError.setVisible(false);
        dateError.setManaged(false);

        HBox filters = new HBox(12,
                labelled("Member", memberBox),
                labelled("Category", categoryBox),
                labelled("From", fromPicker),
                labelled("To", toPicker));

        VBox header = new VBox(8, title, filters, dateError);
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

        cancelButton.setCancelButton(true);
        root.setTop(header);
        root.setCenter(table);
        root.setBottom(new ToolBar(cancelButton));

        watch(memberBox);
        watch(categoryBox);
        watch(fromPicker);
        watch(toPicker);
    }

    private VBox labelled(String text, Control control) {
        control.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(4, new Label(text), control);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private void watch(ComboBoxBase<?> control) {
        control.valueProperty().addListener((obs, previous, current) -> onFilterChanged.run());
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

    public void setOnFilterChanged(Runnable onFilterChanged) {
        this.onFilterChanged = onFilterChanged == null ? () -> {
        } : onFilterChanged;
    }

    public ExpenseFilter readFilter() {
        return new ExpenseFilter(
                memberBox.getValue(),
                categoryBox.getValue(),
                fromPicker.getValue(),
                toPicker.getValue());
    }

    public void showDateError(String message) {
        boolean show = message != null && !message.isEmpty();
        dateError.setText(show ? message : "");
        dateError.setVisible(show);
        dateError.setManaged(show);
    }

    public void setExpenses(List<ExpenseModel> expenses) {
        List<ExpenseModel> newestFirst = new ArrayList<>(expenses);
        Collections.reverse(newestFirst);
        table.setItems(FXCollections.observableArrayList(newestFirst));
    }

    public Button getCancelButton() {
        return cancelButton;
    }

    public BorderPane getRoot() {
        return root;
    }
}
