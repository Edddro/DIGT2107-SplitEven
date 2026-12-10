package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Changes an existing group (GE-007). Opens with the group's current name and members.
 * Members added or removed here are not saved until Save is pressed.
 */
public class EditGroupView {

    private final BorderPane root = new BorderPane();
    private final Button cancelButton = new Button("Cancel");
    private final Button saveButton = new Button("Save");
    private final TextField groupNameField = new TextField();
    private final Label groupNameError = errorLabel();
    private final Button addMemberButton = new Button("Add Member");
    private final TextField memberNameField = new TextField();
    private final Label memberError = errorLabel();
    private final ListView<MemberModel> memberList = new ListView<>();
    private final Button removeButton = new Button("Remove");
    private final Label removeError = errorLabel();
    private final List<MemberModel> pendingMembers = new ArrayList<>();
    private final List<MemberModel> removedMembers = new ArrayList<>();

    public EditGroupView(GroupModel group) {
        cancelButton.setCancelButton(true);
        saveButton.setDefaultButton(true);
        groupNameField.setText(group.getName());

        final Label groupNameLabel = new Label("Group Name");
        groupNameLabel.setLabelFor(groupNameField);
        final GridPane groupForm = new GridPane();
        groupForm.add(groupNameLabel, 0, 0);
        groupForm.add(groupNameField, 1, 0);
        groupForm.add(groupNameError, 1, 1);

        final Label memberNameLabel = new Label("Member Name");
        memberNameLabel.setLabelFor(memberNameField);
        groupForm.add(memberNameLabel, 0, 2);
        groupForm.add(memberNameField, 1, 2);
        groupForm.add(addMemberButton, 2, 2);
        groupForm.add(memberError, 1, 3);
        groupForm.add(memberList, 0, 4, 3, 1);
        memberList.getItems().setAll(group.getActiveMembers());
        groupForm.add(removeButton, 0, 5);
        groupForm.add(removeError, 1, 5, 2, 1);
        removeButton.disableProperty().bind(
                memberList.getSelectionModel().selectedItemProperty().isNull());
        memberList.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, current) -> removeError.setText(""));

        root.setCenter(groupForm);
        root.setBottom(new ToolBar(cancelButton, saveButton));
    }

    public void showGroupNameError(String message) {
        groupNameError.setText(message);
        groupNameField.requestFocus();           // cursor goes where the fix is (NFR-006)
    }

    public void clearGroupNameError() {
        groupNameError.setText("");
    }

    /** Lists a member who will be saved with Save, and clears the field for the next name (NFR-006). */
    public void addPendingMember(MemberModel member) {
        pendingMembers.add(member);
        memberList.getItems().add(member);
        memberNameField.clear();
        memberError.setText("");
        memberNameField.requestFocus();
    }

    public void showMemberError(String message) {
        memberError.setText(message);
        memberNameField.requestFocus();
    }

    /** Takes a member off the list. They are removed from the group with Save. */
    public void removeMember(MemberModel member) {
        if (!pendingMembers.remove(member)) {    // someone added on this screen was never saved
            removedMembers.add(member);
        }
        memberList.getItems().remove(member);
    }

    public void showRemoveError(String message) {
        removeError.setText(message);
    }

    /** Members added on this screen that have not been saved yet. */
    public List<MemberModel> getPendingMembers() {
        return Collections.unmodifiableList(pendingMembers);
    }

    /** Members taken off the list on this screen that are still saved in the group. */
    public List<MemberModel> getRemovedMembers() {
        return Collections.unmodifiableList(removedMembers);
    }

    public BorderPane getRoot() {
        return root;
    }

    public Button getCancelButton() {
        return cancelButton;
    }

    public Button getSaveButton() {
        return saveButton;
    }

    public TextField getGroupNameField() {
        return groupNameField;
    }

    public Button getAddMemberButton() {
        return addMemberButton;
    }

    public TextField getMemberNameField() {
        return memberNameField;
    }

    public ListView<MemberModel> getMemberList() {
        return memberList;
    }

    public Button getRemoveButton() {
        return removeButton;
    }

    private static Label errorLabel() {
        Label label = new Label();
        label.getStyleClass().add("field-error");
        label.setStyle("-fx-text-fill: #b3261e;");   // same colour as Create Group
        label.setWrapText(true);
        return label;
    }
}
