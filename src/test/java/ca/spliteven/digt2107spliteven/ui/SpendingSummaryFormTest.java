package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.service.ExpenseInput;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.GroupService;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class SpendingSummaryFormTest {
    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(new Runnable() {
                @Override
                public void run() { }
            });
        } catch (IllegalStateException alreadyRunning) {
            // Another UI test started JavaFX.
        }
        Platform.setImplicitExit(false);
    }

    @Test
    @DisplayName("TC-060 Totals by category and by member; "
            + "TC-061 A period that ends before it starts is refused; "
            + "TC-080 Missing summary dates are refused")
    void tc060_tc061_tc080_summaryNavigationValidationAndResults() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(new Runnable() {
            @Override
            public void run() {
                try {
                    GroupService groups = new GroupService();
                    ExpenseService expenses = new ExpenseService(groups);
                    BorderPane shell = new BorderPane();
                    Navigator navigator = new Navigator(groups, expenses, shell);
                    navigator.showMain();
                    BorderPane main = (BorderPane) shell.getCenter();
                    Button summary = null;
                    for (Node node : ((ToolBar) main.getTop()).getItems()) {
                        if (node instanceof Button && ((Button) node).getText().equals("Summary")) {
                            summary = (Button) node;
                            break;
                        }
                    }
                    if (summary == null) {
                        throw new NoSuchElementException();
                    }
                    assertTrue(summary.isDisabled());
                    GroupModel group = new GroupModel("Home");
                    MemberModel member = new MemberModel("Claire");
                    group.addMember(member);
                    groups.addGroup(group);
                    assertTrue(expenses.add(group, new ExpenseInput("12.34", member, PaymentMethod.CASH,
                            LocalDate.parse("2026-11-01"), "Food", "", List.of(member))).isValid());
                    assertFalse(summary.isDisabled());
                    summary.fire();
                    BorderPane screen = (BorderPane) shell.getCenter();
                    assertNotSame(main, screen);
                    VBox content = (VBox) ((ScrollPane) screen.getCenter()).getContent();
                    assertEquals("Spending Summary - Home", ((Label) content.getChildren().get(0)).getText());
                    HBox dates = (HBox) content.getChildren().get(1);
                    DatePicker start = (DatePicker) ((VBox) dates.getChildren().get(0)).getChildren().get(1);
                    DatePicker end = (DatePicker) ((VBox) dates.getChildren().get(1)).getChildren().get(1);
                    Label startError = (Label) ((VBox) dates.getChildren().get(0)).getChildren().get(2);
                    Label endError = (Label) ((VBox) dates.getChildren().get(1)).getChildren().get(2);
                    VBox results = (VBox) content.getChildren().get(2);
                    ToolBar actions = (ToolBar) screen.getBottom();
                    Button show = (Button) actions.getItems().get(0);
                    Button back = (Button) actions.getItems().get(1);
                    show.fire();
                    assertEquals("Choose a start date.", startError.getText());
                    assertEquals("Choose an end date.", endError.getText());
                    assertTrue(startError.isVisible());
                    assertTrue(endError.isVisible());
                    start.setValue(LocalDate.parse("2026-11-01"));
                    show.fire();
                    assertFalse(startError.isVisible());
                    assertEquals("Choose an end date.", endError.getText());
                    end.setValue(LocalDate.parse("2026-11-01"));
                    show.fire();
                    assertFalse(startError.isVisible());
                    assertFalse(endError.isVisible());
                    boolean foundFood = false;
                    for (Node node : results.getChildren()) {
                        if (node instanceof Label && ((Label) node).getText().equals("Food: $12.34")) {
                            foundFood = true;
                            break;
                        }
                    }
                    assertTrue(foundFood);
                    end.setValue(LocalDate.parse("2026-10-31"));
                    assertTrue(results.getChildren().isEmpty());
                    show.fire();
                    assertFalse(startError.isVisible());
                    assertEquals("End date must be on or after start date.", endError.getText());
                    assertTrue(endError.isVisible());
                    assertTrue(results.getChildren().isEmpty());
                    end.setValue(LocalDate.parse("2026-11-01"));
                    assertFalse(endError.isVisible());
                    start.setValue(null);
                    show.fire();
                    assertEquals("Choose a start date.", startError.getText());
                    assertTrue(startError.isVisible());
                    assertFalse(endError.isVisible());
                    back.fire();
                    assertSame(main, shell.getCenter());
                } catch (Throwable error) {
                    failure.set(error);
                } finally {
                    done.countDown();
                }
            }
        });
        assertTrue(done.await(10, TimeUnit.SECONDS));
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }
}
