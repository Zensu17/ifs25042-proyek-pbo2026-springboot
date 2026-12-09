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
        settings.setPageTitle("CrisisSim | Posko Simulasi Bencana");
        settings.addMetaTag("description",
                "CrisisSim adalah platform manajemen respon bencana dan simulasi skenario darurat banjir, gempa bumi, dan karhutla dengan penugasan armada respon.");
        settings.addLink("preconnect", "https://fonts.googleapis.com");
        settings.addLink("preconnect", Map.of("href", "https://fonts.gstatic.com", "crossorigin", ""));
        settings.addLink("icon", Map.of("type", "image/svg+xml", "href", "favicon.svg"));
        settings.addFavIcon("icon", "icons/icon.png", "192x192");
        settings.addLink("shortcut icon", "favicon.ico");
        settings.addMetaTag("theme-color", "#0D6B63");
    }
}
