package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteParameters;
import org.delcom.ifs25042springbootcrisissim.adapter.storage.FileStorage;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.framework.auth.AuthSession;
import org.delcom.ifs25042springbootcrisissim.usecase.UserUseCase;

import java.util.List;
import java.util.Locale;

@Route(value = "users", layout = MainLayout.class)
@PageTitle("Daftar Pengguna | CrisisSim")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {

    private final UserUseCase userUseCase;
    private final FileStorage fileStorage;
    private User currentUser;
    private List<User> allUsers = List.of();
    private final TextField searchField = new TextField("Cari Pengguna");
    private final Grid<User> userGrid = new Grid<>();

    public UsersView(UserUseCase userUseCase, FileStorage fileStorage) {
        this.userUseCase = userUseCase;
        this.fileStorage = fileStorage;
        setPadding(false);
        setSpacing(false);
        setWidthFull();

        Main container = new Main();
        container.addClassName("crisis-page-container");

        HorizontalLayout pageHeader = ViewStyles.pageHeader(
                "Daftar Pengguna",
                "Pantau operator atau hapus akun operator yang tidak aktif (ADMIN)."
        );

        searchField.setPlaceholder("Cari username atau nama lengkap...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setWidthFull();
        searchField.setValueChangeMode(ValueChangeMode.EAGER);
        searchField.addValueChangeListener(e -> applyFilter());

        GridStyles.apply(userGrid);
        userGrid.addComponentColumn(user -> {
            Avatar avatar = new Avatar(user.getFullName());
            if (user.getAvatarPath() != null && !user.getAvatarPath().isBlank()) {
                avatar.setImage(user.getAvatarPath());
            }
            return avatar;
        }).setHeader("Avatar").setAutoWidth(true);
        userGrid.addColumn(User::getUsername).setHeader("Username").setAutoWidth(true);
        userGrid.addColumn(User::getFullName).setHeader("Nama Lengkap").setFlexGrow(1);
        userGrid.addComponentColumn(user -> ViewStyles.badge(
                user.getRole().name(),
                user.isAdmin() ? "badge primary" : "badge contrast"
        )).setHeader("Role").setAutoWidth(true);
        userGrid.addComponentColumn(user -> {
            Button viewBtn = new Button("Lihat Insiden", VaadinIcon.EYE.create(), e ->
                    getUI().ifPresent(ui -> ui.navigate(
                            UserIncidentsView.class,
                            new RouteParameters("userId", user.getId())
                    ))
            );
            viewBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);

            HorizontalLayout actions = new HorizontalLayout(viewBtn);
            boolean canDelete = currentUser != null && !user.isAdmin() && !user.getId().equals(currentUser.getId());
            if (canDelete) {
                Button deleteBtn = new Button("Hapus", VaadinIcon.TRASH.create(), e ->
                        ViewStyles.confirmDelete(
                                "Hapus Akun Operator",
                                "Hapus permanen akun @" + user.getUsername() + " (" + user.getFullName()
                                        + ") beserta seluruh insiden dan unit respon miliknya?",
                                "Hapus Akun",
                                () -> {
                                    try {
                                        User deleted = userUseCase.deleteUser(currentUser, user.getId());
                                        deleteAvatarQuietly(deleted.getAvatarPath());
                                        refreshUsers();
                                        ViewStyles.notifySuccess("Akun @" + deleted.getUsername() + " telah dihapus.");
                                    } catch (DomainException ex) {
                                        ViewStyles.notifyError(ex.getMessage());
                                    }
                                }
                        )
                );
                deleteBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
                actions.add(deleteBtn);
            }
            return actions;
        }).setHeader("Aksi").setAutoWidth(true);

        PageCard card = new PageCard("Pengguna Terdaftar",
                "Pemantauan data pengguna bersifat hanya-baca; akun non-ADMIN dapat dihapus bila diperlukan.",
                searchField, userGrid);
        container.add(pageHeader, card);
        add(container);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        currentUser = AuthSession.getCurrentUser(userUseCase).orElse(null);
        if (currentUser == null) {
            event.rerouteTo(LoginView.class);
            return;
        }
        if (!currentUser.isAdmin()) {
            ViewStyles.notifyError("Akses ditolak: halaman ini khusus ADMIN.");
            event.rerouteTo(CommandCenterView.class);
            return;
        }
        refreshUsers();
    }

    private void refreshUsers() {
        allUsers = userUseCase.listAllUsers(currentUser);
        applyFilter();
    }

    private void applyFilter() {
        String q = searchField.getValue() == null ? "" : searchField.getValue().trim().toLowerCase(Locale.ROOT);
        List<User> filtered = q.isEmpty()
                ? allUsers
                : allUsers.stream()
                        .filter(u -> u.getUsername().toLowerCase(Locale.ROOT).contains(q)
                                || u.getFullName().toLowerCase(Locale.ROOT).contains(q))
                        .toList();
        userGrid.setItems(filtered);
    }

    private void deleteAvatarQuietly(String path) {
        if (path == null || path.isBlank()) {
            return;
        }
        try {
            fileStorage.delete(path);
        } catch (DomainException ignored) {
            // Hapus akun DB tetap berhasil meskipun file fisik sudah tidak ada.
        }
    }
}
