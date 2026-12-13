package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.service.SpendingSummaryService;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;

public class SpendingSummaryController {
    public SpendingSummaryController(SpendingSummaryService service, SpendingSummaryView view,
            Navigator navigator, GroupModel group) {
        view.getShow().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                try {
                    view.showSummary(service.summarize(group, view.getStart().getValue(),
                            view.getEnd().getValue()));
                } catch (IllegalArgumentException error) {
                    view.showError(error.getMessage());
                }
            }
        });
        view.getBack().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                navigator.showMain();
            }
        });
    }
}
