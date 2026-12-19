package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.service.ExpenseInput;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.GroupService;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpenseHistoryFormTest {

    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException alreadyRunning) {
            // Another UI test started JavaFX.
        }
        Platform.setImplicitExit(false);
    }

    @Test
    @DisplayName("TC-058 Filters together, then cleared; TC-059 A reversed date range is refused")
    void tc058_tc059_filtersTotalClearAndReversedDates() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                GroupService groups = new GroupService();
                ExpenseService expenses = new ExpenseService(groups);
                BorderPane shell = new BorderPane();
                Navigator navigator = new Navigator(groups, expenses, shell);
                navigator.showMain();
                BorderPane main = (BorderPane) shell.getCenter();
                Button history = toolbarButton(main, "Expense History");
                assertTrue(history.isDisabled());

                MemberModel claire = new MemberModel("Claire");
                MemberModel adam = new MemberModel("Adam");
                MemberModel francis = new MemberModel("Francis");
                GroupModel group = new GroupModel("Apartment 4B");
                group.addMember(claire);
                group.addMember(adam);
                group.addMember(francis);
                groups.addGroup(group);
                assertTrue(expenses.add(group, input(claire, Arrays.asList(claire, adam, francis),
                        "Rent", LocalDate.of(2026, 10, 1))).isValid());
                assertTrue(expenses.add(group, input(adam, Arrays.asList(adam, francis),
                        "Groceries", LocalDate.of(2026, 10, 15))).isValid());
                assertTrue(expenses.add(group, input(francis, Arrays.asList(claire, francis),
                        "Food", LocalDate.of(2026, 10, 31))).isValid());
                assertFalse(history.isDisabled());

                history.fire();
                BorderPane screen = (BorderPane) shell.getCenter();
                assertNotSame(main, screen);

                HBox filters = (HBox) ((VBox) screen.getTop()).getChildren().get(1);
                @SuppressWarnings("unchecked")
                ComboBox<MemberModel> memberBox =
                        (ComboBox<MemberModel>) ((VBox) filters.getChildren().get(0)).getChildren().get(1);
                @SuppressWarnings("unchecked")
                ComboBox<String> categoryBox =
                        (ComboBox<String>) ((VBox) filters.getChildren().get(1)).getChildren().get(1);
                DatePicker fromPicker =
                        (DatePicker) ((VBox) filters.getChildren().get(2)).getChildren().get(1);
                Label fromError =
                        (Label) ((VBox) filters.getChildren().get(2)).getChildren().get(2);
                DatePicker toPicker =
                        (DatePicker) ((VBox) filters.getChildren().get(3)).getChildren().get(1);
                Label toError =
                        (Label) ((VBox) filters.getChildren().get(3)).getChildren().get(2);
                Button clearFilters = (Button) filters.getChildren().get(4);
                VBox results = (VBox) screen.getCenter();
                @SuppressWarnings("unchecked")
                TableView<ExpenseModel> table = (TableView<ExpenseModel>) results.getChildren().get(0);
                Label total = (Label) results.getChildren().get(1);
                Button cancel = (Button) ((ToolBar) screen.getBottom()).getItems().get(0);

                assertEquals(3, table.getItems().size());
                assertEquals("Total: $30.00", total.getText());

                memberBox.setValue(francis);
                categoryBox.setValue("Food");
                fromPicker.setValue(LocalDate.of(2026, 10, 15));
                toPicker.setValue(LocalDate.of(2026, 10, 31));
                assertEquals(1, table.getItems().size());
                assertEquals("Food", table.getItems().get(0).getCategory());
                assertEquals("Total: $10.00", total.getText());

                clearFilters.fire();
                assertEquals(3, table.getItems().size());
                assertEquals("Total: $30.00", total.getText());
                assertEquals(ExpenseHistoryView.ANY_CATEGORY, categoryBox.getValue());

                fromPicker.setValue(LocalDate.of(2026, 10, 31));
                toPicker.setValue(LocalDate.of(2026, 10, 1));
                assertTrue(fromError.isVisible());
                assertTrue(toError.isVisible());
                assertEquals("Start date must be on or before the end date.", toError.getText());
                assertEquals(3, table.getItems().size());
                assertEquals("Total: $30.00", total.getText());

                fromPicker.getEditor().setText(
                        fromPicker.getConverter().toString(LocalDate.of(2026, 10, 15)));
                toPicker.setValue(LocalDate.of(2026, 10, 31));
                assertFalse(fromError.isVisible());
                assertEquals(2, table.getItems().size());
                assertEquals("Total: $20.00", total.getText());

                cancel.fire();
                assertEquals("Expense History",
                        toolbarButton((BorderPane) shell.getCenter(), "Expense History").getText());
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(10, TimeUnit.SECONDS));
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }

    private static Button toolbarButton(BorderPane main, String text) {
        for (Node node : ((ToolBar) main.getTop()).getItems()) {
            if (node instanceof Button && ((Button) node).getText().equals(text)) {
                return (Button) node;
            }
        }
        throw new NoSuchElementException(text);
    }

    private static ExpenseInput input(MemberModel payer, List<MemberModel> sharers,
            String category, LocalDate date) {
        return new ExpenseInput("10.00", payer, PaymentMethod.DEBIT, date, category, "", sharers);
    }
}
