package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.service.BalanceService;
import ca.spliteven.digt2107spliteven.service.ExpenseInput;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.GroupService;
import ca.spliteven.digt2107spliteven.service.PaymentInput;
import ca.spliteven.digt2107spliteven.service.PaymentService;
import javafx.application.Platform;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

class PaymentCorrectionTest {
    @BeforeAll
    static void startFx() {
        try {
            Platform.startup(new Runnable() {
                @Override
                public void run() {
                }
            });
        } catch (IllegalStateException alreadyRunning) {
            // Another UI test started JavaFX.
        }
        Platform.setImplicitExit(false);
    }

    @Test
    @DisplayName("TC-054 Edit a payment and balances update; "
            + "TC-055 Delete a payment and balances update; "
            + "TC-056 An invalid payment edit is refused")
    void tc054_tc055_tc056_editFormAndDeleteConfirmation() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(new Runnable() {
            @Override
            public void run() {
                try {
                    GroupService groups = new GroupService();
                    GroupModel group = new GroupModel("Home");
                    MemberModel payer = new MemberModel("Adam");
                    MemberModel receiver = new MemberModel("Claire");
                    group.addMember(payer);
                    group.addMember(receiver);
                    groups.addGroup(group);
                    ExpenseService expenses = new ExpenseService(groups);
                    assertTrue(expenses.add(group, new ExpenseInput("20.00", receiver, PaymentMethod.CASH,
                            LocalDate.of(2026, 10, 20), "Food", "", List.of(payer, receiver))).isValid());
                    BalanceService balances = new BalanceService(expenses);
                    PaymentService payments = new PaymentService(groups, balances);
                    assertTrue(payments.add(group,
                            new PaymentInput(payer, receiver, PaymentMethod.CASH, "10.00")).isValid());
                    BorderPane shell = new BorderPane();
                    Navigator navigator = new Navigator(groups, expenses, shell);
                    SettleUpView form = new SettleUpView(group, groups.getPayments(group).get(0));
                    new SettleUpController(payments, form, navigator, group, groups.getPayments(group).get(0));
                    assertEquals("10.00", form.readValues().getAmountText());
                    assertSame(payer, form.readValues().getPaidBy());
                    VBox formFields = (VBox) form.getRoot().getCenter();
                    TextField amount = (TextField) ((VBox) formFields.getChildren().get(4)).getChildren().get(1);
                    amount.setText("11.00");
                    form.getSaveButton().fire();
                    assertEquals(1000L, groups.getPayments(group).get(0).getAmountCents());
                    amount.setText("6.00");
                    form.getSaveButton().fire();
                    assertEquals(600L, groups.getPayments(group).get(0).getAmountCents());
                    assertEquals(-400L, balances.balancesFor(group).get(payer));
                    assertTrue(shell.getCenter() instanceof BorderPane);

                    PaymentHistoryView history = new PaymentHistoryView(group, groups.getPayments(group));
                    boolean[] confirm = {false};
                    new PaymentHistoryController(payments, groups, history, navigator, group,
                            new BooleanSupplier() {
                                @Override
                                public boolean getAsBoolean() {
                                    return confirm[0];
                                }
                            });
                    assertTrue(history.getDeleteButton().isDisabled());
                    history.getPayments().getSelectionModel().selectFirst();
                    history.getDeleteButton().fire();
                    assertEquals(1, groups.getPayments(group).size());
                    confirm[0] = true;
                    history.getDeleteButton().fire();
                    assertTrue(groups.getPayments(group).isEmpty());
                    assertEquals(-1000L, balances.balancesFor(group).get(payer));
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
