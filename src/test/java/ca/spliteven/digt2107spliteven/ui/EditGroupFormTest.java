package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.service.BalanceService;
import ca.spliteven.digt2107spliteven.service.ExpenseInput;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.GroupService;
import ca.spliteven.digt2107spliteven.storage.CsvStorage;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToolBar;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the Edit Group screen (GE-007, FR-020, FR-002) and how the main screen opens it. */
class EditGroupFormTest {

    @TempDir
    Path dataDirectory;

    private GroupService groupService;
    private GroupModel group;
    private BorderPane shell;
    private Navigator navigator;
    private EditGroupView view;

    // one window for every test. Enter only works once the scene is in a window that's showing
    private static Stage stage;

    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException alreadyRunning) {
            // Another test class in the same run started it first.
        }
        // Keep JavaFX running when a test class closes its window, so later UI tests still work.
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
                group = new GroupModel("Apartment 4B");
                // the standard group used by TC-064 and TC-075
                group.addMember(new MemberModel("Claire"));
                group.addMember(new MemberModel("Adam"));
                group.addMember(new MemberModel("Francis"));
                groupService.addGroup(group);
                shell = new BorderPane();
                navigator = new Navigator(groupService, new ExpenseService(groupService), shell);
                openEditGroup();
                if (stage == null) {
                    stage = new Stage();
                }
                stage.setScene(new Scene(shell));
                stage.show();
                // Builds the skins, which is what puts Enter on the scene.
                shell.applyCss();
                shell.layout();
            } catch (Exception error) {
                throw new IllegalStateException(error);
            }
        });
    }

    /** Opens a fresh Edit Group screen for the group. Run on the JavaFX thread. */
    private void openEditGroup() {
        view = new EditGroupView(group);
        new EditGroupController(groupService, view, navigator, group);
        shell.setCenter(view.getRoot());
        // Builds the skins, which is what puts Enter on the field.
        shell.applyCss();
        shell.layout();
    }

    private String groupNameError() {
        return errorTextAtRow(1);
    }

    private String memberNameError() {
        return errorTextAtRow(3);
    }

    private String removeError() {
        return errorTextAtRow(5);
    }

    // reads an error message out of the form: row 1 is under Group Name, row 3 under Member Name,
    // row 5 under the member list
    private String errorTextAtRow(int row) {
        final GridPane form = (GridPane) view.getRoot().getCenter();
        for (Node child : form.getChildren()) {
            final Integer childRow = GridPane.getRowIndex(child);
            if (child instanceof Label
                    && child.getStyleClass().contains("field-error")
                    && childRow != null && childRow == row) {
                return ((Label) child).getText();
            }
        }
        return null;
    }

    /** Presses Enter on a control. */
    private static void pressEnter(Node target) {
        target.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "\r", "", KeyCode.ENTER,
                false, false, false, false));
    }

    /** Finds a label or button anywhere on screen by its text, or null. */
    private static Node findByText(Node node, String text) {
        if (node instanceof Label && text.equals(((Label) node).getText())) {
            return node;
        }
        if (node instanceof Button && text.equals(((Button) node).getText())) {
            return node;
        }
        final Iterable<Node> children = node instanceof ToolBar
                ? ((ToolBar) node).getItems()
                : node instanceof Parent ? ((Parent) node).getChildrenUnmodifiable() : null;
        if (children != null) {
            for (Node child : children) {
                final Node found = findByText(child, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @Test
    @DisplayName("TC-064 Rename a group")
    void tc064_renameGroup() throws Exception {
        onFxThread(() -> {
            view.getGroupNameField().setText("Unit 12");
            view.getSaveButton().fire();
        });

        final GroupModel renamed = groupService.getGroups().get(0);
        assertEquals("Unit 12", renamed.getName());
        assertEquals(group.getId(), renamed.getId());
        assertEquals(List.of("Claire", "Adam", "Francis"), memberNames(renamed.getMembers()));
        assertNotNull(findByText(shell.getCenter(), "Group saved."),
                "the main screen should show the confirmation");
    }

    @Test
    @DisplayName("TC-065 Blank new group name is refused")
    void tc065_blankNewGroupNameIsRefused() throws Exception {
        onFxThread(() -> {
            view.getMemberNameField().setText("Edward");
            view.getAddMemberButton().fire();
            view.getGroupNameField().setText("   ");
            view.getSaveButton().fire();
        });

        assertEquals("Group name cannot be blank", groupNameError());
        assertEquals("Apartment 4B", group.getName());
        assertEquals(3, group.getMembers().size(), "the new member should not be saved either");
        assertEquals(List.of("Claire", "Adam", "Francis", "Edward"), memberNamesOnScreen(),
                "the new member should still be listed so nothing typed is lost");
        assertSame(view.getRoot(), shell.getCenter(), "the Edit Group screen should stay open");
    }

    @Test
    @DisplayName("TC-075 Add a member to an existing group")
    void tc075_addMemberToExistingGroup() throws Exception {
        final ExpenseService expenseService = new ExpenseService(groupService);
        final BalanceService balanceService = new BalanceService(expenseService);
        final MemberModel claire = group.getMembers().get(0);
        final MemberModel adam = group.getMembers().get(1);
        final AtomicReference<Map<MemberModel, Long>> before = new AtomicReference<>();
        onFxThread(() -> {
            assertTrue(expenseService.add(group, new ExpenseInput("20.00", claire,
                    PaymentMethod.DEBIT, LocalDate.of(2026, 12, 1), "Groceries",
                    "No Frills run", List.of(claire, adam))).isValid());
            before.set(balanceService.balancesFor(group));
        });

        // Cancel throws away a member that was not saved.
        onFxThread(() -> {
            view.getMemberNameField().setText("Edward");
            view.getAddMemberButton().fire();
            view.getCancelButton().fire();
        });
        assertEquals(List.of("Claire", "Adam", "Francis"), memberNames(group.getMembers()));

        // Enter lists the member but saves nothing until Save.
        onFxThread(() -> {
            openEditGroup();
            view.getMemberNameField().setText("Edward");
            view.getMemberNameField().requestFocus();
            pressEnter(view.getMemberNameField());
        });
        assertEquals(List.of("Claire", "Adam", "Francis", "Edward"), memberNamesOnScreen());
        assertEquals("", view.getMemberNameField().getText(), "the field is ready for the next name");
        assertEquals(3, group.getMembers().size(), "nothing should be saved before Save");
        assertSame(view.getRoot(), shell.getCenter(), "Enter should not leave the screen");

        onFxThread(() -> view.getSaveButton().fire());

        final List<MemberModel> members = groupService.getGroups().get(0).getMembers();
        assertEquals(4, members.size());
        final MemberModel edward = members.get(3);
        assertEquals("Edward", edward.getName());
        assertNotNull(edward.getId());
        assertEquals(claire.getId(), members.get(0).getId(), "existing members keep their IDs");
        final Map<MemberModel, Long> after = balanceService.balancesFor(group);
        for (Map.Entry<MemberModel, Long> entry : before.get().entrySet()) {
            assertEquals(entry.getValue(), after.get(entry.getKey()), "existing balances are unchanged");
        }
        assertEquals(0L, after.get(edward));
        assertNotNull(findByText(shell.getCenter(), "Group saved."),
                "the main screen should show the confirmation");
    }

    @Test
    @DisplayName("TC-037 Remove a member with a zero balance")
    void tc037_removeMemberWithZeroBalance() throws Exception {
        onFxThread(() -> {
            groupService.addMember(group, new MemberModel("Edward"));
            openEditGroup();
        });
        assertTrue(view.getRemoveButton().isDisabled(), "Remove needs a selected member");

        onFxThread(() -> {
            view.getMemberList().getSelectionModel().select(3);
            view.getRemoveButton().fire();
        });
        assertEquals(List.of("Claire", "Adam", "Francis"), memberNamesOnScreen());
        assertEquals(4, group.getActiveMembers().size(), "nothing should be saved before Save");

        onFxThread(() -> view.getSaveButton().fire());

        assertEquals(List.of("Claire", "Adam", "Francis"),
                memberNames(groupService.getGroups().get(0).getActiveMembers()));
        assertNotNull(findByText(shell.getCenter(), "Group saved."),
                "the main screen should show the confirmation");
    }

    @Test
    @DisplayName("TC-038 A member with a balance cannot be removed")
    void tc038_memberWithBalanceCannotBeRemoved() throws Exception {
        onFxThread(() -> {
            assertTrue(new ExpenseService(groupService).add(group, new ExpenseInput("30.00",
                    group.getMembers().get(0), PaymentMethod.DEBIT, LocalDate.of(2026, 12, 1),
                    "Groceries", "", group.getMembers())).isValid());
            view.getMemberList().getSelectionModel().select(1);
            view.getRemoveButton().fire();
        });

        assertEquals("Adam still owes $10.00", removeError());
        assertEquals(List.of("Claire", "Adam", "Francis"), memberNamesOnScreen());

        onFxThread(() -> view.getSaveButton().fire());
        assertEquals(List.of("Claire", "Adam", "Francis"), memberNames(group.getActiveMembers()));
    }

    @Test
    @DisplayName("TC-005 Blank member name is refused on the Edit Group screen")
    void tc005_blankMemberNameIsRefused() throws Exception {
        onFxThread(() -> {
            view.getMemberNameField().setText("   ");
            view.getAddMemberButton().fire();
        });

        assertEquals("Member name cannot be blank", memberNameError());
        assertEquals(List.of("Claire", "Adam", "Francis"), memberNamesOnScreen(),
                "no member should have been listed");
    }

    private List<String> memberNamesOnScreen() {
        return memberNames(view.getMemberList().getItems());
    }

    private static List<String> memberNames(List<MemberModel> members) {
        return members.stream().map(MemberModel::getName).collect(Collectors.toList());
    }
}
