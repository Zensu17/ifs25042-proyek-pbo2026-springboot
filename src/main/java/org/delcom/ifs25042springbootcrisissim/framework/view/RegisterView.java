package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.framework.auth.AuthSession;
import org.delcom.ifs25042springbootcrisissim.usecase.AuthUseCase;

@Route("register")
@PageTitle("Daftar | CrisisSim")
public class RegisterView extends Div implements BeforeEnterObserver {

    public RegisterView(AuthUseCase authUseCase) {
        addClassName("crisis-auth-page");

        Header topBar = new Header(new ThemeToggleButton());
        topBar.addClassName("crisis-auth-topbar");

        Image logo = new Image("favicon.svg", "");
        logo.getElement().setAttribute("aria-hidden", "true");
        logo.addClassName("crisis-auth-logo");
        logo.setWidth("44px");
        logo.setHeight("44px");

        H1 brandTitle = new H1("CrisisSim");
        brandTitle.getStyle()
                .set("margin", "0")
                .set("font-family", "var(--crisis-font-display)")
                .set("font-size", "1.6rem")
                .set("font-weight", "700")
                .set("color", "var(--crisis-heading)");

        Paragraph brandSub = new Paragraph("Posko Simulasi & Koordinasi Tanggap Bencana");
        brandSub.getStyle().set("margin", "0").set("font-size", "0.9rem").set("color", "var(--crisis-muted)");

        Div brandBlock = new Div(logo, brandTitle, brandSub);
        brandBlock.addClassName("crisis-auth-brand");

        VerticalLayout card = new VerticalLayout();
        card.addClassName("crisis-auth-box");
        card.setPadding(false);
        card.setSpacing(true);

        H2 title = new H2("Daftar Akun");
        title.getStyle()
                .set("margin", "0")
                .set("font-family", "var(--crisis-font-display)")
                .set("font-size", "1.35rem")
                .set("color", "var(--crisis-heading)");
        Paragraph subtitle = new Paragraph("Isi data berikut untuk membuat akun operator baru.");
        subtitle.getStyle().set("margin", "0 0 0.25rem 0").set("color", "var(--crisis-muted)").set("font-size", "0.86rem");

        TextField usernameField = new TextField("Username");
        usernameField.setPlaceholder("Minimal 3 karakter");
        usernameField.setPrefixComponent(VaadinIcon.USER.create());
        usernameField.setWidthFull();
        usernameField.setRequired(true);

        TextField fullNameField = new TextField("Nama Lengkap");
        fullNameField.setPlaceholder("Contoh: Budi Santoso");
        fullNameField.setPrefixComponent(VaadinIcon.USER_CARD.create());
        fullNameField.setWidthFull();
        fullNameField.setRequired(true);

        PasswordField passwordField = new PasswordField("Password");
        passwordField.setPlaceholder("Minimal 8 karakter");
        passwordField.setPrefixComponent(VaadinIcon.LOCK.create());
        passwordField.setWidthFull();
        passwordField.setRequired(true);

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        Button registerButton = new Button("Daftar");
        registerButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        registerButton.setWidthFull();
        registerButton.setHeight("42px");
        registerButton.getStyle().set("margin-top", "0.35rem");

        Runnable submitRegister = () -> {
            progressBar.setVisible(true);
            registerButton.setEnabled(false);
            try {
                User user = authUseCase.register(
                        usernameField.getValue(),
                        fullNameField.getValue(),
                        passwordField.getValue()
                );
                AuthSession.reinitializeSession();
                AuthSession.setCurrentUserId(user.getId());
                ViewStyles.notifySuccess("Akun berhasil dibuat.");
                getUI().ifPresent(ui -> ui.navigate(CommandCenterView.class));
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            } finally {
                progressBar.setVisible(false);
                registerButton.setEnabled(true);
            }
        };

        registerButton.addClickListener(event -> submitRegister.run());
        passwordField.addKeyPressListener(Key.ENTER, e -> submitRegister.run());

        RouterLink loginLink = new RouterLink("Sudah punya akun? Masuk di sini", LoginView.class);
        loginLink.getStyle().set("align-self", "center").set("margin-top", "0.45rem").set("font-size", "0.88rem");

        card.add(title, subtitle, usernameField, fullNameField, passwordField, progressBar, registerButton, loginLink);

        Paragraph caption = new Paragraph("Simulasi Banjir, Gempa Bumi, dan Karhutla dengan penugasan armada respon.");
        caption.addClassName("crisis-auth-caption");

        Main authMain = new Main(brandBlock, card, caption);
        authMain.addClassName("crisis-auth-main");

        add(topBar, authMain);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.isAuthenticated()) {
            event.forwardTo(CommandCenterView.class);
        }
    }
}
