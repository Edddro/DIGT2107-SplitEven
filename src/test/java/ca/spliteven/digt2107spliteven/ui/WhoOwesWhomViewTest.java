package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.service.BalanceService;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.GroupService;
import ca.spliteven.digt2107spliteven.storage.CsvStorage;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WhoOwesWhomViewTest {

    @TempDir
    Path dataDirectory;

    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException alreadyRunning) {
        }
        Platform.setImplicitExit(false);
    }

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

    private List<String> linesShownFor(List<MemberModel> members, List<ExpenseModel> expenses)
            throws Exception {
        final GroupService groupService = new GroupService(new CsvStorage(dataDirectory));
        final GroupModel group = new GroupModel("Apartment 4B");
        for (MemberModel member : members) {
            group.addMember(member);
        }
        groupService.addGroup(group);
        final BalanceService balances = new BalanceService(new ExpenseService(groupService)) {
            @Override
            public Map<MemberModel, Long> balancesFor(GroupModel ignored) {
                return BalanceService.calculate(members, expenses, Collections.emptyList());
            }
        };

        final List<String> lines = new ArrayList<>();
        onFxThread(() -> {
            final MainView view = new MainView(balances);
            view.update(groupService);
            for (Node child : view.getWhoOwesWhom().getChildren()) {
                if (child.getStyleClass().contains("debt")) {
                    lines.add(((Label) child).getText());
                }
            }
        });
        return lines;
    }

    private static ExpenseModel expense(MemberModel paidBy, long amountCents,
            MemberModel... sharedBy) {
        return new ExpenseModel(amountCents, PaymentMethod.DEBIT, LocalDate.of(2026, 12, 14),
                "Groceries", "", paidBy, Arrays.asList(sharedBy));
    }

    @Test
    @DisplayName("TC-051 The main screen lists who owes whom")
    void tc051_mainScreenListsWhoOwesWhom() throws Exception {
        final MemberModel adam = new MemberModel("Adam");
        final MemberModel claire = new MemberModel("Claire");
        final MemberModel francis = new MemberModel("Francis");

        final List<String> lines = linesShownFor(Arrays.asList(adam, claire, francis), Arrays.asList(
                expense(claire, 3000L, adam, claire, francis),
                expense(adam, 1200L, adam, francis)));

        assertEquals(Arrays.asList("Adam owes Claire $4.00", "Francis owes Claire $16.00"), lines);
    }

    @Test
    @DisplayName("With no expenses the who-owes-whom list is empty")
    void noExpensesShowsNoDebts() throws Exception {
        final List<String> lines = linesShownFor(
                Arrays.asList(new MemberModel("Adam"), new MemberModel("Claire")),
                Collections.emptyList());

        assertTrue(lines.isEmpty(), "nobody owes anything, so nothing should be listed");
    }
}
