package org.delcom.ifs25042springbootcrisissim;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.Map;

@SpringBootApplication
@Push
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
public class App implements AppShellConfigurator {

    public static void main(String[] args) {
        DotEnv.load();
        run(args);
    }

    static ConfigurableApplicationContext run(String[] args) {
        return SpringApplication.run(App.class, args);
    }

    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addLink("preconnect", "https://fonts.googleapis.com");
        settings.addLink("preconnect", Map.of("href", "https://fonts.gstatic.com", "crossorigin", ""));
        settings.addLink("stylesheet",
                "https://fonts.googleapis.com/css2?family=Bricolage+Grotesque:wght@600;700&family=Figtree:wght@400;500;600;700&family=IBM+Plex+Mono:wght@500&display=swap");
        settings.addLink("icon", Map.of("type", "image/svg+xml", "href", "favicon.svg"));
        settings.addFavIcon("icon", "icons/icon.png", "192x192");
        settings.addLink("shortcut icon", "favicon.ico");
        settings.addMetaTag("theme-color", "#0F766E");
    }
}
