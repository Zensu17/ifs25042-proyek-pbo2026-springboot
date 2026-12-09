package org.delcom.ifs25042springbootcrisissim.adapter.presenter;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.EarthquakeIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.FloodIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.WildfireIncident;

import java.util.List;
import java.util.Locale;

public class CrisisPresenter {

    private static final String BADGE_CONTRAST = "badge contrast";
    private static final String BADGE_SUCCESS = "badge success";

    public record DashboardSummary(
            long totalIncidents,
            long openIncidents,
            long totalAffectedPeople,
            double averageSeverity,
            long standbyUnits,
            long deployedUnits
    ) {
    }

    public record UnitSummary(
            long totalUnits,
            long standbyUnits,
            long deployedUnits,
            long maintenanceUnits,
            long totalCapacity
    ) {
    }

    public DashboardSummary summarize(List<AbstractDisasterIncident> incidents, List<ResponseUnit> units) {
        long total = incidents.size();
        long open = incidents.stream().filter(AbstractDisasterIncident::isOpen).count();
        long affected = incidents.stream().mapToLong(AbstractDisasterIncident::getAffectedPeople).sum();
        double avgSeverity = incidents.stream()
                .filter(AbstractDisasterIncident::isOpen)
                .mapToDouble(AbstractDisasterIncident::getSeverityScore)
                .average()
                .orElse(0.0);
        double roundedAvg = Math.round(avgSeverity * 100.0) / 100.0;

        long standby = units.stream().filter(u -> u.getStatus() == UnitStatus.STANDBY).count();
        long deployed = units.stream().filter(u -> u.getStatus() == UnitStatus.DEPLOYED).count();
        return new DashboardSummary(total, open, affected, roundedAvg, standby, deployed);
    }

    public UnitSummary summarizeUnits(List<ResponseUnit> units) {
        long total = units.size();
        long standby = units.stream().filter(u -> u.getStatus() == UnitStatus.STANDBY).count();
        long deployed = units.stream().filter(u -> u.getStatus() == UnitStatus.DEPLOYED).count();
        long maintenance = units.stream().filter(u -> u.getStatus() == UnitStatus.MAINTENANCE).count();
        long capacity = units.stream().mapToLong(ResponseUnit::getCapacity).sum();
        return new UnitSummary(total, standby, deployed, maintenance, capacity);
    }

    public String severityBadgeTheme(double score) {
        if (score >= 7.5) {
            return "badge error";
        }
        if (score >= 4.0) {
            return BADGE_CONTRAST;
        }
        return BADGE_SUCCESS;
    }

    public String severityLabel(double score) {
        String level;
        if (score >= 7.5) {
            level = "KRITIS";
        } else if (score >= 4.0) {
            level = "SEDANG";
        } else {
            level = "RENDAH";
        }
        return String.format(Locale.US, "%.2f (%s)", score, level);
    }

    public String incidentStatusBadgeTheme(IncidentStatus status) {
        return switch (status) {
            case REPORTED -> "badge";
            case ACTIVE -> "badge error";
            case CONTAINED -> BADGE_CONTRAST;
            case RESOLVED -> BADGE_SUCCESS;
        };
    }

    public String unitStatusBadgeTheme(UnitStatus status) {
        return switch (status) {
            case STANDBY -> BADGE_SUCCESS;
            case DEPLOYED -> "badge primary";
            case MAINTENANCE -> BADGE_CONTRAST;
        };
    }

    public String incidentParametersSummary(AbstractDisasterIncident incident) {
        if (incident instanceof FloodIncident flood) {
            return String.format(Locale.US, "Air: %.1f cm | Area: %.1f km2",
                    flood.getWaterLevelCm(), flood.getFloodedAreaSqKm());
        }
        if (incident instanceof EarthquakeIncident quake) {
            return String.format(Locale.US, "Magnitudo: %.1f SR | Kedalaman: %.1f km",
                    quake.getMagnitude(), quake.getDepthKm());
        }
        WildfireIncident fire = (WildfireIncident) incident;
        return String.format(Locale.US, "Angin: %.1f km/j | Titik Api: %d",
                fire.getWindSpeedKmh(), fire.getHotspotCount());
    }

    public String incidentFormulaSummary(IncidentType type) {
        return switch (type) {
            case FLOOD -> "(Tinggi Air / 300 x 6) + (Luas Genangan / 50 x 4), maks 10";
            case EARTHQUAKE -> "(Magnitudo x 1.15) - (Kedalaman / 100), rentang 0-10";
            case WILDFIRE -> "(Titik Api / 20 x 5) + (Kecepatan Angin / 80 x 5), maks 10";
        };
    }

    public String unitHourlyEffectSummary(ResponseUnit unit) {
        return switch (unit.getUnitType()) {
            case MEDICAL -> "-0.40 bahaya & -" + (unit.getCapacity() * 5) + " korban/jam";
            case SAR -> "-1.30 bahaya Banjir/Gempa (-0.50 Karhutla)/jam";
            case LOGISTICS -> "-0.70 bahaya & tahan lonjakan korban/jam";
        };
    }

    public String hourlyNetImpactSummary(AbstractDisasterIncident incident, List<ResponseUnit> deployedUnits) {
        double naturalDelta = naturalHourlySeverityDelta(incident);
        double unitReduction = 0.0;
        int medicalRelief = 0;
        boolean hasLogistics = false;
        for (ResponseUnit unit : deployedUnits) {
            if (unit.getUnitType() == UnitType.SAR) {
                unitReduction += (incident instanceof WildfireIncident) ? 0.5 : 1.3;
            } else if (unit.getUnitType() == UnitType.LOGISTICS) {
                unitReduction += 0.7;
                hasLogistics = true;
            } else {
                unitReduction += 0.4;
                medicalRelief += unit.getCapacity() * 5;
            }
        }
        double netDelta = Math.round((naturalDelta - unitReduction) * 100.0) / 100.0;
        String sign = netDelta >= 0 ? "+" : "";
        String victimNote = formatVictimNote(incident, hasLogistics, medicalRelief);
        return String.format(Locale.US,
                "Eskalasi alam +%.2f/jam | Reduksi %d unit -%.2f/jam | Proyeksi %s%.2f bahaya/jam (%s).",
                naturalDelta, deployedUnits.size(), unitReduction, sign, netDelta, victimNote);
    }

    private static String formatVictimNote(AbstractDisasterIncident incident,
                                           boolean hasLogistics, int medicalRelief) {
        if (incident instanceof EarthquakeIncident) {
            return hasLogistics
                    ? "lonjakan korban gempa ditahan logistik, evakuasi medis -" + medicalRelief + "/jam"
                    : "tanpa konvoi logistik korban gempa +10%/jam, evakuasi medis -" + medicalRelief + "/jam";
        }
        return "evakuasi medis -" + medicalRelief + " korban/jam";
    }

    private static double naturalHourlySeverityDelta(AbstractDisasterIncident incident) {
        if (incident instanceof FloodIncident) {
            return 0.42;
        }
        if (incident instanceof WildfireIncident fire) {
            return Math.ceil(fire.getWindSpeedKmh() / 20.0) * 0.25;
        }
        return 0.0;
    }
}
