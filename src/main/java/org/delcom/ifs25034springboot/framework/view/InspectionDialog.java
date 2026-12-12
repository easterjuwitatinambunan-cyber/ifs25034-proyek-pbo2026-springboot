package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.adapter.presenter.KycPresenter;
import org.delcom.ifs25034springboot.domain.DecisionPolicy;
import org.delcom.ifs25034springboot.domain.DevilsAdvocate;
import org.delcom.ifs25034springboot.domain.entity.AuditLog;
import org.delcom.ifs25034springboot.domain.entity.BalancedView;
import org.delcom.ifs25034springboot.domain.entity.ComplianceTier;
import org.delcom.ifs25034springboot.domain.entity.KycStatus;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.RiskFactor;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.usecase.KycUseCase;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.OrderedList;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Modal inspeksi: dokumen dengan zoom di kiri; skor, faktor, jalur, Devil's Advocate, pertanyaan video call, dan keputusan di kanan. */
public class InspectionDialog extends Dialog {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String NO_SPECIAL_FACTOR = "Dokumen dan profil sudah sesuai";

    private final User viewer;
    private final KycUseCase useCase;
    private final boolean canDecide;
    private final Runnable onChanged;
    private final Div body = new Div();

    public InspectionDialog(User viewer, KycSubmission submission, KycUseCase useCase, boolean canDecide, Runnable onChanged) {
        this.viewer = viewer;
        this.useCase = useCase;
        this.canDecide = canDecide;
        this.onChanged = onChanged;
        setWidth("1180px");
        setMaxWidth("97vw");
        add(body);
        getFooter().add(new Button("Tutup", e -> close()));
        render(submission);
    }

    private void render(KycSubmission s) {
        setHeaderTitle("Inspeksi berkas KYC-" + s.getId() + " | " + s.getApplicantName());
        body.removeAll();
        HorizontalLayout columns = new HorizontalLayout(documentPanel(s), analysisPanel(s));
        columns.addClassName("inspect-columns");
        columns.setWidthFull();
        columns.setAlignItems(HorizontalLayout.Alignment.START);
        body.add(columns);
    }

    private Component documentPanel(KycSubmission s) {
        Div panel = new Div();
        panel.addClassName("inspect-doc");
        panel.add(new H3("Dokumen identitas"));
        if (s.getDocPath() == null || s.getDocPath().isBlank()) {
            panel.add(new Paragraph("Tidak ada dokumen terunggah untuk berkas ini."));
        } else {
            panel.add(new ZoomImage(s.getDocPath(), "Dokumen " + s.getApplicantName()));
        }
        return panel;
    }

    private Component analysisPanel(KycSubmission s) {
        VerticalLayout v = new VerticalLayout();
        v.setPadding(false);
        v.addClassName("inspect-analysis");

        Span score = new Span(KycPresenter.score(s) + " | " + s.getRiskLevel().label());
        score.addClassNames("badge", KycPresenter.riskCssClass(s.getRiskLevel()));
        Span tier = new Span(s.getComplianceTier().label());
        tier.addClassNames("badge", "badge-neutral");
        Span cluster = new Span(KycPresenter.clusterLabel(s));
        cluster.addClassNames("badge", s.getClusterSize() > 1 ? "badge-cluster" : "badge-neutral");
        Span status = new Span(s.getStatus().label());
        status.addClassNames("badge", "status-" + s.getStatus().name().toLowerCase());
        v.add(new HorizontalLayout(score, tier, cluster, status));

        v.add(section("Profil dan rekomendasi", profile(s)));
        v.add(section("Rincian skor risiko (dihitung sistem berbasis aturan)", factors(s)));
        v.add(section("Dokumen wajib sesuai jalur " + s.getComplianceTier().name(), list(s.getExtraDocuments())));
        v.add(section("Analisis AI (profil teranonimkan)", new Paragraph(s.getNarrative())));
        v.add(section("Devil's Advocate", advocate(s)));
        v.add(section("3 pertanyaan verifikasi silang untuk video call", questions(s)));
        if (s.getStatus() == KycStatus.PENDING && canDecide) {
            v.add(section("Keputusan petugas", decisionForm(s)));
        } else if (s.getStatus() == KycStatus.PENDING) {
            v.add(section("Keputusan", new Paragraph("Mode baca saja: Admin tidak dapat memutuskan berkas petugas.")));
        } else {
            v.add(section("Berita acara keputusan", memo(s)));
        }
        v.add(section("Jejak audit", audit(s)));
        return v;
    }

    private static Div section(String title, Component content) {
        Div box = new Div(new H3(title), content);
        box.addClassName("inspect-section");
        return box;
    }

    private static Div row(String label, String value) {
        Span l = new Span(label + ": ");
        l.addClassName("row-label");
        return new Div(l, new Span(value));
    }

    private Component profile(KycSubmission s) {
        Div box = new Div();
        box.add(row("NIK (ter-mask)", s.getNikMasked()));
        box.add(row("Segmen", s.getSegment().label()));
        box.add(row("Pekerjaan / sektor", s.getOccupation() + " / " + s.getSector()));
        box.add(row("Penghasilan dinyatakan", KycPresenter.money(s.getDeclaredIncome())));
        box.add(row("Estimasi mutasi masuk / bulan", KycPresenter.money(s.getExpectedMutation())));
        if (s.getDailyRevenue() > 0) {
            box.add(row("Estimasi arus kas bersih / bulan", KycPresenter.money(s.getNetCashflow())));
        }
        box.add(row("Tujuan rekening", s.getAccountPurpose()));
        box.add(row("Pola mutasi", s.getMutationPattern().label()));
        box.add(row("Alamat domisili", s.isAddressVerifiable() ? "Dapat diverifikasi" : "Tidak dapat diverifikasi"));
        box.add(row("Limit harian rekomendasi", KycPresenter.limit(s.getRecommendedLimit())));
        box.add(row("Rekomendasi sistem", DecisionPolicy.recommend(s.getRiskLevel(), s.getComplianceTier()).label()));
        return box;
    }

    private Component factors(KycSubmission s) {
        Div box = new Div();
        if (s.getRiskFactors().isEmpty()) {
            box.add(new Paragraph("Tidak ada faktor risiko tercatat."));
        }
        for (RiskFactor f : s.getRiskFactors()) {
            Span points = new Span(KycPresenter.factorLine(f));
            points.addClassNames("badge", f.points() > 0 ? "badge-high" : "badge-low");
            Span why = new Span(" " + f.explanation());
            why.addClassName("cell-meta");
            box.add(new Div(points, why));
        }
        return box;
    }

    private static Component list(List<String> items) {
        UnorderedList ul = new UnorderedList();
        items.forEach(i -> ul.add(new ListItem(i)));
        return ul;
    }

    private Component advocate(KycSubmission s) {
        BalancedView view = DevilsAdvocate.build(s.getRiskFactors());
        Div pro = new Div(new H3("Alasan lolos / mitigasi"), list(view.mitigations()));
        pro.addClassNames("advocate", "advocate-pro");
        Div con = new Div(new H3("Alasan tolak / red flag"), list(view.redFlags()));
        con.addClassNames("advocate", "advocate-con");
        HorizontalLayout both = new HorizontalLayout(pro, con);
        both.setWidthFull();
        return both;
    }

    private Component questions(KycSubmission s) {
        OrderedList ol = new OrderedList();
        s.getCallQuestions().forEach(q -> ol.add(new ListItem(q)));
        return ol;
    }

    private Component decisionForm(KycSubmission s) {
        List<String> options = new ArrayList<>();
        s.getRiskFactors().forEach(f -> options.add(f.label()));
        options.add(NO_SPECIAL_FACTOR);
        CheckboxGroup<String> considered = new CheckboxGroup<>();
        considered.setLabel("Faktor yang menjadi pertimbangan utama (pilih minimal satu)");
        considered.setItems(options);

        TextArea reason = new TextArea("Alasan keputusan");
        reason.setWidthFull();
        reason.setMinHeight("90px");
        Checkbox senior = new Checkbox("Persetujuan pejabat senior sudah diperoleh");
        senior.setVisible(s.getComplianceTier() == ComplianceTier.EDD);
        TextArea override = new TextArea("Alasan override (wajib bila berlawanan dengan rekomendasi sistem)");
        override.setWidthFull();

        Button approve = new Button("Setujui", e -> decide(s, KycStatus.VERIFIED, considered, reason, senior, override));
        approve.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        Button reject = new Button("Tolak", e -> decide(s, KycStatus.REJECTED, considered, reason, senior, override));
        reject.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        VerticalLayout form = new VerticalLayout(considered, reason, senior, override, new HorizontalLayout(approve, reject));
        form.setPadding(false);
        return form;
    }

    private void decide(KycSubmission s, KycStatus decision, CheckboxGroup<String> considered, TextArea reason,
                        Checkbox senior, TextArea override) {
        try {
            KycSubmission updated = useCase.decide(viewer, s.getId(), decision, new ArrayList<>(considered.getValue()),
                    reason.getValue(), senior.getValue(), override.getValue());
            Notify.success("Keputusan tersimpan. Berita acara dibuat.");
            render(updated);
            onChanged.run();
        } catch (DomainException e) {
            Notify.error(e);
        }
    }

    private Component memo(KycSubmission s) {
        Pre pre = new Pre(s.getDecisionMemo() == null ? "" : s.getDecisionMemo());
        pre.addClassName("memo");
        Button copy = new Button("Salin Berita Acara", e -> {
            UI.getCurrent().getPage().executeJs("navigator.clipboard.writeText($0)", pre.getText());
            Notify.success("Berita acara disalin");
        });
        return new Div(pre, copy);
    }

    private Component audit(KycSubmission s) {
        UnorderedList ul = new UnorderedList();
        try {
            for (AuditLog a : useCase.auditTrail(viewer, s.getId())) {
                String transition = a.getFromStatus() == null && a.getToStatus() == null ? ""
                        : " [" + (a.getFromStatus() == null ? "-" : a.getFromStatus()) + " -> "
                        + (a.getToStatus() == null ? "-" : a.getToStatus()) + "]";
                ul.add(new ListItem(TIME.format(a.getCreatedAt()) + " | " + a.getActorName() + " | "
                        + a.getAction().label() + transition + (a.getReason() == null ? "" : " | " + a.getReason())));
            }
        } catch (DomainException e) {
            ul.add(new ListItem(e.getMessage()));
        }
        return ul;
    }
}
