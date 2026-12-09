package org.delcom.ifs25042springbootcrisissim;

import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.component.page.Push;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppTest {

    @Test
    void appStartsAndShutsDownWithMemoryMode() {
        String[] args = {
                "--spring.main.web-application-type=none",
                "--spring.autoconfigure.exclude=com.vaadin.flow.spring.SpringBootAutoConfiguration",
                "--app.db.connection=memory",
                "--app.upload-dir=target/test-uploads",
                "--app.openai.endpoint=",
                "--app.openai.key=",
                "--app.openai.model="
        };
        App app = new App();
        assertNotNull(app);
        assertNotNull(App.class.getAnnotation(Push.class));
        app.configurePage(new AppShellSettings());

        try (ConfigurableApplicationContext ctx = App.run(args)) {
            assertTrue(ctx.isActive());
        }
        App.main(args);
    }
}
