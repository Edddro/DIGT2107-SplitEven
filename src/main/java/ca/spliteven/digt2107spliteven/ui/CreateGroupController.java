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
            final String groupName = view.getGroupNameField().getText().strip();
            if (groupName.isEmpty()) {
                view.showGroupNameError("Group name cannot be blank");
                return;
            }
            final GroupModel group = new GroupModel(groupName);
            for (String member: view.getPendingMemberNames()) {
                group.addMember(new MemberModel(member));
            }
            if (onGroupAdded(group)) {
                navigator.showMain("Group saved.");
            }
        });
        view.getAddMemberButton().setOnAction(event -> {
            // Add's a member when Enter key is pressed. 
            view.addPendingMember();
        });
        view.getMemberNameField().setOnAction(event -> {
            view.addPendingMember();
        });
    }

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
