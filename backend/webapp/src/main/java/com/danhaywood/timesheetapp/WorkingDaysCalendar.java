package com.danhaywood.timesheetapp;

import org.apache.causeway.extensions.fullcalendar.wkt.integration.fc.FullCalendar;
import org.apache.causeway.extensions.fullcalendar.wkt.ui.viewer.CalendaredCollectionAbstract;
import org.apache.causeway.viewer.wicket.model.causeway.WicketApplicationInitializer;
import org.apache.causeway.viewer.wicket.model.models.coll.CollectionModel;
import org.apache.wicket.Component;
import org.apache.wicket.behavior.Behavior;
import org.apache.wicket.markup.ComponentTag;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.request.resource.JavaScriptResourceReference;
import org.springframework.stereotype.Service;

/** Supply the owning period even when the collection has no events. */
@Service
public class WorkingDaysCalendar implements WicketApplicationInitializer {
    @Override public void init(WebApplication application) {
        application.getComponentInstantiationListeners().add(component -> {
            if (component instanceof FullCalendar) component.add(new PeriodRange());
        });
    }

    private static final class PeriodRange extends Behavior {
        @Override public void onComponentTag(Component component, ComponentTag tag) {
            var panel = component.findParent(CalendaredCollectionAbstract.class);
            if (panel == null || !(panel.getDefaultModel() instanceof CollectionModel model)
                    || model.getElementType().getCorrespondingClass() != PeriodWorkingDay.class) return;
            var owner = model.getParentObject();
            if (owner != null && owner.getPojo() instanceof InvoicingPeriod period) {
                tag.put("data-period-start", period.getStartDate().toString());
                // FullCalendar uses an exclusive upper bound.
                tag.put("data-period-end", period.getEndDate().plusDays(1).toString());
            }
        }

        @Override public void renderHead(Component component, IHeaderResponse response) {
            response.render(JavaScriptHeaderItem.forReference(
                    new JavaScriptResourceReference(WorkingDaysCalendar.class, "working-days.js")));
        }
    }
}
