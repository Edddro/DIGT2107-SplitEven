package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.service.GroupService;
import javafx.scene.control.Alert;

import java.io.UncheckedIOException;

public class CreateGroupController {

    private final GroupService groupService;

    public CreateGroupController(GroupService groupService, CreateGroupView view, Navigator navigator) {
        this.groupService = groupService;
        view.getCancelButton().setOnAction(event -> {
            navigator.showMain();
        });
        view.getSaveButton().setOnAction(event -> {
            view.clearGroupNameError();
            // GroupModel refuses a blank name by throwing. Catching it here would be
            // too late to say anything useful, so ask the same question first.
            final String groupName = view.getGroupNameField().getText().strip();
            if (groupName.isEmpty()) {
                view.showGroupNameError("Group name cannot be blank");
                return;
            }
            // Built fresh on every press. Keeping one between presses meant a
            // retry after a failed save added the pending members a second time.
            final GroupModel group = new GroupModel(groupName);
            for (String member: view.getPendingMemberNames()) {
                group.addMember(new MemberModel(member));
            }
            // A failed save explains itself and leaves the form up with the
            // typed name still in it, so neither the confirmation nor the trip
            // back to the main screen should happen unless the save worked.
            if (onGroupAdded(group)) {
                navigator.showMain("Group saved.");
            }
        });
        view.getAddMemberButton().setOnAction(event -> {
            // Add's a member when Enter key is pressed. Good for accessibility.
            view.addPendingMember();
        });
        view.getMemberNameField().setOnAction(event -> {
            view.addPendingMember();
        });
    }

    /** Saves the group, or says why it could not be saved. True only if it was saved. */
    boolean onGroupAdded(GroupModel group) {
        try {
            groupService.addGroup(group);
            return true;
        } catch (UncheckedIOException error) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Could not save group");
            alert.setHeaderText("The group was not saved");
            alert.setContentText(error.getCause().getMessage());
            alert.showAndWait();
            return false;
        }
    }

}
