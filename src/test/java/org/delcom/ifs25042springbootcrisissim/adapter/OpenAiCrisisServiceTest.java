package org.delcom.ifs25042springbootcrisissim.adapter;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25042springbootcrisissim.adapter.ai.OpenAiCrisisService;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiCrisisScenario;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiTacticalPlan;
import org.delcom.ifs25042springbootcrisissim.domain.entity.FloodIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentDetails;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.MedicalTeam;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitType;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenAiCrisisServiceTest {

    private HttpServer server;
    private String baseUrl;
    private final AtomicInteger statusCode = new AtomicInteger(200);
    private final AtomicReference<String> responseBody = new AtomicReference<>("{}");
    private final AtomicReference<String> lastAuthHeader = new AtomicReference<>("");
    private final AtomicReference<String> lastRequestBody = new AtomicReference<>("");

    @BeforeEach
    void startMockServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            lastAuthHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            lastRequestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = responseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(statusCode.get(), bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
    }

    @AfterEach
    void stopMockServer() {
        server.stop(0);
    }

    @Test
    void validatesConfigurationAndNormalizesEndpoints() {
        assertThrows(ValidationException.class, () -> new OpenAiCrisisService(null, "k", "m"));
        assertThrows(ValidationException.class, () -> new OpenAiCrisisService(" ", "k", "m"));
        assertThrows(ValidationException.class, () -> new OpenAiCrisisService("http://x", null, "m"));
        assertThrows(ValidationException.class, () -> new OpenAiCrisisService("http://x", " ", "m"));
        assertThrows(ValidationException.class, () -> new OpenAiCrisisService("http://x", "k", null));
        assertThrows(ValidationException.class, () -> new OpenAiCrisisService("http://x", "k", " "));

        assertEquals("https://delcom.org/api/v1/chat/completions",
                OpenAiCrisisService.normalizeEndpoint("https://delcom.org/api/v1///"));
        assertEquals("https://api.openai.com/v1/chat/completions",
                OpenAiCrisisService.normalizeEndpoint("https://api.openai.com/v1/chat/completions"));

        OpenAiCrisisService svc = new OpenAiCrisisService(baseUrl + "/", "secret-key", "custom-model");
        assertEquals(baseUrl + "/chat/completions", svc.getTargetUrl());
        assertEquals("custom-model", svc.getModel());
    }

    @Test
    void generatesIncidentsWithMarkdownFencesSanitizationAndItemCap() {
        StringBuilder items = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            if (i > 0) {
                items.append(',');
            }
            String type = i == 0 ? "UNKNOWN_TYPE" : (i % 2 == 0 ? "EARTHQUAKE" : "WILDFIRE");
            String title = i == 0 ? "" : "Insiden " + i;
            String desc = i == 0 ? "" : "Deskripsi " + i;
            String loc = i == 0 ? "" : "Lokasi " + i;
            items.append(String.format(
                    "{\"incidentType\":\"%s\",\"title\":\"%s\",\"description\":\"%s\",\"location\":\"%s\","
                            + "\"affectedPeople\":50,\"waterLevelCm\":140,\"floodedAreaSqKm\":12,"
                            + "\"magnitude\":6.0,\"depthKm\":10,\"windSpeedKmh\":30,\"hotspotCount\":4}",
                    type, title, desc, loc));
        }
        String innerJson = "```json\\n{\\\"incidents\\\":[" + items.toString().replace("\"", "\\\"") + "]}\\n```";
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"" + innerJson + "\"}}]}");

        OpenAiCrisisService service = new OpenAiCrisisService(baseUrl, "my-key", "my-model");
        assertThrows(ValidationException.class, () -> service.generateIncidents(null));
        assertThrows(ValidationException.class, () -> service.generateIncidents(" "));

        List<AiGeneratedIncident> result = service.generateIncidents("buatkan banyak insiden");
        assertEquals(10, result.size());
        assertEquals(IncidentType.FLOOD, result.getFirst().getIncidentType());
        assertEquals("Insiden Bencana #1", result.getFirst().getTitle());
        assertEquals("Bearer my-key", lastAuthHeader.get());
        assertTrue(lastRequestBody.get().contains("\"model\":\"my-model\""));
    }

    @Test
    void recommendsDeploymentsAndParsesFencesAndEdgeCases() {
        String inner = "```\\n{\\\"situationSummary\\\":\\\"Prioritas utama banjir\\\",\\\"recommendations\\\":["
                + "{\\\"unitId\\\":\\\"u1\\\",\\\"incidentId\\\":\\\"i1\\\",\\\"rationale\\\":\\\"Cepat\\\"},"
                + "{\\\"unitId\\\":\\\"\\\",\\\"incidentId\\\":\\\"i1\\\",\\\"rationale\\\":\\\"Skip\\\"},"
                + "{\\\"unitId\\\":\\\"u2\\\",\\\"incidentId\\\":\\\"\\\",\\\"rationale\\\":\\\"Skip2\\\"}"
                + "]}\\n```";
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"" + inner + "\"}}]}");

        OpenAiCrisisService service = new OpenAiCrisisService(baseUrl, "k", "m");
        AiTacticalPlan plan = service.recommendDeployments(
                List.of(new FloodIncident("user1", new IncidentDetails("Banjir", "D", "L", 10, null), 100, 10)),
                List.of(new MedicalTeam("user1", "Med-1", 5))
        );
        assertEquals("Prioritas utama banjir", plan.getSituationSummary());
        assertEquals(1, plan.getRecommendations().size());

        // Non-array recommendations field
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"situationSummary\\\":\\\"OK\\\",\\\"recommendations\\\":null}\"}}]}");
        AiTacticalPlan emptyRecs = service.recommendDeployments(List.of(), List.of());
        assertTrue(emptyRecs.getRecommendations().isEmpty());

        // Fence without closing ```
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"```json\\n{\\\"situationSummary\\\":\\\"OK\\\",\\\"recommendations\\\":null}\"}}]}");
        AiTacticalPlan unclosedFence = service.recommendDeployments(List.of(), List.of());
        assertEquals("OK", unclosedFence.getSituationSummary());

        // Fence without newline
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"```invalid```\"}}]}");
        assertThrows(DomainException.class, () -> service.recommendDeployments(List.of(), List.of()));
    }

    @Test
    void handlesHttpErrorsMalformedPayloadsAndClientExceptions() {
        OpenAiCrisisService service = new OpenAiCrisisService(baseUrl, "k", "m");

        statusCode.set(401);
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));
        statusCode.set(403);
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));
        statusCode.set(429);
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));
        statusCode.set(500);
        responseBody.set("");
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));
        responseBody.set("x".repeat(200));
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));

        statusCode.set(200);
        responseBody.set("not-json");
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));
        responseBody.set("{\"choices\":[]}");
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));
        responseBody.set("{\"choices\":\"not-array\"}");
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"  \"}}]}");
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"not-json\"}}]}");
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"incidents\\\":[]}\"}}]}");
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"incidents\\\":\\\"bad\\\"}\"}}]}");
        assertThrows(DomainException.class, () -> service.generateIncidents("test"));

        OpenAiCrisisService ioFailService = new OpenAiCrisisService(baseUrl, "k", "m",
                new FailingHttpClient(new IOException("network down")));
        assertThrows(DomainException.class, () -> ioFailService.generateIncidents("test"));

        OpenAiCrisisService interruptedService = new OpenAiCrisisService(baseUrl, "k", "m",
                new FailingHttpClient(new InterruptedException("interrupted")));
        assertThrows(DomainException.class, () -> interruptedService.generateIncidents("test"));
        assertTrue(Thread.interrupted()); // clear interrupt flag
    }

    @Test
    void generatesUnitsAndFullScenariosAndHandlesEdgeCases() {
        OpenAiCrisisService service = new OpenAiCrisisService(baseUrl, "k", "m");
        assertThrows(ValidationException.class, () -> service.generateUnits(null));
        assertThrows(ValidationException.class, () -> service.generateUnits(" "));
        assertThrows(ValidationException.class, () -> service.generateFullScenario(null));
        assertThrows(ValidationException.class, () -> service.generateFullScenario(" "));

        StringBuilder unitItems = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            if (i > 0) {
                unitItems.append(',');
            }
            String type = i == 0 ? "UNKNOWN" : (i % 2 == 0 ? "MEDICAL" : "LOGISTICS");
            String name = i == 0 ? "" : "Unit-" + i;
            unitItems.append(String.format(
                    "{\"unitType\":\"%s\",\"unitName\":\"%s\",\"capacity\":15,\"rationale\":\"Siap\"}",
                    type, name));
        }
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"units\\\":["
                + unitItems.toString().replace("\"", "\\\"") + "]}\"}}]}");
        List<AiGeneratedUnit> units = service.generateUnits("buat 12 unit");
        assertEquals(10, units.size());
        assertEquals(UnitType.SAR, units.getFirst().getUnitType());
        assertEquals("Unit Respon #1", units.getFirst().getUnitName());

        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"units\\\":[]}\"}}]}");
        assertThrows(DomainException.class, () -> service.generateUnits("test"));
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"units\\\":\\\"bad\\\"}\"}}]}");
        assertThrows(DomainException.class, () -> service.generateUnits("test"));
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"bad-json\"}}]}");
        assertThrows(DomainException.class, () -> service.generateUnits("test"));

        // Full scenario: both incidents and units
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"scenarioTitle\\\":\\\"Toba Ops\\\","
                + "\\\"briefing\\\":\\\"Siaga penuh\\\","
                + "\\\"incidents\\\":[{\\\"incidentType\\\":\\\"FLOOD\\\",\\\"title\\\":\\\"Banjir\\\",\\\"description\\\":\\\"D\\\",\\\"location\\\":\\\"L\\\",\\\"affectedPeople\\\":50}],"
                + "\\\"units\\\":[{\\\"unitType\\\":\\\"MEDICAL\\\",\\\"unitName\\\":\\\"Med-A\\\",\\\"capacity\\\":10}]}\"}}]}");
        AiCrisisScenario full = service.generateFullScenario("buat skenario lengkap");
        assertEquals("Toba Ops", full.getScenarioTitle());
        assertEquals(1, full.getIncidents().size());
        assertEquals(1, full.getUnits().size());

        // Full scenario: incidents only
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"incidents\\\":[{\\\"incidentType\\\":\\\"FLOOD\\\",\\\"title\\\":\\\"B\\\",\\\"description\\\":\\\"D\\\",\\\"location\\\":\\\"L\\\"}],\\\"units\\\":[]}\"}}]}");
        assertEquals(1, service.generateFullScenario("inc only").getIncidents().size());

        // Full scenario: units only
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"incidents\\\":[],\\\"units\\\":[{\\\"unitType\\\":\\\"SAR\\\",\\\"unitName\\\":\\\"S\\\",\\\"capacity\\\":5}]}\"}}]}");
        assertEquals(1, service.generateFullScenario("unit only").getUnits().size());

        // Full scenario: both empty -> throws; invalid json -> throws
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"incidents\\\":[],\\\"units\\\":[]}\"}}]}");
        assertThrows(DomainException.class, () -> service.generateFullScenario("empty"));
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"bad-json\"}}]}");
        assertThrows(DomainException.class, () -> service.generateFullScenario("bad"));

        // Action checklist SOP: valid (with blank & >8 items cap), non-array, empty, invalid json
        FloodIncident flood = new FloodIncident("u1", new IncidentDetails("Banjir", "D", "L", 50, null), 150, 10);
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"checklist\\\":["
                + "\\\" \\\",\\\"S1\\\",\\\"S2\\\",\\\"S3\\\",\\\"S4\\\",\\\"S5\\\",\\\"S6\\\",\\\"S7\\\",\\\"S8\\\",\\\"S9\\\"]}\"}}]}");
        List<String> steps = service.generateActionChecklist(flood);
        assertEquals(8, steps.size());
        assertEquals("S1", steps.getFirst());

        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"checklist\\\":\\\"bad\\\"}\"}}]}");
        assertThrows(DomainException.class, () -> service.generateActionChecklist(flood));
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"{\\\"checklist\\\":[\\\" \\\"]}\"}}]}");
        assertThrows(DomainException.class, () -> service.generateActionChecklist(flood));
        responseBody.set("{\"choices\":[{\"message\":{\"content\":\"bad-json\"}}]}");
        assertThrows(DomainException.class, () -> service.generateActionChecklist(flood));
    }

    private static final class FailingHttpClient extends HttpClient {
        private final Exception exception;

        private FailingHttpClient(Exception exception) {
            this.exception = exception;
        }

        @Override
        public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler)
                throws IOException, InterruptedException {
            if (exception instanceof IOException io) {
                throw io;
            }
            throw (InterruptedException) exception;
        }

        @Override public Optional<CookieHandler> cookieHandler() { return Optional.empty(); }
        @Override public Optional<Duration> connectTimeout() { return Optional.empty(); }
        @Override public Redirect followRedirects() { return Redirect.NEVER; }
        @Override public Optional<ProxySelector> proxy() { return Optional.empty(); }
        @Override public SSLContext sslContext() { return null; }
        @Override public SSLParameters sslParameters() { return null; }
        @Override public Optional<Authenticator> authenticator() { return Optional.empty(); }
        @Override public Version version() { return Version.HTTP_1_1; }
        @Override public Optional<Executor> executor() { return Optional.empty(); }
        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> handler) {
            return CompletableFuture.failedFuture(exception);
        }
        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(
                HttpRequest request, HttpResponse.BodyHandler<T> handler, HttpResponse.PushPromiseHandler<T> push) {
            return CompletableFuture.failedFuture(exception);
        }
    }
}
