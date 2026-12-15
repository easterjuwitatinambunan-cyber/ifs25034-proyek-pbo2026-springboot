package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.adapter.presenter.KycPresenter;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.Scenario;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.usecase.KycAiUseCase;
import org.delcom.ifs25034springboot.usecase.KycUseCase;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Generate AI: pilih skenario, proses (async), lihat preview ber-skor, lalu simpan ke database. */
class GenerateAiDialog extends Dialog {
    private final KycUseCase kycUseCase;
    private final KycAiUseCase aiUseCase;
    private final User actor;
    private final Runnable onSaved;

    private final Select<Scenario> scenario = new Select<>();
    private final Select<Integer> count = new Select<>();
    private final Paragraph description = new Paragraph();
    private final TextArea prompt = new TextArea("Instruksi tambahan untuk AI (opsional)");
    private final ProgressBar progress = new ProgressBar();
    private final Grid<KycSubmission> preview = new Grid<>();
    private final Button generate = new Button("Proses AI");
    private final Button save = new Button("Simpan semua");
    private final Button cancel = new Button("Batal", e -> close());
    private List<KycSubmission> generated = new ArrayList<>();

    GenerateAiDialog(KycUseCase kycUseCase, KycAiUseCase aiUseCase, User actor, Runnable onSaved) {
        this.kycUseCase = kycUseCase;
        this.aiUseCase = aiUseCase;
        this.actor = actor;
        this.onSaved = onSaved;
        setHeaderTitle("Generate data nasabah dengan AI");
        setWidth("960px");
        setMaxWidth("96vw");

        scenario.setLabel("Skenario simulasi");
        scenario.setItems(Scenario.values());
        scenario.setItemLabelGenerator(Scenario::label);
        scenario.setValue(Scenario.MIXED);
        scenario.addValueChangeListener(e -> description.setText(e.getValue().description()));
        description.setText(Scenario.MIXED.description());
        count.setLabel("Jumlah data");
        count.setItems(2, 4, 6, 8);
        count.setValue(4);

        prompt.setMaxLength(KycAiUseCase.MAX_PROMPT);
        prompt.setWidthFull();
        prompt.setPlaceholder("Contoh: fokus pada pengemudi ojol dan pedagang pasar");
        progress.setIndeterminate(true);
        progress.setVisible(false);

        preview.addColumn(KycSubmission::getApplicantName).setHeader("Nama (fiktif)").setAutoWidth(true);
        preview.addColumn(s -> KycPresenter.money(s.getExpectedMutation())).setHeader("Estimasi mutasi").setAutoWidth(true);
        preview.addColumn(s -> KycPresenter.score(s) + " | " + s.getRiskLevel().label()).setHeader("Risiko").setAutoWidth(true);
        preview.addColumn(s -> s.getComplianceTier().label()).setHeader("Jalur").setAutoWidth(true);
        preview.addColumn(KycPresenter::clusterLabel).setHeader("Kluster").setAutoWidth(true);
        preview.setHeight("280px");

        add(new VerticalLayout(new HorizontalLayout(scenario, count), description, prompt, progress, preview));

        generate.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        generate.addClickListener(e -> generate());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        save.setEnabled(false);
        save.addClickListener(e -> save());
        getFooter().add(cancel, generate, save);
    }

    private void generate() {
        setBusy(true);
        UI ui = UI.getCurrent();
        Scenario chosen = scenario.getValue();
        int total = count.getValue();
        String instruction = prompt.getValue();
        CompletableFuture.supplyAsync(() -> aiUseCase.generate(actor, chosen, total, instruction))
                .whenComplete((result, error) -> ui.access(() -> {
                    setBusy(false);
                    if (error != null) {
                        Notify.error(error instanceof CompletionException && error.getCause() != null ? error.getCause() : error);
                        return;
                    }
                    generated = result;
                    preview.setItems(result);
                    save.setEnabled(true);
                    ui.push();
                }));
    }

    private void save() {
        try {
            kycUseCase.saveAll(actor, generated);
            Notify.success(generated.size() + " pengajuan disimpan");
            close();
            onSaved.run();
        } catch (DomainException e) {
            Notify.error(e);
        }
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        generate.setEnabled(!busy);
        cancel.setEnabled(!busy);
        if (busy) {
            save.setEnabled(false);
        }
    }
}
