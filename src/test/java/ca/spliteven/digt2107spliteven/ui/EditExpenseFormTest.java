package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.service.BalanceService;
import ca.spliteven.digt2107spliteven.service.ExpenseField;
import ca.spliteven.digt2107spliteven.service.ExpenseInput;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.GroupService;
import ca.spliteven.digt2107spliteven.service.PaymentInput;
import ca.spliteven.digt2107spliteven.service.PaymentService;
import ca.spliteven.digt2107spliteven.storage.CsvStorage;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the edit and delete controls in the expense history (GE-004, FR-009). */
class EditExpenseFormTest {

    @TempDir
    Path dataDirectory;

    private GroupService groupService;
    private ExpenseService expenseService;
    private BalanceService balanceService;
    private AddExpenseView view;
    private GroupModel group;
    private MemberModel claire;
    private MemberModel adam;
    private MemberModel francis;

    // one window for every test
    private static Stage stage;

    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException alreadyRunning) {
            // Another test class in the same run started it first.
        }
        // Keep JavaFX running after closeTheWindow(), so UI test classes that run later still work.
        Platform.setImplicitExit(false);
    }

    /** Runs a block on the JavaFX thread and waits, so assertions see the result. */
    private static void onFxThread(Runnable work) throws InterruptedException {
        final CountDownLatch done = new CountDownLatch(1);
        final AtomicReference<RuntimeException> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                work.run();
            } catch (RuntimeException error) {
                failure.set(error);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(10, TimeUnit.SECONDS), "the JavaFX thread did not finish in time");
        if (failure.get() != null) {
            throw failure.get();
        }
    }

    @AfterAll
    static void closeTheWindow() throws Exception {
        if (stage != null) {
            onFxThread(() -> stage.hide());
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        onFxThread(() -> {
            try {
                groupService = new GroupService(new CsvStorage(dataDirectory));
                expenseService = new ExpenseService(groupService);
                balanceService = new BalanceService(expenseService);
                group = new GroupModel("Apartment 4B");
                groupService.addGroup(group);
                claire = new MemberModel("Claire");
                adam = new MemberModel("Adam");
                francis = new MemberModel("Francis");
                for (MemberModel member : Arrays.asList(claire, adam, francis)) {
                    groupService.addMember(group, member);
                }
                // Claire paid $30.00, shared by all three.
                expenseService.add(group, new ExpenseInput("30.00", claire, PaymentMethod.DEBIT,
                        LocalDate.of(2026, 11, 20), "Groceries", "No Frills run",
                        Arrays.asList(claire, adam, francis)));

                final Navigator navigator =
                        new Navigator(groupService, expenseService, new javafx.scene.layout.BorderPane());
                view = new AddExpenseView(group);
                new AddExpenseController(expenseService, view, navigator, group);
                if (stage == null) {
                    stage = new Stage();
                }
                stage.setScene(new Scene(view.getRoot()));
                stage.show();
                view.getRoot().applyCss();
                view.getRoot().layout();
            } catch (Exception error) {
                throw new IllegalStateException(error);
            }
        });
    }

    private void selectTheExpense() {
        view.getHistoryList().getSelectionModel().select(0);
    }

    private ExpenseModel onlyExpense() {
        final List<ExpenseModel> expenses = expenseService.expensesFor(group);
        assertEquals(1, expenses.size(), "the group should hold exactly one expense");
        return expenses.get(0);
    }

    @Test
    @DisplayName("TC-039 Editing an expense from the history updates it and the balances")
    void tc039_editFromTheHistoryUpdatesTheExpense() throws Exception {
        onFxThread(() -> {
            selectTheExpense();
            view.getEditButton().fire();
        });

        assertEquals("30.00", view.getAmountField().getText(),
                "the saved values should be loaded into the form");

        onFxThread(() -> {
            view.getAmountField().setText("60.00");
            view.getSaveButton().fire();
        });

        assertEquals(6000L, onlyExpense().getAmountCents());
        assertEquals(Map.of(claire, 4000L, adam, -2000L, francis, -2000L),
                balanceService.balancesFor(group));
        assertEquals("Expense updated.", view.getMessageText());
    }

    @Test
    @DisplayName("TC-049 Deleting an expense asks for confirmation first")
    void tc049_deleteAsksForConfirmationFirst() throws Exception {
        onFxThread(() -> {
            selectTheExpense();
            view.getDeleteButton().fire();
        });

        assertTrue(view.isDeleteConfirmationShowing(), "the app should ask before deleting");
        assertEquals(1, expenseService.countFor(group), "nothing should be deleted yet");

        onFxThread(() -> view.getConfirmDeleteButton().fire());

        assertEquals(0, expenseService.countFor(group), "no expenses should remain");
        assertEquals(Map.of(claire, 0L, adam, 0L, francis, 0L), balanceService.balancesFor(group));
        assertFalse(view.isDeleteConfirmationShowing(), "the question should be gone");
        assertEquals("Expense deleted.", view.getMessageText());
    }

    @Test
    @DisplayName("TC-049 Keeping the expense leaves it alone")
    void tc049_keepingTheExpenseLeavesItAlone() throws Exception {
        onFxThread(() -> {
            selectTheExpense();
            view.getDeleteButton().fire();
            view.getKeepButton().fire();
        });

        assertFalse(view.isDeleteConfirmationShowing(), "the question should be gone");
        assertEquals(3000L, onlyExpense().getAmountCents(), "the expense should still be there");
    }

    @Test
    @DisplayName("TC-049 Confirming deletes the expense the question was about")
    void tc049_deleteAppliesToTheExpenseThatWasAskedAbout() throws Exception {
        onFxThread(() -> {
            expenseService.add(group, new ExpenseInput("12.00", adam, PaymentMethod.CASH,
                    LocalDate.of(2026, 11, 21), "Transport", "",
                    Arrays.asList(claire, adam, francis)));
            view.setHistory(expenseService.expensesFor(group));
            view.getHistoryList().getSelectionModel().select(1);    // the older $30.00 expense
            view.getDeleteButton().fire();
            view.getHistoryList().getSelectionModel().select(0);    // the newer $12.00 one
            view.getConfirmDeleteButton().fire();
        });

        final List<ExpenseModel> remaining = expenseService.expensesFor(group);
        assertEquals(1, remaining.size(), "only the expense that was asked about should go");
        assertEquals(1200L, remaining.get(0).getAmountCents());
    }

    @Test
    @DisplayName("TC-050 An invalid expense edit is refused")
    void tc050_invalidEditIsRefused() throws Exception {
        onFxThread(() -> {
            selectTheExpense();
            view.getEditButton().fire();
            view.getAmountField().setText("0.00");
            view.getSaveButton().fire();
        });

        assertEquals("Amount must be greater than $0.00", view.errorMessageFor(ExpenseField.AMOUNT));
        assertEquals(3000L, onlyExpense().getAmountCents(), "the expense should still show $30.00");
        assertEquals(Map.of(claire, 2000L, adam, -1000L, francis, -1000L),
                balanceService.balancesFor(group), "balances should be unchanged");
    }

    @Test
    @DisplayName("TC-039 Cancelling an edit leaves the expense as it was")
    void tc039_cancellingAnEditChangesNothing() throws Exception {
        onFxThread(() -> {
            selectTheExpense();
            view.getEditButton().fire();
            view.getAmountField().setText("99.00");
            view.getCancelEditButton().fire();
        });

        assertEquals(3000L, onlyExpense().getAmountCents());
        assertEquals("", view.getAmountField().getText(), "the form should be empty again");
    }

    @Test
    @DisplayName("TC-039 The form goes back to adding once an edit is saved")
    void tc039_formGoesBackToAddingAfterAnEdit() throws Exception {
        onFxThread(() -> {
            selectTheExpense();
            view.getEditButton().fire();
        });
        assertEquals("Update expense", view.getSaveButton().getText(),
                "Save should replace the expense while it is being edited");

        onFxThread(() -> {
            view.getAmountField().setText("60.00");
            view.getSaveButton().fire();
        });

        assertEquals(1, expenseService.countFor(group), "the edit should have replaced the expense");
        assertEquals("Save", view.getSaveButton().getText(), "the form should be adding again");
        assertEquals("", view.getAmountField().getText(), "the form should be empty again");
    }

    @Test
    @DisplayName("GE-005 Edit and Delete are greyed out for an expense with a removed member")
    void editAndDeleteAreOffForAnExpenseWithARemovedMember() throws Exception {
        onFxThread(() -> {
            // Francis settles his $10.00 with Claire, then leaves the group.
            assertTrue(new PaymentService(groupService, balanceService).add(group,
                    new PaymentInput(francis, claire, PaymentMethod.E_TRANSFER, "10.00")).isValid());
            groupService.saveGroupChanges(group, group.getName(), List.of(), List.of(francis));
            selectTheExpense();
        });

        assertTrue(view.getEditButton().isDisabled(), "Edit should be greyed out");
        assertTrue(view.getDeleteButton().isDisabled(), "Delete should be greyed out");
        assertEquals("Francis was removed from this group, so this expense can't be edited"
                + " or deleted.", view.getLockedNoteText());
    }

    @Test
    @DisplayName("GE-004 Edit and Delete stay available, with no note, for other expenses")
    void editAndDeleteAreOnForAnOrdinaryExpense() throws Exception {
        onFxThread(this::selectTheExpense);

        assertFalse(view.getEditButton().isDisabled());
        assertFalse(view.getDeleteButton().isDisabled());
        assertEquals("", view.getLockedNoteText());
    }
}
