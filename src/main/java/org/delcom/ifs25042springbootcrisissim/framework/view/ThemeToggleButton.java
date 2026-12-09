package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.icon.VaadinIcon;

/**
 * Pengalih Mode Terang dan Mode Gelap yang tersinkron dengan localStorage
 * serta mengirim event untuk memperbarui warna grafik Chart.js.
 */
public class ThemeToggleButton extends Button {

    private boolean darkMode = false;

    public ThemeToggleButton() {
        addClassName("crisis-theme-toggle");
        addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
        applyAppearance();
        addClickListener(e -> {
            darkMode = !darkMode;
            applyAppearance();
            applyClientTheme(darkMode);
        });
        addAttachListener(e -> getElement().executeJs(
                "const saved = localStorage.getItem('crisis-theme') === 'dark';"
                        + "if (saved) document.documentElement.setAttribute('theme', 'dark');"
                        + "else document.documentElement.removeAttribute('theme');"
                        + "window.dispatchEvent(new CustomEvent('crisis-theme-changed'));"
                        + "this.$server.syncThemeFromClient(saved);"
        ));
    }

    @ClientCallable
    private void syncThemeFromClient(boolean savedDark) {
        this.darkMode = savedDark;
        applyAppearance();
    }

    private void applyAppearance() {
        if (darkMode) {
            setText("Mode Terang");
            setIcon(VaadinIcon.SUN_O.create());
            getElement().setAttribute("title", "Ubah ke tampilan terang");
            getElement().setAttribute("aria-label", "Ubah ke mode terang");
        } else {
            setText("Mode Gelap");
            setIcon(VaadinIcon.MOON_O.create());
            getElement().setAttribute("title", "Ubah ke tampilan gelap");
            getElement().setAttribute("aria-label", "Ubah ke mode gelap");
        }
    }

    private void applyClientTheme(boolean dark) {
        getElement().executeJs(
                "const dark = $0;"
                        + "if (dark) document.documentElement.setAttribute('theme', 'dark');"
                        + "else document.documentElement.removeAttribute('theme');"
                        + "localStorage.setItem('crisis-theme', dark ? 'dark' : 'light');"
                        + "window.dispatchEvent(new CustomEvent('crisis-theme-changed'));",
                dark
        );
    }
}
