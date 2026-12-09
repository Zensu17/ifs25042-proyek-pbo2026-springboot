package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

public class ImagePreviewDialog extends Dialog {

    private boolean zoomed = false;
    private final Image image;
    private final Span zoomBadge;
    private final Button zoomButton;

    public ImagePreviewDialog(String title, String imageUrl) {
        setWidth("min(820px, 94vw)");
        setCloseOnEsc(true);
        setCloseOnOutsideClick(true);

        H3 heading = new H3(title == null || title.isBlank() ? "Pratinjau Gambar" : title);
        heading.getStyle().set("margin", "0");

        zoomBadge = ViewStyles.badge("1.0x", "badge contrast");

        zoomButton = new Button("Perbesar 1.8x", VaadinIcon.SEARCH_PLUS.create(), e -> toggleZoom());
        zoomButton.addThemeVariants(ButtonVariant.LUMO_SMALL);

        Button closeButton = new Button("Tutup", e -> close());
        closeButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);

        HorizontalLayout controls = new HorizontalLayout(zoomBadge, zoomButton, closeButton);
        controls.setAlignItems(FlexComponent.Alignment.CENTER);
        controls.getStyle().set("flex-wrap", "wrap").set("gap", "0.4rem");

        HorizontalLayout header = new HorizontalLayout(heading, controls);
        header.setWidthFull();
        header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.getStyle().set("flex-wrap", "wrap").set("gap", "0.5rem");

        image = new Image(imageUrl, title);
        image.addClassName("crisis-zoom-image");
        image.getElement().setAttribute("title", "Klik untuk perbesar / perkecil (1.0x - 1.8x)");
        image.addClickListener(e -> toggleZoom());

        Div stage = new Div(image);
        stage.addClassName("crisis-zoom-stage");

        VerticalLayout content = new VerticalLayout(header, stage);
        content.setPadding(false);
        content.setSpacing(true);
        add(content);
    }

    public boolean isZoomed() {
        return zoomed;
    }

    public void toggleZoom() {
        zoomed = !zoomed;
        if (zoomed) {
            image.addClassName("is-zoomed");
            zoomBadge.setText("1.8x");
            zoomButton.setText("Normal 1.0x");
            zoomButton.setIcon(VaadinIcon.SEARCH_MINUS.create());
        } else {
            image.removeClassName("is-zoomed");
            zoomBadge.setText("1.0x");
            zoomButton.setText("Perbesar 1.8x");
            zoomButton.setIcon(VaadinIcon.SEARCH_PLUS.create());
        }
    }
}
