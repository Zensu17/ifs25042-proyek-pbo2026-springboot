package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Aside;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.framework.auth.AuthSession;
import org.delcom.ifs25042springbootcrisissim.usecase.UserUseCase;

public class MainLayout extends AppLayout implements BeforeEnterObserver {

    private static final String ARIA_LABEL = "aria-label";
    private static final String STYLE_FONT_SIZE = "font-size";
    private static final String STYLE_FONT_WEIGHT = "font-weight";
    private static final String ATTR_TITLE = "title";
    private static final String CLASS_DRAWER_FLOW_STEP = "crisis-drawer-flow-step";

    private final UserUseCase userUseCase;
    private final HorizontalLayout userBar = new HorizontalLayout();
    private final SideNav opsNav = new SideNav();
    private final SideNav accountNav = new SideNav();
    private final ThemeToggleButton themeToggleBtn = new ThemeToggleButton();

    public MainLayout(UserUseCase userUseCase) {
        this.userUseCase = userUseCase;
        setPrimarySection(Section.DRAWER);
        buildHeader();
        buildDrawer();
    }

    private void buildHeader() {
        DrawerToggle toggle = new DrawerToggle();
        Image logo = new Image("favicon.svg", "");
        logo.getElement().setAttribute("aria-hidden", "true");
        logo.addClassName("crisis-brand-logo");

        H1 brand = new H1("CrisisSim");
        brand.getStyle()
                .set("font-family", "var(--crisis-font-display)")
                .set(STYLE_FONT_SIZE, "1.1rem")
                .set("margin", "0")
                .set(STYLE_FONT_WEIGHT, "700")
                .set("color", "var(--crisis-heading)");

        RouterLink brandLink = new RouterLink(CommandCenterView.class);
        brandLink.add(logo, brand);
        brandLink.addClassName("crisis-brand-link");
        brandLink.getElement().setAttribute(ATTR_TITLE, "Kembali ke Beranda Insiden");

        Span deskLabel = new Span("Posko Simulasi Bencana");
        deskLabel.addClassName("crisis-brand-sub");

        Div brandWrap = new Div(brandLink, deskLabel);
        brandWrap.addClassName("crisis-brand-wrap");

        userBar.setAlignItems(FlexComponent.Alignment.CENTER);
        userBar.setSpacing(true);

        HorizontalLayout header = new HorizontalLayout(toggle, brandWrap, userBar);
        header.addClassName("crisis-navbar");
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.expand(brandWrap);
        Header navbarBanner = new Header(header);
        navbarBanner.setWidthFull();
        navbarBanner.getElement().setAttribute("role", "banner");
        addToNavbar(navbarBanner);
    }

    private void buildDrawer() {
        Image drawerLogo = new Image("favicon.svg", "");
        drawerLogo.getElement().setAttribute("aria-hidden", "true");
        drawerLogo.setWidth("26px");
        drawerLogo.setHeight("26px");
        Span drawerTitle = new Span("Menu Utama");
        drawerTitle.getStyle().set(STYLE_FONT_WEIGHT, "700").set(STYLE_FONT_SIZE, "0.92rem");

        RouterLink menuHomeLink = new RouterLink(CommandCenterView.class);
        menuHomeLink.add(drawerLogo, drawerTitle);
        menuHomeLink.addClassName("crisis-drawer-home-link");
        menuHomeLink.getElement().setAttribute(ATTR_TITLE, "Kembali ke Menu Utama (Beranda Insiden)");

        opsNav.setWidthFull();
        opsNav.getElement().setAttribute(ARIA_LABEL, "Navigasi operasional");
        accountNav.setWidthFull();
        accountNav.getElement().setAttribute(ARIA_LABEL, "Navigasi akun");

        Span opsLabel = new Span("Operasional");
        opsLabel.addClassName("crisis-nav-section-label");

        Span accountLabel = new Span("Akun");
        accountLabel.addClassName("crisis-nav-section-label");

        Span flowTitle = new Span("Alur Cepat");
        flowTitle.addClassName("crisis-drawer-flow-title");
        Span flowStep1 = new Span("1. Catat atau muat insiden");
        flowStep1.addClassName(CLASS_DRAWER_FLOW_STEP);
        Span flowStep2 = new Span("2. Tugaskan unit Siaga");
        flowStep2.addClassName(CLASS_DRAWER_FLOW_STEP);
        Span flowStep3 = new Span("3. Jalankan simulasi & ekspor");
        flowStep3.addClassName(CLASS_DRAWER_FLOW_STEP);
        Div drawerFlow = new Div(flowTitle, flowStep1, flowStep2, flowStep3);
        drawerFlow.addClassName("crisis-drawer-flow");

        Aside drawerContent = new Aside(menuHomeLink, opsLabel, opsNav, accountLabel, accountNav, drawerFlow);
        drawerContent.addClassName("crisis-drawer-content");
        drawerContent.getElement().setAttribute(ARIA_LABEL, "Navigasi dan panduan cepat");
        addToDrawer(drawerContent);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User currentUser = AuthSession.getCurrentUser(userUseCase).orElse(null);
        if (currentUser == null) {
            event.rerouteTo(LoginView.class);
            return;
        }
        refreshChrome(currentUser);
    }

    private void refreshChrome(User currentUser) {
        userBar.removeAll();
        Avatar avatar = new Avatar(currentUser.getFullName());
        if (currentUser.getAvatarPath() != null && !currentUser.getAvatarPath().isBlank()) {
            avatar.setImage(currentUser.getAvatarPath());
        }
        Span nameLabel = new Span(currentUser.getFullName());
        nameLabel.getStyle().set(STYLE_FONT_WEIGHT, "600").set(STYLE_FONT_SIZE, "0.9rem");
        RouterLink profileLink = new RouterLink(ProfileView.class);
        profileLink.add(avatar, nameLabel);
        profileLink.addClassName("crisis-user-link");
        profileLink.getElement().setAttribute(ATTR_TITLE, "Buka Profil Saya");

        Span roleBadge = ViewStyles.badge(
                currentUser.getRole().name(),
                currentUser.isAdmin() ? "badge primary" : "badge contrast"
        );
        Button logoutButton = new Button("Keluar", VaadinIcon.SIGN_OUT.create(), e -> {
            AuthSession.logout();
            getUI().ifPresent(ui -> ui.navigate(LoginView.class));
        });
        logoutButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);

        userBar.add(themeToggleBtn, profileLink, roleBadge, logoutButton);

        opsNav.removeAll();
        opsNav.addItem(new SideNavItem("Beranda Insiden", CommandCenterView.class, VaadinIcon.HOME.create()));
        opsNav.addItem(new SideNavItem("Unit Respon", UnitManagementView.class, VaadinIcon.TRUCK.create()));

        accountNav.removeAll();
        accountNav.addItem(new SideNavItem("Profil Saya", ProfileView.class, VaadinIcon.USER.create()));
        if (currentUser.isAdmin()) {
            accountNav.addItem(new SideNavItem("Daftar Pengguna", UsersView.class, VaadinIcon.USERS.create()));
        }
    }
}
