package org.delcom.ifs25042springbootcrisissim.adapter.ai;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiCrisisScenario;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiTacticalPlan;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentHazardMetrics;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitType;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;
import org.delcom.ifs25042springbootcrisissim.domain.repository.ICrisisAiService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Provider-agnostic OpenAI-compatible Chat Completions adapter configured via .env
 * (OPENAI_ENDPOINT, OPENAI_KEY, OPENAI_MODEL).
 */
public class OpenAiCrisisService implements ICrisisAiService {

    private static final int MAX_GENERATED_ITEMS = 10;
    private static final String FIELD_CONTENT = "content";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final String targetUrl;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;

    public OpenAiCrisisService(String endpoint, String apiKey, String model) {
        this(endpoint, apiKey, model, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build());
    }

    public OpenAiCrisisService(String endpoint, String apiKey, String model, HttpClient httpClient) {
        if (endpoint == null || endpoint.isBlank()) {
            throw new ValidationException("OPENAI_ENDPOINT belum dikonfigurasi pada .env.");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new ValidationException("OPENAI_KEY belum dikonfigurasi pada .env.");
        }
        if (model == null || model.isBlank()) {
            throw new ValidationException("OPENAI_MODEL belum dikonfigurasi pada .env.");
        }
        this.targetUrl = normalizeEndpoint(endpoint);
        this.apiKey = apiKey.trim();
        this.model = model.trim();
        this.httpClient = httpClient;
    }

    public static String normalizeEndpoint(String endpoint) {
        String trimmed = endpoint.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed.endsWith("/chat/completions") ? trimmed : trimmed + "/chat/completions";
    }

    public String getTargetUrl() {
        return targetUrl;
    }

    public String getModel() {
        return model;
    }

    @Override
    public List<AiGeneratedIncident> generateIncidents(String prompt) {
        String cleanPrompt = requirePrompt(prompt);
        String systemPrompt = """
                Anda adalah generator skenario darurat bencana CrisisSim.
                Balas HANYA dalam JSON valid tanpa penjelasan tambahan dengan format:
                {"incidents":[{"incidentType":"FLOOD|EARTHQUAKE|WILDFIRE","title":"...","description":"...","location":"...","affectedPeople":100,"waterLevelCm":150.0,"floodedAreaSqKm":10.0,"magnitude":null,"depthKm":null,"windSpeedKmh":null,"hotspotCount":null}]}
                Buat maksimal 10 insiden sesuai permintaan pengguna.
                """;
        String content = callChatCompletions(systemPrompt, cleanPrompt);
        return parseIncidentsJson(content);
    }

    @Override
    public List<AiGeneratedUnit> generateUnits(String prompt) {
        String cleanPrompt = requirePrompt(prompt);
        String systemPrompt = """
                Anda adalah perencana armada respon bencana CrisisSim.
                Balas HANYA dalam JSON valid tanpa penjelasan tambahan dengan format:
                {"units":[{"unitType":"MEDICAL|SAR|LOGISTICS","unitName":"...","capacity":15,"rationale":"..."}]}
                Buat maksimal 10 unit respon sesuai kebutuhan skenario pengguna.
                """;
        String content = callChatCompletions(systemPrompt, cleanPrompt);
        return parseUnitsJson(content);
    }

    @Override
    public AiCrisisScenario generateFullScenario(String prompt) {
        String cleanPrompt = requirePrompt(prompt);
        String systemPrompt = """
                Anda adalah arsitek simulasi krisis lengkap CrisisSim.
                Balas HANYA dalam JSON valid tanpa penjelasan tambahan dengan format:
                {"scenarioTitle":"...","briefing":"...","incidents":[{"incidentType":"FLOOD|EARTHQUAKE|WILDFIRE","title":"...","description":"...","location":"...","affectedPeople":100,"waterLevelCm":150.0,"floodedAreaSqKm":10.0,"magnitude":null,"depthKm":null,"windSpeedKmh":null,"hotspotCount":null}],"units":[{"unitType":"MEDICAL|SAR|LOGISTICS","unitName":"...","capacity":15,"rationale":"..."}]}
                Buat maksimal 10 insiden dan maksimal 10 unit respon yang saling melengkapi.
                """;
        String content = callChatCompletions(systemPrompt, cleanPrompt);
        return parseScenarioJson(content);
    }

    @Override
    public AiTacticalPlan recommendDeployments(List<AbstractDisasterIncident> activeIncidents,
                                               List<ResponseUnit> standbyUnits) {
        String systemPrompt = """
                Anda adalah penasihat taktis respon bencana CrisisSim.
                Balas HANYA dalam JSON valid dengan format:
                {"situationSummary":"...","recommendations":[{"unitId":"...","incidentId":"...","rationale":"..."}]}
                Gunakan HANYA unitId dari daftar unit standby dan incidentId dari daftar insiden aktif.
                """;
        String userPrompt = buildTacticalPrompt(activeIncidents, standbyUnits);
        String content = callChatCompletions(systemPrompt, userPrompt);
        return parseTacticalPlanJson(content);
    }

    @Override
    public List<String> generateActionChecklist(AbstractDisasterIncident incident) {
        String systemPrompt = """
                Anda adalah penyusun SOP respon cepat bencana CrisisSim.
                Balas HANYA dalam JSON valid tanpa penjelasan tambahan dengan format:
                {"checklist":["Langkah 1...","Langkah 2...","Langkah 3...","Langkah 4..."]}
                Berikan 4-6 langkah operasional konkret dalam Bahasa Indonesia sesuai parameter insiden.
                """;
        String userPrompt = String.format(Locale.US,
                "Judul: %s | Tipe: %s | Lokasi: %s | Status: %s | Skor Bahaya: %.2f | Korban: %d | Deskripsi: %s",
                incident.getTitle(), incident.getIncidentType(), incident.getLocation(),
                incident.getStatus(), incident.getSeverityScore(), incident.getAffectedPeople(),
                incident.getDescription());
        String content = callChatCompletions(systemPrompt, userPrompt);
        return parseChecklistJson(content);
    }

    private String callChatCompletions(String systemPrompt, String userPrompt) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("temperature", 0.3);
        payload.put("messages", List.of(
                Map.of("role", "system", FIELD_CONTENT, systemPrompt),
                Map.of("role", "user", FIELD_CONTENT, userPrompt)
        ));

        String requestBody = OBJECT_MAPPER.writeValueAsString(payload);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(targetUrl))
                .timeout(Duration.ofSeconds(45))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan ke layanan AI terganggu.", ex);
        } catch (IOException ex) {
            throw new DomainException("Gagal menghubungi layanan AI: " + ex.getMessage(), ex);
        }

        int status = response.statusCode();
        if (status / 100 != 2) {
            throw new DomainException(formatHttpError(status, response.body()));
        }
        return extractAssistantContent(response.body());
    }

    private String extractAssistantContent(String responseBody) {
        try {
            JsonNode root = OBJECT_MAPPER.readTree(responseBody);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.isEmpty()) {
                throw new DomainException("Respons AI tidak memiliki pilihan jawaban (choices).");
            }
            String content = choices.path(0).path("message").path(FIELD_CONTENT).asText("");
            if (content.isBlank()) {
                throw new DomainException("Respons AI kosong.");
            }
            return stripMarkdownFences(content);
        } catch (JacksonException ex) {
            throw new DomainException("Format JSON respons OpenAI tidak valid: " + ex.getMessage(), ex);
        }
    }

    private List<AiGeneratedIncident> parseIncidentsJson(String jsonContent) {
        try {
            JsonNode root = OBJECT_MAPPER.readTree(jsonContent);
            List<AiGeneratedIncident> results = parseIncidentArray(root.path("incidents"));
            if (results.isEmpty()) {
                throw new DomainException("Output AI tidak berisi daftar insiden yang valid.");
            }
            return results;
        } catch (JacksonException ex) {
            throw new DomainException("Gagal mem-parsing JSON insiden dari AI: " + ex.getMessage(), ex);
        }
    }

    private List<AiGeneratedUnit> parseUnitsJson(String jsonContent) {
        try {
            JsonNode root = OBJECT_MAPPER.readTree(jsonContent);
            List<AiGeneratedUnit> results = parseUnitArray(root.path("units"));
            if (results.isEmpty()) {
                throw new DomainException("Output AI tidak berisi daftar unit respon yang valid.");
            }
            return results;
        } catch (JacksonException ex) {
            throw new DomainException("Gagal mem-parsing JSON unit respon dari AI: " + ex.getMessage(), ex);
        }
    }

    private AiCrisisScenario parseScenarioJson(String jsonContent) {
        try {
            JsonNode root = OBJECT_MAPPER.readTree(jsonContent);
            String title = root.path("scenarioTitle").asText("");
            String briefing = root.path("briefing").asText("");
            List<AiGeneratedIncident> incidents = parseIncidentArray(root.path("incidents"));
            List<AiGeneratedUnit> units = parseUnitArray(root.path("units"));
            if (incidents.isEmpty() && units.isEmpty()) {
                throw new DomainException("Output AI tidak berisi skenario insiden maupun unit yang valid.");
            }
            return new AiCrisisScenario(title, briefing, incidents, units);
        } catch (JacksonException ex) {
            throw new DomainException("Gagal mem-parsing JSON skenario lengkap dari AI: " + ex.getMessage(), ex);
        }
    }

    private static List<AiGeneratedIncident> parseIncidentArray(JsonNode incidentsNode) {
        if (!incidentsNode.isArray()) {
            return List.of();
        }
        List<AiGeneratedIncident> results = new ArrayList<>();
        int limit = Math.min(MAX_GENERATED_ITEMS, incidentsNode.size());
        for (int i = 0; i < limit; i++) {
            JsonNode item = incidentsNode.get(i);
            IncidentType type = parseIncidentType(item.path("incidentType").asText("FLOOD"));
            String title = nonBlankOrDefault(item.path("title").asText(""), "Insiden Bencana #" + (i + 1));
            String description = nonBlankOrDefault(item.path("description").asText(""),
                    "Skenario darurat hasil generasi AI.");
            String location = nonBlankOrDefault(item.path("location").asText(""), "Lokasi Simulasi");
            int affected = Math.max(0, item.path("affectedPeople").asInt(100));
            double waterLevel = item.path("waterLevelCm").asDouble(120.0);
            double floodedArea = item.path("floodedAreaSqKm").asDouble(8.0);
            double magnitude = item.path("magnitude").asDouble(5.5);
            double depth = item.path("depthKm").asDouble(15.0);
            double windSpeed = item.path("windSpeedKmh").asDouble(35.0);
            int hotspots = item.path("hotspotCount").asInt(8);

            results.add(new AiGeneratedIncident(
                    type, title, description, location, affected,
                    new IncidentHazardMetrics(waterLevel, floodedArea, magnitude, depth, windSpeed, hotspots)
            ));
        }
        return results;
    }

    private static List<AiGeneratedUnit> parseUnitArray(JsonNode unitsNode) {
        if (!unitsNode.isArray()) {
            return List.of();
        }
        List<AiGeneratedUnit> results = new ArrayList<>();
        int limit = Math.min(MAX_GENERATED_ITEMS, unitsNode.size());
        for (int i = 0; i < limit; i++) {
            JsonNode item = unitsNode.get(i);
            UnitType type = parseUnitType(item.path("unitType").asText("SAR"));
            String name = nonBlankOrDefault(item.path("unitName").asText(""), "Unit Respon #" + (i + 1));
            int capacity = item.path("capacity").asInt(10);
            String rationale = item.path("rationale").asText("");
            results.add(new AiGeneratedUnit(type, name, capacity, rationale));
        }
        return results;
    }

    private AiTacticalPlan parseTacticalPlanJson(String jsonContent) {
        try {
            JsonNode root = OBJECT_MAPPER.readTree(jsonContent);
            String summary = root.path("situationSummary").asText("Ringkasan situasi taktis AI.");
            JsonNode recArray = root.path("recommendations");
            List<AiTacticalPlan.Recommendation> recommendations = new ArrayList<>();
            if (recArray.isArray()) {
                for (JsonNode rec : recArray) {
                    String unitId = rec.path("unitId").asText("");
                    String incidentId = rec.path("incidentId").asText("");
                    String rationale = nonBlankOrDefault(rec.path("rationale").asText(""),
                            "Rekomendasi taktis AI.");
                    if (!unitId.isBlank() && !incidentId.isBlank()) {
                        recommendations.add(new AiTacticalPlan.Recommendation(
                                unitId, "", incidentId, "", rationale
                        ));
                    }
                }
            }
            return new AiTacticalPlan(summary, recommendations);
        } catch (JacksonException ex) {
            throw new DomainException("Gagal mem-parsing JSON rencana taktis AI: " + ex.getMessage(), ex);
        }
    }

    private List<String> parseChecklistJson(String jsonContent) {
        try {
            JsonNode root = OBJECT_MAPPER.readTree(jsonContent);
            JsonNode listNode = root.path("checklist");
            if (!listNode.isArray()) {
                throw new DomainException("Output AI tidak berisi daftar langkah SOP (checklist).");
            }
            List<String> steps = new ArrayList<>();
            for (JsonNode item : listNode) {
                String text = item.asText("").trim();
                if (!text.isEmpty()) {
                    steps.add(text);
                }
                if (steps.size() >= 8) {
                    break;
                }
            }
            if (steps.isEmpty()) {
                throw new DomainException("Daftar langkah SOP AI kosong.");
            }
            return List.copyOf(steps);
        } catch (JacksonException ex) {
            throw new DomainException("Gagal mem-parsing JSON checklist SOP AI: " + ex.getMessage(), ex);
        }
    }

    private static String buildTacticalPrompt(List<AbstractDisasterIncident> activeIncidents,
                                              List<ResponseUnit> standbyUnits) {
        StringBuilder sb = new StringBuilder("Daftar Insiden Aktif:\n");
        for (AbstractDisasterIncident i : activeIncidents) {
            sb.append(String.format(Locale.US,
                    "- incidentId=%s | tipe=%s | judul=%s | lokasi=%s | severity=%.2f | korban=%d%n",
                    i.getId(), i.getIncidentType(), i.getTitle(), i.getLocation(),
                    i.getSeverityScore(), i.getAffectedPeople()));
        }
        sb.append("\nDaftar Unit Standby:\n");
        for (ResponseUnit u : standbyUnits) {
            sb.append(String.format("- unitId=%s | tipe=%s | nama=%s | kapasitas=%d%n",
                    u.getId(), u.getUnitType(), u.getUnitName(), u.getCapacity()));
        }
        return sb.toString();
    }

    static String stripMarkdownFences(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline > 0) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private static String requirePrompt(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt AI tidak boleh kosong.");
        }
        return prompt.trim();
    }

    private static IncidentType parseIncidentType(String rawType) {
        try {
            return IncidentType.valueOf(rawType.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return IncidentType.FLOOD;
        }
    }

    private static UnitType parseUnitType(String rawType) {
        try {
            return UnitType.valueOf(rawType.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return UnitType.SAR;
        }
    }

    private static String nonBlankOrDefault(String value, String fallback) {
        return value.isBlank() ? fallback : value.trim();
    }

    private static String formatHttpError(int status, String body) {
        if (status == 401 || status == 403) {
            return "Autentikasi AI gagal (HTTP " + status + "). Periksa OPENAI_KEY pada file .env.";
        }
        if (status == 429) {
            return "Batas permintaan layanan AI tercapai (HTTP 429). Silakan coba lagi beberapa saat.";
        }
        String snippet = Objects.toString(body, "").strip();
        if (snippet.length() > 160) {
            snippet = snippet.substring(0, 160) + "...";
        }
        return "Layanan AI mengembalikan HTTP " + status + (snippet.isEmpty() ? "" : ": " + snippet);
    }
}
