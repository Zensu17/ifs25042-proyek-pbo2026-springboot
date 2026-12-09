package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.RouterLink;
import jakarta.servlet.http.HttpServletResponse;

@PageTitle("Halaman Tidak Ditemukan | CrisisSim")
public class NotFoundErrorView extends Div implements HasErrorParameter<NotFoundException> {

    public NotFoundErrorView() {
        VerticalLayout card = new VerticalLayout();
        card.addClassName("crisis-auth-box");
        card.setPadding(false);
        card.setSpacing(true);

        H2 title = new H2("Halaman Tidak Ditemukan");
        title.addClassName("crisis-auth-title");

        Paragraph subtitle = new Paragraph("Alamat yang Anda buka tidak tersedia di CrisisSim.");
        subtitle.addClassName("crisis-auth-subtitle");

        RouterLink backLink = new RouterLink("Kembali ke Beranda", CommandCenterView.class);
        backLink.addClassName("crisis-auth-switch-link");

        card.add(title, subtitle, backLink);
        ViewStyles.buildAuthPageShell(this, card);
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<NotFoundException> parameter) {
        return HttpServletResponse.SC_NOT_FOUND;
    }
}
