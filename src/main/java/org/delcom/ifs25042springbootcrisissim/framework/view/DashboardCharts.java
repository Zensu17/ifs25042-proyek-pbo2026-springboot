package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.dom.Element;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitStatus;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Panel analitik interaktif berbasis Chart.js 4.4.7 dengan fallback HTML otomatis
 * agar tetap terbaca saat offline atau saat belum ada data aktif.
 */
public class DashboardCharts extends Div {

    private static final String BADGE_DEFAULT = "badge";

    private final Div riskFallback = new Div();
    private final Div fleetChips = new Div();

    public DashboardCharts() {
        addClassName("crisis-analytics-grid");

        Div riskCard = new Div();
        riskCard.addClassName("crisis-chart-card");

        H3 riskTitle = new H3("Peta Risiko Insiden Aktif");
        riskTitle.addClassName("crisis-chart-title");
        Span riskSub = new Span("Indeks bahaya tiap insiden terbuka (0-10); grafik bergerak otomatis setiap simulasi.");
        riskSub.addClassName("crisis-chart-subtitle");

        Element riskCanvas = new Element("canvas");
        riskCanvas.setAttribute("id", "crisis-risk-chart");
        riskCanvas.setAttribute("aria-label", "Grafik indeks bahaya insiden aktif");

        Div riskWrap = new Div();
        riskWrap.addClassName("crisis-chart-canvas-wrap");
        riskWrap.getElement().appendChild(riskCanvas);

        riskFallback.addClassName("crisis-chart-fallback");
        riskCard.add(riskTitle, riskSub, riskWrap, riskFallback);

        Div fleetCard = new Div();
        fleetCard.addClassName("crisis-chart-card");

        H3 fleetTitle = new H3("Kesiapan Armada & Komposisi");
        fleetTitle.addClassName("crisis-chart-title");
        Span fleetSub = new Span("Perbandingan unit Siaga, Bertugas, dan Perawatan saat ini.");
        fleetSub.addClassName("crisis-chart-subtitle");

        Element fleetCanvas = new Element("canvas");
        fleetCanvas.setAttribute("id", "crisis-fleet-chart");
        fleetCanvas.setAttribute("aria-label", "Grafik kesiapan armada unit respon");

        Div fleetWrap = new Div();
        fleetWrap.addClassName("crisis-chart-canvas-wrap");
        fleetWrap.getElement().appendChild(fleetCanvas);

        fleetChips.addClassName("crisis-chart-chips");
        fleetCard.add(fleetTitle, fleetSub, fleetWrap, fleetChips);

        add(riskCard, fleetCard);
    }

    public void update(List<AbstractDisasterIncident> allIncidents, List<ResponseUnit> allUnits) {
        List<AbstractDisasterIncident> openTop = allIncidents.stream()
                .filter(AbstractDisasterIncident::isOpen)
                .sorted(Comparator.comparingDouble(AbstractDisasterIncident::getSeverityScore).reversed())
                .limit(6)
                .toList();

        long standby = allUnits.stream().filter(u -> u.getStatus() == UnitStatus.STANDBY).count();
        long deployed = allUnits.stream().filter(u -> u.getStatus() == UnitStatus.DEPLOYED).count();
        long maintenance = allUnits.stream().filter(u -> u.getStatus() == UnitStatus.MAINTENANCE).count();

        long floodCount = allIncidents.stream().filter(i -> i.getIncidentType() == IncidentType.FLOOD).count();
        long quakeCount = allIncidents.stream().filter(i -> i.getIncidentType() == IncidentType.EARTHQUAKE).count();
        long fireCount = allIncidents.stream().filter(i -> i.getIncidentType() == IncidentType.WILDFIRE).count();

        renderRiskFallback(openTop);
        renderFleetChips(standby, deployed, maintenance, floodCount, quakeCount, fireCount);

        String payloadJson = buildPayloadJson(openTop, standby, deployed, maintenance);
        renderChartsClient(payloadJson);
    }

    private void renderRiskFallback(List<AbstractDisasterIncident> openTop) {
        riskFallback.removeAll();
        if (openTop.isEmpty()) {
            Span empty = new Span("Belum ada insiden terbuka. Muat data contoh atau catat insiden baru untuk memantau grafik bahaya.");
            empty.addClassName("crisis-chart-empty");
            riskFallback.add(empty);
            return;
        }
        for (AbstractDisasterIncident incident : openTop) {
            Div row = new Div();
            row.addClassName("crisis-fallback-row");

            Span label = new Span(truncate(incident.getTitle(), 24));
            label.addClassName("crisis-fallback-label");

            Div track = new Div();
            track.addClassName("crisis-severity-bar");
            track.getStyle().set("width", "100%").set("margin-top", "0");

            Div fill = new Div();
            fill.addClassName("crisis-severity-fill");
            double pct = Math.min(100.0, Math.max(0.0, incident.getSeverityScore() * 10.0));
            String color = severityFillColor(incident.getSeverityScore());
            fill.getStyle().set("width", pct + "%").set("background-color", color);
            track.add(fill);

            Span score = new Span(String.format(Locale.US, "%.1f", incident.getSeverityScore()));
            score.addClassName("crisis-fallback-score");

            row.add(label, track, score);
            riskFallback.add(row);
        }
    }

    private void renderFleetChips(long standby, long deployed, long maintenance,
                                  long floodCount, long quakeCount, long fireCount) {
        fleetChips.removeAll();
        fleetChips.add(
                summaryChip("Siaga: " + standby, "badge success"),
                summaryChip("Bertugas: " + deployed, "badge primary"),
                summaryChip("Perawatan: " + maintenance, "badge contrast"),
                summaryChip("Banjir: " + floodCount, BADGE_DEFAULT),
                summaryChip("Gempa: " + quakeCount, BADGE_DEFAULT),
                summaryChip("Karhutla: " + fireCount, BADGE_DEFAULT)
        );
    }

    private static String severityFillColor(double score) {
        if (score >= 7.5) {
            return "var(--crisis-danger)";
        }
        if (score >= 4.0) {
            return "var(--crisis-warning)";
        }
        return "var(--crisis-success)";
    }

    private Span summaryChip(String text, String themeName) {
        return ViewStyles.badge(text, themeName);
    }

    private void renderChartsClient(String payloadJson) {
        getElement().executeJs(
                """
                const payload = JSON.parse($0);
                const selfEl = this;
                window.__crisisLatestChartData = payload;
                const ensureChartJs = () => {
                  if (window.Chart) return Promise.resolve(window.Chart);
                  if (!window.__crisisChartLoader) {
                    window.__crisisChartLoader = new Promise((resolve, reject) => {
                      const s = document.createElement('script');
                      s.src = 'https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js';
                      s.async = true;
                      s.onload = () => resolve(window.Chart);
                      s.onerror = reject;
                      document.head.appendChild(s);
                    });
                  }
                  return window.__crisisChartLoader;
                };
                const drawCharts = () => {
                  const data = window.__crisisLatestChartData;
                  if (!data || !window.Chart) return;
                  const dark = (document.documentElement.getAttribute('theme') || '').includes('dark');
                  const borderColor = dark ? '#E8E3D9' : '#111315';
                  const textColor = dark ? '#E5E0D5' : '#181A1F';
                  const gridColor = dark ? 'rgba(232, 227, 217, 0.16)' : 'rgba(17, 19, 21, 0.14)';
                  const riskCanvas = document.getElementById('crisis-risk-chart');
                  const fleetCanvas = document.getElementById('crisis-fleet-chart');
                  if (!riskCanvas || !fleetCanvas) return;

                  const fallback = selfEl.querySelector('.crisis-chart-fallback');
                  if (fallback) {
                    fallback.style.display = data.riskLabels.length > 0 ? 'none' : 'flex';
                  }
                  riskCanvas.style.display = data.riskLabels.length > 0 ? 'block' : 'none';

                  if (window.__crisisRiskChart) {
                    window.__crisisRiskChart.destroy();
                  }
                  if (data.riskLabels.length > 0) {
                    const highColor = dark ? '#F87171' : '#C81E1E';
                    const midColor = '#FFD23F';
                    const lowColor = dark ? '#34D399' : '#15803D';
                    const barColors = data.riskScores.map(v => v >= 7.5 ? highColor : (v >= 4.0 ? midColor : lowColor));
                    window.__crisisRiskChart = new window.Chart(riskCanvas.getContext('2d'), {
                      type: 'bar',
                      data: {
                        labels: data.riskLabels,
                        datasets: [{
                          label: 'Indeks Bahaya',
                          data: data.riskScores,
                          backgroundColor: barColors,
                          borderColor: borderColor,
                          borderWidth: 2,
                          borderRadius: 3,
                          barThickness: 18
                        }]
                      },
                      options: {
                        indexAxis: 'y',
                        responsive: true,
                        maintainAspectRatio: false,
                        animation: { duration: 450 },
                        plugins: { legend: { display: false } },
                        scales: {
                          x: { min: 0, max: 10, ticks: { color: textColor }, grid: { color: gridColor } },
                          y: { ticks: { color: textColor, font: { family: 'Figtree, sans-serif', size: 12 } }, grid: { display: false } }
                        }
                      }
                    });
                  }

                  const fleetTotal = data.fleetCounts.reduce((a, b) => a + b, 0);
                  if (window.__crisisFleetChart) {
                    window.__crisisFleetChart.destroy();
                  }
                  const hasFleet = fleetTotal > 0;
                  window.__crisisFleetChart = new window.Chart(fleetCanvas.getContext('2d'), {
                    type: 'doughnut',
                    data: {
                      labels: hasFleet ? ['Siaga', 'Bertugas', 'Perawatan'] : ['Belum Ada Unit'],
                      datasets: [{
                        data: hasFleet ? data.fleetCounts : [1],
                        backgroundColor: hasFleet ? (dark ? ['#34D399', '#2DD4BF', '#FFD23F'] : ['#15803D', '#0D6B63', '#FFD23F']) : [dark ? '#262B33' : '#EDE5D6'],
                        borderColor: borderColor,
                        borderWidth: 2
                      }]
                    },
                    options: {
                      responsive: true,
                      maintainAspectRatio: false,
                      cutout: '64%',
                      animation: { duration: 450 },
                      plugins: {
                        legend: {
                          position: 'bottom',
                          labels: { color: textColor, boxWidth: 12, padding: 12, font: { family: 'Figtree, sans-serif', size: 12 } }
                        }
                      }
                    }
                  });
                };
                if (!window.__crisisThemeChartHook) {
                  window.__crisisThemeChartHook = true;
                  window.addEventListener('crisis-theme-changed', drawCharts);
                }
                ensureChartJs().then(drawCharts).catch(() => {});
                """,
                payloadJson
        );
    }

    private String buildPayloadJson(List<AbstractDisasterIncident> openTop,
                                    long standby, long deployed, long maintenance) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"riskLabels\":[");
        for (int i = 0; i < openTop.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('"').append(escapeJson(truncate(openTop.get(i).getTitle(), 24))).append('"');
        }
        sb.append("],\"riskScores\":[");
        for (int i = 0; i < openTop.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(String.format(Locale.US, "%.2f", openTop.get(i).getSeverityScore()));
        }
        sb.append("],\"fleetCounts\":[")
                .append(standby).append(',')
                .append(deployed).append(',')
                .append(maintenance)
                .append("]}");
        return sb.toString();
    }

    private static String truncate(String value, int maxLen) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen - 3) + "...";
    }

    private static String escapeJson(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(raw.length() + 8);
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }
}
