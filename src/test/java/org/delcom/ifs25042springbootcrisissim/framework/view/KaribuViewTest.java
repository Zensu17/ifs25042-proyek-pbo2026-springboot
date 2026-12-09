package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.github.mvysny.kaributesting.v10.spring.MockSpringServlet;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.server.VaadinSession;
import jakarta.servlet.http.HttpServletResponse;
import kotlin.jvm.functions.Function0;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.framework.auth.AuthSession;
import org.delcom.ifs25042springbootcrisissim.usecase.AuthUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static com.github.mvysny.kaributesting.v10.LocatorJ._click;
import static com.github.mvysny.kaributesting.v10.LocatorJ._find;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static com.github.mvysny.kaributesting.v10.LocatorJ._setValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "app.db.connection=h2",
                "app.upload-dir=target/test-uploads",
                "app.openai.endpoint=",
                "app.openai.key=",
                "app.openai.model="
        }
)
class KaribuViewTest {

    private static Routes routes;

    @Autowired
    private ApplicationContext ctx;

    @Autowired
    private AuthUseCase authUseCase;

    @BeforeAll
    static void discoverRoutes() {
        routes = new Routes().autoDiscoverViews("org.delcom.ifs25042springbootcrisissim.framework.view");
    }

    @BeforeEach
    void setupVaadin() {
        Function0<UI> uiFactory = UI::new;
        MockSpringServlet servlet = new MockSpringServlet(routes, ctx, uiFactory);
        MockVaadin.setup(uiFactory, servlet);
    }

    @AfterEach
    void tearDownVaadin() {
        MockVaadin.tearDown();
    }

    @Test
    void unauthenticatedRootRedirectsToLoginWithRequiredElements() {
        UI.getCurrent().navigate("");
        assertEquals("Masuk", _get(H2.class).getText());
        _get(Main.class);
        assertEquals("Masuk", _get(Button.class, spec -> spec.withId("login-submit")).getText());
        _get(TextField.class, spec -> spec.withCaption("Username"));
        _get(PasswordField.class, spec -> spec.withCaption("Password"));

        UI.getCurrent().navigate("register");
        assertEquals("Daftar Akun", _get(H2.class).getText());
        _get(Main.class);
    }

    @Test
    void operatorCanLoginViewDashboardAndLogoutCleanly() {
        User op = authUseCase.register("karibuop1", "Karibu Operator", "operator1234");
        UI.getCurrent().navigate("login");

        _setValue(_get(TextField.class, spec -> spec.withCaption("Username")), "karibuop1");
        _setValue(_get(PasswordField.class, spec -> spec.withCaption("Password")), "operator1234");
        _click(_get(Button.class, spec -> spec.withId("login-submit")));

        assertTrue(AuthSession.isAuthenticated());
        assertEquals(op.getId(), AuthSession.getCurrentUserId().orElseThrow());
        assertEquals("Beranda Insiden", _get(H2.class).getText());

        // Role guard: regular USER cannot access UsersView
        UI.getCurrent().navigate("users");
        assertEquals("Beranda Insiden", _get(H2.class).getText());

        // Logout clears session and sets LOGGED_OUT_KEY
        _click(_get(Button.class, spec -> spec.withText("Keluar")));
        assertFalse(AuthSession.isAuthenticated());
        assertEquals(Boolean.TRUE, VaadinSession.getCurrent().getAttribute(AuthSession.LOGGED_OUT_KEY));
        assertEquals("Masuk", _get(H2.class).getText());
    }

    @Test
    void adminCanAccessUsersViewAndImageDialogTogglesZoom() {
        User admin = authUseCase.seedRootAdmin("karibuadmin", "admin12345");
        AuthSession.setCurrentUserId(admin.getId());

        UI.getCurrent().navigate("users");
        assertEquals("Daftar Pengguna", _get(H2.class).getText());
        _get(Main.class);

        UI.getCurrent().navigate("profile");
        assertEquals("Profil Saya", _get(H2.class).getText());
        _get(Main.class);

        ImagePreviewDialog dialog = new ImagePreviewDialog("Foto Uji", "/icons/icon.png");
        dialog.open();
        assertFalse(dialog.isZoomed());
        dialog.toggleZoom();
        assertTrue(dialog.isZoomed());
        dialog.toggleZoom();
        assertFalse(dialog.isZoomed());
    }

    @Test
    void demoReadyToSimulateAndViewSwitchWorkEndToEnd() {
        User op = authUseCase.register("karibudemo1", "Demo Operator", "operator1234");
        AuthSession.setCurrentUserId(op.getId());

        UI.getCurrent().navigate("");
        assertEquals("Beranda Insiden", _get(H2.class).getText());
        _get(Main.class);
        assertTrue(_find(H3.class).stream().anyMatch(h -> "Belum ada insiden aktif".equals(h.getText())));
        assertTrue(_find(H4.class).stream().noneMatch(h -> "Belum ada insiden aktif".equals(h.getText())));

        // 1-click Demo Siap Simulasi loads 3 incidents + 3 units and auto-deploys them to Step 3
        _click(_get(Button.class, spec -> spec.withText("Demo Siap Simulasi")));
        _click(_get(Button.class, spec -> spec.withText("Simulasi +1 Jam")));
        // Close the resulting simulation report dialog
        _click(_get(Button.class, spec -> spec.withText("Tutup")));

        // Toggle Card/Table views smoothly
        _click(_get(Button.class, spec -> spec.withText("Tampilan Tabel")));
        _click(_get(Button.class, spec -> spec.withText("Tampilan Kartu")));

        // Navigate to Unit Respon and verify quick type filter chips exist
        UI.getCurrent().navigate("units");
        assertEquals("Unit Respon", _get(H2.class).getText());
        _get(Main.class);
        _click(_get(Button.class, spec -> spec.withText("Tim SAR")));
        _click(_get(Button.class, spec -> spec.withText("Semua")));
    }

    @Test
    void notFoundErrorViewExposesMainLandmarkAnd404Status() {
        NotFoundErrorView view = new NotFoundErrorView();
        int status = view.setErrorParameter(null, new ErrorParameter<>(NotFoundException.class, new NotFoundException()));
        assertEquals(HttpServletResponse.SC_NOT_FOUND, status);
        _get(view, Main.class);
        assertEquals("CrisisSim", _get(view, H1.class).getText());
        assertEquals("Halaman Tidak Ditemukan", _get(view, H2.class).getText());
    }
}
