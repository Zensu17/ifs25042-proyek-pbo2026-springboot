package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitType;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;

public final class ViewStyles {

    private static final String STYLE_COLOR = "color";

    public record MetricItem(String label, String value, String detail, boolean critical) {
        public MetricItem(String label, String value, String detail) {
            this(label, value, detail, false);
        }
    }

    private ViewStyles() {
    }

    public static Span badge(String text, String themeName) {
        Span span = new Span(text);
        if (themeName != null && !themeName.isBlank()) {
            for (String token : themeName.trim().split("\\s+")) {
                span.getElement().getThemeList().add(token);
            }
        }
        return span;
    }

    public static void buildAuthPageShell(Div host, VerticalLayout card) {
        host.addClassName("crisis-auth-page");

        Header topBar = new Header(new ThemeToggleButton());
        topBar.addClassName("crisis-auth-topbar");

        Image logo = new Image("favicon.svg", "");
        logo.getElement().setAttribute("aria-hidden", "true");
        logo.addClassName("crisis-auth-logo");
        logo.setWidth("44px");
        logo.setHeight("44px");

        H1 brandTitle = new H1("CrisisSim");
        brandTitle.addClassName("crisis-auth-brand-title");

        Paragraph brandSub = new Paragraph("Posko Simulasi & Koordinasi Tanggap Bencana");
        brandSub.addClassName("crisis-auth-brand-sub");

        Div brandBlock = new Div(logo, brandTitle, brandSub);
        brandBlock.addClassName("crisis-auth-brand");

        Paragraph caption = new Paragraph("Simulasi Banjir, Gempa Bumi, dan Karhutla dengan penugasan armada respon.");
        caption.addClassName("crisis-auth-caption");

        Main authMain = new Main(brandBlock, card, caption);
        authMain.addClassName("crisis-auth-main");

        host.add(topBar, authMain);
    }

    public static HorizontalLayout pageHeader(String title, String subtitle, Component... actions) {
        H2 heading = new H2(title);
        heading.addClassName("crisis-page-title");

        Paragraph sub = new Paragraph(subtitle);
        sub.addClassName("crisis-page-subtitle");

        VerticalLayout left = new VerticalLayout(heading, sub);
        left.setPadding(false);
        left.setSpacing(false);

        HorizontalLayout actionRow = new HorizontalLayout(actions);
        actionRow.setSpacing(true);
        actionRow.setAlignItems(FlexComponent.Alignment.CENTER);
        actionRow.getStyle().set("flex-wrap", "wrap");

        HorizontalLayout header = new HorizontalLayout(left, actionRow);
        header.addClassName("crisis-page-header");
        header.setWidthFull();
        header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.getStyle().set("flex-wrap", "wrap").set("gap", "1rem");
        return header;
    }

    public static Div guideStep(String number, String title, String description) {
        Span num = new Span(number);
        num.addClassName("crisis-guide-num");

        Span titleSpan = new Span(title);
        titleSpan.getStyle().set("font-weight", "600").set("font-size", "0.86rem").set(STYLE_COLOR, "var(--crisis-ink)");
        Span descSpan = new Span(description);
        descSpan.getStyle().set("font-size", "0.8rem").set(STYLE_COLOR, "var(--crisis-muted)");

        VerticalLayout text = new VerticalLayout(titleSpan, descSpan);
        text.setPadding(false);
        text.setSpacing(false);

        Div item = new Div(num, text);
        item.addClassName("crisis-guide-step");
        return item;
    }

    public static void renderMetricsBar(Div container, MetricItem... items) {
        container.removeAll();
        container.addClassName("crisis-metrics-bar");
        for (MetricItem item : items) {
            Div cell = new Div();
            cell.addClassName("crisis-metric-cell");
            if (item.critical()) {
                cell.addClassName("metric-critical");
            }
            Span lbl = new Span(item.label());
            lbl.addClassName("crisis-metric-label");
            Span val = new Span(item.value());
            val.addClassName("crisis-metric-value");
            cell.add(lbl, val);
            if (item.detail() != null && !item.detail().isBlank()) {
                Span det = new Span(item.detail());
                det.addClassName("crisis-metric-detail");
                cell.add(det);
            }
            container.add(cell);
        }
    }

    public static Div emptyState(String title, String description, Component... actions) {
        Div box = new Div();
        box.addClassName("crisis-empty-state");
        H4 heading = new H4(title);
        heading.addClassName("crisis-empty-title");
        Paragraph desc = new Paragraph(description);
        desc.addClassName("crisis-empty-desc");
        box.add(heading, desc);
        if (actions != null && actions.length > 0) {
            HorizontalLayout row = new HorizontalLayout(actions);
            row.setSpacing(true);
            box.add(row);
        }
        return box;
    }

    public static Span incidentTypePill(IncidentType type) {
        VaadinIcon icon = switch (type) {
            case FLOOD -> VaadinIcon.DROP;
            case EARTHQUAKE -> VaadinIcon.LINE_CHART;
            case WILDFIRE -> VaadinIcon.FIRE;
        };
        String cssClass = switch (type) {
            case FLOOD -> "crisis-type-flood";
            case EARTHQUAKE -> "crisis-type-quake";
            case WILDFIRE -> "crisis-type-fire";
        };
        Span pill = new Span(icon.create(), new Span(type.getLabel()));
        pill.addClassNames("crisis-type-pill", cssClass);
        return pill;
    }

    public static Span unitTypePill(UnitType type) {
        VaadinIcon icon = switch (type) {
            case MEDICAL -> VaadinIcon.HEART;
            case SAR -> VaadinIcon.LIFEBUOY;
            case LOGISTICS -> VaadinIcon.TRUCK;
        };
        String cssClass = switch (type) {
            case MEDICAL -> "crisis-type-med";
            case SAR -> "crisis-type-sar";
            case LOGISTICS -> "crisis-type-log";
        };
        Span pill = new Span(icon.create(), new Span(type.getLabel()));
        pill.addClassNames("crisis-type-pill", cssClass);
        return pill;
    }

    public static VerticalLayout severityCell(double score, String label, String badgeTheme) {
        Span badge = badge(label, badgeTheme);

        Div bar = new Div();
        bar.addClassName("crisis-severity-bar");
        Div fill = new Div();
        fill.addClassName("crisis-severity-fill");
        double pct = Math.clamp(score * 10.0, 0.0, 100.0);
        fill.getStyle().set("width", pct + "%").set("background-color", severityColor(score));
        bar.add(fill);

        VerticalLayout cell = new VerticalLayout(badge, bar);
        cell.setPadding(false);
        cell.setSpacing(false);
        return cell;
    }

    private static String severityColor(double score) {
        if (score >= 7.5) {
            return "var(--crisis-danger)";
        }
        if (score >= 4.0) {
            return "var(--crisis-warning)";
        }
        return "var(--crisis-success)";
    }

    public static void attachMetricClick(Div metricsBar, int cellIndex, String tooltip, Runnable onClick) {
        if (cellIndex < 0 || cellIndex >= metricsBar.getComponentCount()) {
            return;
        }
        Component cell = metricsBar.getComponentAt(cellIndex);
        cell.getElement().getClassList().add("metric-clickable");
        if (tooltip != null && !tooltip.isBlank()) {
            cell.getElement().setAttribute("title", tooltip);
        }
        cell.getElement().addEventListener("click", e -> onClick.run());
    }

    public static void confirmDelete(String title, String message, String confirmLabel, Runnable onConfirm) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(title);
        dialog.setWidth("min(440px, 95vw)");

        Paragraph text = new Paragraph(message);
        text.getStyle().set("margin", "0").set(STYLE_COLOR, "var(--crisis-muted)").set("line-height", "1.5");

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        Button confirmBtn = new Button(confirmLabel, VaadinIcon.TRASH.create(), e -> {
            dialog.close();
            onConfirm.run();
        });
        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);

        dialog.add(text);
        dialog.getFooter().add(cancelBtn, confirmBtn);
        dialog.open();
    }

    public static void runSafely(Runnable action) {
        try {
            action.run();
        } catch (DomainException ex) {
            notifyError(ex.getMessage());
        }
    }

    public static void notifySuccess(String message) {
        Notification notification = Notification.show(message, 3500, Notification.Position.TOP_END);
        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    public static void notifyError(String message) {
        Notification notification = Notification.show(message, 5000, Notification.Position.TOP_END);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    public static void notifyInfo(String message) {
        Notification notification = Notification.show(message, 3500, Notification.Position.TOP_END);
        notification.addThemeVariants(NotificationVariant.LUMO_CONTRAST);
    }
}
