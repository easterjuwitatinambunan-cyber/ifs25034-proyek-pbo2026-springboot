package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.adapter.storage.FileStorage;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.KycSummary;
import org.delcom.ifs25034springboot.domain.entity.ListQuery;
import org.delcom.ifs25034springboot.domain.entity.Scenario;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.framework.auth.AuthSession;
import org.delcom.ifs25034springboot.usecase.KycAiUseCase;
import org.delcom.ifs25034springboot.usecase.KycUseCase;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Berkas KYC | Smart E-KYC")
public class KycView extends VerticalLayout {
    private final KycUseCase kycUseCase;
    private final KycAiUseCase aiUseCase;
    private final FileStorage storage;
    private final AuthSession session;

    private final Span total = new Span("0");
    private final Span verified = new Span("0");
    private final Span pending = new Span("0");
    private final Span highRisk = new Span("0");
    private final Span clustered = new Span("0");

    private final TextField segmentInput = new TextField("Kata Kunci Segmen / Instruksi AI");
    private final Select<Scenario> scenarioSelect = new Select<>();
    private final Select<Integer> countSelect = new Select<>();
    private final Button generateBtn = new Button("Generate Data AI", new Icon(VaadinIcon.MAGIC));
    private final ProgressBar aiProgress = new ProgressBar();
    private final List<Button> segmentChips = new ArrayList<>();

    private final SubmissionGrid grid;

    public KycView(KycUseCase kycUseCase, KycAiUseCase aiUseCase, FileStorage storage, AuthSession session) {
        this.kycUseCase = kycUseCase;
        this.aiUseCase = aiUseCase;
        this.storage = storage;
        this.session = session;

        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("min-height", "calc(100vh - 64px)");

        Div cards = new Div(
                kpiCard("Total Berkas", total, "berkas tercatat", "summary-subpill", "", VaadinIcon.FOLDER_OPEN, "kpi-icon-blue"),
                kpiCard("Terverifikasi", verified, "Lolos KYC", "summary-subpill summary-subpill-verified", "summary-value-verified", VaadinIcon.CHECK_CIRCLE, "kpi-icon-emerald"),
                kpiCard("Menunggu Review", pending, "Pending Review", "summary-subpill summary-subpill-pending", "summary-value-pending", VaadinIcon.CLOCK, "kpi-icon-amber"),
                kpiCard("Risiko Tinggi", highRisk, "Perlu EDD", "summary-subpill summary-subpill-high", "summary-value-high", VaadinIcon.WARNING, "kpi-icon-rose"),
                kpiCard("Dalam Kluster", clustered, "Deteksi Kluster", "summary-subpill", "summary-value-cluster", VaadinIcon.CONNECT, "kpi-icon-indigo")
        );
        cards.addClassName("summary-cards");

        Div aiPanel = buildAiGeneratorPanel();

        grid = new SubmissionGrid(q -> kycUseCase.list(session.require(), q), this::inspect, this::edit, this::delete);
        grid.setOnAdd(this::openAdd);

        VerticalLayout content = new VerticalLayout(cards, aiPanel, grid);
        content.addClassName("page-container");
        content.setPadding(false);

        Main mainLandmark = new Main(content);
        mainLandmark.setWidthFull();

        add(mainLandmark, MainLayout.createPortalFooter());
        expand(mainLandmark);
    }

    private Div buildAiGeneratorPanel() {
        Div sparkle = new Div(new Icon(VaadinIcon.MAGIC));
        sparkle.addClassName("ai-sparkle-box");

        H1 title = new H1("AI Generator Data Calon Nasabah");
        title.addClassName("ai-panel-title");
        Paragraph sub = new Paragraph("Isi data simulasi pengajuan nasabah baru secara otomatis ke database PostgreSQL tanpa input manual satu per satu.");
        sub.addClassName("ai-panel-subtitle");

        HorizontalLayout leftHead = new HorizontalLayout(sparkle, new Div(title, sub));
        leftHead.setAlignItems(FlexComponent.Alignment.CENTER);
        leftHead.setPadding(false);

        Span portBadge = new Span("Port: IKycAiService → JdbcKycRepository");
        portBadge.addClassName("port-badge");

        Div header = new Div(leftHead, portBadge);
        header.addClassName("ai-panel-header");

        segmentInput.setValue("UMKM & Pedagang Pasar");
        segmentInput.setPlaceholder("Contoh: Pedagang grosir sembako, karyawan BUMN...");
        segmentInput.setClearButtonVisible(true);
        segmentInput.setWidthFull();
        segmentInput.addValueChangeListener(e -> syncActiveChip(e.getValue()));

        scenarioSelect.setLabel("Skenario Simulasi");
        scenarioSelect.setItems(Scenario.values());
        scenarioSelect.setItemLabelGenerator(Scenario::label);
        scenarioSelect.setValue(Scenario.INFORMAL);
        scenarioSelect.setWidthFull();

        countSelect.setLabel("Jumlah Data");
        countSelect.setItems(2, 4, 6, 8);
        countSelect.setItemLabelGenerator(n -> n + " Data");
        countSelect.setValue(4);
        countSelect.setWidthFull();

        generateBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        generateBtn.addClassName("ai-generate-btn");
        generateBtn.addClickListener(e -> generateInlineAi());

        Div controls = new Div(segmentInput, scenarioSelect, countSelect, generateBtn);
        controls.addClassName("ai-controls-row");

        aiProgress.setIndeterminate(true);
        aiProgress.setVisible(false);
        aiProgress.getStyle().set("margin-top", "0.5rem");

        Span chipLabel = new Span("Pilihan Cepat:");
        chipLabel.addClassName("chip-bar-label");
        Div chips = new Div(
                chipLabel,
                segmentChip("UMKM & Pedagang Pasar", Scenario.INFORMAL, true),
                segmentChip("Karyawan Swasta & Payroll", Scenario.MIXED, false),
                segmentChip("Nasabah Prioritas & Properti", Scenario.PEP_CORPORATE, false),
                segmentChip("Jaringan Rekening Penampung", Scenario.MULE_NETWORK, false)
        );
        chips.addClassName("chip-bar");

        Div panel = new Div(header, controls, aiProgress, chips);
        panel.addClassName("ai-generator-card");
        return panel;
    }

    private Button segmentChip(String label, Scenario scenario, boolean activeByDefault) {
        Button chip = new Button(label);
        chip.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
        chip.addClassName("segment-chip");
        if (activeByDefault) {
            chip.addClassName("segment-chip-active");
        }
        chip.addClickListener(e -> {
            segmentInput.setValue(label);
            scenarioSelect.setValue(scenario);
            setActiveChip(chip);
        });
        segmentChips.add(chip);
        return chip;
    }

    private void setActiveChip(Button active) {
        for (Button c : segmentChips) {
            if (c == active) {
                c.addClassName("segment-chip-active");
            } else {
                c.removeClassName("segment-chip-active");
            }
        }
    }

    private void syncActiveChip(String text) {
        String trimmed = text == null ? "" : text.trim();
        for (Button c : segmentChips) {
            if (c.getText().equalsIgnoreCase(trimmed)) {
                c.addClassName("segment-chip-active");
            } else {
                c.removeClassName("segment-chip-active");
            }
        }
    }

    private void generateInlineAi() {
        User actor = session.require();
        Scenario chosenScenario = scenarioSelect.getValue();
        int totalItems = countSelect.getValue();
        String instruction = segmentInput.getValue() == null ? "" : segmentInput.getValue().trim();

        aiProgress.setVisible(true);
        generateBtn.setEnabled(false);
        UI ui = UI.getCurrent();

        CompletableFuture.supplyAsync(() -> aiUseCase.generate(actor, chosenScenario, totalItems, instruction))
                .whenComplete((result, error) -> ui.access(() -> {
                    aiProgress.setVisible(false);
                    generateBtn.setEnabled(true);
                    if (error != null) {
                        Notify.error(error instanceof CompletionException && error.getCause() != null ? error.getCause() : error);
                        return;
                    }
                    try {
                        List<KycSubmission> saved = kycUseCase.saveAll(actor, result);
                        Notify.success("Berhasil men-generate " + saved.size() + " data pengajuan nasabah ke PostgreSQL!");
                        refreshAll();
                    } catch (DomainException e) {
                        Notify.error(e);
                    }
                    ui.push();
                }));
    }

    private static Div kpiCard(String title, Span value, String pillText, String pillClass,
                               String valueClass, VaadinIcon iconName, String iconBoxClass) {
        Span label = new Span(title);
        label.addClassName("summary-label");

        value.addClassName("summary-value");
        if (!valueClass.isEmpty()) {
            value.addClassName(valueClass);
        }

        Span pill = new Span(pillText);
        pill.addClassNames(pillClass.split(" "));

        Div valueRow = new Div(value, pill);
        valueRow.addClassName("summary-value-row");

        Div left = new Div(label, valueRow);
        left.getStyle().set("min-width", "0");

        Div iconBox = new Div(new Icon(iconName));
        iconBox.addClassNames("kpi-icon-box", iconBoxClass);

        Div card = new Div(left, iconBox);
        card.addClassName("summary-card");
        return card;
    }

    @Override
    protected void onAttach(AttachEvent event) {
        super.onAttach(event);
        updateSummary();
    }

    private void refreshAll() {
        updateSummary();
        grid.refresh();
    }

    private void updateSummary() {
        KycSummary s = kycUseCase.summarize(kycUseCase.list(session.require(), ListQuery.defaults()));
        total.setText(String.valueOf(s.total()));
        verified.setText(String.valueOf(s.verified()));
        pending.setText(String.valueOf(s.pending()));
        highRisk.setText(String.valueOf(s.highRisk()));
        clustered.setText(String.valueOf(s.clustered()));
    }

    private void inspect(KycSubmission s) {
        try {
            User user = session.require();
            new InspectionDialog(user, kycUseCase.get(user, s.getId()), kycUseCase, true, this::refreshAll).open();
        } catch (DomainException e) {
            Notify.error(e);
        }
    }

    private void edit(KycSubmission s) {
        try {
            User user = session.require();
            new AddSubmissionDialog(kycUseCase, aiUseCase, storage, user, kycUseCase.get(user, s.getId()), this::refreshAll).open();
        } catch (DomainException e) {
            Notify.error(e);
        }
    }

    private void delete(KycSubmission s) {
        try {
            kycUseCase.delete(session.require(), s.getId());
            Notify.success("Berkas dihapus dari database");
            refreshAll();
        } catch (DomainException e) {
            Notify.error(e);
        }
    }

    private void openAdd() {
        new AddSubmissionDialog(kycUseCase, aiUseCase, storage, session.require(), null, this::refreshAll).open();
    }
}
