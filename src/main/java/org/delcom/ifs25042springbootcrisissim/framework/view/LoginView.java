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

@Route("login")
@PageTitle("Masuk | CrisisSim")
public class LoginView extends Div implements BeforeEnterObserver {

    public LoginView(AuthUseCase authUseCase) {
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

        H2 title = new H2("Masuk");
        title.getStyle()
                .set("margin", "0")
                .set("font-family", "var(--crisis-font-display)")
                .set("font-size", "1.35rem")
                .set("color", "var(--crisis-heading)");
        Paragraph subtitle = new Paragraph("Masukkan username dan password operator Anda.");
        subtitle.getStyle().set("margin", "0 0 0.25rem 0").set("color", "var(--crisis-muted)").set("font-size", "0.86rem");

        TextField usernameField = new TextField("Username");
        usernameField.setId("login-username-field");
        usernameField.setPlaceholder("Contoh: admin");
        usernameField.setPrefixComponent(VaadinIcon.USER.create());
        usernameField.setWidthFull();
        usernameField.setRequired(true);
        usernameField.addAttachListener(e -> usernameField.getElement().executeJs(
                "const el = this.querySelector('input[slot=\"input\"]') || this.inputElement; if (el) el.id = 'login-username';"));

        PasswordField passwordField = new PasswordField("Password");
        passwordField.setId("login-password-field");
        passwordField.setPlaceholder("Masukkan password");
        passwordField.setPrefixComponent(VaadinIcon.LOCK.create());
        passwordField.setWidthFull();
        passwordField.setRequired(true);
        passwordField.addAttachListener(e -> passwordField.getElement().executeJs(
                "const el = this.querySelector('input[slot=\"input\"]') || this.inputElement; if (el) el.id = 'login-password';"));

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        Button loginButton = new Button("Masuk");
        loginButton.setId("login-submit");
        loginButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginButton.setWidthFull();
        loginButton.setHeight("42px");
        loginButton.getStyle().set("margin-top", "0.35rem");

        Runnable submitLogin = () -> {
            progressBar.setVisible(true);
            loginButton.setEnabled(false);
            try {
                User user = authUseCase.login(usernameField.getValue(), passwordField.getValue());
                AuthSession.reinitializeSession();
                AuthSession.setCurrentUserId(user.getId());
                ViewStyles.notifySuccess("Selamat datang, " + user.getFullName() + ".");
                getUI().ifPresent(ui -> ui.navigate(CommandCenterView.class));
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            } finally {
                progressBar.setVisible(false);
                loginButton.setEnabled(true);
            }
        };

        loginButton.addClickListener(event -> submitLogin.run());
        passwordField.addKeyPressListener(Key.ENTER, e -> submitLogin.run());

        RouterLink registerLink = new RouterLink("Belum punya akun? Daftar di sini", RegisterView.class);
        registerLink.getStyle().set("align-self", "center").set("margin-top", "0.45rem").set("font-size", "0.88rem");

        card.add(title, subtitle, usernameField, passwordField, progressBar, loginButton, registerLink);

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
