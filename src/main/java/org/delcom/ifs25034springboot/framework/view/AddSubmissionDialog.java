package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.adapter.presenter.KycPresenter;
import org.delcom.ifs25034springboot.adapter.storage.FileStorage;
import org.delcom.ifs25034springboot.domain.entity.KycInput;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.MutationPattern;
import org.delcom.ifs25034springboot.domain.entity.Segment;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.usecase.KycAiUseCase;
import org.delcom.ifs25034springboot.usecase.KycUseCase;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Formulir pengajuan manual. Analisis AI dan penyimpanan berjalan async agar ProgressBar sempat tampil. */
class AddSubmissionDialog extends Dialog {
    private final KycUseCase kycUseCase;
    private final KycAiUseCase aiUseCase;
    private final FileStorage storage;
    private final User actor;
    private final KycSubmission editing;
    private final Runnable onSaved;

    private final TextField name = new TextField("Nama calon nasabah");
    private final TextField nik = new TextField("NIK (16 digit, hanya disimpan ter-mask)");
    private final TextField phone = new TextField("Nomor HP (hanya hash yang disimpan)");
    private final TextField device = new TextField("ID perangkat pengajuan (opsional)");
    private final Select<Segment> segment = new Select<>();
    private final TextField occupation = new TextField("Pekerjaan");
    private final TextField sector = new TextField("Sektor usaha");
    private final TextField income = new TextField("Penghasilan dinyatakan / bulan (Rp, 0 bila tanpa slip)");
    private final TextField mutation = new TextField("Estimasi mutasi masuk / bulan (Rp)");
    private final TextArea purpose = new TextArea("Tujuan pembukaan rekening");
    private final Select<MutationPattern> pattern = new Select<>();
    private final TextField dailyRevenue = new TextField("Omzet / pendapatan harian (Rp, opsional)");
    private final TextField workDays = new TextField("Hari kerja per bulan (opsional)");
    private final TextField monthlyCost = new TextField("Biaya usaha per bulan (Rp, opsional)");
    private final Checkbox address = new Checkbox("Alamat domisili dapat diverifikasi", true);
    private final Checkbox alt = new Checkbox("Bukti alternatif lengkap (pembukuan, riwayat QRIS, akun mitra)");
    private final Checkbox doc = new Checkbox("Dokumen tampak mencurigakan (penandaan manual petugas)");
    private final Checkbox pep = new Checkbox("Terkait PEP (keluarga atau rekan dekat pejabat)");
    private final ImageUpload upload = new ImageUpload();
    private final ProgressBar progress = new ProgressBar();
    private final Button save = new Button("Simpan dan Analisis");
    private final Button cancel = new Button("Batal", e -> close());

    AddSubmissionDialog(KycUseCase kycUseCase, KycAiUseCase aiUseCase, FileStorage storage, User actor,
                        KycSubmission editing, Runnable onSaved) {
        this.kycUseCase = kycUseCase;
        this.aiUseCase = aiUseCase;
        this.storage = storage;
        this.actor = actor;
        this.editing = editing;
        this.onSaved = onSaved;
        setHeaderTitle("Tambah pengajuan calon nasabah");
        setWidth("860px");
        setMaxWidth("96vw");

        segment.setLabel("Segmen");
        segment.setItems(Segment.values());
        segment.setItemLabelGenerator(Segment::label);
        segment.setValue(Segment.KARYAWAN);
        pattern.setLabel("Pola mutasi yang diharapkan");
        pattern.setItems(MutationPattern.values());
        pattern.setItemLabelGenerator(MutationPattern::label);
        pattern.setValue(MutationPattern.CONSISTENT);
        income.setValue("0");
        purpose.setMinHeight("80px");

        progress.setIndeterminate(true);
        progress.setVisible(false);

        FormLayout form = new FormLayout(name, nik, phone, device, segment, occupation, sector, income, mutation, pattern,
                dailyRevenue, workDays, monthlyCost);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("640px", 2));
        form.add(purpose, 2);
        form.add(address, alt, doc, pep);
        form.add(new Paragraph("Foto atau pindaian dokumen (PNG/JPG/WEBP, maks 2 MB):"), 2);
        form.add(upload, 2);
        form.add(progress, 2);
        add(form);

        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(e -> submit());
        getFooter().add(cancel, save);
        if (editing != null) {
            prefill();
        }
    }

    private void prefill() {
        setHeaderTitle("Ubah pengajuan KYC-" + editing.getId());
        save.setText("Simpan perubahan");
        name.setValue(editing.getApplicantName());
        nik.setHelperText("Kosongkan bila tidak diubah (tersimpan: " + editing.getNikMasked() + ")");
        phone.setHelperText("Kosongkan bila tidak diubah");
        device.setValue(editing.getDeviceId());
        segment.setValue(editing.getSegment());
        occupation.setValue(editing.getOccupation());
        sector.setValue(editing.getSector());
        income.setValue(String.valueOf(editing.getDeclaredIncome()));
        mutation.setValue(String.valueOf(editing.getExpectedMutation()));
        purpose.setValue(editing.getAccountPurpose());
        pattern.setValue(editing.getMutationPattern());
        dailyRevenue.setValue(editing.getDailyRevenue() > 0 ? String.valueOf(editing.getDailyRevenue()) : "");
        workDays.setValue(editing.getWorkDaysPerMonth() > 0 ? String.valueOf(editing.getWorkDaysPerMonth()) : "");
        monthlyCost.setValue(editing.getMonthlyCost() > 0 ? String.valueOf(editing.getMonthlyCost()) : "");
        address.setValue(editing.isAddressVerifiable());
        alt.setValue(editing.isAltEvidenceComplete());
        doc.setValue(editing.isDocSuspicious());
        pep.setValue(editing.isPepRelated());
    }

    private KycInput buildInput(String docPath) {
        return new KycInput(name.getValue(), nik.getValue(), phone.getValue(), device.getValue(), address.getValue(),
                segment.getValue(), occupation.getValue(), sector.getValue(),
                KycPresenter.parseMoneyOrZero("Penghasilan", income.getValue()),
                KycPresenter.parseMoney("Estimasi mutasi", mutation.getValue()),
                purpose.getValue(), pattern.getValue(),
                KycPresenter.parseMoneyOrZero("Omzet harian", dailyRevenue.getValue()),
                (int) KycPresenter.parseMoneyOrZero("Hari kerja", workDays.getValue()),
                KycPresenter.parseMoneyOrZero("Biaya usaha", monthlyCost.getValue()),
                alt.getValue(), doc.getValue(), pep.getValue(), docPath);
    }

    private void submit() {
        KycInput input;
        try {
            input = buildInput(upload.storeIfPresent(storage));
        } catch (DomainException e) {
            Notify.error(e);
            return;
        }
        setBusy(true);
        UI ui = UI.getCurrent();
        CompletableFuture.runAsync(() -> {
            if (editing == null) {
                KycSubmission analyzed = aiUseCase.analyze(actor, input);
                kycUseCase.saveAll(actor, List.of(analyzed));
            } else {
                kycUseCase.update(actor, editing.getId(), input);
                aiUseCase.reExplain(actor, editing.getId());
            }
        }).whenComplete((ignored, error) -> ui.access(() -> {
            setBusy(false);
            if (error != null) {
                Notify.error(error instanceof CompletionException && error.getCause() != null ? error.getCause() : error);
            } else {
                Notify.success(editing == null ? "Pengajuan disimpan dan dianalisis" : "Perubahan disimpan dan dianalisis ulang");
                close();
                onSaved.run();
            }
            ui.push();
        }));
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        save.setEnabled(!busy);
        cancel.setEnabled(!busy);
    }
}
