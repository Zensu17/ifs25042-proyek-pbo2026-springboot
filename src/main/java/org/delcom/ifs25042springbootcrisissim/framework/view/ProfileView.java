package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25042springbootcrisissim.adapter.storage.FileStorage;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.framework.auth.AuthSession;
import org.delcom.ifs25042springbootcrisissim.usecase.UserUseCase;

@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil Saya | CrisisSim")
public class ProfileView extends VerticalLayout implements BeforeEnterObserver {

    private final UserUseCase userUseCase;
    private final FileStorage fileStorage;

    private String uploadedAvatarPath;

    private final Avatar avatarPreview = new Avatar();
    private final Button removeAvatarBtn = new Button("Hapus Foto", VaadinIcon.TRASH.create());
    private final TextField usernameField = new TextField("Username");
    private final TextField fullNameField = new TextField("Nama Lengkap");

    public ProfileView(UserUseCase userUseCase, FileStorage fileStorage) {
        this.userUseCase = userUseCase;
        this.fileStorage = fileStorage;

        setPadding(false);
        setSpacing(false);
        setWidthFull();

        Main container = new Main();
        container.addClassName("crisis-page-container");
        container.getStyle().set("max-width", "860px");

        HorizontalLayout pageHeader = ViewStyles.pageHeader(
                "Profil Saya",
                "Perbarui nama lengkap, foto profil, dan kata sandi akun Anda."
        );

        container.add(pageHeader, buildProfileCard(), buildPasswordCard());
        add(container);
    }

    private PageCard buildProfileCard() {
        avatarPreview.setWidth("72px");
        avatarPreview.setHeight("72px");

        removeAvatarBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
        removeAvatarBtn.addClickListener(e -> ViewStyles.confirmDelete(
                "Hapus Foto Profil",
                "Yakin ingin menghapus foto profil Anda saat ini?",
                "Hapus Foto",
                this::clearCurrentAvatar
        ));

        Upload avatarUpload = new Upload(UploadHandler.inMemory((metadata, data) -> ViewStyles.runSafely(() -> {
            String path = fileStorage.storeImage("avatars", metadata.contentType(), data);
            this.uploadedAvatarPath = path;
            avatarPreview.setImage(path);
            removeAvatarBtn.setVisible(true);
            ViewStyles.notifySuccess("Foto profil diunggah. Klik Simpan Profil untuk menerapkan.");
        })));
        avatarUpload.setAcceptedFileTypes("image/jpeg", "image/png", "image/webp");
        avatarUpload.setMaxFiles(1);
        avatarUpload.setMaxFileSize((int) FileStorage.MAX_FILE_SIZE_BYTES);
        avatarUpload.setDropAllowed(false);

        HorizontalLayout avatarRow = new HorizontalLayout(avatarPreview, avatarUpload, removeAvatarBtn);
        avatarRow.setAlignItems(Alignment.CENTER);
        avatarRow.setSpacing(true);
        avatarRow.getStyle().set("flex-wrap", "wrap");

        usernameField.setReadOnly(true);
        usernameField.setWidthFull();

        fullNameField.setWidthFull();
        fullNameField.setRequired(true);

        Button saveProfileBtn = new Button("Simpan Profil", VaadinIcon.CHECK.create(), e -> saveCurrentProfile());
        saveProfileBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        return new PageCard("Informasi Akun",
                "Foto profil mendukung JPG, PNG, atau WEBP maksimal 5 MB.",
                avatarRow, usernameField, fullNameField, saveProfileBtn);
    }

    private PageCard buildPasswordCard() {
        PasswordField currentPass = new PasswordField("Password Saat Ini");
        currentPass.setWidthFull();
        PasswordField newPass = new PasswordField("Password Baru (minimal 8 karakter)");
        newPass.setWidthFull();
        Span hint = new Span("Gunakan password yang mudah diingat namun aman.");
        hint.getStyle().set("color", "var(--crisis-muted)").set("font-size", "0.84rem");

        Button changePassBtn = new Button("Ganti Password", VaadinIcon.LOCK.create(),
                e -> changeCurrentPassword(currentPass, newPass));

        return new PageCard("Keamanan Akun",
                "Ubah password masuk Anda kapan saja.",
                currentPass, newPass, hint, changePassBtn);
    }

    private void clearCurrentAvatar() {
        User user = AuthSession.getCurrentUser(userUseCase).orElse(null);
        if (user == null) {
            return;
        }
        ViewStyles.runSafely(() -> {
            String oldAvatar = user.getAvatarPath();
            userUseCase.clearAvatar(user.getId());
            uploadedAvatarPath = null;
            avatarPreview.setImage(null);
            removeAvatarBtn.setVisible(false);
            deleteFileQuietly(oldAvatar);
            ViewStyles.notifySuccess("Foto profil dihapus.");
            getUI().ifPresent(ui -> ui.getPage().reload());
        });
    }

    private void saveCurrentProfile() {
        User user = AuthSession.getCurrentUser(userUseCase).orElse(null);
        if (user == null) {
            return;
        }
        ViewStyles.runSafely(() -> {
            String oldAvatar = user.getAvatarPath();
            userUseCase.updateProfile(
                    user.getId(),
                    fullNameField.getValue(),
                    uploadedAvatarPath
            );
            if (uploadedAvatarPath != null && oldAvatar != null && !oldAvatar.equals(uploadedAvatarPath)) {
                fileStorage.delete(oldAvatar);
            }
            uploadedAvatarPath = null;
            ViewStyles.notifySuccess("Profil berhasil diperbarui.");
            getUI().ifPresent(ui -> ui.getPage().reload());
        });
    }

    private void changeCurrentPassword(PasswordField currentPass, PasswordField newPass) {
        User user = AuthSession.getCurrentUser(userUseCase).orElse(null);
        if (user == null) {
            return;
        }
        ViewStyles.runSafely(() -> {
            userUseCase.changePassword(user.getId(), currentPass.getValue(), newPass.getValue());
            currentPass.clear();
            newPass.clear();
            ViewStyles.notifySuccess("Password berhasil diubah.");
        });
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User user = AuthSession.getCurrentUser(userUseCase).orElse(null);
        if (user == null) {
            event.rerouteTo(LoginView.class);
            return;
        }
        avatarPreview.setName(user.getFullName());
        boolean hasAvatar = user.getAvatarPath() != null && !user.getAvatarPath().isBlank();
        if (hasAvatar) {
            avatarPreview.setImage(user.getAvatarPath());
        } else {
            avatarPreview.setImage(null);
        }
        removeAvatarBtn.setVisible(hasAvatar);
        usernameField.setValue(user.getUsername());
        fullNameField.setValue(user.getFullName());
    }

    private void deleteFileQuietly(String path) {
        if (path == null || path.isBlank()) {
            return;
        }
        try {
            fileStorage.delete(path);
        } catch (DomainException _) {
            // Abaikan error file agar pembaruan DB tetap berjalan mulus.
        }
    }
}
