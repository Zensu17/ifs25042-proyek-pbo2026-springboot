package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25042springbootcrisissim.adapter.presenter.CrisisPresenter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentTypeFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SortOption;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.framework.auth.AuthSession;
import org.delcom.ifs25042springbootcrisissim.usecase.CrisisUseCase;
import org.delcom.ifs25042springbootcrisissim.usecase.DeploymentUseCase;
import org.delcom.ifs25042springbootcrisissim.usecase.UserUseCase;

import java.util.List;
import java.util.Locale;

@Route(value = "users/:userId/incidents", layout = MainLayout.class)
@PageTitle("Pantau Insiden Pengguna | CrisisSim")
public class UserIncidentsView extends VerticalLayout implements BeforeEnterObserver {

    private static final String LABEL_STATUS = "Status";

    private final UserUseCase userUseCase;
    private final CrisisUseCase crisisUseCase;
    private final DeploymentUseCase deploymentUseCase;
    private final CrisisPresenter presenter;

    private User adminUser;
    private User targetUser;

    private final Div headerSlot = new Div();
    private final Div metricsBar = new Div();
    private final ComboBox<IncidentStatusFilter> statusFilter = new ComboBox<>(LABEL_STATUS);
    private final ComboBox<IncidentTypeFilter> typeFilter = new ComboBox<>("Jenis");
    private final ComboBox<SortOption> sortSelect = new ComboBox<>("Urutkan");
    private final Grid<AbstractDisasterIncident> incidentGrid = new Grid<>();
    private final Grid<ResponseUnit> unitGrid = new Grid<>();

    public UserIncidentsView(UserUseCase userUseCase,
                             CrisisUseCase crisisUseCase,
                             DeploymentUseCase deploymentUseCase,
                             CrisisPresenter presenter) {
        this.userUseCase = userUseCase;
        this.crisisUseCase = crisisUseCase;
        this.deploymentUseCase = deploymentUseCase;
        this.presenter = presenter;

        setPadding(false);
        setSpacing(false);
        setWidthFull();

        Main container = new Main();
        container.addClassName("crisis-page-container");

        headerSlot.setWidthFull();

        statusFilter.setItems(IncidentStatusFilter.values());
        statusFilter.setItemLabelGenerator(IncidentStatusFilter::getLabel);
        statusFilter.setValue(IncidentStatusFilter.ALL);
        statusFilter.addValueChangeListener(e -> refreshData());

        typeFilter.setItems(IncidentTypeFilter.values());
        typeFilter.setItemLabelGenerator(IncidentTypeFilter::getLabel);
        typeFilter.setValue(IncidentTypeFilter.ALL);
        typeFilter.addValueChangeListener(e -> refreshData());

        sortSelect.setItems(SortOption.values());
        sortSelect.setItemLabelGenerator(SortOption::getLabel);
        sortSelect.setValue(SortOption.NEWEST_FIRST);
        sortSelect.addValueChangeListener(e -> refreshData());

        HorizontalLayout filterBar = new HorizontalLayout(statusFilter, typeFilter, sortSelect);
        filterBar.addClassName("crisis-filter-bar");

        configureGrids();

        PageCard incidentsCard = new PageCard("Insiden Pengguna (Hanya-Baca)",
                "Data ditampilkan hanya-baca untuk keperluan pemantauan administrator.",
                filterBar, incidentGrid);
        PageCard unitsCard = new PageCard("Unit Respon Pengguna (Hanya-Baca)", null, unitGrid);

        container.add(headerSlot, metricsBar, incidentsCard, unitsCard);
        add(container);
    }

    private void configureGrids() {
        GridStyles.apply(incidentGrid);
        incidentGrid.addComponentColumn(incident -> {
            if (incident.getCoverImagePath() == null || incident.getCoverImagePath().isBlank()) {
                return new Span("-");
            }
            Image thumb = new Image(incident.getCoverImagePath(), "Foto insiden " + incident.getTitle());
            thumb.addClassName("crisis-cover-thumb");
            thumb.addClickListener(e -> new ImagePreviewDialog(incident.getTitle(), incident.getCoverImagePath()).open());
            return thumb;
        }).setHeader("Foto").setAutoWidth(true);
        incidentGrid.addColumn(AbstractDisasterIncident::getTitle).setHeader("Judul").setFlexGrow(1);
        incidentGrid.addColumn(AbstractDisasterIncident::getLocation).setHeader("Lokasi").setFlexGrow(1);
        incidentGrid.addComponentColumn(i -> ViewStyles.incidentTypePill(i.getIncidentType()))
                .setHeader("Tipe").setAutoWidth(true);
        incidentGrid.addColumn(presenter::incidentParametersSummary).setHeader("Parameter").setFlexGrow(1);
        incidentGrid.addColumn(AbstractDisasterIncident::getAffectedPeople).setHeader("Korban").setAutoWidth(true);
        incidentGrid.addComponentColumn(i -> ViewStyles.severityCell(
                i.getSeverityScore(),
                presenter.severityLabel(i.getSeverityScore()),
                presenter.severityBadgeTheme(i.getSeverityScore())
        )).setHeader("Bahaya").setAutoWidth(true);
        incidentGrid.addComponentColumn(i -> ViewStyles.badge(
                i.getStatus().getLabel(),
                presenter.incidentStatusBadgeTheme(i.getStatus())
        )).setHeader(LABEL_STATUS).setAutoWidth(true);
        incidentGrid.addComponentColumn(incident -> {
            Button historyBtn = new Button("Riwayat", VaadinIcon.CLOCK.create(), e ->
                    IncidentHistoryDialog.openReadOnly(
                            incident,
                            () -> crisisUseCase.listIncidentEventsForAdmin(adminUser, incident.getId()),
                            this::resolveActorName
                    )
            );
            historyBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
            return historyBtn;
        }).setHeader("Riwayat").setAutoWidth(true);

        GridStyles.apply(unitGrid);
        unitGrid.addColumn(ResponseUnit::getUnitName).setHeader("Nama Unit").setFlexGrow(1);
        unitGrid.addComponentColumn(u -> ViewStyles.unitTypePill(u.getUnitType()))
                .setHeader("Jenis").setAutoWidth(true);
        unitGrid.addColumn(ResponseUnit::getCapacity).setHeader("Kapasitas").setAutoWidth(true);
        unitGrid.addComponentColumn(u -> ViewStyles.badge(
                u.getStatus().getLabel(),
                presenter.unitStatusBadgeTheme(u.getStatus())
        )).setHeader(LABEL_STATUS).setAutoWidth(true);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        adminUser = AuthSession.getCurrentUser(userUseCase).orElse(null);
        if (adminUser == null) {
            event.rerouteTo(LoginView.class);
            return;
        }
        if (!adminUser.isAdmin()) {
            ViewStyles.notifyError("Akses ditolak: khusus ADMIN.");
            event.rerouteTo(CommandCenterView.class);
            return;
        }
        String targetUserId = event.getRouteParameters().get("userId").orElse("");
        try {
            targetUser = userUseCase.getById(targetUserId);
            Button backBtn = new Button("Kembali ke Daftar Pengguna", VaadinIcon.ARROW_LEFT.create(),
                    e -> getUI().ifPresent(ui -> ui.navigate(UsersView.class)));
            headerSlot.removeAll();
            headerSlot.add(ViewStyles.pageHeader(
                    "Pemantauan Operator: " + targetUser.getFullName(),
                    "Username: @" + targetUser.getUsername() + " (" + targetUser.getRole().name() + ") | Mode hanya-baca",
                    backBtn
            ));
            refreshData();
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
            event.rerouteTo(UsersView.class);
        }
    }

    private void refreshData() {
        if (adminUser == null || targetUser == null) {
            return;
        }
        List<AbstractDisasterIncident> filtered = crisisUseCase.listIncidentsForAdmin(
                adminUser,
                targetUser.getId(),
                statusFilter.getValue(),
                typeFilter.getValue(),
                sortSelect.getValue()
        );
        List<AbstractDisasterIncident> allIncidents = crisisUseCase.listIncidentsForAdmin(
                adminUser, targetUser.getId(), IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST
        );
        List<ResponseUnit> units = deploymentUseCase.listUnitsForAdmin(adminUser, targetUser.getId());

        incidentGrid.setItems(filtered);
        unitGrid.setItems(units);

        CrisisPresenter.DashboardSummary summary = presenter.summarize(allIncidents, units);
        ViewStyles.renderMetricsBar(
                metricsBar,
                new ViewStyles.MetricItem("Insiden Aktif",
                        summary.openIncidents() + " dari " + summary.totalIncidents(),
                        "Total tercatat", summary.openIncidents() > 0),
                new ViewStyles.MetricItem("Warga Terdampak",
                        String.valueOf(summary.totalAffectedPeople()), "Akumulasi insiden"),
                new ViewStyles.MetricItem("Rata-rata Bahaya",
                        String.format(Locale.US, "%.2f / 10", summary.averageSeverity()),
                        presenter.severityLabel(summary.averageSeverity()), summary.averageSeverity() >= 7.5),
                new ViewStyles.MetricItem("Armada Unit",
                        summary.standbyUnits() + " Siaga / " + summary.deployedUnits() + " Tugas",
                        "Status unit operator")
        );
    }

    private String resolveActorName(String actorUserId) {
        if (targetUser != null && targetUser.getId().equals(actorUserId)) {
            return targetUser.getFullName();
        }
        try {
            return userUseCase.getById(actorUserId).getFullName();
        } catch (DomainException ex) {
            return actorUserId;
        }
    }
}
