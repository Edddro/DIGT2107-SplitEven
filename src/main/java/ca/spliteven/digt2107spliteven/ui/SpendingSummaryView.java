package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.service.Money;
import ca.spliteven.digt2107spliteven.service.SpendingSummaryService.Summary;
import ca.spliteven.digt2107spliteven.service.SpendingSummaryService.SummaryResult;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigInteger;
import java.time.LocalDate;
import java.util.Map;

public class SpendingSummaryView {
    private final BorderPane root = new BorderPane();
    private final DatePicker start = new DatePicker();
    private final DatePicker end = new DatePicker();
    private final Button show = new Button("Show totals");
    private final Button back = new Button("Back");
    private final Label startError = new Label();
    private final Label endError = new Label();
    private final VBox results = new VBox(8);

    public SpendingSummaryView(GroupModel group) {
        start.setEditable(false);
        end.setEditable(false);
        start.setPromptText("Choose start date");
        end.setPromptText("Choose end date");
        configureError(startError);
        configureError(endError);
        HBox dates = new HBox(12, new VBox(4, new Label("Start date"), start, startError),
                new VBox(4, new Label("End date"), end, endError));
        VBox content = new VBox(12, new Label("Spending Summary - " + group.getName()),
                dates, results);
        content.setPadding(new Insets(12));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        root.setCenter(scroll);
        root.setBottom(new ToolBar(show, back));
        ChangeListener<LocalDate> clearOnChange = new ChangeListener<LocalDate>() {
            @Override
            public void changed(ObservableValue<? extends LocalDate> observable, LocalDate oldValue,
                    LocalDate newValue) {
                clearResults();
            }
        };
        start.valueProperty().addListener(clearOnChange);
        end.valueProperty().addListener(clearOnChange);
    }

    void clearResults() {
        setError(startError, null);
        setError(endError, null);
        results.getChildren().clear();
    }

    void showErrors(SummaryResult result) {
        clearResults();
        setError(startError, result.getStartError());
        setError(endError, result.getEndError());
    }

    private static void configureError(Label label) {
        label.setStyle("-fx-text-fill: #b3261e;");
        label.setWrapText(true);
        setError(label, null);
    }

    private static void setError(Label label, String message) {
        label.setText(message == null ? "" : message);
        label.setVisible(message != null);
        label.setManaged(message != null);
    }

    void showSummary(Summary summary) {
        clearResults();
        results.getChildren().add(new Label("Period total: $" + format(summary.getTotalCents())));
        results.getChildren().add(new Label("By category"));
        if (summary.getCategoryCents().isEmpty()) {
            results.getChildren().add(new Label("No expenses in this period."));
        }
        for (Map.Entry<String, BigInteger> category : summary.getCategoryCents().entrySet()) {
            results.getChildren().add(new Label(category.getKey() + ": $" + format(category.getValue())));
        }
        results.getChildren().add(new Label("By member (expense shares)"));
        for (Map.Entry<MemberModel, BigInteger> member : summary.getMemberCents().entrySet()) {
            results.getChildren().add(new Label(member.getKey().getName() + ": $" + format(member.getValue())));
        }
    }

    private static String format(BigInteger cents) {
        return Money.format(cents);
    }

    DatePicker getStart() { return start; }
    DatePicker getEnd() { return end; }
    Button getShow() { return show; }
    Button getBack() { return back; }
    public BorderPane getRoot() { return root; }
}
