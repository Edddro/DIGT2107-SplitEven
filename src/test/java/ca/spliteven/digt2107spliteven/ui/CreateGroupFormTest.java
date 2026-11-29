package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.service.ExpenseService;
import ca.spliteven.digt2107spliteven.service.GroupService;
import ca.spliteven.digt2107spliteven.storage.CsvStorage;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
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
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the Create Group form's messages (UI-002, FR-015).
 *
 */
class CreateGroupFormTest {

    @TempDir
    Path dataDirectory;

    private GroupService groupService;
    private CreateGroupView view;

    /**
     * One window, reused by every test. Save and Cancel only claim Enter and Esc
     * once their scene belongs to a window that is showing, so a form tested
     * outside one would answer the keyboard differently than it does in the app.
     */
    private static Stage stage;

    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException alreadyRunning) {
            // Another test class in the same run started it first.
        }
    }

    /**
     * Runs a block on the JavaFX thread and waits, so assertions see the result.
     */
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
                final ExpenseService expenseService = new ExpenseService(groupService);
                final Navigator navigator = new Navigator(groupService, expenseService, new BorderPane());
                view = new CreateGroupView();
                new CreateGroupController(groupService, view, navigator);
                if (stage == null) {
                    stage = new Stage();
                }
                stage.setScene(new Scene(view.getRoot()));
                stage.show();
                // Builds the skins, which is what puts Enter and Esc on the scene.
                view.getRoot().applyCss();
                view.getRoot().layout();
            } catch (Exception error) {
                throw new IllegalStateException(error);
            }
        });
    }

    /** Presses Enter on a control, as a keyboard user would. */
    private static void pressEnter(Node target) {
        target.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "\r", "", KeyCode.ENTER,
                false, false, false, false));
    }

    /**
     * Reads an error message straight out of the scene graph, by the grid row it
     * sits on: row 1 is under Group Name, row 3 is under Member Name. Going
     * through the real layout keeps the test honest. a label the form never
     * added would read as absent here, which is the bug these cases exist for.
     */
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
        return null; // the label was never added to the form
    }

    @Test
    @DisplayName("TC-037 Blank group name shows a message")
    void tc037_blankGroupNameShowsAMessage() throws Exception {
        onFxThread(() -> {
            view.getGroupNameField().setText("");
            view.getSaveButton().fire();
        });

        assertEquals("Group name cannot be blank", errorTextAtRow(1));
        assertTrue(groupService.getGroups().isEmpty(), "no group should have been saved");
    }

    @Test
    @DisplayName("TC-037b A group name of only spaces shows the same message")
    void tc037b_whitespaceGroupNameShowsAMessage() throws Exception {
        onFxThread(() -> {
            view.getGroupNameField().setText("    ");
            view.getSaveButton().fire();
        });

        assertEquals("Group name cannot be blank", errorTextAtRow(1));
        assertTrue(groupService.getGroups().isEmpty(), "no group should have been saved");
    }

    @Test
    @DisplayName("TC-038 Blank member name shows a message")
    void tc038_blankMemberNameShowsAMessage() throws Exception {
        onFxThread(() -> {
            view.getMemberNameField().setText("   ");
            view.getAddMemberButton().fire();
        });

        assertEquals("Enter a name", errorTextAtRow(3));
        assertTrue(view.getPendingMemberNames().isEmpty(), "no member should have been added");
    }

    @Test
    @DisplayName("TC-038b The member name message clears once a real name is added")
    void tc038b_memberMessageClearsAfterAValidName() throws Exception {
        onFxThread(() -> {
            view.getMemberNameField().setText("");
            view.getAddMemberButton().fire();
        });
        assertEquals("Enter a name", errorTextAtRow(3), "the message should be showing first");

        onFxThread(() -> {
            view.getMemberNameField().setText("Claire");
            view.getAddMemberButton().fire();
        });

        assertEquals("", errorTextAtRow(3), "the message should be gone");
        assertEquals(List.of("Claire"), view.getPendingMemberNames());
        assertEquals("", view.getMemberNameField().getText(), "the field should be ready for the next name");
    }

    @Test
    @DisplayName("TC-039 A valid group is saved and the message is cleared")
    void tc039_validGroupIsSaved() throws Exception {
        onFxThread(() -> {
            view.getGroupNameField().setText("Apartment 4B");
            view.getMemberNameField().setText("Claire");
            view.getAddMemberButton().fire();
            view.getSaveButton().fire();
        });

        assertEquals(1, groupService.getGroups().size());
        final GroupModel saved = groupService.getGroups().get(0);
        assertEquals("Apartment 4B", saved.getName());
        assertEquals(1, saved.getMembers().size());
        assertEquals("", errorTextAtRow(1), "no error should be left showing");
    }

    @Test
    @DisplayName("TC-039b A name with padding is stored trimmed")
    void tc039b_groupNameIsTrimmed() throws Exception {
        onFxThread(() -> {
            view.getGroupNameField().setText("  Apartment 4B  ");
            view.getSaveButton().fire();
        });

        assertEquals("Apartment 4B", groupService.getGroups().get(0).getName());
    }

    @Test
    @DisplayName("TC-031 Enter in the group name field saves the group")
    void tc031_enterSavesFromTheGroupNameField() throws Exception {
        onFxThread(() -> {
            view.getGroupNameField().setText("Trip");
            view.getGroupNameField().requestFocus();
            pressEnter(view.getGroupNameField());
        });

        assertEquals(1, groupService.getGroups().size(), "Enter should have saved the group");
        assertEquals("Trip", groupService.getGroups().get(0).getName());
    }

    @Test
    @DisplayName("TC-031b Enter in the member name field adds a member without saving")
    void tc031b_enterInTheMemberFieldDoesNotSave() throws Exception {
        onFxThread(() -> {
            view.getGroupNameField().setText("Trip");
            view.getMemberNameField().setText("Claire");
            view.getMemberNameField().requestFocus();
            pressEnter(view.getMemberNameField());
        });

        assertEquals(List.of("Claire"), view.getPendingMemberNames(),
                "Enter should have added the member");
        assertTrue(groupService.getGroups().isEmpty(),
                "Enter in the member field must not save a half-built group");
    }
}
