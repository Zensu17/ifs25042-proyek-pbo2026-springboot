package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AttachmentType;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25042springbootcrisissim.adapter.presenter.CrisisPresenter;
import org.delcom.ifs25042springbootcrisissim.adapter.presenter.CrisisReportExporter;
import org.delcom.ifs25042springbootcrisissim.adapter.storage.FileStorage;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiTacticalPlan;
import org.delcom.ifs25042springbootcrisissim.domain.entity.EarthquakeIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.FloodIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentDetails;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentTypeFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SimulationTickReport;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SortOption;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.entity.WildfireIncident;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;
import org.delcom.ifs25042springbootcrisissim.framework.auth.AuthSession;
import org.delcom.ifs25042springbootcrisissim.usecase.CrisisAiUseCase;
import org.delcom.ifs25042springbootcrisissim.usecase.CrisisUseCase;
import org.delcom.ifs25042springbootcrisissim.usecase.DeploymentUseCase;
import org.delcom.ifs25042springbootcrisissim.usecase.UserUseCase;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Beranda Insiden | CrisisSim")
public class CommandCenterView extends VerticalLayout implements BeforeEnterObserver {

    private static final String INCIDENT_PHOTO_ALT_PREFIX = "Foto insiden ";
    private static final String LABEL_CREATE_INCIDENT = "Buat Insiden";
    private static final String STYLE_FLEX_WRAP = "flex-wrap";
    private static final String CLASS_IS_ACTIVE = "is-active";
    private static final String STYLE_COLOR = "color";
    private static final String COLOR_MUTED = "var(--crisis-muted)";
    private static final String STYLE_FONT_SIZE = "font-size";
    private static final String STYLE_FONT_WEIGHT = "font-weight";
    private static final String LABEL_DELETE_INCIDENT = "Hapus Insiden";
    private static final String CONFIRM_DELETE_PREFIX = "Hapus insiden '";
    private static final String LABEL_DELETE = "Hapus";
    private static final String INCIDENT_MSG_PREFIX = "Insiden '";
    private static final String LABEL_OPEN_UNITS = "Buka Unit Respon";
    private static final String FORMULA_PREFIX = "Rumus: ";
    private static final String LABEL_CLOSE = "Tutup";
    private static final String STYLE_MARGIN = "margin";
    private static final String CLASS_FORMULA_TEXT = "crisis-formula-text";
    private static final String FONT_SIZE_HINT = "0.86rem";
    private static final String ATTR_TITLE = "title";
    private static final String CSS_WRAP = "wrap";
    private static final String BADGE_PRIMARY = "badge primary";

    private record CommonIncidentInputs(
            ComboBox<IncidentType> typeField,
            TextField titleField,
            TextField locationField,
            TextArea descField,
            IntegerField affectedField
    ) {
    }

    private record HazardParamInputs(
            NumberField waterLevelField,
            NumberField floodedAreaField,
            NumberField magnitudeField,
            NumberField depthField,
            NumberField windField,
            IntegerField hotspotField
    ) {
    }

    private enum QuickFilter {
        ALL("Semua"),
        NEEDS_UNIT("Butuh Unit"),
        CRITICAL("Bahaya Kritis"),
        FLOOD("Banjir"),
        EARTHQUAKE("Gempa Bumi"),
        WILDFIRE("Karhutla"),
        RESOLVED("Selesai");

        private final String label;

        QuickFilter(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final UserUseCase userUseCase;
    private final CrisisUseCase crisisUseCase;
    private final DeploymentUseCase deploymentUseCase;
    private final CrisisAiUseCase crisisAiUseCase;
    private final CrisisPresenter presenter;
    private final CrisisReportExporter reportExporter;
    private final FileStorage fileStorage;

    private User currentUser;
    private Map<String, List<ResponseUnit>> unitsByIncident = Map.of();
    private List<ResponseUnit> standbyUnitsCache = List.of();
    private QuickFilter activeQuickFilter = QuickFilter.ALL;
    private boolean cardViewMode = true;

    private final Div stepperRow = new Div();
    private final Span stepPill = new Span();
    private final H3 actionTitle = new H3();
    private final Paragraph actionDesc = new Paragraph();
    private final HorizontalLayout workflowActions = new HorizontalLayout();
    private final Div nextActionStrip = new Div();
    private final Div metricsBar = new Div();
    private final DashboardCharts dashboardCharts = new DashboardCharts();
    private final Map<QuickFilter, Button> quickFilterButtons = new EnumMap<>(QuickFilter.class);
    private final Button cardToggleBtn = new Button("Tampilan Kartu", VaadinIcon.GRID_BIG_O.create());
    private final Button tableToggleBtn = new Button("Tampilan Tabel", VaadinIcon.TABLE.create());
    private final TextField searchField = new TextField("Cari");
    private final ComboBox<IncidentStatusFilter> statusFilter = new ComboBox<>("Status");
    private final ComboBox<IncidentTypeFilter> typeFilter = new ComboBox<>("Jenis");
    private final ComboBox<SortOption> sortSelect = new ComboBox<>("Urutkan");
    private final Div incidentCardsContainer = new Div();
    private final Grid<AbstractDisasterIncident> incidentGrid = new Grid<>();
    private final Span selectionStatusLabel = new Span("0 insiden dipilih");
    private final Button bulkDeleteBtn = new Button("Hapus Terpilih", VaadinIcon.TRASH.create());
    private final Button clearAllBtn = new Button("Hapus Semua", VaadinIcon.TRASH.create());
    private final Div bulkBar = new Div();
    private final Div emptyStateContainer = new Div();

    public CommandCenterView(UserUseCase userUseCase,
                             CrisisUseCase crisisUseCase,
                             DeploymentUseCase deploymentUseCase,
                             CrisisAiUseCase crisisAiUseCase,
                             CrisisPresenter presenter,
                             CrisisReportExporter reportExporter,
                             FileStorage fileStorage) {
        this.userUseCase = userUseCase;
        this.crisisUseCase = crisisUseCase;
        this.deploymentUseCase = deploymentUseCase;
        this.crisisAiUseCase = crisisAiUseCase;
        this.presenter = presenter;
        this.reportExporter = reportExporter;
        this.fileStorage = fileStorage;

        setPadding(false);
        setSpacing(false);
        setWidthFull();

        Main container = new Main();
        container.addClassName("crisis-page-container");

        Button createBtn = new Button(LABEL_CREATE_INCIDENT, VaadinIcon.PLUS.create(), e -> openIncidentDialog(null));
        createBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button aiBtn = new Button("Asisten AI", VaadinIcon.CLIPBOARD_TEXT.create(), e -> openUnifiedAiDialog());

        Button simReportBtn = new Button("Simulasi & Laporan", VaadinIcon.TIME_FORWARD.create(), e -> openSimulationAndExportDialog());

        Button helpBtn = new Button("Cara Pakai", VaadinIcon.QUESTION_CIRCLE_O.create(), e -> openHelpDialog());
        helpBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        HorizontalLayout pageHeader = ViewStyles.pageHeader(
                "Beranda Insiden",
                "Pantau antrean tindakan, tugaskan unit penyelamat, dan catat riwayat penanganan.",
                createBtn, aiBtn, simReportBtn, helpBtn
        );

        stepperRow.addClassName("crisis-stepper");
        stepPill.addClassName("crisis-step-pill");
        actionTitle.addClassName("crisis-next-action-title");
        actionDesc.addClassName("crisis-next-action-desc");
        Div actionCopy = new Div(stepPill, actionTitle, actionDesc);
        actionCopy.addClassName("crisis-next-action-copy");
        workflowActions.addClassName("crisis-workflow-actions");
        Div nextActionRow = new Div(actionCopy, workflowActions);
        nextActionRow.addClassName("crisis-next-action-row");
        nextActionStrip.addClassName("crisis-next-action-strip");
        nextActionStrip.add(stepperRow, nextActionRow);

        configureFilters();
        HorizontalLayout toolbarRow = buildToolbarRow();
        HorizontalLayout filterBar = new HorizontalLayout(searchField, statusFilter, typeFilter, sortSelect);
        filterBar.addClassName("crisis-filter-bar");
        filterBar.setAlignItems(Alignment.END);
        filterBar.expand(searchField);
        filterBar.getStyle().set(STYLE_FLEX_WRAP, CSS_WRAP);

        incidentCardsContainer.addClassName("crisis-incident-cards");
        configureGrid();
        configureBulkBar();
        emptyStateContainer.setWidthFull();

        PageCard tablePanel = new PageCard(
                "Daftar Insiden Aktif & Riwayat",
                "Pilih chip filter cepat atau ubah tampilan Kartu/Tabel; klik Tugaskan, Selesaikan, atau Riwayat langsung pada insiden.",
                toolbarRow, filterBar, bulkBar, incidentCardsContainer, incidentGrid, emptyStateContainer
        );

        container.add(pageHeader, metricsBar, nextActionStrip, dashboardCharts, tablePanel);
        add(container);
    }

    private HorizontalLayout buildToolbarRow() {
        Div chipsWrap = new Div();
        chipsWrap.addClassName("crisis-quick-chips");
        for (QuickFilter filter : QuickFilter.values()) {
            Button chipBtn = new Button(filter.getLabel(), e -> {
                activeQuickFilter = filter;
                syncQuickChipStates();
                refreshData();
            });
            chipBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
            chipBtn.addClassName("crisis-chip");
            quickFilterButtons.put(filter, chipBtn);
            chipsWrap.add(chipBtn);
        }
        syncQuickChipStates();

        cardToggleBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
        tableToggleBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
        cardToggleBtn.addClickListener(e -> setCardViewMode(true));
        tableToggleBtn.addClickListener(e -> setCardViewMode(false));
        syncViewToggleStates();

        Div toggleGroup = new Div(cardToggleBtn, tableToggleBtn);
        toggleGroup.addClassName("crisis-view-toggle");

        HorizontalLayout toolbar = new HorizontalLayout(chipsWrap, toggleGroup);
        toolbar.addClassName("crisis-toolbar-row");
        toolbar.setPadding(false);
        toolbar.setWidthFull();
        toolbar.setJustifyContentMode(JustifyContentMode.BETWEEN);
        toolbar.setAlignItems(Alignment.CENTER);
        return toolbar;
    }

    private void syncQuickChipStates() {
        quickFilterButtons.forEach((filter, btn) -> {
            btn.removeClassName(CLASS_IS_ACTIVE);
            if (filter == activeQuickFilter) {
                btn.addClassName(CLASS_IS_ACTIVE);
            }
        });
    }

    private void setCardViewMode(boolean useCards) {
        this.cardViewMode = useCards;
        syncViewToggleStates();
        refreshData();
    }

    private void syncViewToggleStates() {
        cardToggleBtn.removeThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_TERTIARY);
        tableToggleBtn.removeThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_TERTIARY);
        cardToggleBtn.removeClassName(CLASS_IS_ACTIVE);
        tableToggleBtn.removeClassName(CLASS_IS_ACTIVE);
        if (cardViewMode) {
            cardToggleBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            cardToggleBtn.addClassName(CLASS_IS_ACTIVE);
            tableToggleBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        } else {
            tableToggleBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            tableToggleBtn.addClassName(CLASS_IS_ACTIVE);
            cardToggleBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        }
    }

    private <T> void runAiTask(Button button, ProgressBar progressBar, Supplier<T> operation,
                               Consumer<T> onSuccess) {
        UI ui = getUI().orElse(null);
        if (ui == null) {
            return;
        }
        button.setEnabled(false);
        progressBar.setVisible(true);
        UiBackgroundTask.submit(ui, operation, onSuccess, failure -> {
            if (failure instanceof DomainException domainException) {
                ViewStyles.notifyError(domainException.getMessage());
            } else {
                ViewStyles.notifyError("Terjadi kesalahan saat memproses AI. Silakan coba lagi.");
            }
        }, () -> {
            progressBar.setVisible(false);
            button.setEnabled(true);
        });
    }

    private void configureFilters() {
        searchField.setPlaceholder("Cari judul atau lokasi...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setMinWidth("240px");
        searchField.setValueChangeMode(ValueChangeMode.EAGER);
        searchField.addValueChangeListener(e -> refreshData());

        statusFilter.setItems(IncidentStatusFilter.values());
        statusFilter.setItemLabelGenerator(IncidentStatusFilter::getLabel);
        statusFilter.setValue(IncidentStatusFilter.ALL);
        statusFilter.setWidth("170px");
        statusFilter.addValueChangeListener(e -> refreshData());

        typeFilter.setItems(IncidentTypeFilter.values());
        typeFilter.setItemLabelGenerator(IncidentTypeFilter::getLabel);
        typeFilter.setValue(IncidentTypeFilter.ALL);
        typeFilter.setWidth("170px");
        typeFilter.addValueChangeListener(e -> refreshData());

        sortSelect.setItems(SortOption.values());
        sortSelect.setItemLabelGenerator(SortOption::getLabel);
        sortSelect.setValue(SortOption.NEWEST_FIRST);
        sortSelect.setWidth("180px");
        sortSelect.addValueChangeListener(e -> refreshData());
    }

    private void configureBulkBar() {
        selectionStatusLabel.getStyle().set(STYLE_FONT_SIZE, "0.84rem").set(STYLE_COLOR, COLOR_MUTED);

        bulkDeleteBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
        bulkDeleteBtn.setEnabled(false);
        bulkDeleteBtn.addClickListener(e -> {
            List<AbstractDisasterIncident> selected = new ArrayList<>(incidentGrid.getSelectedItems());
            if (selected.isEmpty()) {
                return;
            }
            ViewStyles.confirmDelete(
                    "Hapus Insiden Terpilih",
                    "Hapus permanen " + selected.size() + " insiden terpilih? Unit yang bertugas akan otomatis ditarik ke status Siaga.",
                    "Hapus " + selected.size() + " Insiden",
                    () -> {
                        try {
                            List<String> ids = selected.stream().map(AbstractDisasterIncident::getId).toList();
                            List<AbstractDisasterIncident> deleted = crisisUseCase.deleteIncidents(currentUser.getId(), ids);
                            deleted.forEach(item -> deleteCoverQuietly(item.getCoverImagePath()));
                            refreshData();
                            ViewStyles.notifySuccess(deleted.size() + " insiden berhasil dihapus.");
                        } catch (DomainException ex) {
                            ViewStyles.notifyError(ex.getMessage());
                        }
                    }
            );
        });

        clearAllBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
        clearAllBtn.addClickListener(e -> ViewStyles.confirmDelete(
                "Hapus Semua Insiden",
                "Yakin ingin menghapus SEMUA insiden milik Anda beserta foto terkait? Unit yang bertugas akan otomatis ditarik kembali ke Siaga.",
                "Hapus Semua Insiden",
                () -> {
                    try {
                        List<AbstractDisasterIncident> deleted = crisisUseCase.deleteAllUserIncidents(currentUser.getId());
                        deleted.forEach(item -> deleteCoverQuietly(item.getCoverImagePath()));
                        refreshData();
                        ViewStyles.notifySuccess(deleted.size() + " insiden berhasil dihapus.");
                    } catch (DomainException ex) {
                        ViewStyles.notifyError(ex.getMessage());
                    }
                }
        ));

        HorizontalLayout rightButtons = new HorizontalLayout(bulkDeleteBtn, clearAllBtn);
        rightButtons.setSpacing(true);
        bulkBar.addClassName("crisis-bulk-bar");
        bulkBar.add(selectionStatusLabel, rightButtons);
    }

    private void configureGrid() {
        GridStyles.apply(incidentGrid);
        incidentGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        incidentGrid.addSelectionListener(e -> updateSelectionBar());

        incidentGrid.addComponentColumn(this::buildPhotoCell).setHeader("Foto").setAutoWidth(true).setFlexGrow(0);
        incidentGrid.addComponentColumn(this::buildIncidentTitleCell).setHeader("Insiden").setFlexGrow(2);
        incidentGrid.addComponentColumn(this::buildDetailsCell).setHeader("Detail & Korban").setFlexGrow(1);
        incidentGrid.addComponentColumn(i -> ViewStyles.severityCell(
                i.getSeverityScore(),
                presenter.severityLabel(i.getSeverityScore()),
                presenter.severityBadgeTheme(i.getSeverityScore())
        )).setHeader("Bahaya").setAutoWidth(true);
        incidentGrid.addComponentColumn(this::buildStatusCell).setHeader("Status & Unit").setAutoWidth(true);
        incidentGrid.addComponentColumn(this::buildGridActionsCell).setHeader("Aksi").setAutoWidth(true);
    }

    private com.vaadin.flow.component.Component buildPhotoCell(AbstractDisasterIncident incident) {
        if (incident.getCoverImagePath() == null || incident.getCoverImagePath().isBlank()) {
            Span placeholder = new Span("-");
            placeholder.getStyle().set(STYLE_COLOR, COLOR_MUTED);
            return placeholder;
        }
        return buildCoverThumb(incident);
    }

    private Image buildCoverThumb(AbstractDisasterIncident incident) {
        Image thumb = new Image(incident.getCoverImagePath(), INCIDENT_PHOTO_ALT_PREFIX + incident.getTitle());
        thumb.addClassName("crisis-cover-thumb");
        thumb.addClickListener(e -> new ImagePreviewDialog(incident.getTitle(), incident.getCoverImagePath()).open());
        return thumb;
    }

    private VerticalLayout buildIncidentTitleCell(AbstractDisasterIncident incident) {
        VerticalLayout box = new VerticalLayout();
        box.setPadding(false);
        box.setSpacing(false);
        box.getStyle().set("gap", "4px");
        Span title = new Span(incident.getTitle());
        title.getStyle().set(STYLE_FONT_WEIGHT, "600").set(STYLE_COLOR, "var(--crisis-ink)");
        HorizontalLayout sub = new HorizontalLayout(
                ViewStyles.incidentTypePill(incident.getIncidentType()),
                new Span(incident.getLocation())
        );
        sub.setPadding(false);
        sub.setAlignItems(Alignment.CENTER);
        sub.getStyle().set(STYLE_FONT_SIZE, "0.82rem").set(STYLE_COLOR, COLOR_MUTED).set(STYLE_FLEX_WRAP, CSS_WRAP);
        box.add(title, sub);
        return box;
    }

    private VerticalLayout buildDetailsCell(AbstractDisasterIncident incident) {
        VerticalLayout box = new VerticalLayout();
        box.setPadding(false);
        box.setSpacing(false);
        Span params = new Span(presenter.incidentParametersSummary(incident));
        params.getStyle().set(STYLE_FONT_SIZE, "0.85rem");
        Span people = new Span(incident.getAffectedPeople() + " warga terdampak");
        people.getStyle().set(STYLE_FONT_SIZE, "0.8rem").set(STYLE_COLOR, COLOR_MUTED);
        box.add(params, people);
        return box;
    }

    private VerticalLayout buildStatusCell(AbstractDisasterIncident incident) {
        VerticalLayout box = new VerticalLayout();
        box.setPadding(false);
        box.setSpacing(false);
        box.getStyle().set("gap", "4px");
        Span status = ViewStyles.badge(
                incident.getStatus().getLabel(),
                presenter.incidentStatusBadgeTheme(incident.getStatus())
        );
        int unitCount = unitsByIncident.getOrDefault(incident.getId(), List.of()).size();
        Span unitText = new Span(unitCount == 0 ? "Belum ada unit" : unitCount + " unit bertugas");
        unitText.getStyle().set(STYLE_FONT_SIZE, "0.78rem")
                .set(STYLE_COLOR, unitCount == 0 && incident.isOpen() ? "var(--crisis-danger)" : COLOR_MUTED);
        box.add(status, unitText);
        return box;
    }

    private HorizontalLayout buildGridActionsCell(AbstractDisasterIncident incident) {
        boolean needsUnit = incident.isOpen() && unitsByIncident.getOrDefault(incident.getId(), List.of()).isEmpty();
        Button primaryBtn = new Button(needsUnit ? "Tugaskan" : "Kelola", e -> openManageIncidentDialog(incident));
        if (needsUnit) {
            primaryBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
        } else {
            primaryBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
        }
        HorizontalLayout row = new HorizontalLayout(
                primaryBtn,
                buildHistoryButton(incident),
                buildDeleteIconButton(incident)
        );
        row.addClassName("crisis-row-actions");
        row.setSpacing(false);
        return row;
    }

    private Button buildHistoryButton(AbstractDisasterIncident incident) {
        Button historyBtn = new Button("Riwayat", VaadinIcon.CLOCK.create(), e ->
                IncidentHistoryDialog.openEditable(
                        incident,
                        () -> crisisUseCase.listIncidentEvents(currentUser.getId(), incident.getId()),
                        note -> crisisUseCase.addIncidentNote(currentUser.getId(), incident.getId(), note),
                        this::resolveActorName
                )
        );
        historyBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
        return historyBtn;
    }

    private Button buildDeleteIconButton(AbstractDisasterIncident incident) {
        Button deleteBtn = new Button(VaadinIcon.TRASH.create(), e ->
                ViewStyles.confirmDelete(
                        LABEL_DELETE_INCIDENT,
                        CONFIRM_DELETE_PREFIX + incident.getTitle() + "'? Unit yang bertugas pada insiden ini akan ditarik ke Siaga.",
                        LABEL_DELETE,
                        () -> deleteIncidentWithFeedback(incident)
                )
        );
        deleteBtn.getElement().setAttribute(ATTR_TITLE, "Hapus insiden");
        deleteBtn.getElement().setAttribute("aria-label", "Hapus insiden " + incident.getTitle());
        deleteBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
        return deleteBtn;
    }

    private void deleteIncidentWithFeedback(AbstractDisasterIncident incident) {
        try {
            crisisUseCase.deleteIncident(currentUser.getId(), incident.getId());
            deleteCoverQuietly(incident.getCoverImagePath());
            refreshData();
            ViewStyles.notifySuccess(INCIDENT_MSG_PREFIX + incident.getTitle() + "' dihapus.");
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        currentUser = AuthSession.getCurrentUser(userUseCase).orElse(null);
        if (currentUser == null) {
            event.rerouteTo(LoginView.class);
            return;
        }
        refreshData();
    }

    private void refreshData() {
        if (currentUser == null) {
            return;
        }
        List<AbstractDisasterIncident> filteredByServer = crisisUseCase.listUserIncidents(
                currentUser.getId(),
                statusFilter.getValue(),
                typeFilter.getValue(),
                sortSelect.getValue()
        );
        List<AbstractDisasterIncident> allIncidents = crisisUseCase.listUserIncidents(
                currentUser.getId(), IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST
        );
        List<ResponseUnit> allUnits = deploymentUseCase.listUserUnits(currentUser.getId());

        unitsByIncident = allUnits.stream()
                .filter(u -> u.getStatus() == UnitStatus.DEPLOYED && u.getAssignedIncidentId() != null)
                .collect(Collectors.groupingBy(ResponseUnit::getAssignedIncidentId));
        standbyUnitsCache = allUnits.stream()
                .filter(u -> u.getStatus() == UnitStatus.STANDBY)
                .toList();

        String query = searchField.getValue() == null ? "" : searchField.getValue().trim().toLowerCase(Locale.ROOT);
        List<AbstractDisasterIncident> visibleIncidents = filteredByServer.stream()
                .filter(i -> query.isEmpty()
                        || i.getTitle().toLowerCase(Locale.ROOT).contains(query)
                        || i.getLocation().toLowerCase(Locale.ROOT).contains(query))
                .filter(this::matchesQuickFilter)
                .toList();

        renderWorkflowGuide(allIncidents, allUnits);
        dashboardCharts.update(allIncidents, allUnits);

        incidentGrid.setItems(visibleIncidents);
        renderIncidentCards(visibleIncidents);
        boolean showEmpty = visibleIncidents.isEmpty();
        incidentCardsContainer.setVisible(!showEmpty && cardViewMode);
        incidentGrid.setVisible(!showEmpty && !cardViewMode);
        bulkBar.setVisible(!allIncidents.isEmpty());
        bulkDeleteBtn.setVisible(!cardViewMode);
        clearAllBtn.setVisible(!allIncidents.isEmpty());
        updateSelectionBar(visibleIncidents.size());
        emptyStateContainer.setVisible(showEmpty);
        emptyStateContainer.removeAll();
        if (showEmpty) {
            if (allIncidents.isEmpty()) {
                emptyStateContainer.add(ViewStyles.emptyState(
                        "Belum ada insiden tercatat",
                        "Mulai dari panel Langkah 1 di atas: klik 'Demo Siap Simulasi', 'Muat Data Contoh', atau 'Buat Insiden'."
                ));
            } else {
                Button resetFilters = new Button("Tampilkan Semua", e -> {
                    searchField.clear();
                    statusFilter.setValue(IncidentStatusFilter.ALL);
                    typeFilter.setValue(IncidentTypeFilter.ALL);
                    activeQuickFilter = QuickFilter.ALL;
                    syncQuickChipStates();
                });
                emptyStateContainer.add(ViewStyles.emptyState(
                        "Tidak ada insiden yang cocok",
                        "Ubah kata kunci pencarian, chip filter cepat, atau filter status/jenis bencana.",
                        resetFilters
                ));
            }
        }

        renderMetrics(presenter.summarize(allIncidents, allUnits));
    }

    private boolean matchesQuickFilter(AbstractDisasterIncident incident) {
        return switch (activeQuickFilter) {
            case ALL -> true;
            case NEEDS_UNIT -> incident.isOpen() && unitsByIncident.getOrDefault(incident.getId(), List.of()).isEmpty();
            case CRITICAL -> incident.getSeverityScore() >= 7.5;
            case FLOOD -> incident.getIncidentType() == IncidentType.FLOOD;
            case EARTHQUAKE -> incident.getIncidentType() == IncidentType.EARTHQUAKE;
            case WILDFIRE -> incident.getIncidentType() == IncidentType.WILDFIRE;
            case RESOLVED -> incident.getStatus() == IncidentStatus.RESOLVED;
        };
    }

    private void renderIncidentCards(List<AbstractDisasterIncident> visibleIncidents) {
        incidentCardsContainer.removeAll();
        for (AbstractDisasterIncident incident : visibleIncidents) {
            incidentCardsContainer.add(buildIncidentCard(incident));
        }
    }

    private Div buildIncidentCard(AbstractDisasterIncident incident) {
        List<ResponseUnit> assigned = unitsByIncident.getOrDefault(incident.getId(), List.of());
        boolean needsUnit = incident.isOpen() && assigned.isEmpty();

        Div card = new Div();
        card.addClassName("crisis-incident-card");
        if (needsUnit) {
            card.addClassName("is-uncovered");
        }

        H4 title = new H4(incident.getTitle());
        title.addClassName("crisis-card-title");

        Span location = new Span("Lokasi: " + incident.getLocation());
        location.addClassName("crisis-card-location");

        Div metricsBox = new Div(
                new Span(presenter.incidentParametersSummary(incident)),
                new Span(incident.getAffectedPeople() + " warga terdampak"),
                ViewStyles.severityCell(
                        incident.getSeverityScore(),
                        presenter.severityLabel(incident.getSeverityScore()),
                        presenter.severityBadgeTheme(incident.getSeverityScore())
                )
        );
        metricsBox.addClassName("crisis-card-metrics");

        card.add(
                buildCardTopRow(incident),
                title,
                location,
                metricsBox,
                buildCardUnitsBox(incident, assigned, needsUnit),
                buildCardActionsRow(incident, needsUnit)
        );
        return card;
    }

    private Div buildCardTopRow(AbstractDisasterIncident incident) {
        Div badges = new Div(
                ViewStyles.incidentTypePill(incident.getIncidentType()),
                ViewStyles.badge(incident.getStatus().getLabel(), presenter.incidentStatusBadgeTheme(incident.getStatus()))
        );
        badges.addClassName("crisis-card-badges");

        Div topRow = new Div(badges);
        topRow.addClassName("crisis-card-top");
        if (incident.getCoverImagePath() != null && !incident.getCoverImagePath().isBlank()) {
            topRow.add(buildCoverThumb(incident));
        }
        return topRow;
    }

    private Div buildCardUnitsBox(AbstractDisasterIncident incident, List<ResponseUnit> assigned, boolean needsUnit) {
        Div unitsBox = new Div();
        unitsBox.addClassName("crisis-card-units");
        if (assigned.isEmpty()) {
            Span unitNote = new Span(incident.isOpen() ? "Belum ada unit bertugas" : "Tidak ada unit aktif");
            unitNote.getStyle().set(STYLE_FONT_SIZE, "0.8rem")
                    .set(STYLE_FONT_WEIGHT, needsUnit ? "600" : "400")
                    .set(STYLE_COLOR, needsUnit ? "var(--crisis-danger)" : COLOR_MUTED);
            unitsBox.add(unitNote);
            return unitsBox;
        }
        for (ResponseUnit unit : assigned) {
            unitsBox.add(ViewStyles.badge(
                    unit.getUnitName() + " (" + unit.getUnitType().getLabel() + ")",
                    BADGE_PRIMARY
            ));
        }
        return unitsBox;
    }

    private Div buildCardActionsRow(AbstractDisasterIncident incident, boolean needsUnit) {
        Button primaryBtn = new Button(needsUnit ? "Tugaskan" : "Kelola", e -> openManageIncidentDialog(incident));
        primaryBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
        if (needsUnit) {
            primaryBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        }

        Div actionsRow = new Div(primaryBtn);
        actionsRow.addClassName("crisis-card-actions");

        if (incident.isOpen()) {
            Button resolveBtn = new Button("Selesaikan", VaadinIcon.CHECK.create(), e -> resolveIncident(incident));
            resolveBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_TERTIARY);
            actionsRow.add(resolveBtn);
        }
        actionsRow.add(buildHistoryButton(incident), buildDeleteIconButton(incident));
        return actionsRow;
    }

    private void resolveIncident(AbstractDisasterIncident incident) {
        try {
            crisisUseCase.updateStatus(currentUser.getId(), incident.getId(), IncidentStatus.RESOLVED);
            refreshData();
            ViewStyles.notifySuccess(INCIDENT_MSG_PREFIX + incident.getTitle() + "' ditandai Selesai.");
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    static int nextWorkflowStep(boolean hasOpenIncident, boolean hasAssignedUnit) {
        if (!hasOpenIncident) {
            return 1;
        }
        return hasAssignedUnit ? 3 : 2;
    }

    static int nextWorkflowStep(List<? extends AbstractDisasterIncident> openIncidents,
                              Map<String, ? extends List<? extends ResponseUnit>> unitsByIncident) {
        if (openIncidents == null || openIncidents.isEmpty()) {
            return 1;
        }
        boolean allHaveUnits = openIncidents.stream().allMatch(incident -> {
            List<? extends ResponseUnit> assigned = unitsByIncident == null
                    ? null
                    : unitsByIncident.get(incident.getId());
            return assigned != null && !assigned.isEmpty();
        });
        return allHaveUnits ? 3 : 2;
    }

    private Div buildStepItem(int stepNumber, String label, int currentStep) {
        String stateClass = resolveStepStateClass(stepNumber, currentStep);
        Span index = new Span(stepNumber < currentStep ? "✓" : String.valueOf(stepNumber));
        index.addClassName("crisis-step-index");
        Span text = new Span(label);
        Div item = new Div(index, text);
        item.addClassNames("crisis-step-item", stateClass);
        return item;
    }

    private static String resolveStepStateClass(int stepNumber, int currentStep) {
        if (stepNumber < currentStep) {
            return "is-done";
        }
        if (stepNumber == currentStep) {
            return CLASS_IS_ACTIVE;
        }
        return "is-pending";
    }

    private void renderWorkflowGuide(List<AbstractDisasterIncident> allIncidents, List<ResponseUnit> allUnits) {
        List<AbstractDisasterIncident> openIncidents = allIncidents.stream()
                .filter(AbstractDisasterIncident::isOpen)
                .toList();
        int nextStep = nextWorkflowStep(openIncidents, unitsByIncident);

        stepperRow.removeAll();
        stepperRow.add(
                buildStepItem(1, "1. Catat Insiden", nextStep),
                buildStepItem(2, "2. Tugaskan Unit", nextStep),
                buildStepItem(3, "3. Simulasi & Laporan", nextStep)
        );

        AbstractDisasterIncident priorityUncovered = openIncidents.stream()
                .filter(incident -> unitsByIncident.getOrDefault(incident.getId(), List.of()).isEmpty())
                .max(Comparator.comparingDouble(AbstractDisasterIncident::getSeverityScore))
                .orElse(null);

        nextActionStrip.removeClassName("is-attention");
        workflowActions.removeAll();
        if (nextStep == 1) {
            renderStepOneActions(allIncidents);
        } else if (nextStep == 2) {
            AbstractDisasterIncident targetIncident = priorityUncovered != null ? priorityUncovered : openIncidents.getFirst();
            renderStepTwoActions(targetIncident, allUnits);
        } else {
            renderStepThreeActions();
        }
    }

    private void renderStepOneActions(List<AbstractDisasterIncident> allIncidents) {
        stepPill.setText("Langkah 1 dari 3: Catat Insiden");
        actionTitle.setText("Belum ada insiden aktif");
        actionDesc.setText("Gunakan 'Demo Siap Simulasi' (1 klik langsung siap simulasi), 'Muat Data Contoh', atau catat insiden manual.");
        Button nextAction = new Button(LABEL_CREATE_INCIDENT, VaadinIcon.PLUS.create(), e -> openIncidentDialog(null));
        nextAction.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        workflowActions.add(nextAction);
        if (allIncidents.isEmpty()) {
            Button quickDemoBtn = new Button("Demo Siap Simulasi", VaadinIcon.PLAY.create(), e -> seedReadyToSimulateDemo());
            Button demoButton = new Button("Muat Data Contoh", VaadinIcon.DATABASE.create(), e -> seedDemoData());
            demoButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            workflowActions.add(quickDemoBtn, demoButton);
        }
    }

    private void renderStepTwoActions(AbstractDisasterIncident targetIncident, List<ResponseUnit> allUnits) {
        nextActionStrip.addClassName("is-attention");
        stepPill.setText("Langkah 2 dari 3: Tugaskan Unit");
        actionTitle.setText(targetIncident.getTitle() + " belum memiliki unit bertugas");
        if (standbyUnitsCache.isEmpty()) {
            actionDesc.setText("Armada Siaga masih kosong. Buat 3 unit contoh atau buka Unit Respon agar siap dikirim.");
            Button openUnitsBtn = new Button(LABEL_OPEN_UNITS, VaadinIcon.TRUCK.create(),
                    e -> getUI().ifPresent(ui -> ui.navigate(UnitManagementView.class)));
            if (allUnits.isEmpty()) {
                Button seedUnitsBtn = new Button("Buat 3 Unit Contoh", VaadinIcon.DATABASE.create(), e -> seedSampleUnitsOnly());
                seedUnitsBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
                workflowActions.add(seedUnitsBtn, openUnitsBtn);
            } else {
                openUnitsBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
                workflowActions.add(openUnitsBtn);
            }
            return;
        }
        actionDesc.setText("Kirim unit Siaga otomatis sesuai prioritas bencana atau pilih manual untuk insiden ini.");
        Button autoAssignBtn = new Button("Tugaskan Otomatis", VaadinIcon.BOLT.create(), e -> autoDispatchStandbyUnits());
        autoAssignBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button manualAssignBtn = new Button("Tugaskan Manual", VaadinIcon.TRUCK.create(),
                e -> openManageIncidentDialog(targetIncident));
        Button unitsPageBtn = new Button(LABEL_OPEN_UNITS, VaadinIcon.LIST.create(),
                e -> getUI().ifPresent(ui -> ui.navigate(UnitManagementView.class)));
        unitsPageBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        workflowActions.add(autoAssignBtn, manualAssignBtn, unitsPageBtn);
    }

    private void renderStepThreeActions() {
        stepPill.setText("Langkah 3 dari 3: Simulasi & Laporan");
        actionTitle.setText("Semua insiden aktif sudah ditangani unit");
        actionDesc.setText("Majukan waktu simulasi +1 atau +3 jam untuk melihat progresi bahaya dan pergerakan grafik.");
        Button sim1Btn = new Button("Simulasi +1 Jam", VaadinIcon.TIME_FORWARD.create(), e -> runSimulation(1));
        sim1Btn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button sim3Btn = new Button("Simulasi +3 Jam", VaadinIcon.FAST_FORWARD.create(), e -> runSimulation(3));
        Button exportBtn = new Button("Ekspor Laporan", VaadinIcon.DOWNLOAD.create(), e -> openSimulationAndExportDialog());
        exportBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        workflowActions.add(sim1Btn, sim3Btn, exportBtn);
    }

    private void updateSelectionBar() {
        updateSelectionBar(incidentGrid.getGenericDataView().getItems().count());
    }

    private void updateSelectionBar(long visibleCount) {
        if (cardViewMode) {
            selectionStatusLabel.setText("Menampilkan " + visibleCount + " insiden");
            bulkDeleteBtn.setEnabled(false);
        } else {
            int count = incidentGrid.getSelectedItems().size();
            selectionStatusLabel.setText(count + " insiden dipilih");
            bulkDeleteBtn.setEnabled(count > 0);
            bulkDeleteBtn.setText(count > 0 ? "Hapus Terpilih (" + count + ")" : "Hapus Terpilih");
        }
    }

    private void seedSampleIncidentsAndUnits() {
        crisisUseCase.reportFlood(currentUser.getId(),
                new IncidentDetails("Banjir Bandang Balige",
                        "Luapan sungai merendam permukiman di pesisir Balige.", "Balige, Toba", 185, null),
                185.0, 14.5);
        crisisUseCase.reportEarthquake(currentUser.getId(),
                new IncidentDetails("Gempa Tektonik Tarutung",
                        "Guncangan terasa kuat di pusat kota dan jalan penghubung.", "Tarutung, Tapanuli Utara", 310, null),
                6.2, 12.0);
        crisisUseCase.reportWildfire(currentUser.getId(),
                new IncidentDetails("Karhutla Lereng Samosir",
                        "Kebakaran semak kering meluas terbawa angin perbukitan.", "Pangururan, Samosir", 75, null),
                34.0, 7);

        deploymentUseCase.createUnit(currentUser.getId(), UnitType.SAR, "Tim SAR Danau Toba", 14);
        deploymentUseCase.createUnit(currentUser.getId(), UnitType.MEDICAL, "Tim Medis RSU Tarutung", 16);
        deploymentUseCase.createUnit(currentUser.getId(), UnitType.LOGISTICS, "Konvoi Logistik Sumatera", 22);
    }

    private void seedDemoData() {
        try {
            seedSampleIncidentsAndUnits();
            refreshData();
            ViewStyles.notifySuccess("3 insiden contoh & 3 unit respon siap pakai berhasil dimuat.");
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    private void seedReadyToSimulateDemo() {
        try {
            seedSampleIncidentsAndUnits();
            int assigned = deployStandbyByPriority();
            refreshData();
            ViewStyles.notifySuccess("3 insiden & " + assigned + " unit contoh dimuat dan otomatis ditugaskan. Siap disimulasikan.");
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    private void autoDispatchStandbyUnits() {
        try {
            int deployedCount = deployStandbyByPriority();
            refreshData();
            if (deployedCount == 0) {
                ViewStyles.notifyInfo("Semua insiden aktif sudah memiliki unit atau belum ada unit Siaga.");
            } else {
                ViewStyles.notifySuccess(deployedCount + " unit Siaga otomatis ditugaskan ke insiden prioritas.");
            }
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    private int deployStandbyByPriority() {
        List<AbstractDisasterIncident> allIncidents = crisisUseCase.listUserIncidents(
                currentUser.getId(), IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST
        );
        List<ResponseUnit> allUnits = deploymentUseCase.listUserUnits(currentUser.getId());
        Map<String, List<ResponseUnit>> currentMap = allUnits.stream()
                .filter(u -> u.getStatus() == UnitStatus.DEPLOYED && u.getAssignedIncidentId() != null)
                .collect(Collectors.groupingBy(ResponseUnit::getAssignedIncidentId));

        List<AbstractDisasterIncident> uncovered = allIncidents.stream()
                .filter(AbstractDisasterIncident::isOpen)
                .filter(i -> currentMap.getOrDefault(i.getId(), List.of()).isEmpty())
                .sorted(Comparator.comparingDouble(AbstractDisasterIncident::getSeverityScore).reversed())
                .toList();

        List<ResponseUnit> pool = allUnits.stream()
                .filter(u -> u.getStatus() == UnitStatus.STANDBY)
                .collect(Collectors.toCollection(ArrayList::new));

        int deployed = 0;
        for (AbstractDisasterIncident incident : uncovered) {
            if (pool.isEmpty()) {
                break;
            }
            ResponseUnit best = pickBestStandbyUnit(incident, pool);
            deploymentUseCase.deployUnit(currentUser.getId(), best.getId(), incident.getId());
            pool.remove(best);
            deployed++;
        }
        return deployed;
    }

    private static ResponseUnit pickBestStandbyUnit(AbstractDisasterIncident incident, List<ResponseUnit> pool) {
        List<UnitType> preferredOrder = incident instanceof WildfireIncident
                ? List.of(UnitType.LOGISTICS, UnitType.SAR, UnitType.MEDICAL)
                : List.of(UnitType.SAR, UnitType.LOGISTICS, UnitType.MEDICAL);
        for (UnitType preferred : preferredOrder) {
            for (ResponseUnit candidate : pool) {
                if (candidate.getUnitType() == preferred) {
                    return candidate;
                }
            }
        }
        return pool.getFirst();
    }

    private void seedSampleUnitsOnly() {
        try {
            deploymentUseCase.createUnit(currentUser.getId(), UnitType.SAR, "Tim SAR Danau Toba", 14);
            deploymentUseCase.createUnit(currentUser.getId(), UnitType.MEDICAL, "Tim Medis RSU Tarutung", 16);
            deploymentUseCase.createUnit(currentUser.getId(), UnitType.LOGISTICS, "Konvoi Logistik Sumatera", 22);
            refreshData();
            ViewStyles.notifySuccess("3 unit respon contoh siap ditugaskan ke insiden aktif.");
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    private void deleteCoverQuietly(String path) {
        if (path == null || path.isBlank()) {
            return;
        }
        try {
            fileStorage.delete(path);
        } catch (DomainException ignored) {
            // Abaikan error file agar penghapusan data DB tetap tuntas.
        }
    }

    private void renderMetrics(CrisisPresenter.DashboardSummary summary) {
        ViewStyles.renderMetricsBar(
                metricsBar,
                new ViewStyles.MetricItem(
                        "Insiden Aktif",
                        summary.openIncidents() + " dari " + summary.totalIncidents(),
                        "Klik untuk filter insiden aktif",
                        summary.openIncidents() > 0 && summary.averageSeverity() >= 7.5
                ),
                new ViewStyles.MetricItem(
                        "Warga Terdampak",
                        String.valueOf(summary.totalAffectedPeople()),
                        "Total seluruh insiden"
                ),
                new ViewStyles.MetricItem(
                        "Rata-rata Bahaya",
                        String.format(Locale.US, "%.2f / 10", summary.averageSeverity()),
                        "Rata-rata insiden aktif (" + presenter.severityLabel(summary.averageSeverity()) + ")",
                        summary.averageSeverity() >= 7.5
                ),
                new ViewStyles.MetricItem(
                        "Armada Unit",
                        summary.standbyUnits() + " Siaga / " + summary.deployedUnits() + " Tugas",
                        "Klik untuk buka menu Unit Respon"
                )
        );
        ViewStyles.attachMetricClick(metricsBar, 0, "Filter daftar ke Insiden Aktif",
                () -> statusFilter.setValue(IncidentStatusFilter.ACTIVE));
        ViewStyles.attachMetricClick(metricsBar, 3, "Buka halaman Unit Respon",
                () -> getUI().ifPresent(ui -> ui.navigate(UnitManagementView.class)));
    }

    private void openHelpDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Cara Pakai & Ringkasan Fitur CrisisSim");
        dialog.setWidth("min(660px, 95vw)");

        Tab tabUsage = new Tab("Cara Pengoperasian");
        Tab tabFeatures = new Tab("Ringkasan Fitur");
        Tab tabFormulas = new Tab("Rumus & Simulasi");
        Tabs tabs = new Tabs(tabUsage, tabFeatures, tabFormulas);
        tabs.setWidthFull();

        Div tipBox = new Div(new Span(
                "Tip demo cepat: klik 'Demo Siap Simulasi' di Langkah 1 untuk langsung mengisi 3 insiden dan menugaskan 3 unit secara otomatis dalam 1 klik."
        ));
        tipBox.addClassName("crisis-help-tip");

        VerticalLayout usagePanel = new VerticalLayout(
                ViewStyles.guideStep("1", "Catat atau muat insiden",
                        "Gunakan 'Demo Siap Simulasi' untuk demo instan, 'Buat Insiden' untuk input manual, atau 'Asisten AI' untuk skenario otomatis."),
                ViewStyles.guideStep("2", "Tugaskan unit respon (otomatis atau manual)",
                        "Klik 'Tugaskan Otomatis' agar unit Siaga dipasangkan ke insiden prioritas, atau klik 'Tugaskan' pada kartu/baris insiden."),
                ViewStyles.guideStep("3", "Simulasi progresi, pantau grafik & ekspor",
                        "Tekan 'Simulasi +1 Jam' atau '+3 Jam' untuk melihat grafik risiko Chart.js bergerak, tandai 'Selesai' atau cek 'Riwayat', lalu ekspor laporan Markdown/CSV."),
                tipBox
        );
        usagePanel.setPadding(false);
        usagePanel.setSpacing(true);

        VerticalLayout featurePanel = new VerticalLayout(
                featureItem("Model Bencana Polimorfik & Kartu Interaktif",
                        "Menghitung indeks bahaya otomatis untuk Banjir, Gempa Bumi, dan Karhutla dengan tampilan Kartu maupun Tabel serta chip filter cepat."),
                featureItem("Grafik Risiko & Kesiapan Armada (Chart.js)",
                        "Menampilkan peta indeks bahaya per insiden terbuka dan komposisi armada unit secara langsung pada setiap simulasi."),
                featureItem("Penugasan Otomatis & Demo Siap Simulasi",
                        "Memungkinkan pencocokan armada Tim Medis, Tim SAR, dan Konvoi Logistik ke insiden prioritas hanya dalam satu klik."),
                featureItem("Asisten AI dengan Pratinjau & Mode Terang/Gelap",
                        "Membuat skenario insiden, armada unit, SOP checklist, dan saran penugasan AI beserta pengalih Mode Gelap dan Mode Terang."),
                featureItem("Keamanan Sesi, Peran & Audit Riwayat",
                        "Menggunakan hashing PBKDF2WithHmacSHA256 bersalt, cookie sesi HttpOnly bertanda tangan HMAC-SHA256, kontrol akses OPERATOR/ADMIN, dan log kronologi.")
        );
        featurePanel.setPadding(false);
        featurePanel.setSpacing(true);
        featurePanel.setVisible(false);

        VerticalLayout formulaPanel = new VerticalLayout(
                featureItem("Banjir (FloodIncident)",
                        FORMULA_PREFIX + presenter.incidentFormulaSummary(IncidentType.FLOOD)
                                + ". Setiap 1 jam tanpa penahan, tinggi air +15 cm dan luas genangan +1.5 km2 (+0.42 bahaya/jam)."),
                featureItem("Gempa Bumi (EarthquakeIncident)",
                        FORMULA_PREFIX + presenter.incidentFormulaSummary(IncidentType.EARTHQUAKE)
                                + ". Setiap 1 jam, jumlah warga terdampak bertambah +10% akibat guncangan susulan kecuali ditahan Konvoi Logistik."),
                featureItem("Kebakaran Hutan (WildfireIncident)",
                        FORMULA_PREFIX + presenter.incidentFormulaSummary(IncidentType.WILDFIRE)
                                + ". Setiap 1 jam, titik api bertambah +ceil(kecepatan angin / 20)."),
                featureItem("Efek Armada Penyelamat per Jam",
                        "Tim SAR: -1.30 bahaya Banjir/Gempa (-0.50 Karhutla). Konvoi Logistik: -0.70 bahaya & menahan lonjakan korban. Tim Medis: -0.40 bahaya & mengurangi (kapasitas x 5) warga terdampak.")
        );
        formulaPanel.setPadding(false);
        formulaPanel.setSpacing(true);
        formulaPanel.setVisible(false);

        tabs.addSelectedChangeListener(e -> {
            Tab selected = tabs.getSelectedTab();
            usagePanel.setVisible(selected == tabUsage);
            featurePanel.setVisible(selected == tabFeatures);
            formulaPanel.setVisible(selected == tabFormulas);
        });

        VerticalLayout content = new VerticalLayout(tabs, usagePanel, featurePanel, formulaPanel);
        content.setPadding(false);
        content.setSpacing(true);
        dialog.add(content);
        dialog.getFooter().add(new Button(LABEL_CLOSE, e -> dialog.close()));
        dialog.open();
    }

    private Div featureItem(String title, String description) {
        Span titleSpan = new Span(title);
        titleSpan.addClassName("crisis-feature-title");
        Span descSpan = new Span(description);
        descSpan.addClassName("crisis-feature-desc");
        Div card = new Div(titleSpan, descSpan);
        card.addClassName("crisis-feature-card");
        return card;
    }

    private void openManageIncidentDialog(AbstractDisasterIncident incident) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Kelola: " + incident.getTitle());
        dialog.setWidth("min(720px, 95vw)");

        VerticalLayout body = buildManageHeaderBody(incident);

        H3 unitHeading = new H3("Unit Penyelamat");
        unitHeading.getStyle().set(STYLE_MARGIN, "0.4rem 0 0 0");
        VerticalLayout assignedList = new VerticalLayout();
        assignedList.setPadding(false);
        assignedList.setSpacing(true);

        Span impactTitle = new Span("Estimasi Dampak Simulasi (+1 Jam)");
        impactTitle.addClassName("crisis-formula-title");
        Span impactText = new Span();
        impactText.addClassName(CLASS_FORMULA_TEXT);
        Div impactBox = new Div(impactTitle, impactText);
        impactBox.addClassName("crisis-impact-box");

        H3 historyHeading = new H3("Riwayat & Catatan Insiden");
        historyHeading.getStyle().set(STYLE_MARGIN, "0.5rem 0 0 0");
        IncidentHistoryDialog.TimelinePanel timelinePanel = IncidentHistoryDialog.createTimelineSection(
                () -> crisisUseCase.listIncidentEvents(currentUser.getId(), incident.getId()),
                note -> crisisUseCase.addIncidentNote(currentUser.getId(), incident.getId(), note),
                this::resolveActorName,
                false
        );

        ComboBox<ResponseUnit> standbySelect = new ComboBox<>("Tugaskan Unit Siaga");
        Button deployQuickBtn = new Button("Berangkatkan");
        deployQuickBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Runnable syncStandbyControls = () -> syncManageStandbyControls(incident, standbySelect, deployQuickBtn);
        syncStandbyControls.run();

        Runnable reloadUnitsBox = () -> reloadAssignedUnits(
                incident, assignedList, impactText, syncStandbyControls, timelinePanel
        );
        reloadUnitsBox.run();

        deployQuickBtn.addClickListener(e -> handleQuickDeploy(
                incident, standbySelect, syncStandbyControls, reloadUnitsBox, timelinePanel
        ));
        HorizontalLayout dispatchRow = new HorizontalLayout(standbySelect, deployQuickBtn);
        dispatchRow.setAlignItems(Alignment.END);
        dispatchRow.setWidthFull();
        dispatchRow.expand(standbySelect);

        HorizontalLayout statusRow = buildManageStatusRow(incident, syncStandbyControls, reloadUnitsBox, timelinePanel);
        VerticalLayout sopSection = buildManageSopSection(incident);

        body.add(unitHeading, assignedList, impactBox, dispatchRow, statusRow, sopSection,
                historyHeading, timelinePanel.layout());

        Button editBtn = new Button("Edit Data", VaadinIcon.EDIT.create(), e -> {
            dialog.close();
            openIncidentDialog(incident);
        });
        Button deleteBtn = buildManageDeleteButton(incident, dialog);

        dialog.add(body);
        dialog.getFooter().add(deleteBtn, editBtn, new Button(LABEL_CLOSE, e -> dialog.close()));
        dialog.open();
    }

    private VerticalLayout buildManageHeaderBody(AbstractDisasterIncident incident) {
        VerticalLayout body = new VerticalLayout();
        body.setPadding(false);
        body.setSpacing(true);

        HorizontalLayout meta = new HorizontalLayout(
                ViewStyles.incidentTypePill(incident.getIncidentType()),
                ViewStyles.badge(incident.getStatus().getLabel(), presenter.incidentStatusBadgeTheme(incident.getStatus())),
                ViewStyles.badge(presenter.severityLabel(incident.getSeverityScore()),
                        presenter.severityBadgeTheme(incident.getSeverityScore()))
        );
        meta.getStyle().set(STYLE_FLEX_WRAP, CSS_WRAP);

        Paragraph details = new Paragraph(
                "Lokasi: " + incident.getLocation() + " | Korban: " + incident.getAffectedPeople()
                        + " | " + presenter.incidentParametersSummary(incident)
        );
        details.getStyle().set(STYLE_MARGIN, "0").set(STYLE_FONT_WEIGHT, "600").set(STYLE_FONT_SIZE, "0.9rem");

        Paragraph desc = new Paragraph(incident.getDescription());
        desc.getStyle().set(STYLE_MARGIN, "0").set(STYLE_COLOR, COLOR_MUTED);

        body.add(meta, details, desc);
        if (incident.getCoverImagePath() != null && !incident.getCoverImagePath().isBlank()) {
            Image cover = new Image(incident.getCoverImagePath(), INCIDENT_PHOTO_ALT_PREFIX + incident.getTitle());
            cover.setMaxHeight("200px");
            cover.getStyle().set("border-radius", "8px").set("border", "1px solid var(--crisis-border)").set("cursor", "pointer");
            cover.addClickListener(e -> new ImagePreviewDialog(incident.getTitle(), incident.getCoverImagePath()).open());
            body.add(cover);
        }
        return body;
    }

    private void syncManageStandbyControls(AbstractDisasterIncident incident,
                                           ComboBox<ResponseUnit> standbySelect,
                                           Button deployQuickBtn) {
        standbySelect.setItems(standbyUnitsCache);
        standbySelect.setItemLabelGenerator(u -> u.getUnitName() + " (" + u.getUnitType().getLabel() + ")");
        if (!standbyUnitsCache.isEmpty()) {
            standbySelect.setValue(standbyUnitsCache.getFirst());
            standbySelect.setPlaceholder("");
        } else {
            standbySelect.clear();
            standbySelect.setPlaceholder("Tidak ada unit siaga (buat di menu Unit Respon)");
        }
        deployQuickBtn.setEnabled(incident.isOpen() && !standbyUnitsCache.isEmpty());
    }

    private void reloadAssignedUnits(AbstractDisasterIncident incident,
                                     VerticalLayout assignedList,
                                     Span impactText,
                                     Runnable syncStandbyControls,
                                     IncidentHistoryDialog.TimelinePanel timelinePanel) {
        assignedList.removeAll();
        List<ResponseUnit> assigned = deploymentUseCase.listUserUnits(currentUser.getId()).stream()
                .filter(u -> u.getStatus() == UnitStatus.DEPLOYED && incident.getId().equals(u.getAssignedIncidentId()))
                .toList();
        if (assigned.isEmpty()) {
            Span none = new Span("Belum ada unit ditugaskan ke insiden ini.");
            none.getStyle().set(STYLE_COLOR, COLOR_MUTED).set(STYLE_FONT_SIZE, "0.85rem");
            assignedList.add(none);
        } else {
            for (ResponseUnit u : assigned) {
                Button recallBtn = new Button("Tarik Unit", e -> recallManageUnit(
                        u, incident, assignedList, impactText, syncStandbyControls, timelinePanel
                ));
                recallBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
                HorizontalLayout row = new HorizontalLayout(
                        ViewStyles.unitTypePill(u.getUnitType()),
                        new Span(u.getUnitName() + " (" + presenter.unitHourlyEffectSummary(u) + ")"),
                        recallBtn
                );
                row.setAlignItems(Alignment.CENTER);
                assignedList.add(row);
            }
        }
        impactText.setText(presenter.hourlyNetImpactSummary(incident, assigned));
    }

    private void recallManageUnit(ResponseUnit unit,
                                  AbstractDisasterIncident incident,
                                  VerticalLayout assignedList,
                                  Span impactText,
                                  Runnable syncStandbyControls,
                                  IncidentHistoryDialog.TimelinePanel timelinePanel) {
        try {
            deploymentUseCase.recallUnit(currentUser.getId(), unit.getId());
            refreshData();
            syncStandbyControls.run();
            reloadAssignedUnits(incident, assignedList, impactText, syncStandbyControls, timelinePanel);
            timelinePanel.reload().run();
            ViewStyles.notifySuccess(unit.getUnitName() + " ditarik ke status Siaga.");
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    private void handleQuickDeploy(AbstractDisasterIncident incident,
                                   ComboBox<ResponseUnit> standbySelect,
                                   Runnable syncStandbyControls,
                                   Runnable reloadUnitsBox,
                                   IncidentHistoryDialog.TimelinePanel timelinePanel) {
        if (standbySelect.getValue() == null) {
            ViewStyles.notifyError("Pilih unit Siaga terlebih dahulu.");
            return;
        }
        try {
            deploymentUseCase.deployUnit(currentUser.getId(), standbySelect.getValue().getId(), incident.getId());
            refreshData();
            syncStandbyControls.run();
            reloadUnitsBox.run();
            timelinePanel.reload().run();
            ViewStyles.notifySuccess("Unit berhasil ditugaskan.");
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    private HorizontalLayout buildManageStatusRow(AbstractDisasterIncident incident,
                                                  Runnable syncStandbyControls,
                                                  Runnable reloadUnitsBox,
                                                  IncidentHistoryDialog.TimelinePanel timelinePanel) {
        ComboBox<IncidentStatus> statusBox = new ComboBox<>("Ubah Status Insiden");
        statusBox.setItems(IncidentStatus.ACTIVE, IncidentStatus.CONTAINED, IncidentStatus.RESOLVED);
        statusBox.setItemLabelGenerator(IncidentStatus::getLabel);
        statusBox.setValue(incident.getStatus() == IncidentStatus.REPORTED ? IncidentStatus.ACTIVE : incident.getStatus());
        Button statusSaveBtn = new Button("Simpan Status", e -> {
            try {
                crisisUseCase.updateStatus(currentUser.getId(), incident.getId(), statusBox.getValue());
                refreshData();
                syncStandbyControls.run();
                reloadUnitsBox.run();
                timelinePanel.reload().run();
                ViewStyles.notifySuccess("Status insiden diperbarui.");
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            }
        });
        HorizontalLayout statusRow = new HorizontalLayout(statusBox, statusSaveBtn);
        statusRow.setAlignItems(Alignment.END);
        statusRow.setWidthFull();
        statusRow.expand(statusBox);
        return statusRow;
    }

    private VerticalLayout buildManageSopSection(AbstractDisasterIncident incident) {
        H3 sopHeading = new H3("Panduan Tindakan Lapangan (SOP AI)");
        sopHeading.getStyle().set(STYLE_MARGIN, "0.4rem 0 0 0");
        VerticalLayout checklistBox = new VerticalLayout();
        checklistBox.setPadding(false);
        checklistBox.setSpacing(false);
        ProgressBar sopLoader = new ProgressBar();
        sopLoader.setIndeterminate(true);
        sopLoader.setVisible(false);

        Button generateSopBtn = new Button("Susun Langkah Penanganan (AI)", VaadinIcon.CLIPBOARD_TEXT.create());
        generateSopBtn.setDisableOnClick(true);
        generateSopBtn.addClickListener(e -> runAiTask(
                generateSopBtn,
                sopLoader,
                () -> crisisAiUseCase.generateActionChecklist(currentUser.getId(), incident.getId()),
                steps -> {
                    checklistBox.removeAll();
                    for (String step : steps) {
                        checklistBox.add(new Checkbox(step));
                    }
                    ViewStyles.notifyInfo("SOP tindakan berhasil disusun.");
                }
        ));

        VerticalLayout section = new VerticalLayout(sopHeading, generateSopBtn, sopLoader, checklistBox);
        section.setPadding(false);
        section.setSpacing(true);
        return section;
    }

    private Button buildManageDeleteButton(AbstractDisasterIncident incident, Dialog dialog) {
        Button deleteBtn = new Button(LABEL_DELETE_INCIDENT, VaadinIcon.TRASH.create(), e ->
                ViewStyles.confirmDelete(
                        LABEL_DELETE_INCIDENT,
                        CONFIRM_DELETE_PREFIX + incident.getTitle() + "'? Unit yang bertugas pada insiden ini akan otomatis ditarik ke Siaga.",
                        LABEL_DELETE,
                        () -> {
                            try {
                                crisisUseCase.deleteIncident(currentUser.getId(), incident.getId());
                                deleteCoverQuietly(incident.getCoverImagePath());
                                dialog.close();
                                refreshData();
                                ViewStyles.notifySuccess("Insiden dihapus.");
                            } catch (DomainException ex) {
                                ViewStyles.notifyError(ex.getMessage());
                            }
                        }
                )
        );
        deleteBtn.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
        return deleteBtn;
    }

    private void openSimulationAndExportDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Simulasi Waktu & Ekspor Laporan");
        dialog.setWidth("min(760px, 95vw)");

        Paragraph simExplain = new Paragraph(
                "Simulasi memajukan waktu bencana (air banjir naik, gempa susulan, atau titik api bertambah) sekaligus menerapkan efek pemulihan dari unit yang sedang bertugas."
        );
        simExplain.getStyle().set(STYLE_MARGIN, "0").set(STYLE_COLOR, COLOR_MUTED).set(STYLE_FONT_SIZE, "0.88rem");

        Button sim1Btn = new Button("Jalankan Simulasi +1 Jam", VaadinIcon.TIME_FORWARD.create(), e -> {
            dialog.close();
            runSimulation(1);
        });
        sim1Btn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button sim3Btn = new Button("Jalankan Simulasi +3 Jam", VaadinIcon.TIME_FORWARD.create(), e -> {
            dialog.close();
            runSimulation(3);
        });

        HorizontalLayout simButtons = new HorizontalLayout(sim1Btn, sim3Btn);
        simButtons.getStyle().set(STYLE_FLEX_WRAP, CSS_WRAP);

        List<AbstractDisasterIncident> allIncidents = crisisUseCase.listUserIncidents(
                currentUser.getId(), IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST
        );
        List<ResponseUnit> allUnits = deploymentUseCase.listUserUnits(currentUser.getId());
        String markdown = reportExporter.toSituationReportMarkdown(currentUser.getFullName(), allIncidents, allUnits);
        String csv = reportExporter.toCsv(allIncidents, allUnits);

        H3 exportHeading = new H3("Pratinjau Laporan Situasi (SitRep)");
        exportHeading.getStyle().set(STYLE_MARGIN, "0.5rem 0 0 0");
        Pre preview = new Pre(markdown);
        preview.addClassName("crisis-report-pre");

        Anchor csvLink = new Anchor(
                DownloadHandler.fromInputStream(event -> {
                    byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
                    return new DownloadResponse(new ByteArrayInputStream(bytes), "crisissim-incidents.csv", "text/csv", bytes.length);
                }),
                AttachmentType.DOWNLOAD,
                ""
        );
        Button csvBtn = new Button("Unduh CSV (.csv)", VaadinIcon.DOWNLOAD.create());
        csvLink.add(csvBtn);

        Anchor mdLink = new Anchor(
                DownloadHandler.fromInputStream(event -> {
                    byte[] bytes = markdown.getBytes(StandardCharsets.UTF_8);
                    return new DownloadResponse(new ByteArrayInputStream(bytes), "crisissim-sitrep.md", "text/markdown", bytes.length);
                }),
                AttachmentType.DOWNLOAD,
                ""
        );
        Button mdBtn = new Button("Unduh Laporan (.md)", VaadinIcon.FILE_TEXT_O.create());
        mdLink.add(mdBtn);

        VerticalLayout body = new VerticalLayout(simExplain, simButtons, exportHeading, preview);
        body.setPadding(false);
        body.setSpacing(true);
        dialog.add(body);
        dialog.getFooter().add(new Button(LABEL_CLOSE, e -> dialog.close()), mdLink, csvLink);
        dialog.open();
    }

    private void runSimulation(int hours) {
        try {
            SimulationTickReport report = crisisUseCase.advanceHours(currentUser.getId(), hours);
            refreshData();
            if (report.getIncidentsProcessed() == 0) {
                ViewStyles.notifyInfo("Tidak ada insiden aktif yang disimulasikan.");
                return;
            }
            openSimulationReportDialog(report);
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    private void openSimulationReportDialog(SimulationTickReport report) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Hasil Simulasi +" + report.getHoursSimulated() + " Jam");
        dialog.setWidth("min(680px, 95vw)");

        Div summaryBar = new Div();
        ViewStyles.renderMetricsBar(
                summaryBar,
                new ViewStyles.MetricItem("Insiden Aktif", String.valueOf(report.getIncidentsProcessed()),
                        report.getHoursSimulated() + " jam simulasi"),
                new ViewStyles.MetricItem("Rata-rata Bahaya",
                        String.format(Locale.US, "%.2f -> %.2f",
                                report.getAverageSeverityBefore(), report.getAverageSeverityAfter()),
                        "Sebelum vs Sesudah",
                        report.getAverageSeverityAfter() > report.getAverageSeverityBefore()),
                new ViewStyles.MetricItem("Total Korban",
                        report.getAffectedBefore() + " -> " + report.getAffectedAfter(),
                        "Dampak progresi & tim medis")
        );

        VerticalLayout lines = new VerticalLayout();
        lines.setPadding(false);
        lines.setSpacing(true);
        for (String line : report.getIncidentSummaries()) {
            Paragraph p = new Paragraph(line);
            p.getStyle().set(STYLE_MARGIN, "0").set(STYLE_FONT_SIZE, "0.88rem")
                    .set("padding", "0.5rem 0.7rem")
                    .set("background", "var(--crisis-surface-muted)")
                    .set("border", "1px solid var(--crisis-border)")
                    .set("border-radius", "6px")
                    .set("width", "100%");
            lines.add(p);
        }

        VerticalLayout body = new VerticalLayout(summaryBar, lines);
        body.setPadding(false);
        body.setSpacing(true);
        dialog.add(body);
        dialog.getFooter().add(new Button(LABEL_CLOSE, e -> dialog.close()));
        dialog.open();
    }

    private void openUnifiedAiDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Asisten AI CrisisSim");
        dialog.setWidth("min(920px, 95vw)");

        Tab tabIncidents = new Tab(LABEL_CREATE_INCIDENT);
        Tab tabScenario = new Tab("Skenario Lengkap");
        Tab tabAdvisor = new Tab("Saran Penugasan Unit");
        Tabs tabs = new Tabs(tabIncidents, tabScenario, tabAdvisor);
        tabs.setWidthFull();

        VerticalLayout panelIncidents = buildAiIncidentsTab(dialog);
        VerticalLayout panelScenario = buildAiFullScenarioTab(dialog);
        VerticalLayout panelAdvisor = buildAiAdvisorTab(dialog);

        panelScenario.setVisible(false);
        panelAdvisor.setVisible(false);

        tabs.addSelectedChangeListener(e -> {
            Tab selected = tabs.getSelectedTab();
            panelIncidents.setVisible(selected == tabIncidents);
            panelScenario.setVisible(selected == tabScenario);
            panelAdvisor.setVisible(selected == tabAdvisor);
        });

        VerticalLayout wrapper = new VerticalLayout(tabs, panelIncidents, panelScenario, panelAdvisor);
        wrapper.setPadding(false);
        wrapper.setSpacing(true);

        dialog.add(wrapper);
        dialog.getFooter().add(new Button(LABEL_CLOSE, e -> dialog.close()));
        dialog.open();
    }

    private VerticalLayout buildAiIncidentsTab(Dialog parentDialog) {
        Paragraph hint = new Paragraph("Ketik skenario yang diinginkan, tinjau hasilnya di tabel pratinjau, lalu simpan ke database.");
        hint.getStyle().set(STYLE_MARGIN, "0").set(STYLE_COLOR, COLOR_MUTED).set(STYLE_FONT_SIZE, FONT_SIZE_HINT);

        TextArea promptArea = new TextArea("Prompt Skenario Insiden");
        promptArea.setWidthFull();
        promptArea.setPlaceholder("Contoh: Buatkan 3 insiden banjir bandang dan gempa bumi di sekitar Danau Toba");

        HorizontalLayout chipRow = promptChipsRow(promptArea,
                "Buatkan 3 insiden banjir bandang dan gempa di Danau Toba",
                "Simulasikan 3 kebakaran hutan saat angin kencang di Sumatera"
        );

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        Grid<AiGeneratedIncident> previewGrid = buildIncidentPreviewGrid();
        previewGrid.setVisible(false);

        List<AiGeneratedIncident> candidates = new ArrayList<>();
        Button saveBtn = new Button("Simpan Pilihan ke Database", VaadinIcon.CHECK.create());
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.setVisible(false);

        Button generateBtn = new Button("Buat Pratinjau", VaadinIcon.CLIPBOARD_TEXT.create());
        generateBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        generateBtn.setDisableOnClick(true);
        generateBtn.addClickListener(e -> runAiTask(generateBtn, progressBar,
                () -> crisisAiUseCase.generatePreview(promptArea.getValue()), generated -> {
            candidates.clear();
            candidates.addAll(generated);
            previewGrid.setItems(candidates);
            previewGrid.asMultiSelect().select(candidates);
            previewGrid.setVisible(true);
            saveBtn.setVisible(!candidates.isEmpty());
            ViewStyles.notifyInfo("Pratinjau siap: " + candidates.size() + " kandidat insiden.");
        }));

        saveBtn.addClickListener(e -> {
            try {
                Set<AiGeneratedIncident> selected = previewGrid.getSelectedItems();
                List<AbstractDisasterIncident> saved = crisisAiUseCase.saveGeneratedIncidents(
                        currentUser.getId(), new ArrayList<>(selected));
                parentDialog.close();
                refreshData();
                ViewStyles.notifySuccess(saved.size() + " insiden berhasil disimpan.");
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            }
        });

        VerticalLayout panel = new VerticalLayout(hint, promptArea, chipRow, new HorizontalLayout(generateBtn, saveBtn), progressBar, previewGrid);
        panel.setPadding(false);
        panel.setSpacing(true);
        return panel;
    }

    private VerticalLayout buildAiFullScenarioTab(Dialog parentDialog) {
        Paragraph hint = new Paragraph("Buat paket simulasi lengkap (daftar insiden sekaligus armada unit penyelamat) dari satu prompt.");
        hint.getStyle().set(STYLE_MARGIN, "0").set(STYLE_COLOR, COLOR_MUTED).set(STYLE_FONT_SIZE, FONT_SIZE_HINT);

        TextArea promptArea = new TextArea("Prompt Skenario Lengkap");
        promptArea.setWidthFull();
        promptArea.setPlaceholder("Contoh: Simulasi gempa & banjir di Toba lengkap dengan tim SAR, medis, dan logistik");

        HorizontalLayout chipRow = promptChipsRow(promptArea,
                "Simulasi gempa & banjir Danau Toba beserta tim SAR, medis, dan logistik",
                "Skenario darurat kebakaran lahan & evakuasi warga dengan unit penyelamat"
        );

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        H3 scenarioTitle = new H3();
        scenarioTitle.getStyle().set(STYLE_MARGIN, "0");
        Paragraph briefingText = new Paragraph();
        briefingText.getStyle().set(STYLE_MARGIN, "0");

        Grid<AiGeneratedIncident> incidentPreviewGrid = buildIncidentPreviewGrid();
        Grid<AiGeneratedUnit> unitPreviewGrid = new Grid<>();
        GridStyles.apply(unitPreviewGrid);
        unitPreviewGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        unitPreviewGrid.addComponentColumn(u -> ViewStyles.unitTypePill(u.getUnitType())).setHeader("Tipe Unit").setAutoWidth(true);
        unitPreviewGrid.addColumn(AiGeneratedUnit::getUnitName).setHeader("Nama Unit").setFlexGrow(1);
        unitPreviewGrid.addColumn(AiGeneratedUnit::getCapacity).setHeader("Kapasitas").setAutoWidth(true);
        unitPreviewGrid.addColumn(AiGeneratedUnit::getRationale).setHeader("Alasan Taktis").setFlexGrow(2);

        VerticalLayout previewBox = new VerticalLayout(
                scenarioTitle, briefingText,
                new Span("Kandidat Insiden:"), incidentPreviewGrid,
                new Span("Kandidat Unit Respon:"), unitPreviewGrid
        );
        previewBox.setPadding(false);
        previewBox.setSpacing(true);
        previewBox.setVisible(false);

        Button saveBtn = new Button("Simpan Skenario Terpilih", VaadinIcon.CHECK.create());
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.setVisible(false);

        Button generateBtn = new Button("Bangun Skenario Lengkap", VaadinIcon.LIST_SELECT.create());
        generateBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        generateBtn.setDisableOnClick(true);
        generateBtn.addClickListener(e -> runAiTask(generateBtn, progressBar,
                () -> crisisAiUseCase.generateFullScenarioPreview(promptArea.getValue()), scenario -> {
            scenarioTitle.setText(scenario.getScenarioTitle());
            briefingText.setText(scenario.getBriefing());
            incidentPreviewGrid.setItems(scenario.getIncidents());
            incidentPreviewGrid.asMultiSelect().select(scenario.getIncidents());
            unitPreviewGrid.setItems(scenario.getUnits());
            unitPreviewGrid.asMultiSelect().select(scenario.getUnits());
            previewBox.setVisible(true);
            saveBtn.setVisible(!scenario.getIncidents().isEmpty() || !scenario.getUnits().isEmpty());
            ViewStyles.notifyInfo("Skenario lengkap siap ditinjau.");
        }));

        saveBtn.addClickListener(e -> {
            try {
                CrisisAiUseCase.SavedScenarioResult result = crisisAiUseCase.saveFullScenario(
                        currentUser.getId(),
                        new ArrayList<>(incidentPreviewGrid.getSelectedItems()),
                        new ArrayList<>(unitPreviewGrid.getSelectedItems())
                );
                parentDialog.close();
                refreshData();
                ViewStyles.notifySuccess(String.format(
                        "Tersimpan %d insiden dan %d unit respon.",
                        result.incidents().size(), result.units().size()
                ));
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            }
        });

        VerticalLayout panel = new VerticalLayout(hint, promptArea, chipRow, new HorizontalLayout(generateBtn, saveBtn), progressBar, previewBox);
        panel.setPadding(false);
        panel.setSpacing(true);
        return panel;
    }

    private VerticalLayout buildAiAdvisorTab(Dialog parentDialog) {
        Paragraph hint = new Paragraph("AI akan menganalisis insiden aktif dan unit yang sedang Siaga, lalu menyarankan penugasan terbaik.");
        hint.getStyle().set(STYLE_MARGIN, "0").set(STYLE_COLOR, COLOR_MUTED).set(STYLE_FONT_SIZE, FONT_SIZE_HINT);

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        Paragraph sitRep = new Paragraph();
        sitRep.getStyle().set(STYLE_FONT_WEIGHT, "500").set(STYLE_MARGIN, "0");

        Grid<AiTacticalPlan.Recommendation> recGrid = new Grid<>();
        GridStyles.apply(recGrid);
        recGrid.addColumn(AiTacticalPlan.Recommendation::unitName).setHeader("Unit Respon").setFlexGrow(1);
        recGrid.addColumn(AiTacticalPlan.Recommendation::incidentTitle).setHeader("Insiden Target").setFlexGrow(1);
        recGrid.addColumn(AiTacticalPlan.Recommendation::rationale).setHeader("Alasan Taktis").setFlexGrow(2);
        recGrid.setVisible(false);

        final AiTacticalPlan[] currentPlan = {null};
        Button applyBtn = new Button("Terapkan Penugasan", VaadinIcon.CHECK.create());
        applyBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        applyBtn.setVisible(false);

        Button analyzeBtn = new Button("Analisis Penugasan", VaadinIcon.COMPASS.create());
        analyzeBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        analyzeBtn.setDisableOnClick(true);
        analyzeBtn.addClickListener(e -> runAiTask(analyzeBtn, progressBar,
                () -> crisisAiUseCase.generateTacticalPlan(currentUser.getId()), plan -> {
            currentPlan[0] = plan;
            sitRep.setText(plan.getSituationSummary());
            recGrid.setItems(plan.getRecommendations());
            recGrid.setVisible(true);
            applyBtn.setVisible(!plan.getRecommendations().isEmpty());
        }));

        applyBtn.addClickListener(e -> {
            try {
                List<ResponseUnit> deployed = crisisAiUseCase.executeTacticalPlan(currentUser.getId(), currentPlan[0]);
                parentDialog.close();
                refreshData();
                ViewStyles.notifySuccess(deployed.size() + " unit berhasil ditugaskan.");
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            }
        });

        VerticalLayout panel = new VerticalLayout(hint, new HorizontalLayout(analyzeBtn, applyBtn), progressBar, sitRep, recGrid);
        panel.setPadding(false);
        panel.setSpacing(true);
        return panel;
    }

    private void openIncidentDialog(AbstractDisasterIncident existing) {
        boolean isEdit = existing != null;
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(isEdit ? "Edit Insiden" : "Tambah Insiden Baru");
        dialog.setWidth("min(600px, 95vw)");

        CommonIncidentInputs common = createCommonIncidentInputs(existing);
        HazardParamInputs params = createHazardParamInputs();
        populateExistingIncidentFields(existing, common, params);

        HorizontalLayout dynamicParams = new HorizontalLayout();
        dynamicParams.setWidthFull();

        Span formulaTitle = new Span("Pratinjau Perhitungan Indeks Bahaya");
        formulaTitle.addClassName("crisis-formula-title");
        Span formulaText = new Span();
        formulaText.addClassName(CLASS_FORMULA_TEXT);
        Div formulaScoreSlot = new Div();
        formulaScoreSlot.addClassName("crisis-formula-score-row");
        Div formulaBox = new Div(formulaTitle, formulaText, formulaScoreSlot);
        formulaBox.addClassName("crisis-formula-box");

        Runnable updateFormulaPreview = () -> refreshFormulaPreview(common.typeField().getValue(), params, formulaText, formulaScoreSlot);
        Runnable syncDynamicFields = () -> syncIncidentParamFields(common.typeField().getValue(), dynamicParams, params, updateFormulaPreview);

        syncDynamicFields.run();
        attachIncidentParamListeners(common.typeField(), params, syncDynamicFields, updateFormulaPreview);

        VerticalLayout aiAssistSection = buildIncidentAiAssistSection(isEdit, common, params, syncDynamicFields);
        final String[] uploadedCover = {null};
        Upload coverUpload = buildCoverUpload(uploadedCover);

        Button saveBtn = new Button("Simpan", e -> saveIncidentFromDialog(existing, common, params, uploadedCover[0], dialog));
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        dialog.add(new VerticalLayout(
                aiAssistSection, common.typeField(), common.titleField(), common.locationField(), common.descField(),
                common.affectedField(), dynamicParams, formulaBox, coverUpload
        ));
        dialog.getFooter().add(cancelBtn, saveBtn);
        dialog.open();
    }

    private CommonIncidentInputs createCommonIncidentInputs(AbstractDisasterIncident existing) {
        boolean isEdit = existing != null;
        ComboBox<IncidentType> typeField = new ComboBox<>("Jenis Bencana");
        typeField.setItems(IncidentType.values());
        typeField.setItemLabelGenerator(IncidentType::getLabel);
        typeField.setValue(isEdit ? existing.getIncidentType() : IncidentType.FLOOD);
        typeField.setReadOnly(isEdit);
        typeField.setWidthFull();

        TextField titleField = new TextField("Judul Insiden");
        titleField.setWidthFull();
        TextField locationField = new TextField("Lokasi");
        locationField.setWidthFull();
        TextArea descField = new TextArea("Deskripsi");
        descField.setWidthFull();
        IntegerField affectedField = new IntegerField("Jumlah Warga Terdampak");
        affectedField.setMin(0);
        affectedField.setValue(0);
        affectedField.setWidthFull();
        return new CommonIncidentInputs(typeField, titleField, locationField, descField, affectedField);
    }

    private HazardParamInputs createHazardParamInputs() {
        NumberField waterLevelField = new NumberField("Ketinggian Air (cm)");
        waterLevelField.setMin(0);
        waterLevelField.setValue(100.0);
        waterLevelField.setValueChangeMode(ValueChangeMode.EAGER);

        NumberField floodedAreaField = new NumberField("Luas Genangan (km2)");
        floodedAreaField.setMin(0);
        floodedAreaField.setValue(5.0);
        floodedAreaField.setValueChangeMode(ValueChangeMode.EAGER);

        NumberField magnitudeField = new NumberField("Magnitudo (SR 0-10)");
        magnitudeField.setMin(0);
        magnitudeField.setMax(10);
        magnitudeField.setValue(5.5);
        magnitudeField.setValueChangeMode(ValueChangeMode.EAGER);

        NumberField depthField = new NumberField("Kedalaman (km)");
        depthField.setMin(1);
        depthField.setValue(10.0);
        depthField.setValueChangeMode(ValueChangeMode.EAGER);

        NumberField windField = new NumberField("Kecepatan Angin (km/jam)");
        windField.setMin(0);
        windField.setValue(25.0);
        windField.setValueChangeMode(ValueChangeMode.EAGER);

        IntegerField hotspotField = new IntegerField("Jumlah Titik Api");
        hotspotField.setMin(0);
        hotspotField.setValue(5);
        hotspotField.setValueChangeMode(ValueChangeMode.EAGER);

        return new HazardParamInputs(waterLevelField, floodedAreaField, magnitudeField, depthField, windField, hotspotField);
    }

    private static void populateExistingIncidentFields(AbstractDisasterIncident existing,
                                                     CommonIncidentInputs common,
                                                     HazardParamInputs params) {
        if (existing == null) {
            return;
        }
        common.titleField().setValue(existing.getTitle());
        common.locationField().setValue(existing.getLocation());
        common.descField().setValue(existing.getDescription());
        common.affectedField().setValue(existing.getAffectedPeople());
        if (existing instanceof FloodIncident flood) {
            params.waterLevelField().setValue(flood.getWaterLevelCm());
            params.floodedAreaField().setValue(flood.getFloodedAreaSqKm());
        } else if (existing instanceof EarthquakeIncident quake) {
            params.magnitudeField().setValue(quake.getMagnitude());
            params.depthField().setValue(quake.getDepthKm());
        } else if (existing instanceof WildfireIncident fire) {
            params.windField().setValue(fire.getWindSpeedKmh());
            params.hotspotField().setValue(fire.getHotspotCount());
        }
    }

    private void refreshFormulaPreview(IncidentType selected, HazardParamInputs params,
                                       Span formulaText, Div formulaScoreSlot) {
        double rawScore = switch (selected) {
            case FLOOD -> (Math.max(0.0, safeDouble(params.waterLevelField().getValue())) / 300.0) * 6.0
                    + (Math.max(0.0, safeDouble(params.floodedAreaField().getValue())) / 50.0) * 4.0;
            case EARTHQUAKE -> (Math.min(10.0, Math.max(0.0, safeDouble(params.magnitudeField().getValue()))) * 1.15)
                    - (Math.max(1.0, safeDouble(params.depthField().getValue())) / 100.0);
            case WILDFIRE -> (Math.max(0, safeInt(params.hotspotField().getValue())) / 20.0) * 5.0
                    + (Math.max(0.0, safeDouble(params.windField().getValue())) / 80.0) * 5.0;
        };
        double clamped = Math.round(Math.min(10.0, Math.max(0.0, rawScore)) * 100.0) / 100.0;
        formulaText.setText(FORMULA_PREFIX + presenter.incidentFormulaSummary(selected));
        formulaScoreSlot.removeAll();
        Span scoreLabel = new Span("Estimasi skor awal:");
        scoreLabel.addClassName(CLASS_FORMULA_TEXT);
        formulaScoreSlot.add(
                scoreLabel,
                ViewStyles.badge(presenter.severityLabel(clamped), presenter.severityBadgeTheme(clamped))
        );
    }

    private static void syncIncidentParamFields(IncidentType selected,
                                                HorizontalLayout dynamicParams,
                                                HazardParamInputs params,
                                                Runnable updateFormulaPreview) {
        dynamicParams.removeAll();
        if (selected == IncidentType.FLOOD) {
            dynamicParams.add(params.waterLevelField(), params.floodedAreaField());
        } else if (selected == IncidentType.EARTHQUAKE) {
            dynamicParams.add(params.magnitudeField(), params.depthField());
        } else {
            dynamicParams.add(params.windField(), params.hotspotField());
        }
        updateFormulaPreview.run();
    }

    private static void attachIncidentParamListeners(ComboBox<IncidentType> typeField,
                                                     HazardParamInputs params,
                                                     Runnable syncDynamicFields,
                                                     Runnable updateFormulaPreview) {
        typeField.addValueChangeListener(e -> syncDynamicFields.run());
        params.waterLevelField().addValueChangeListener(e -> updateFormulaPreview.run());
        params.floodedAreaField().addValueChangeListener(e -> updateFormulaPreview.run());
        params.magnitudeField().addValueChangeListener(e -> updateFormulaPreview.run());
        params.depthField().addValueChangeListener(e -> updateFormulaPreview.run());
        params.windField().addValueChangeListener(e -> updateFormulaPreview.run());
        params.hotspotField().addValueChangeListener(e -> updateFormulaPreview.run());
    }

    private VerticalLayout buildIncidentAiAssistSection(boolean isEdit,
                                                        CommonIncidentInputs common,
                                                        HazardParamInputs params,
                                                        Runnable syncDynamicFields) {
        TextField aiQuickPrompt = new TextField("Isi otomatis dengan AI (opsional)");
        aiQuickPrompt.setPlaceholder("Misal: Banjir bandang di Balige setinggi 190 cm");
        aiQuickPrompt.setWidthFull();
        Button aiFillBtn = new Button("Isi Form", VaadinIcon.CLIPBOARD_TEXT.create());
        aiFillBtn.setDisableOnClick(true);
        ProgressBar aiFillProgress = new ProgressBar();
        aiFillProgress.setIndeterminate(true);
        aiFillProgress.setVisible(false);
        aiFillBtn.addClickListener(e -> runAiTask(aiFillBtn, aiFillProgress,
                () -> crisisAiUseCase.generatePreview(aiQuickPrompt.getValue()), candidates -> {
            AiGeneratedIncident first = candidates.getFirst();
            applyAiCandidateToForm(first, isEdit, common, params);
            syncDynamicFields.run();
            ViewStyles.notifyInfo("Form diisi otomatis oleh AI. Silakan tinjau lalu klik Simpan.");
        }));
        HorizontalLayout aiAssistRow = new HorizontalLayout(aiQuickPrompt, aiFillBtn);
        aiAssistRow.setWidthFull();
        aiAssistRow.setAlignItems(Alignment.END);
        aiAssistRow.expand(aiQuickPrompt);

        VerticalLayout section = new VerticalLayout(aiAssistRow, aiFillProgress);
        section.setPadding(false);
        section.setSpacing(false);
        section.setWidthFull();
        section.setVisible(!isEdit);
        return section;
    }

    private static void applyAiCandidateToForm(AiGeneratedIncident first, boolean isEdit,
                                               CommonIncidentInputs common, HazardParamInputs params) {
        if (!isEdit) {
            common.typeField().setValue(first.getIncidentType());
        }
        common.titleField().setValue(first.getTitle());
        common.locationField().setValue(first.getLocation());
        common.descField().setValue(first.getDescription());
        common.affectedField().setValue(first.getAffectedPeople());
        params.waterLevelField().setValue(first.getWaterLevelCm());
        params.floodedAreaField().setValue(first.getFloodedAreaSqKm());
        params.magnitudeField().setValue(first.getMagnitude());
        params.depthField().setValue(first.getDepthKm());
        params.windField().setValue(first.getWindSpeedKmh());
        params.hotspotField().setValue(first.getHotspotCount());
    }

    private Upload buildCoverUpload(String[] uploadedCover) {
        Upload coverUpload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            try {
                uploadedCover[0] = fileStorage.storeImage("incidents", metadata.contentType(), data);
                ViewStyles.notifySuccess("Foto insiden siap disimpan.");
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            }
        }));
        coverUpload.setAcceptedFileTypes("image/jpeg", "image/png", "image/webp");
        coverUpload.setMaxFiles(1);
        coverUpload.setMaxFileSize((int) FileStorage.MAX_FILE_SIZE_BYTES);
        coverUpload.setDropAllowed(false);
        return coverUpload;
    }

    private void saveIncidentFromDialog(AbstractDisasterIncident existing,
                                        CommonIncidentInputs common,
                                        HazardParamInputs params,
                                        String uploadedCoverPath,
                                        Dialog dialog) {
        try {
            int affected = common.affectedField().getValue() == null ? 0 : common.affectedField().getValue();
            IncidentDetails details = new IncidentDetails(
                    common.titleField().getValue(),
                    common.descField().getValue(),
                    common.locationField().getValue(),
                    affected,
                    uploadedCoverPath
            );
            IncidentType type = common.typeField().getValue();
            if (existing == null) {
                createIncidentFromForm(type, details, params);
                ViewStyles.notifySuccess("Insiden baru berhasil disimpan.");
            } else {
                updateIncidentFromForm(existing.getId(), type, details, params);
                cleanupReplacedCover(existing.getCoverImagePath(), uploadedCoverPath);
                ViewStyles.notifySuccess("Insiden berhasil diperbarui.");
            }
            dialog.close();
            refreshData();
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    private void createIncidentFromForm(IncidentType type, IncidentDetails details, HazardParamInputs params) {
        switch (type) {
            case FLOOD -> crisisUseCase.reportFlood(
                    currentUser.getId(), details,
                    safeDouble(params.waterLevelField().getValue()),
                    safeDouble(params.floodedAreaField().getValue()));
            case EARTHQUAKE -> crisisUseCase.reportEarthquake(
                    currentUser.getId(), details,
                    safeDouble(params.magnitudeField().getValue()),
                    safeDouble(params.depthField().getValue()));
            case WILDFIRE -> crisisUseCase.reportWildfire(
                    currentUser.getId(), details,
                    safeDouble(params.windField().getValue()),
                    safeInt(params.hotspotField().getValue()));
        }
    }

    private void updateIncidentFromForm(String incidentId, IncidentType type,
                                        IncidentDetails details, HazardParamInputs params) {
        switch (type) {
            case FLOOD -> crisisUseCase.updateFlood(
                    currentUser.getId(), incidentId, details,
                    safeDouble(params.waterLevelField().getValue()),
                    safeDouble(params.floodedAreaField().getValue()));
            case EARTHQUAKE -> crisisUseCase.updateEarthquake(
                    currentUser.getId(), incidentId, details,
                    safeDouble(params.magnitudeField().getValue()),
                    safeDouble(params.depthField().getValue()));
            case WILDFIRE -> crisisUseCase.updateWildfire(
                    currentUser.getId(), incidentId, details,
                    safeDouble(params.windField().getValue()),
                    safeInt(params.hotspotField().getValue()));
        }
    }

    private void cleanupReplacedCover(String oldCover, String uploadedCoverPath) {
        if (uploadedCoverPath != null && oldCover != null && !oldCover.equals(uploadedCoverPath)) {
            deleteCoverQuietly(oldCover);
        }
    }

    private Grid<AiGeneratedIncident> buildIncidentPreviewGrid() {
        Grid<AiGeneratedIncident> grid = new Grid<>();
        GridStyles.apply(grid);
        grid.setSelectionMode(Grid.SelectionMode.MULTI);
        grid.addComponentColumn(d -> ViewStyles.incidentTypePill(d.getIncidentType()))
                .setHeader("Tipe").setAutoWidth(true);
        grid.addColumn(AiGeneratedIncident::getTitle).setHeader("Judul").setFlexGrow(1);
        grid.addColumn(AiGeneratedIncident::getLocation).setHeader("Lokasi").setFlexGrow(1);
        grid.addColumn(AiGeneratedIncident::getAffectedPeople).setHeader("Korban").setAutoWidth(true);
        grid.addComponentColumn(d -> {
            double score = d.previewSeverityScore();
            return ViewStyles.severityCell(score, presenter.severityLabel(score), presenter.severityBadgeTheme(score));
        }).setHeader("Estimasi Bahaya").setAutoWidth(true);
        return grid;
    }

    private HorizontalLayout promptChipsRow(TextArea target, String... samples) {
        HorizontalLayout row = new HorizontalLayout();
        row.setSpacing(true);
        row.getStyle().set(STYLE_FLEX_WRAP, CSS_WRAP);
        for (String sample : samples) {
            Button chip = new Button(sample, e -> target.setValue(sample));
            chip.addClassName("crisis-prompt-chip");
            chip.addThemeVariants(ButtonVariant.LUMO_SMALL);
            row.add(chip);
        }
        return row;
    }

    private String resolveActorName(String actorUserId) {
        if (currentUser != null && currentUser.getId().equals(actorUserId)) {
            return currentUser.getFullName();
        }
        try {
            return userUseCase.getById(actorUserId).getFullName();
        } catch (DomainException ex) {
            return actorUserId;
        }
    }

    private static double safeDouble(Double val) {
        return val == null ? 0.0 : val;
    }

    private static int safeInt(Integer val) {
        return val == null ? 0 : val;
    }
}
