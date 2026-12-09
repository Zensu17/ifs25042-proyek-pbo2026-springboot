package org.delcom.ifs25042springbootcrisissim.config;

import org.delcom.ifs25042springbootcrisissim.adapter.ai.InMemoryCrisisAiService;
import org.delcom.ifs25042springbootcrisissim.adapter.ai.OpenAiCrisisService;
import org.delcom.ifs25042springbootcrisissim.adapter.presenter.CrisisReportExporter;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.IncidentRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.IncidentEventRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcIncidentEventRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcHelper;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcIncidentRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcResponseUnitRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.ResponseUnitRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.UserRepository;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.domain.repository.ICrisisAiService;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IIncidentRepository;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IIncidentEventRepository;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IResponseUnitRepository;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IUserRepository;
import org.delcom.ifs25042springbootcrisissim.usecase.AuthUseCase;
import org.delcom.ifs25042springbootcrisissim.usecase.CrisisAiUseCase;
import org.delcom.ifs25042springbootcrisissim.usecase.CrisisUseCase;
import org.delcom.ifs25042springbootcrisissim.usecase.DeploymentUseCase;
import org.delcom.ifs25042springbootcrisissim.usecase.UserUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "app.db.connection=h2",
                "app.root.username=admin",
                "app.root.password=admin12345",
                "app.upload-dir=target/test-uploads",
                "app.openai.endpoint=",
                "app.openai.key=",
                "app.openai.model="
        }
)
class AppConfigTest {

    @Autowired
    private IUserRepository userRepository;

    @Autowired
    private IIncidentRepository incidentRepository;

    @Autowired
    private IIncidentEventRepository incidentEventRepository;

    @Autowired
    private IResponseUnitRepository responseUnitRepository;

    @Autowired
    private ICrisisAiService crisisAiService;

    @Autowired
    private AuthUseCase authUseCase;

    @Autowired
    private UserUseCase userUseCase;

    @Autowired
    private CrisisUseCase crisisUseCase;

    @Autowired
    private DeploymentUseCase deploymentUseCase;

    @Autowired
    private CrisisAiUseCase crisisAiUseCase;

    @Autowired
    private CrisisReportExporter reportExporter;

    @Test
    void h2ContextWiresJdbcRepositoriesInMemoryAiAndSeedsAdmin() {
        assertInstanceOf(JdbcUserRepository.class, userRepository);
        assertInstanceOf(JdbcIncidentRepository.class, incidentRepository);
        assertInstanceOf(JdbcIncidentEventRepository.class, incidentEventRepository);
        assertInstanceOf(JdbcResponseUnitRepository.class, responseUnitRepository);
        assertInstanceOf(InMemoryCrisisAiService.class, crisisAiService);
        assertNotNull(userUseCase);
        assertNotNull(crisisUseCase);
        assertNotNull(deploymentUseCase);
        assertNotNull(crisisAiUseCase);
        assertNotNull(reportExporter);
        assertEquals("admin", authUseCase.login("admin", "admin12345").getUsername());
    }

    @Test
    void appConfigRoutesMemoryPgsqlAndOpenAiVariants() {
        AppConfig config = new AppConfig();
        assertNull(config.jdbcHelper("memory", "localhost", 5432, "db", "u", "p"));

        JdbcHelper h2Helper = config.jdbcHelper("h2", "localhost", 5432, "db", "u", "p");
        assertNotNull(h2Helper);

        // pgsql branch builds jdbc:postgresql:// URL and fails cleanly when Postgres is unreachable
        assertThrows(DomainException.class, () -> config.jdbcHelper("pgsql", "127.0.0.1", 1, "db", "u", "p"));

        ObjectProvider<JdbcHelper> provider = new FixedObjectProvider<>(h2Helper);
        assertInstanceOf(UserRepository.class, config.userRepository("memory", provider));
        assertInstanceOf(JdbcUserRepository.class, config.userRepository("h2", provider));
        assertInstanceOf(IncidentRepository.class, config.incidentRepository("memory", provider));
        assertInstanceOf(IncidentEventRepository.class, config.incidentEventRepository("memory", provider));
        assertInstanceOf(JdbcIncidentEventRepository.class, config.incidentEventRepository("h2", provider));
        assertInstanceOf(JdbcIncidentRepository.class, config.incidentRepository("h2", provider));
        assertInstanceOf(ResponseUnitRepository.class, config.responseUnitRepository("memory", provider));
        assertInstanceOf(JdbcResponseUnitRepository.class, config.responseUnitRepository("h2", provider));

        assertInstanceOf(InMemoryCrisisAiService.class, config.crisisAiService("", "k", "m"));
        assertInstanceOf(InMemoryCrisisAiService.class, config.crisisAiService("https://x", "", "m"));
        assertInstanceOf(InMemoryCrisisAiService.class, config.crisisAiService("https://x", "k", ""));
        assertInstanceOf(OpenAiCrisisService.class, config.crisisAiService("https://delcom.org/api/v1", "k", "m"));

        UserRepository emptyUsers = new UserRepository();
        config.authUseCase(emptyUsers, "", "pass");
        config.authUseCase(emptyUsers, "admin", "");
        assertTrue(emptyUsers.findAll().isEmpty());
    }

    private record FixedObjectProvider<T>(T value) implements ObjectProvider<T> {
        @Override public T getObject(Object... args) throws BeansException { return value; }
        @Override public T getIfAvailable() throws BeansException { return value; }
        @Override public T getIfUnique() throws BeansException { return value; }
        @Override public T getObject() throws BeansException { return value; }
    }
}
