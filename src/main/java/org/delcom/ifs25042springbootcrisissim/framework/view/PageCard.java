package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

public class PageCard extends VerticalLayout {

    public PageCard(String title, String subtitle, Component... content) {
        addClassName("crisis-panel");
        setPadding(false);
        setSpacing(true);
        setWidthFull();

        if (title != null && !title.isBlank()) {
            H3 heading = new H3(title);
            heading.getStyle().set("margin", "0").set("font-size", "1.05rem").set("color", "var(--crisis-ink)");
            add(heading);
        }
        if (subtitle != null && !subtitle.isBlank()) {
            Paragraph sub = new Paragraph(subtitle);
            sub.getStyle().set("margin", "0").set("font-size", "0.85rem").set("color", "var(--crisis-muted)");
            add(sub);
        }
        if (content != null && content.length > 0) {
            add(content);
        }
    }
}
