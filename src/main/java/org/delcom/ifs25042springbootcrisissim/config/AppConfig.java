package org.delcom.ifs25042springbootcrisissim.config;

import org.delcom.ifs25042springbootcrisissim.adapter.ai.InMemoryCrisisAiService;
import org.delcom.ifs25042springbootcrisissim.adapter.ai.OpenAiCrisisService;
import org.delcom.ifs25042springbootcrisissim.adapter.presenter.CrisisPresenter;
import org.delcom.ifs25042springbootcrisissim.adapter.presenter.CrisisReportExporter;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.IncidentRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.IncidentEventRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcIncidentEventRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcHelper;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcIncidentRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcResponseUnitRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.ResponseUnitRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.SchemaInitializer;
import org.delcom.ifs25042springbootcrisissim.adapter.repository.UserRepository;
import org.delcom.ifs25042springbootcrisissim.adapter.storage.FileStorage;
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
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AppConfig implements WebMvcConfigurer {

    private static final String MEMORY_CONNECTION = "memory";

    @Value("${app.upload-dir:uploads}")
    private String uploadDir = "uploads";

    @Bean
    public JdbcHelper jdbcHelper(
            @Value("${app.db.connection:pgsql}") String connectionType,
            @Value("${app.db.host:localhost}") String host,
            @Value("${app.db.port:5432}") int port,
            @Value("${app.db.database:crisissim}") String database,
            @Value("${app.db.username:postgres}") String username,
            @Value("${app.db.password:postgres}") String password
    ) {
        if (MEMORY_CONNECTION.equalsIgnoreCase(connectionType)) {
            return null;
        }
        String jdbcUrl;
        String dbUser;
        String dbPass;
        if ("h2".equalsIgnoreCase(connectionType)) {
            jdbcUrl = "jdbc:h2:mem:crisissim;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
            dbUser = "sa";
            dbPass = "";
        } else {
            jdbcUrl = String.format("jdbc:postgresql://%s:%d/%s", host, port, database);
            dbUser = username;
            dbPass = password;
        }
        JdbcHelper helper = new JdbcHelper(jdbcUrl, dbUser, dbPass);
        new SchemaInitializer(helper).initialize();
        return helper;
    }

    @Bean
    public IUserRepository userRepository(
            @Value("${app.db.connection:pgsql}") String connectionType,
            ObjectProvider<JdbcHelper> jdbcHelperProvider
    ) {
        if (MEMORY_CONNECTION.equalsIgnoreCase(connectionType)) {
            return new UserRepository();
        }
        return new JdbcUserRepository(jdbcHelperProvider.getObject());
    }

    @Bean
    public IIncidentRepository incidentRepository(
            @Value("${app.db.connection:pgsql}") String connectionType,
            ObjectProvider<JdbcHelper> jdbcHelperProvider
    ) {
        if (MEMORY_CONNECTION.equalsIgnoreCase(connectionType)) {
            return new IncidentRepository();
        }
        return new JdbcIncidentRepository(jdbcHelperProvider.getObject());
    }

    @Bean
    public IIncidentEventRepository incidentEventRepository(
            @Value("${app.db.connection:pgsql}") String connectionType,
            ObjectProvider<JdbcHelper> jdbcHelperProvider
    ) {
        if (MEMORY_CONNECTION.equalsIgnoreCase(connectionType)) {
            return new IncidentEventRepository();
        }
        return new JdbcIncidentEventRepository(jdbcHelperProvider.getObject());
    }

    @Bean
    public IResponseUnitRepository responseUnitRepository(
            @Value("${app.db.connection:pgsql}") String connectionType,
            ObjectProvider<JdbcHelper> jdbcHelperProvider
    ) {
        if (MEMORY_CONNECTION.equalsIgnoreCase(connectionType)) {
            return new ResponseUnitRepository();
        }
        return new JdbcResponseUnitRepository(jdbcHelperProvider.getObject());
    }

    @Bean
    public ICrisisAiService crisisAiService(
            @Value("${app.openai.endpoint:}") String endpoint,
            @Value("${app.openai.key:}") String apiKey,
            @Value("${app.openai.model:}") String model
    ) {
        if (endpoint.isBlank() || apiKey.isBlank() || model.isBlank()) {
            return new InMemoryCrisisAiService();
        }
        return new OpenAiCrisisService(endpoint, apiKey, model);
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String configuredUploadDir) {
        this.uploadDir = configuredUploadDir;
        return new FileStorage(configuredUploadDir);
    }

    @Bean
    public CrisisPresenter crisisPresenter() {
        return new CrisisPresenter();
    }

    @Bean
    public CrisisReportExporter crisisReportExporter(CrisisPresenter crisisPresenter) {
        return new CrisisReportExporter(crisisPresenter);
    }

    @Bean
    public AuthUseCase authUseCase(
            IUserRepository userRepository,
            @Value("${app.root.username:}") String rootUsername,
            @Value("${app.root.password:}") String rootPassword
    ) {
        AuthUseCase authUseCase = new AuthUseCase(userRepository);
        if (!rootUsername.isBlank() && !rootPassword.isBlank()) {
            authUseCase.seedRootAdmin(rootUsername, rootPassword);
        }
        return authUseCase;
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository) {
        return new UserUseCase(userRepository);
    }

    @Bean
    public CrisisUseCase crisisUseCase(IIncidentRepository incidentRepository,
                                       IResponseUnitRepository responseUnitRepository,
                                       IIncidentEventRepository incidentEventRepository) {
        return new CrisisUseCase(incidentRepository, responseUnitRepository, incidentEventRepository);
    }

    @Bean
    public DeploymentUseCase deploymentUseCase(IResponseUnitRepository responseUnitRepository,
                                               IIncidentRepository incidentRepository,
                                               IIncidentEventRepository incidentEventRepository) {
        return new DeploymentUseCase(responseUnitRepository, incidentRepository, incidentEventRepository);
    }

    @Bean
    public CrisisAiUseCase crisisAiUseCase(ICrisisAiService crisisAiService,
                                           IIncidentRepository incidentRepository,
                                           IResponseUnitRepository responseUnitRepository,
                                           DeploymentUseCase deploymentUseCase) {
        return new CrisisAiUseCase(crisisAiService, incidentRepository, responseUnitRepository, deploymentUseCase);
    }

    @Bean
    public StaticAssetCacheFilter staticAssetCacheFilter() {
        return new StaticAssetCacheFilter();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = new FileStorage(uploadDir).getUploadRoot().toUri().toString();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location);
    }
}
