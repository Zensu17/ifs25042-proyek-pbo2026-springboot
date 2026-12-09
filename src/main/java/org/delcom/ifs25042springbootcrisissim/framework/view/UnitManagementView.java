package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25042springbootcrisissim.adapter.presenter.CrisisPresenter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiGeneratedUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AiTacticalPlan;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentTypeFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Route(value = "units", layout = MainLayout.class)
@PageTitle("Unit Respon | CrisisSim")
public class UnitManagementView extends VerticalLayout implements BeforeEnterObserver {

    private static final String STYLE_FLEX_WRAP = "flex-wrap";
    private static final String CLASS_LEGEND_ITEM = "crisis-legend-item";
    private static final String FILTER_ALL = "Semua";
    private static final String LABEL_UNIT_NAME = "Nama Unit";
    private static final String ATTR_TITLE = "title";

    private final UserUseCase userUseCase;
    private final DeploymentUseCase deploymentUseCase;
    private final CrisisUseCase crisisUseCase;
    private final CrisisAiUseCase crisisAiUseCase;
    private final CrisisPresenter presenter;

    private User currentUser;
    private final Map<String, String> incidentTitleById = new HashMap<>();

    private final Div metricsBar = new Div();
    private final Map<String, Button> typeChipButtons = new LinkedHashMap<>();
    private final TextField searchField = new TextField("Cari Unit");
    private final ComboBox<String> statusFilter = new ComboBox<>("Status");
    private final ComboBox<String> typeFilter = new ComboBox<>("Jenis Unit");
    private final Grid<ResponseUnit> unitGrid = new Grid<>();
    private final Span selectionStatusLabel = new Span("0 unit dipilih");
    private final Button autoDeployBtn = new Button("Tugaskan Otomatis", VaadinIcon.BOLT.create());
    private final Button recallAllBtn = new Button("Tarik Semua", VaadinIcon.ARROW_BACKWARD.create());
    private final Button bulkDeleteBtn = new Button("Hapus Terpilih", VaadinIcon.TRASH.create());
    private final Button clearAllBtn = new Button("Hapus Semua", VaadinIcon.TRASH.create());
    private final Div bulkBar = new Div();
    private final Div emptyStateContainer = new Div();

    public UnitManagementView(UserUseCase userUseCase,
                              DeploymentUseCase deploymentUseCase,
                              CrisisUseCase crisisUseCase,
                              CrisisAiUseCase crisisAiUseCase,
                              CrisisPresenter presenter) {
        this.userUseCase = userUseCase;
        this.deploymentUseCase = deploymentUseCase;
        this.crisisUseCase = crisisUseCase;
        this.crisisAiUseCase = crisisAiUseCase;
        this.presenter = presenter;

        setPadding(false);
        setSpacing(false);
        setWidthFull();

        Main container = new Main();
        container.addClassName("crisis-page-container");

        Button createBtn = new Button("Tambah Unit", VaadinIcon.PLUS.create(), e -> openUnitDialog(null));
        createBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button aiUnitsBtn = new Button("Buat Unit AI", VaadinIcon.CLIPBOARD_TEXT.create(), e -> openAiUnitGeneratorDialog());

        Button advisorBtn = new Button("Saran Penugasan AI", VaadinIcon.COMPASS.create(), e -> openTacticalAdvisorDialog());

        HorizontalLayout pageHeader = ViewStyles.pageHeader(
                "Unit Respon",
                "Buat dan kelola armada Tim Medis, Tim SAR, dan Konvoi Logistik untuk dikirim ke insiden.",
                createBtn, aiUnitsBtn, advisorBtn
        );

        configureFilters();
        Div quickTypeChips = buildTypeQuickChips();
        HorizontalLayout filterBar = new HorizontalLayout(searchField, statusFilter, typeFilter);
        filterBar.addClassName("crisis-filter-bar");
        filterBar.setAlignItems(Alignment.END);
        filterBar.expand(searchField);
        filterBar.getStyle().set(STYLE_FLEX_WRAP, "wrap");

        configureGrid();
        configureBulkBar();
        emptyStateContainer.setWidthFull();

        Div legendStandby = new Div(
                ViewStyles.badge(UnitStatus.STANDBY.getLabel(), presenter.unitStatusBadgeTheme(UnitStatus.STANDBY)),
                new Span("Tersedia untuk dikirim")
        );
        legendStandby.addClassName(CLASS_LEGEND_ITEM);
        Div legendDeployed = new Div(
                ViewStyles.badge(UnitStatus.DEPLOYED.getLabel(), presenter.unitStatusBadgeTheme(UnitStatus.DEPLOYED)),
                new Span("Sedang menangani insiden")
        );
        legendDeployed.addClassName(CLASS_LEGEND_ITEM);
        Div legendMaint = new Div(
                ViewStyles.badge(UnitStatus.MAINTENANCE.getLabel(), presenter.unitStatusBadgeTheme(UnitStatus.MAINTENANCE)),
                new Span("Tidak tersedia sementara")
        );
        legendMaint.addClassName(CLASS_LEGEND_ITEM);

        Div statusLegend = new Div(legendStandby, legendDeployed, legendMaint);
        statusLegend.addClassName("crisis-status-legend");

        PageCard card = new PageCard(
                "Daftar Armada Unit",
                "Pilih chip jenis atau klik Tugaskan Otomatis untuk langsung mengirim unit Siaga ke insiden prioritas.",
                statusLegend, quickTypeChips, filterBar, bulkBar, unitGrid, emptyStateContainer
        );

        container.add(pageHeader, metricsBar, card);
        add(container);
    }

    private <T> void runAiTask(Button triggerBtn, ProgressBar progressBar, Supplier<T> operation, Consumer<T> onSuccess) {
        UI ui = getUI().orElse(null);
        if (ui == null) {
            return;
        }
        if (triggerBtn != null) {
            triggerBtn.setEnabled(false);
        }
        progressBar.setVisible(true);
        UiBackgroundTask.submit(ui, operation, onSuccess, failure -> {
            if (failure instanceof DomainException domainException) {
                ViewStyles.notifyError(domainException.getMessage());
            } else {
                ViewStyles.notifyError("Terjadi kesalahan saat memproses AI. Silakan coba lagi.");
            }
        }, () -> {
            progressBar.setVisible(false);
            if (triggerBtn != null) {
                triggerBtn.setEnabled(true);
            }
        });
    }

    private void configureFilters() {
        searchField.setPlaceholder("Ketik nama unit...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setMinWidth("240px");
        searchField.setValueChangeMode(ValueChangeMode.EAGER);
        searchField.addValueChangeListener(e -> refreshData());

        statusFilter.setItems(FILTER_ALL, UnitStatus.STANDBY.getLabel(), UnitStatus.DEPLOYED.getLabel(), UnitStatus.MAINTENANCE.getLabel());
        statusFilter.setValue(FILTER_ALL);
        statusFilter.setWidth("170px");
        statusFilter.addValueChangeListener(e -> refreshData());

        typeFilter.setItems(FILTER_ALL, UnitType.MEDICAL.getLabel(), UnitType.SAR.getLabel(), UnitType.LOGISTICS.getLabel());
        typeFilter.setValue(FILTER_ALL);
        typeFilter.setWidth("170px");
        typeFilter.addValueChangeListener(e -> {
            syncTypeChips();
            refreshData();
        });
    }

    private Div buildTypeQuickChips() {
        Div chips = new Div();
        chips.addClassName("crisis-quick-chips");
        for (String label : List.of(
                FILTER_ALL,
                UnitType.MEDICAL.getLabel(),
                UnitType.SAR.getLabel(),
                UnitType.LOGISTICS.getLabel()
        )) {
            Button btn = new Button(label, e -> {
                typeFilter.setValue(label);
                syncTypeChips();
            });
            btn.addThemeVariants(ButtonVariant.LUMO_SMALL);
            btn.addClassName("crisis-chip");
            typeChipButtons.put(label, btn);
            chips.add(btn);
        }
        syncTypeChips();
        return chips;
    }

    private void syncTypeChips() {
        String active = typeFilter.getValue() == null ? FILTER_ALL : typeFilter.getValue();
        typeChipButtons.forEach((label, btn) -> {
            btn.removeClassName("is-active");
            if (label.equals(active)) {
                btn.addClassName("is-active");
            }
        });
    }

    private void configureBulkBar() {
        selectionStatusLabel.getStyle().set("font-size", "0.84rem").set("color", "var(--crisis-muted)");

        autoDeployBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
        autoDeployBtn.addClickListener(e -> autoDeployStandbyUnits());

        recallAllBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST, ButtonVariant.LUMO_SMALL);
        recallAllBtn.addClickListener(e -> {
            try {
                int recalled = deploymentUseCase.recallAllUserUnits(currentUser.getId());
                refreshData();
                ViewStyles.notifySuccess(recalled + " unit berhasil ditarik ke status Siaga.");
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            }
        });

        bulkDeleteBtn.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
        bulkDeleteBtn.setEnabled(false);
        bulkDeleteBtn.addClickListener(e -> {
            List<ResponseUnit> selected = new ArrayList<>(unitGrid.getSelectedItems());
            if (selected.isEmpty()) {
                return;
            }
            ViewStyles.confirmDelete(
                    "Hapus Unit Terpilih",
                    "Hapus permanen " + selected.size() + " unit respon terpilih? Unit yang masih bertugas akan otomatis ditarik terlebih dahulu.",
                    "Hapus " + selected.size() + " Unit",
                    () -> {
                        try {
                            List<String> ids = selected.stream().map(ResponseUnit::getId).toList();
                            int count = deploymentUseCase.deleteUnits(currentUser.getId(), ids, true);
                            refreshData();
                            ViewStyles.notifySuccess(count + " unit respon berhasil dihapus.");
                        } catch (DomainException ex) {
                            ViewStyles.notifyError(ex.getMessage());
                        }
                    }
            );
        });

        clearAllBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
        clearAllBtn.addClickListener(e -> ViewStyles.confirmDelete(
                "Hapus Semua Unit",
                "Yakin ingin menghapus SEMUA unit respon milik Anda? Unit yang sedang bertugas akan ditarik lalu dihapus permanen.",
                "Hapus Semua Unit",
                () -> {
                    try {
                        int count = deploymentUseCase.deleteAllUserUnits(currentUser.getId());
                        refreshData();
                        ViewStyles.notifySuccess(count + " unit respon berhasil dihapus.");
                    } catch (DomainException ex) {
                        ViewStyles.notifyError(ex.getMessage());
                    }
                }
        ));

        HorizontalLayout rightButtons = new HorizontalLayout(autoDeployBtn, recallAllBtn, bulkDeleteBtn, clearAllBtn);
        rightButtons.setSpacing(true);
        rightButtons.getStyle().set(STYLE_FLEX_WRAP, "wrap");
        bulkBar.addClassName("crisis-bulk-bar");
        bulkBar.add(selectionStatusLabel, rightButtons);
    }

    private void configureGrid() {
        GridStyles.apply(unitGrid);
        unitGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        unitGrid.addSelectionListener(e -> updateSelectionBar());
        unitGrid.addColumn(ResponseUnit::getUnitName).setHeader(LABEL_UNIT_NAME).setFlexGrow(1);
        unitGrid.addComponentColumn(u -> ViewStyles.unitTypePill(u.getUnitType()))
                .setHeader("Jenis").setAutoWidth(true);
        unitGrid.addColumn(ResponseUnit::getCapacity).setHeader("Kapasitas").setAutoWidth(true);
        unitGrid.addColumn(presenter::unitHourlyEffectSummary).setHeader("Efek per Jam").setFlexGrow(1);
        unitGrid.addComponentColumn(u -> ViewStyles.badge(
                u.getStatus().getLabel(),
                presenter.unitStatusBadgeTheme(u.getStatus())
        )).setHeader("Status").setAutoWidth(true);
        unitGrid.addColumn(this::formatAssignedIncident)
                .setHeader("Lokasi Tugas").setFlexGrow(1);

        unitGrid.addComponentColumn(this::buildUnitActions).setHeader("Aksi").setAutoWidth(true);
    }

    private String formatAssignedIncident(ResponseUnit unit) {
        if (unit.getAssignedIncidentId() == null) {
            return "-";
        }
        return incidentTitleById.getOrDefault(unit.getAssignedIncidentId(), unit.getAssignedIncidentId());
    }

    private HorizontalLayout buildUnitActions(ResponseUnit unit) {
        HorizontalLayout actions = new HorizontalLayout();
        actions.addClassName("crisis-row-actions");
        actions.setSpacing(false);
        addStatusActions(actions, unit);

        Button editBtn = new Button("Edit", e -> openUnitDialog(unit));
        editBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);

        actions.add(editBtn, buildDeleteUnitButton(unit));
        return actions;
    }

    private void addStatusActions(HorizontalLayout actions, ResponseUnit unit) {
        if (unit.getStatus() == UnitStatus.STANDBY) {
            Button deployBtn = new Button("Tugaskan", e -> openDeployDialog(unit));
            deployBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            deployBtn.getElement().setAttribute(ATTR_TITLE, "Kirim unit Siaga ini ke insiden aktif");
            Button maintBtn = new Button("Perawatan", e ->
                    runUnitMutation(() -> deploymentUseCase.setMaintenance(currentUser.getId(), unit.getId())));
            maintBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            maintBtn.getElement().setAttribute(ATTR_TITLE, "Ubah ke Perawatan (sementara tidak tersedia)");
            actions.add(deployBtn, maintBtn);
            return;
        }
        if (unit.getStatus() == UnitStatus.DEPLOYED) {
            Button recallBtn = new Button("Tarik", e ->
                    runUnitMutation(() -> deploymentUseCase.recallUnit(currentUser.getId(), unit.getId())));
            recallBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST, ButtonVariant.LUMO_SMALL);
            recallBtn.getElement().setAttribute(ATTR_TITLE, "Kembalikan unit ke status Siaga");
            actions.add(recallBtn);
            return;
        }
        Button standbyBtn = new Button("Siagakan", e ->
                runUnitMutation(() -> deploymentUseCase.markStandby(currentUser.getId(), unit.getId())));
        standbyBtn.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_SMALL);
        standbyBtn.getElement().setAttribute(ATTR_TITLE, "Selesai perawatan, aktifkan status Siaga");
        actions.add(standbyBtn);
    }

    private Button buildDeleteUnitButton(ResponseUnit unit) {
        Button delBtn = new Button("Hapus", VaadinIcon.TRASH.create(), e -> confirmDeleteUnit(unit));
        delBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
        return delBtn;
    }

    private void confirmDeleteUnit(ResponseUnit unit) {
        boolean deployed = unit.getStatus() == UnitStatus.DEPLOYED;
        String msg = deployed
                ? "Unit '" + unit.getUnitName() + "' sedang bertugas di lapangan. Tarik dari tugas lalu hapus permanen?"
                : "Hapus permanen unit '" + unit.getUnitName() + "'?";
        ViewStyles.confirmDelete(
                "Hapus Unit Respon",
                msg,
                deployed ? "Tarik & Hapus" : "Hapus",
                () -> runUnitMutation(() -> {
                    if (deployed) {
                        deploymentUseCase.forceDeleteUnit(currentUser.getId(), unit.getId());
                    } else {
                        deploymentUseCase.deleteUnit(currentUser.getId(), unit.getId());
                    }
                    ViewStyles.notifySuccess("Unit '" + unit.getUnitName() + "' dihapus.");
                })
        );
    }

    private void runUnitMutation(Runnable mutation) {
        try {
            mutation.run();
            refreshData();
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    private void openUnitDialog(ResponseUnit existing) {
        boolean isEdit = existing != null;
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(isEdit ? "Edit Unit Respon" : "Tambah Unit Respon");
        dialog.setWidth("min(540px, 95vw)");

        ComboBox<UnitType> typeBox = new ComboBox<>("Jenis Unit");
        typeBox.setItems(UnitType.values());
        typeBox.setItemLabelGenerator(UnitType::getLabel);
        typeBox.setValue(isEdit ? existing.getUnitType() : UnitType.SAR);
        typeBox.setReadOnly(isEdit);
        typeBox.setWidthFull();

        TextField nameField = new TextField(LABEL_UNIT_NAME);
        nameField.setWidthFull();
        IntegerField capacityField = new IntegerField("Kapasitas Personel/Bantuan");
        capacityField.setMin(1);
        capacityField.setValue(10);
        capacityField.setWidthFull();

        if (isEdit) {
            nameField.setValue(existing.getUnitName());
            capacityField.setValue(existing.getCapacity());
        }

        TextField aiQuickPrompt = new TextField("Isi otomatis dengan AI (opsional)");
        aiQuickPrompt.setPlaceholder("Misal: Tim medis lapangan kapasitas 20 personel");
        aiQuickPrompt.setWidthFull();
        Button aiFillBtn = new Button("Isi Form", VaadinIcon.CLIPBOARD_TEXT.create());
        ProgressBar aiFillProgress = new ProgressBar();
        aiFillProgress.setIndeterminate(true);
        aiFillProgress.setVisible(false);
        aiFillBtn.addClickListener(e -> runAiTask(
                aiFillBtn,
                aiFillProgress,
                () -> crisisAiUseCase.generateUnitPreview(aiQuickPrompt.getValue()),
                candidates -> {
                    AiGeneratedUnit first = candidates.getFirst();
                    if (!isEdit) {
                        typeBox.setValue(first.getUnitType());
                    }
                    nameField.setValue(first.getUnitName());
                    capacityField.setValue(first.getCapacity());
                    ViewStyles.notifyInfo("Form unit diisi otomatis oleh AI. Tinjau lalu klik Simpan.");
                }
        ));
        HorizontalLayout aiAssistRow = new HorizontalLayout(aiQuickPrompt, aiFillBtn);
        aiAssistRow.setWidthFull();
        aiAssistRow.setAlignItems(Alignment.END);
        aiAssistRow.expand(aiQuickPrompt);
        aiAssistRow.setVisible(!isEdit);

        Button saveBtn = new Button("Simpan", e -> {
            try {
                int cap = capacityField.getValue() == null ? 0 : capacityField.getValue();
                if (isEdit) {
                    deploymentUseCase.updateUnit(currentUser.getId(), existing.getId(), nameField.getValue(), cap);
                    ViewStyles.notifySuccess("Unit diperbarui.");
                } else {
                    deploymentUseCase.createUnit(currentUser.getId(), typeBox.getValue(), nameField.getValue(), cap);
                    ViewStyles.notifySuccess("Unit ditambahkan.");
                }
                dialog.close();
                refreshData();
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            }
        });
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(new VerticalLayout(aiAssistRow, aiFillProgress, typeBox, nameField, capacityField));
        dialog.getFooter().add(new Button("Batal", e -> dialog.close()), saveBtn);
        dialog.open();
    }

    private void openAiUnitGeneratorDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Buat Unit Respon dengan AI");
        dialog.setWidth("min(840px, 95vw)");

        TextArea promptArea = new TextArea("Jelaskan kebutuhan unit respon");
        promptArea.setWidthFull();
        promptArea.setPlaceholder("Contoh: Buatkan 3 unit SAR, medis, dan logistik untuk operasi banjir & gempa");

        HorizontalLayout chipRow = new HorizontalLayout();
        chipRow.setSpacing(true);
        chipRow.getStyle().set(STYLE_FLEX_WRAP, "wrap");
        for (String sample : List.of(
                "Siapkan armada lengkap tim medis, SAR, dan konvoi logistik",
                "Buatkan 3 unit SAR evakuasi air dan medis darurat kapasitas besar"
        )) {
            Button chip = new Button(sample, e -> promptArea.setValue(sample));
            chip.addClassName("crisis-prompt-chip");
            chip.addThemeVariants(ButtonVariant.LUMO_SMALL);
            chipRow.add(chip);
        }

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        Grid<AiGeneratedUnit> previewGrid = new Grid<>();
        GridStyles.apply(previewGrid);
        previewGrid.setSelectionMode(Grid.SelectionMode.MULTI);
        previewGrid.addComponentColumn(u -> ViewStyles.unitTypePill(u.getUnitType())).setHeader("Jenis").setAutoWidth(true);
        previewGrid.addColumn(AiGeneratedUnit::getUnitName).setHeader(LABEL_UNIT_NAME).setFlexGrow(1);
        previewGrid.addColumn(AiGeneratedUnit::getCapacity).setHeader("Kapasitas").setAutoWidth(true);
        previewGrid.addColumn(AiGeneratedUnit::getRationale).setHeader("Alasan Taktis").setFlexGrow(2);
        previewGrid.setVisible(false);

        List<AiGeneratedUnit> candidates = new ArrayList<>();
        Button saveBtn = new Button("Simpan Unit Terpilih", VaadinIcon.CHECK.create());
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.setVisible(false);

        Button generateBtn = new Button("Buat Pratinjau Unit", VaadinIcon.CLIPBOARD_TEXT.create());
        generateBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        generateBtn.addClickListener(e -> runAiTask(
                generateBtn,
                progressBar,
                () -> crisisAiUseCase.generateUnitPreview(promptArea.getValue()),
                generated -> {
                    candidates.clear();
                    candidates.addAll(generated);
                    previewGrid.setItems(candidates);
                    previewGrid.asMultiSelect().select(candidates);
                    previewGrid.setVisible(true);
                    saveBtn.setVisible(!candidates.isEmpty());
                    ViewStyles.notifyInfo("Pratinjau siap: " + candidates.size() + " kandidat unit.");
                }
        ));

        saveBtn.addClickListener(e -> {
            try {
                Set<AiGeneratedUnit> selected = previewGrid.getSelectedItems();
                List<ResponseUnit> saved = crisisAiUseCase.saveGeneratedUnits(
                        currentUser.getId(), new ArrayList<>(selected));
                dialog.close();
                refreshData();
                ViewStyles.notifySuccess(saved.size() + " unit respon AI berhasil disimpan.");
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            }
        });

        VerticalLayout body = new VerticalLayout(promptArea, chipRow, new HorizontalLayout(generateBtn, saveBtn), progressBar, previewGrid);
        body.setPadding(false);
        body.setSpacing(true);
        dialog.add(body);
        dialog.getFooter().add(new Button("Tutup", e -> dialog.close()));
        dialog.open();
    }

    private void openTacticalAdvisorDialog() {
        UI ui = getUI().orElse(null);
        if (ui == null) {
            return;
        }
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Saran Penugasan Unit (AI)");
        dialog.setWidth("min(820px, 95vw)");

        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(true);

        Paragraph sitRep = new Paragraph("Menganalisis insiden aktif dan armada unit Siaga...");
        sitRep.getStyle().set("font-weight", "500").set("margin", "0");

        Grid<AiTacticalPlan.Recommendation> recGrid = new Grid<>();
        GridStyles.apply(recGrid);
        recGrid.addColumn(AiTacticalPlan.Recommendation::unitName).setHeader("Unit Respon").setFlexGrow(1);
        recGrid.addColumn(AiTacticalPlan.Recommendation::incidentTitle).setHeader("Insiden Target").setFlexGrow(1);
        recGrid.addColumn(AiTacticalPlan.Recommendation::rationale).setHeader("Alasan Taktis").setFlexGrow(2);
        recGrid.setVisible(false);

        final AiTacticalPlan[] loadedPlan = {null};
        Button applyBtn = new Button("Terapkan Penugasan", VaadinIcon.CHECK.create(), e -> {
            if (loadedPlan[0] == null) {
                return;
            }
            try {
                List<ResponseUnit> deployed = crisisAiUseCase.executeTacticalPlan(currentUser.getId(), loadedPlan[0]);
                dialog.close();
                refreshData();
                ViewStyles.notifySuccess(deployed.size() + " unit berhasil ditugaskan.");
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            }
        });
        applyBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        applyBtn.setEnabled(false);

        VerticalLayout content = new VerticalLayout(progressBar, sitRep, recGrid);
        content.setPadding(false);
        content.setSpacing(true);
        dialog.add(content);
        dialog.getFooter().add(new Button("Tutup", e -> dialog.close()), applyBtn);
        dialog.open();

        UiBackgroundTask.submit(
                ui,
                () -> crisisAiUseCase.generateTacticalPlan(currentUser.getId()),
                plan -> {
                    loadedPlan[0] = plan;
                    sitRep.setText(plan.getSituationSummary());
                    recGrid.setItems(plan.getRecommendations());
                    recGrid.setVisible(true);
                    applyBtn.setEnabled(!plan.getRecommendations().isEmpty());
                },
                failure -> {
                    String msg = failure instanceof DomainException domainException
                            ? domainException.getMessage()
                            : "Gagal membuat saran penugasan AI. Silakan coba lagi.";
                    sitRep.setText(msg);
                    ViewStyles.notifyError(msg);
                },
                () -> progressBar.setVisible(false)
        );
    }

    private void openDeployDialog(ResponseUnit unit) {
        List<AbstractDisasterIncident> openIncidents = crisisUseCase.listUserIncidents(
                currentUser.getId(), IncidentStatusFilter.ACTIVE, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST
        );
        if (openIncidents.isEmpty()) {
            ViewStyles.notifyError("Tidak ada insiden aktif yang membutuhkan penugasan unit.");
            return;
        }
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Tugaskan " + unit.getUnitName());

        ComboBox<AbstractDisasterIncident> incidentBox = new ComboBox<>("Pilih Insiden Tujuan");
        incidentBox.setItems(openIncidents);
        incidentBox.setItemLabelGenerator(i -> i.getTitle() + " (" + i.getLocation() + ")");
        incidentBox.setValue(openIncidents.getFirst());
        incidentBox.setWidthFull();

        Button deployBtn = new Button("Berangkatkan Unit", e -> {
            try {
                deploymentUseCase.deployUnit(currentUser.getId(), unit.getId(), incidentBox.getValue().getId());
                dialog.close();
                refreshData();
                ViewStyles.notifySuccess("Unit berhasil ditugaskan.");
            } catch (DomainException ex) {
                ViewStyles.notifyError(ex.getMessage());
            }
        });
        deployBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(incidentBox);
        dialog.getFooter().add(new Button("Batal", e -> dialog.close()), deployBtn);
        dialog.open();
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
        List<AbstractDisasterIncident> incidents = crisisUseCase.listUserIncidents(
                currentUser.getId(), IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST
        );
        incidentTitleById.clear();
        incidents.forEach(inc -> incidentTitleById.putIfAbsent(inc.getId(), inc.getTitle()));

        List<ResponseUnit> allUnits = deploymentUseCase.listUserUnits(currentUser.getId());
        String query = searchField.getValue() == null ? "" : searchField.getValue().trim().toLowerCase(Locale.ROOT);
        String selectedStatus = statusFilter.getValue();
        String selectedType = typeFilter.getValue();

        List<ResponseUnit> visible = allUnits.stream()
                .filter(u -> query.isEmpty() || u.getUnitName().toLowerCase(Locale.ROOT).contains(query))
                .filter(u -> FILTER_ALL.equals(selectedStatus) || u.getStatus().getLabel().equals(selectedStatus))
                .filter(u -> FILTER_ALL.equals(selectedType) || u.getUnitType().getLabel().equals(selectedType))
                .toList();

        unitGrid.setItems(visible);
        boolean showEmpty = visible.isEmpty();
        unitGrid.setVisible(!showEmpty);
        bulkBar.setVisible(!allUnits.isEmpty());
        clearAllBtn.setVisible(!allUnits.isEmpty());
        long deployedCount = allUnits.stream().filter(u -> u.getStatus() == UnitStatus.DEPLOYED).count();
        long standbyCount = allUnits.stream().filter(u -> u.getStatus() == UnitStatus.STANDBY).count();
        Set<String> coveredIncidentIds = allUnits.stream()
                .filter(u -> u.getStatus() == UnitStatus.DEPLOYED && u.getAssignedIncidentId() != null)
                .map(ResponseUnit::getAssignedIncidentId)
                .collect(Collectors.toSet());
        boolean hasUncoveredOpenIncident = incidents.stream()
                .anyMatch(i -> i.isOpen() && !coveredIncidentIds.contains(i.getId()));
        autoDeployBtn.setEnabled(standbyCount > 0 && hasUncoveredOpenIncident);
        recallAllBtn.setEnabled(deployedCount > 0);
        updateSelectionBar();
        emptyStateContainer.setVisible(showEmpty);
        emptyStateContainer.removeAll();
        if (showEmpty) {
            if (allUnits.isEmpty()) {
                Button addUnitEmptyBtn = new Button("Tambah Unit", VaadinIcon.PLUS.create(), e -> openUnitDialog(null));
                addUnitEmptyBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
                Button sampleFleetBtn = new Button("Buat 3 Unit Contoh", VaadinIcon.DATABASE.create(), e -> seedSampleFleet());
                emptyStateContainer.add(ViewStyles.emptyState(
                        "Belum ada unit respon terdaftar",
                        "Tambahkan unit manual, buat 3 unit contoh langsung, atau gunakan 'Buat Unit AI' di atas.",
                        addUnitEmptyBtn, sampleFleetBtn
                ));
            } else {
                Button resetFilters = new Button("Tampilkan Semua", e -> {
                    searchField.clear();
                    statusFilter.setValue(FILTER_ALL);
                    typeFilter.setValue(FILTER_ALL);
                });
                emptyStateContainer.add(ViewStyles.emptyState(
                        "Tidak ada unit yang cocok",
                        "Sesuaikan kata kunci pencarian atau filter status dan jenis unit.",
                        resetFilters
                ));
            }
        }

        renderMetrics(presenter.summarizeUnits(allUnits));
    }

    private void seedSampleFleet() {
        try {
            deploymentUseCase.createUnit(currentUser.getId(), UnitType.SAR, "Tim SAR Danau Toba", 14);
            deploymentUseCase.createUnit(currentUser.getId(), UnitType.MEDICAL, "Tim Medis RSU Tarutung", 16);
            deploymentUseCase.createUnit(currentUser.getId(), UnitType.LOGISTICS, "Konvoi Logistik Sumatera", 22);
            refreshData();
            ViewStyles.notifySuccess("3 unit respon contoh berhasil ditambahkan dan siap bertugas.");
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    private void autoDeployStandbyUnits() {
        try {
            List<AbstractDisasterIncident> incidents = crisisUseCase.listUserIncidents(
                    currentUser.getId(), IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST
            );
            List<ResponseUnit> units = deploymentUseCase.listUserUnits(currentUser.getId());
            Set<String> coveredIncidentIds = units.stream()
                    .filter(u -> u.getStatus() == UnitStatus.DEPLOYED && u.getAssignedIncidentId() != null)
                    .map(ResponseUnit::getAssignedIncidentId)
                    .collect(Collectors.toSet());
            List<AbstractDisasterIncident> uncovered = incidents.stream()
                    .filter(AbstractDisasterIncident::isOpen)
                    .filter(i -> !coveredIncidentIds.contains(i.getId()))
                    .sorted(Comparator.comparingDouble(AbstractDisasterIncident::getSeverityScore).reversed())
                    .toList();
            List<ResponseUnit> standbyPool = units.stream()
                    .filter(u -> u.getStatus() == UnitStatus.STANDBY)
                    .collect(Collectors.toCollection(ArrayList::new));
            int deployed = 0;
            for (AbstractDisasterIncident incident : uncovered) {
                if (standbyPool.isEmpty()) {
                    break;
                }
                ResponseUnit chosen = pickBestStandbyUnit(incident, standbyPool);
                standbyPool.remove(chosen);
                deploymentUseCase.deployUnit(currentUser.getId(), chosen.getId(), incident.getId());
                deployed++;
            }
            refreshData();
            if (deployed == 0) {
                ViewStyles.notifyInfo("Tidak ada insiden aktif yang membutuhkan unit baru.");
            } else {
                ViewStyles.notifySuccess(deployed + " unit Siaga otomatis ditugaskan ke insiden prioritas.");
            }
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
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

    private void updateSelectionBar() {
        int count = unitGrid.getSelectedItems().size();
        selectionStatusLabel.setText(count + " unit dipilih");
        bulkDeleteBtn.setEnabled(count > 0);
        bulkDeleteBtn.setText(count > 0 ? "Hapus Terpilih (" + count + ")" : "Hapus Terpilih");
    }

    private void renderMetrics(CrisisPresenter.UnitSummary summary) {
        ViewStyles.renderMetricsBar(
                metricsBar,
                new ViewStyles.MetricItem("Total Armada", String.valueOf(summary.totalUnits()), "Unit terdaftar"),
                new ViewStyles.MetricItem("Siaga", String.valueOf(summary.standbyUnits()), "Siap ditugaskan"),
                new ViewStyles.MetricItem("Bertugas", String.valueOf(summary.deployedUnits()), "Sedang di lapangan"),
                new ViewStyles.MetricItem("Perawatan & Kapasitas",
                        summary.maintenanceUnits() + " / " + summary.totalCapacity(),
                        "Unit perawatan & total kapasitas")
        );
    }
}
