package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.data.value.ValueChangeMode;
import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEvent;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEventType;
import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public final class IncidentHistoryDialog {

    private static final int MAX_NOTE_LENGTH = 500;
    private static final DateTimeFormatter EVENT_TIME_FORMATTER = DateTimeFormatter
            .ofPattern("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
            .withZone(ZoneId.systemDefault());

    public record TimelinePanel(VerticalLayout layout, Runnable reload) {
    }

    private IncidentHistoryDialog() {
    }

    public static void openEditable(AbstractDisasterIncident incident,
                                    Supplier<List<IncidentEvent>> loader,
                                    Consumer<String> onAddNote,
                                    Function<String, String> actorResolver) {
        openDialog(incident, loader, onAddNote, actorResolver, false);
    }

    public static void openReadOnly(AbstractDisasterIncident incident,
                                    Supplier<List<IncidentEvent>> loader,
                                    Function<String, String> actorResolver) {
        openDialog(incident, loader, null, actorResolver, true);
    }

    private static void openDialog(AbstractDisasterIncident incident,
                                   Supplier<List<IncidentEvent>> loader,
                                   Consumer<String> onAddNote,
                                   Function<String, String> actorResolver,
                                   boolean readOnly) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Riwayat Insiden: " + incident.getTitle());
        dialog.setWidth("min(680px, 95vw)");

        TimelinePanel timelinePanel = createTimelineSection(loader, onAddNote, actorResolver, readOnly);
        dialog.add(timelinePanel.layout());
        dialog.getFooter().add(new Button("Tutup", e -> dialog.close()));
        dialog.open();
    }

    public static TimelinePanel createTimelineSection(Supplier<List<IncidentEvent>> loader,
                                                      Consumer<String> onAddNote,
                                                      Function<String, String> actorResolver,
                                                      boolean readOnly) {
        VerticalLayout container = new VerticalLayout();
        container.setPadding(false);
        container.setSpacing(true);
        container.setWidthFull();

        Div listBox = new Div();
        listBox.addClassName("crisis-timeline");

        Runnable reload = () -> renderTimelineItems(listBox, loader.get(), actorResolver);

        if (!readOnly && onAddNote != null) {
            TextArea noteField = new TextArea("Tambah catatan operator");
            noteField.setWidthFull();
            noteField.setMaxLength(MAX_NOTE_LENGTH);
            noteField.setValueChangeMode(ValueChangeMode.EAGER);
            noteField.setPlaceholder("Catat perkembangan lapangan atau serah-terima (maks. 500 karakter)");
            noteField.setHelperText("0 / 500 karakter");
            noteField.addValueChangeListener(e -> {
                int len = e.getValue() == null ? 0 : e.getValue().length();
                noteField.setHelperText(len + " / " + MAX_NOTE_LENGTH + " karakter");
            });

            Button saveNoteBtn = new Button("Simpan catatan", VaadinIcon.CHECK.create(), e -> {
                try {
                    onAddNote.accept(noteField.getValue());
                    noteField.clear();
                    noteField.setHelperText("0 / 500 karakter");
                    reload.run();
                    ViewStyles.notifySuccess("Catatan operator tersimpan.");
                } catch (DomainException ex) {
                    ViewStyles.notifyError(ex.getMessage());
                }
            });
            saveNoteBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);

            HorizontalLayout noteActionRow = new HorizontalLayout(saveNoteBtn);
            noteActionRow.setWidthFull();
            noteActionRow.setJustifyContentMode(FlexComponent.JustifyContentMode.END);

            container.add(noteField, noteActionRow);
        } else {
            Span readOnlyBadge = ViewStyles.badge("Mode hanya-baca (Administrator)", "badge contrast");
            container.add(readOnlyBadge);
        }

        reload.run();
        container.add(listBox);
        return new TimelinePanel(container, reload);
    }

    private static void renderTimelineItems(Div listBox,
                                            List<IncidentEvent> events,
                                            Function<String, String> actorResolver) {
        listBox.removeAll();
        if (events == null || events.isEmpty()) {
            Paragraph empty = new Paragraph(
                    "Belum ada riwayat aktivitas untuk insiden ini. Perubahan status, penugasan unit, simulasi, dan catatan baru akan tercatat otomatis di sini.");
            empty.getStyle()
                    .set("margin", "0")
                    .set("font-size", "0.85rem")
                    .set("color", "var(--crisis-muted)");
            listBox.add(empty);
            return;
        }

        for (IncidentEvent event : events) {
            Div item = new Div();
            item.addClassName("crisis-timeline-item");

            Span typeBadge = ViewStyles.badge(event.getType().getLabel(), badgeTheme(event.getType()));
            String actor = actorResolver != null ? actorResolver.apply(event.getActorUserId()) : event.getActorUserId();
            Span metaText = new Span(EVENT_TIME_FORMATTER.format(event.getOccurredAt()) + " - " + actor);
            metaText.addClassName("crisis-timeline-meta");

            HorizontalLayout topRow = new HorizontalLayout(typeBadge, metaText);
            topRow.setPadding(false);
            topRow.setAlignItems(FlexComponent.Alignment.CENTER);
            topRow.getStyle().set("flex-wrap", "wrap").set("gap", "0.45rem");

            Paragraph summary = new Paragraph(event.getSummary());
            summary.addClassName("crisis-timeline-summary");

            item.add(topRow, summary);
            listBox.add(item);
        }
    }

    private static String badgeTheme(IncidentEventType type) {
        return switch (type) {
            case OPERATOR_NOTE -> "badge primary";
            case UNIT_ASSIGNED -> "badge success";
            case UNIT_RECALLED, STATUS_CHANGED -> "badge contrast";
            default -> "badge";
        };
    }
}
