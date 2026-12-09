package org.delcom.ifs25042springbootcrisissim.adapter.presenter;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitStatus;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Formats operational incidents and response units into RFC-4180 CSV and Indonesian SitRep Markdown.
 */
public class CrisisReportExporter {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.of("Asia/Jakarta"));

    private final CrisisPresenter presenter;

    public CrisisReportExporter(CrisisPresenter presenter) {
        this.presenter = presenter;
    }

    public String toCsv(List<AbstractDisasterIncident> incidents, List<ResponseUnit> units) {
        Map<String, List<String>> unitNamesByIncident = units.stream()
                .filter(u -> u.getAssignedIncidentId() != null)
                .collect(Collectors.groupingBy(
                        ResponseUnit::getAssignedIncidentId,
                        Collectors.mapping(ResponseUnit::getUnitName, Collectors.toList())
                ));

        StringBuilder sb = new StringBuilder();
        sb.append("id,judul,lokasi,tipe,status,korban,skor_bahaya,parameter,unit_ditugaskan,dibuat_pada\n");
        for (AbstractDisasterIncident i : incidents) {
            String assigned = String.join("; ", unitNamesByIncident.getOrDefault(i.getId(), List.of()));
            sb.append(csvCell(i.getId())).append(',')
                    .append(csvCell(i.getTitle())).append(',')
                    .append(csvCell(i.getLocation())).append(',')
                    .append(csvCell(i.getIncidentType().getLabel())).append(',')
                    .append(csvCell(i.getStatus().getLabel())).append(',')
                    .append(i.getAffectedPeople()).append(',')
                    .append(String.format(Locale.US, "%.2f", i.getSeverityScore())).append(',')
                    .append(csvCell(presenter.incidentParametersSummary(i))).append(',')
                    .append(csvCell(assigned)).append(',')
                    .append(csvCell(TS_FMT.format(i.getCreatedAt())))
                    .append('\n');
        }
        return sb.toString();
    }

    public String toSituationReportMarkdown(String operatorName,
                                            List<AbstractDisasterIncident> incidents,
                                            List<ResponseUnit> units) {
        CrisisPresenter.DashboardSummary summary = presenter.summarize(incidents, units);
        CrisisPresenter.UnitSummary unitSummary = presenter.summarizeUnits(units);

        StringBuilder sb = new StringBuilder();
        sb.append("# Laporan Situasi Darurat (SitRep)\n\n");
        sb.append("- Operator: ").append(operatorName == null || operatorName.isBlank() ? "-" : operatorName.trim()).append('\n');
        sb.append("- Total Insiden: ").append(summary.totalIncidents())
                .append(" (Aktif: ").append(summary.openIncidents()).append(")\n");
        sb.append("- Total Warga Terdampak: ").append(summary.totalAffectedPeople()).append('\n');
        sb.append("- Rata-rata Skor Bahaya: ").append(String.format(Locale.US, "%.2f / 10.00", summary.averageSeverity())).append('\n');
        sb.append("- Armada Unit: ").append(unitSummary.totalUnits())
                .append(" total (Siaga: ").append(unitSummary.standbyUnits())
                .append(", Bertugas: ").append(unitSummary.deployedUnits())
                .append(", Perawatan: ").append(unitSummary.maintenanceUnits()).append(")\n\n");

        sb.append("## Daftar Insiden\n\n");
        if (incidents.isEmpty()) {
            sb.append("Belum ada insiden tercatat.\n");
        } else {
            for (AbstractDisasterIncident i : incidents) {
                sb.append(String.format(Locale.US, "- **%s** (%s, %s) | Status: %s | Bahaya: %.2f | Korban: %d | %s%n",
                        i.getTitle(), i.getIncidentType().getLabel(), i.getLocation(),
                        i.getStatus().getLabel(), i.getSeverityScore(), i.getAffectedPeople(),
                        presenter.incidentParametersSummary(i)));
            }
        }

        sb.append("\n## Status Armada Unit\n\n");
        if (units.isEmpty()) {
            sb.append("Belum ada unit respon terdaftar.\n");
        } else {
            for (ResponseUnit u : units) {
                String assignment = u.getStatus() == UnitStatus.DEPLOYED
                        ? " -> Insiden " + u.getAssignedIncidentId()
                        : "";
                sb.append(String.format("- **%s** (%s) | Kapasitas: %d | Status: %s%s%n",
                        u.getUnitName(), u.getUnitType().getLabel(), u.getCapacity(),
                        u.getStatus().getLabel(), assignment));
            }
        }
        return sb.toString();
    }

    private static String csvCell(String raw) {
        if (raw.contains(",") || raw.contains("\"") || raw.contains("\n") || raw.contains("\r")) {
            return "\"" + raw.replace("\"", "\"\"") + "\"";
        }
        return raw;
    }
}
