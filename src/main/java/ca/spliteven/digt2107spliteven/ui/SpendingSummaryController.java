package ca.spliteven.digt2107spliteven.ui;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.service.SpendingSummaryService;
import ca.spliteven.digt2107spliteven.service.SpendingSummaryService.SummaryResult;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;

public class SpendingSummaryController {
    public SpendingSummaryController(SpendingSummaryService service, SpendingSummaryView view,
            Navigator navigator, GroupModel group) {
        view.getShow().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                SummaryResult result = service.summarize(group, view.getStart().getValue(),
                        view.getEnd().getValue());
                if (result.isValid()) {
                    view.showSummary(result.getSummary());
                } else {
                    view.showError(result.getErrorMessage());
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
