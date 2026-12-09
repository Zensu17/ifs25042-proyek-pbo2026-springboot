package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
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
        VerticalLayout card = new VerticalLayout();
        card.addClassName("crisis-auth-box");
        card.setPadding(false);
        card.setSpacing(true);

        H2 title = new H2("Masuk");
        title.addClassName("crisis-auth-title");
        Paragraph subtitle = new Paragraph("Masukkan username dan password operator Anda.");
        subtitle.addClassName("crisis-auth-subtitle");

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
        registerLink.addClassName("crisis-auth-switch-link");

        card.add(title, subtitle, usernameField, passwordField, progressBar, loginButton, registerLink);
        ViewStyles.buildAuthPageShell(this, card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.isAuthenticated()) {
            event.forwardTo(CommandCenterView.class);
        }
    }
}
