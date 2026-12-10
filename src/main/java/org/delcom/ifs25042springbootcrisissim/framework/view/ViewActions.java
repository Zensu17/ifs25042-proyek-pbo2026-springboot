package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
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
import org.delcom.ifs25042springbootcrisissim.usecase.CrisisUseCase;
import org.delcom.ifs25042springbootcrisissim.usecase.DeploymentUseCase;
import org.delcom.ifs25042springbootcrisissim.usecase.UserUseCase;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

final class ViewActions {

    private ViewActions() {
    }

    static void seedSampleFleet(String userId, DeploymentUseCase deploymentUseCase) {
        deploymentUseCase.createUnit(userId, UnitType.SAR, "Tim SAR Danau Toba", 14);
        deploymentUseCase.createUnit(userId, UnitType.MEDICAL, "Tim Medis RSU Tarutung", 16);
        deploymentUseCase.createUnit(userId, UnitType.LOGISTICS, "Konvoi Logistik Sumatera", 22);
    }

    static int deployStandbyUnitsByPriority(String userId,
                                            CrisisUseCase crisisUseCase,
                                            DeploymentUseCase deploymentUseCase) {
        List<AbstractDisasterIncident> incidents = crisisUseCase.listUserIncidents(
                userId, IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST
        );
        List<ResponseUnit> units = deploymentUseCase.listUserUnits(userId);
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
            deploymentUseCase.deployUnit(userId, chosen.getId(), incident.getId());
            deployed++;
        }
        return deployed;
    }

    static ResponseUnit pickBestStandbyUnit(AbstractDisasterIncident incident, List<ResponseUnit> pool) {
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

    static <T> void runAiTask(Component view, Button triggerBtn, ProgressBar progressBar,
                              Supplier<T> operation, Consumer<T> onSuccess) {
        UI ui = view.getUI().orElse(null);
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

    static <T> void populateAiPreviewGrid(List<T> target, List<T> generated, Grid<T> grid,
                                            Button saveBtn, String infoMessage) {
        target.clear();
        target.addAll(generated);
        grid.setItems(target);
        grid.asMultiSelect().select(target);
        grid.setVisible(true);
        saveBtn.setVisible(!target.isEmpty());
        ViewStyles.notifyInfo(infoMessage);
    }

    static void configureSearchField(TextField searchField, String placeholder, Runnable onChange) {
        searchField.setPlaceholder(placeholder);
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.EAGER);
        searchField.addValueChangeListener(e -> onChange.run());
    }

    static VerticalLayout createAuthCard(String heading, String subtitleText) {
        VerticalLayout card = new VerticalLayout();
        card.addClassName("crisis-auth-box");
        card.setPadding(false);
        card.setSpacing(true);

        H2 title = new H2(heading);
        title.addClassName("crisis-auth-title");
        Paragraph subtitle = new Paragraph(subtitleText);
        subtitle.addClassName("crisis-auth-subtitle");
        card.add(title, subtitle);
        return card;
    }

    static ProgressBar createIndeterminateProgressBar() {
        ProgressBar progressBar = new ProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        return progressBar;
    }

    static Button createAuthSubmitButton(String label) {
        Button button = new Button(label);
        button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        button.setWidthFull();
        button.setHeight("42px");
        button.getStyle().set("margin-top", "0.35rem");
        return button;
    }

    static void redirectIfAuthenticated(BeforeEnterEvent event) {
        if (AuthSession.isAuthenticated()) {
            event.forwardTo(CommandCenterView.class);
        }
    }

    static Main createPageContainer(VerticalLayout view) {
        view.setPadding(false);
        view.setSpacing(false);
        view.setWidthFull();
        Main container = new Main();
        container.addClassName("crisis-page-container");
        return container;
    }

    static List<AbstractDisasterIncident> listAllUserIncidents(String userId, CrisisUseCase crisisUseCase) {
        return crisisUseCase.listUserIncidents(
                userId, IncidentStatusFilter.ALL, IncidentTypeFilter.ALL, SortOption.NEWEST_FIRST
        );
    }

    static void onAuthenticatedEnter(BeforeEnterEvent event,
                                     UserUseCase userUseCase,
                                     Consumer<User> userSetter,
                                     Runnable onAuthenticated) {
        User user = AuthSession.getCurrentUser(userUseCase).orElse(null);
        if (user == null) {
            event.rerouteTo(LoginView.class);
            return;
        }
        userSetter.accept(user);
        onAuthenticated.run();
    }

    static void seedSampleFleetWithFeedback(String userId,
                                            DeploymentUseCase deploymentUseCase,
                                            Runnable onSuccess,
                                            String successMessage) {
        try {
            seedSampleFleet(userId, deploymentUseCase);
            onSuccess.run();
            ViewStyles.notifySuccess(successMessage);
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }

    static void autoDeployStandbyWithFeedback(String userId,
                                              CrisisUseCase crisisUseCase,
                                              DeploymentUseCase deploymentUseCase,
                                              Runnable onSuccess,
                                              String emptyMessage) {
        try {
            int deployed = deployStandbyUnitsByPriority(userId, crisisUseCase, deploymentUseCase);
            onSuccess.run();
            if (deployed == 0) {
                ViewStyles.notifyInfo(emptyMessage);
            } else {
                ViewStyles.notifySuccess(deployed + " unit Siaga otomatis ditugaskan ke insiden prioritas.");
            }
        } catch (DomainException ex) {
            ViewStyles.notifyError(ex.getMessage());
        }
    }
}
