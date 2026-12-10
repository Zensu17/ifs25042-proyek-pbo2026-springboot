package org.delcom.ifs25042springbootcrisissim.adapter.ai;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiCrisisScenario;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiTacticalPlan;
import org.delcom.ifs25042springbootcrisissim.domain.entity.EarthquakeIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.FloodIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentHazardMetrics;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.WildfireIncident;
import org.delcom.ifs25042springbootcrisissim.domain.repository.ICrisisAiService;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Deterministic AI stub used in unit tests and as safe fallback when OpenAI credentials are unconfigured.
 */
public class InMemoryCrisisAiService implements ICrisisAiService {

    private static final String AFFECTED_PEOPLE_SUFFIX = " warga terdampak.";
    private static final List<String> SIMULATION_TAGLINES = List.of(
            "Mode simulasi darurat aktif.",
            "Mode latihan koordinasi posko aktif.",
            "Mode evaluasi skenario bencana aktif."
    );
    private final Random simulationRandom = new Random();

    @Override
    public List<AiGeneratedIncident> generateIncidents(String prompt) {
        String lower = prompt == null ? "" : prompt.toLowerCase(Locale.ROOT);
        List<AiGeneratedIncident> results = new ArrayList<>();

        if (lower.contains("banjir") || lower.contains("flood")) {
            results.add(createFloodCandidate(prompt));
        }
        if (lower.contains("gempa") || lower.contains("earthquake")) {
            results.add(createEarthquakeCandidate(prompt));
        }
        if (lower.contains("kebakaran") || lower.contains("api") || lower.contains("wildfire")) {
            results.add(createWildfireCandidate(prompt));
        }
        if (results.isEmpty()) {
            results.add(createFloodCandidate(prompt));
            results.add(createEarthquakeCandidate(prompt));
            results.add(createWildfireCandidate(prompt));
        }
        return results;
    }

    @Override
    public List<AiGeneratedUnit> generateUnits(String prompt) {
        String lower = prompt == null ? "" : prompt.toLowerCase(Locale.ROOT);
        List<AiGeneratedUnit> results = new ArrayList<>();

        if (lower.contains("medis") || lower.contains("medical")) {
            results.add(new AiGeneratedUnit(UnitType.MEDICAL, "Tim Medis Reaksi Cepat", 18,
                    "Penanganan triase korban luka dan evakuasi medis."));
        }
        if (lower.contains("sar") || lower.contains("evakuasi")) {
            results.add(new AiGeneratedUnit(UnitType.SAR, "Unit SAR Taktis Alpha", 14,
                    "Pencarian dan penyelamatan di zona bahaya tinggi."));
        }
        if (lower.contains("logistik") || lower.contains("logistics")) {
            results.add(new AiGeneratedUnit(UnitType.LOGISTICS, "Konvoi Logistik Terpadu", 25,
                    "Distribusi bantuan pangan, air bersih, dan tenda darurat."));
        }
        if (results.isEmpty()) {
            results.add(new AiGeneratedUnit(UnitType.SAR, "Unit SAR Taktis Alpha", 14,
                    "Pencarian dan penyelamatan di zona bahaya tinggi."));
            results.add(new AiGeneratedUnit(UnitType.MEDICAL, "Tim Medis Reaksi Cepat", 18,
                    "Penanganan triase korban luka dan evakuasi medis."));
            results.add(new AiGeneratedUnit(UnitType.LOGISTICS, "Konvoi Logistik Terpadu", 25,
                    "Distribusi bantuan dan penahan eskalasi pengungsi."));
        }
        return results;
    }

    @Override
    public AiCrisisScenario generateFullScenario(String prompt) {
        List<AiGeneratedIncident> incidents = generateIncidents(prompt);
        List<AiGeneratedUnit> units = generateUnits(prompt);
        String title = "Skenario Terpadu: " + safeSnippet(prompt);
        String tagline = SIMULATION_TAGLINES.get(simulationRandom.nextInt(SIMULATION_TAGLINES.size()));
        String briefing = String.format(
                "AI menyiapkan %d skenario insiden bencana dan %d unit respon yang siap diterjunkan. %s",
                incidents.size(), units.size(), tagline
        );
        return new AiCrisisScenario(title, briefing, incidents, units);
    }

    @Override
    public AiTacticalPlan recommendDeployments(List<AbstractDisasterIncident> activeIncidents,
                                               List<ResponseUnit> standbyUnits) {
        List<AiTacticalPlan.Recommendation> recommendations = new ArrayList<>();
        int limit = Math.min(activeIncidents.size(), standbyUnits.size());
        for (int i = 0; i < limit; i++) {
            AbstractDisasterIncident incident = activeIncidents.get(i);
            ResponseUnit unit = pickBestUnit(incident, standbyUnits, recommendations);
            recommendations.add(new AiTacticalPlan.Recommendation(
                    unit.getId(),
                    unit.getUnitName(),
                    incident.getId(),
                    incident.getTitle(),
                    buildRationale(unit, incident)
            ));
        }
        String summary = String.format(
                "Analisis taktis memprioritaskan %d insiden aktif dengan %d rekomendasi unit respon.",
                activeIncidents.size(), recommendations.size()
        );
        return new AiTacticalPlan(summary, recommendations);
    }

    @Override
    public List<String> generateActionChecklist(AbstractDisasterIncident incident) {
        if (incident instanceof FloodIncident flood) {
            return List.of(
                    "Evakuasi warga rentan di " + flood.getLocation() + " sebelum tinggi air melampaui "
                            + (int) flood.getWaterLevelCm() + " cm.",
                    "Kerahkan Tim SAR dengan perahu karet ke titik genangan utama seluas "
                            + flood.getFloodedAreaSqKm() + " km2.",
                    "Dirikan posko kesehatan dan suplai air bersih untuk " + flood.getAffectedPeople() + AFFECTED_PEOPLE_SUFFIX,
                    "Pantau debit hulu sungai tiap 1 jam dan siapkan jalur pengungsian cadangan."
            );
        }
        if (incident instanceof EarthquakeIncident quake) {
            return List.of(
                    "Lakukan penyisiran bangunan retak di " + quake.getLocation()
                            + " pascagempa magnitudo " + quake.getMagnitude() + " SR.",
                    "Siagakan Tim Medis untuk triase darurat " + quake.getAffectedPeople() + AFFECTED_PEOPLE_SUFFIX,
                    "Buka area evakuasi terbuka aman dari potensi gempa susulan (kedalaman " + quake.getDepthKm() + " km).",
                    "Distribusikan logistik tenda, penerangan darurat, dan komunikasi satelit."
            );
        }
        WildfireIncident fire = (WildfireIncident) incident;
        return List.of(
                "Buat sekat bakar di sisi arah angin (" + fire.getWindSpeedKmh() + " km/jam) di " + fire.getLocation() + ".",
                "Prioritaskan pemadaman terfokus pada " + fire.getHotspotCount() + " titik api aktif.",
                "Distribusikan masker N95 dan posko medis pernapasan untuk " + fire.getAffectedPeople() + AFFECTED_PEOPLE_SUFFIX,
                "Koordinasikan konvoi pasokan air serta pemantauan titik panas setiap jam."
        );
    }

    private static ResponseUnit pickBestUnit(AbstractDisasterIncident incident,
                                             List<ResponseUnit> standbyUnits,
                                             List<AiTacticalPlan.Recommendation> chosen) {
        UnitType preferred = switch (incident.getIncidentType()) {
            case FLOOD, EARTHQUAKE -> UnitType.SAR;
            case WILDFIRE -> UnitType.LOGISTICS;
        };
        return standbyUnits.stream()
                .filter(u -> chosen.stream().noneMatch(r -> r.unitId().equals(u.getId())))
                .filter(u -> u.getUnitType() == preferred)
                .findFirst()
                .orElseGet(() -> standbyUnits.stream()
                        .filter(u -> chosen.stream().noneMatch(r -> r.unitId().equals(u.getId())))
                        .findFirst()
                        .orElseThrow());
    }

    private static String buildRationale(ResponseUnit unit, AbstractDisasterIncident incident) {
        if (incident instanceof FloodIncident || incident instanceof EarthquakeIncident) {
            return unit.getUnitName() + " diprioritaskan untuk evakuasi cepat pada " + incident.getTitle() + ".";
        }
        if (incident instanceof WildfireIncident) {
            return unit.getUnitName() + " mendukung logistik dan mitigasi titik api pada " + incident.getTitle() + ".";
        }
        return unit.getUnitName() + " ditugaskan ke " + incident.getTitle() + ".";
    }

    private static AiGeneratedIncident createFloodCandidate(String prompt) {
        return new AiGeneratedIncident(
                IncidentType.FLOOD,
                "Banjir Luapan Sungai Sekitar",
                "Skenario banjir simulasi AI berdasarkan arahan: " + safeSnippet(prompt),
                "Kawasan Hilir & Permukiman",
                240,
                new IncidentHazardMetrics(175.0, 12.5, 1.0, 1.0, 0.0, 0)
        );
    }

    private static AiGeneratedIncident createEarthquakeCandidate(String prompt) {
        return new AiGeneratedIncident(
                IncidentType.EARTHQUAKE,
                "Gempa Tektonik Zona Sesar",
                "Skenario gempa bumi simulasi AI berdasarkan arahan: " + safeSnippet(prompt),
                "Wilayah Patahan Aktif",
                410,
                new IncidentHazardMetrics(0.0, 0.0, 6.4, 14.0, 0.0, 0)
        );
    }

    private static AiGeneratedIncident createWildfireCandidate(String prompt) {
        return new AiGeneratedIncident(
                IncidentType.WILDFIRE,
                "Kebakaran Lahan Bukit Kering",
                "Skenario kebakaran hutan simulasi AI berdasarkan arahan: " + safeSnippet(prompt),
                "Kawasan Hutan Lindung",
                125,
                new IncidentHazardMetrics(0.0, 0.0, 1.0, 1.0, 42.0, 11)
        );
    }

    private static String safeSnippet(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return "simulasi standar";
        }
        String clean = prompt.trim();
        return clean.length() > 80 ? clean.substring(0, 80) + "..." : clean;
    }
}
