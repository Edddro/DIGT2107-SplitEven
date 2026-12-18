package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.service.GroupService;
import javafx.scene.control.Alert;

import java.io.UncheckedIOException;

public class EditGroupController {

    public EditGroupController(GroupService groupService, EditGroupView view,
                               Navigator navigator, GroupModel group) {
        view.getCancelButton().setOnAction(event -> navigator.showMain());
        view.getSaveButton().setOnAction(event -> {
            view.clearGroupNameError();
            try {
                groupService.saveGroupChanges(group, view.getGroupNameField().getText(),
                        view.getPendingMembers(), view.getRemovedMembers());
            } catch (IllegalArgumentException error) {
                view.showGroupNameError(error.getMessage());   // e.g. "Group name cannot be blank"
                return;
            } catch (UncheckedIOException error) {
                showSaveError(error);
                return;
            }
            navigator.showMain("Group saved.");
        });
        // New members are only listed until Save (FR-002); Cancel throws them away.
        view.getAddMemberButton().setOnAction(event -> addPendingMember(view));
        view.getMemberNameField().setOnAction(event -> addPendingMember(view));
        view.getRemoveButton().setOnAction(event -> {
            final MemberModel member = view.getMemberList().getSelectionModel().getSelectedItem();
            try {
                groupService.requireSettled(group, member);
            } catch (IllegalArgumentException error) {
                view.showRemoveError(error.getMessage());   // e.g. "Adam still owes $10.00"
                return;
            }
            view.removeMember(member);
        });
    }

    private static void addPendingMember(EditGroupView view) {
        final MemberModel member;
        try {
            member = new MemberModel(view.getMemberNameField().getText().strip());
        } catch (IllegalArgumentException error) {
            view.showMemberError(error.getMessage());   // "Member name cannot be blank"
            return;
        }
        view.addPendingMember(member);
    }

    private static void showSaveError(UncheckedIOException error) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Could not save group");
        alert.setHeaderText("The group was not saved");
        alert.setContentText(error.getCause().getMessage());
        alert.showAndWait();
    }
}
