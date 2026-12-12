package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.adapter.presenter.KycPresenter;
import org.delcom.ifs25034springboot.domain.entity.KycStatus;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.ListQuery;
import org.delcom.ifs25034springboot.domain.entity.RiskLevelFilter;
import org.delcom.ifs25034springboot.domain.entity.Segment;
import org.delcom.ifs25034springboot.domain.entity.SortOption;
import org.delcom.ifs25034springboot.domain.entity.StatusFilter;
import org.delcom.ifs25034springboot.domain.entity.TierFilter;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

class SubmissionGrid extends VerticalLayout {
    private final Function<ListQuery, List<KycSubmission>> loader;
    private final Consumer<KycSubmission> onInspect;
    private final Consumer<KycSubmission> onEdit;
    private final Consumer<KycSubmission> onDelete;

    private final Button addButton = new Button("Tambah Pengajuan Manual", new Icon(VaadinIcon.PLUS));
    private final TextField search = new TextField();
    private final Select<StatusFilter> status = new Select<>();
    private final Select<RiskLevelFilter> risk = new Select<>();
    private final Select<TierFilter> tier = new Select<>();
    private final Select<SortOption> sort = new Select<>();
    private final Grid<KycSubmission> grid = new Grid<>();
    private final H3 gridTitle = new H3("Daftar Berkas Pengajuan Calon Nasabah");
    private final Span countBadge = new Span("Menampilkan 0 data");

    SubmissionGrid(Function<ListQuery, List<KycSubmission>> loader, Consumer<KycSubmission> onInspect,
                   Consumer<KycSubmission> onEdit, Consumer<KycSubmission> onDelete) {
        this.loader = loader;
        this.onInspect = onInspect;
        this.onEdit = onEdit;
        this.onDelete = onDelete;
        setWidthFull();
        setPadding(false);
        setSpacing(true);

        addButton.addClassName("btn-navy");
        addButton.setVisible(false);

        search.setPlaceholder("Cari nama nasabah, pekerjaan, atau sektor...");
        search.setAriaLabel("Cari Nasabah");
        search.setClearButtonVisible(true);
        search.setPrefixComponent(new Icon(VaadinIcon.SEARCH));
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addClassName("control-search-field");
        search.addValueChangeListener(e -> refresh());

        configure(status, "Status", StatusFilter.values(), StatusFilter.ALL, StatusFilter::label, "filter-select");
        configure(risk, "Tingkat Risiko", RiskLevelFilter.values(), RiskLevelFilter.ALL, RiskLevelFilter::label, "filter-select-wide");
        configure(tier, "Jalur Kepatuhan", TierFilter.values(), TierFilter.ALL, TierFilter::label, "filter-select");
        configure(sort, "Urutkan", SortOption.values(), SortOption.NEWEST_FIRST, SortOption::label, "filter-select");

        status.addValueChangeListener(e -> refresh());
        risk.addValueChangeListener(e -> refresh());
        tier.addValueChangeListener(e -> refresh());
        sort.addValueChangeListener(e -> refresh());

        Button reload = new Button(new Icon(VaadinIcon.REFRESH), e -> refresh());
        reload.setAriaLabel("Muat ulang daftar");
        reload.addClassName("reload-btn");

        Div topRow = new Div(addButton, search);
        topRow.addClassName("control-top-row");

        Div filterRow = new Div(status, risk, tier, sort, reload);
        filterRow.addClassName("control-filter-row");

        Div controlCard = new Div(topRow, filterRow);
        controlCard.addClassName("control-bar-card");

        gridTitle.addClassName("grid-card-title");
        countBadge.addClassName("grid-count-badge");
        HorizontalLayout leftHeader = new HorizontalLayout(new Icon(VaadinIcon.TABLE), gridTitle);
        leftHeader.setAlignItems(FlexComponent.Alignment.CENTER);
        leftHeader.setPadding(false);

        Div cardHeader = new Div(leftHeader, countBadge);
        cardHeader.addClassName("grid-card-header");

        grid.addThemeVariants(GridVariant.LUMO_NO_BORDER);
        grid.setAllRowsVisible(true);
        grid.addComponentColumn(this::documentCell).setHeader("Dokumen (/uploads)").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::identityCell).setHeader("Calon Nasabah & Segmen").setAutoWidth(true).setFlexGrow(1);
        grid.addComponentColumn(this::riskCell).setHeader("Profil & Analisis Risiko").setAutoWidth(true).setFlexGrow(1);
        grid.addComponentColumn(this::tierCell).setHeader("Jalur & Limit Harian").setAutoWidth(true).setFlexGrow(1);
        grid.addComponentColumn(this::statusCell).setHeader("Status Verifikasi").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::actionCell).setHeader("Aksi").setAutoWidth(true).setFlexGrow(0);

        Div gridCard = new Div(cardHeader, grid);
        gridCard.addClassName("grid-card");

        add(controlCard, gridCard);
    }

    void setOnAdd(Runnable onAdd) {
        if (onAdd != null) {
            addButton.setVisible(true);
            addButton.addClickListener(e -> onAdd.run());
        }
    }

    void setHeading(String title) {
        gridTitle.setText(title);
    }

    private static <T> void configure(Select<T> select, String label, T[] items, T value,
                                      com.vaadin.flow.component.ItemLabelGenerator<T> labels, String cssClass) {
        select.setLabel(label);
        select.setItems(items);
        select.setItemLabelGenerator(labels);
        select.setValue(value);
        select.addClassName(cssClass);
    }

    ListQuery currentQuery() {
        return new ListQuery(sort.getValue(), status.getValue(), risk.getValue(), tier.getValue(), search.getValue());
    }

    void refresh() {
        List<KycSubmission> items = loader.apply(currentQuery());
        grid.setItems(items);
        countBadge.setText("Menampilkan " + items.size() + " data");
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent event) {
        super.onAttach(event);
        refresh();
    }

    private Component documentCell(KycSubmission s) {
        if (s.getDocPath() != null && !s.getDocPath().isBlank()) {
            Image thumb = new Image(s.getDocPath(), "Dokumen " + s.getApplicantName());
            thumb.addClassName("doc-thumb");
            Span hint = new Span("Klik Zoom");
            hint.addClassName("doc-zoom-hint");
            Div wrap = new Div(thumb, hint);
            wrap.addClassName("doc-thumb-wrap");
            wrap.addClickListener(e -> new ImagePreviewDialog("Dokumen " + s.getApplicantName(), s.getDocPath()).open());
            return wrap;
        }

        Segment seg = s.getSegment() != null ? s.getSegment() : Segment.KARYAWAN;
        String cardTheme = switch (seg) {
            case UMKM_QRIS -> "doc-mini-nib";
            case GIG_ECONOMY -> "doc-mini-lokasi";
            case KORPORASI -> "doc-mini-korporasi";
            case KARYAWAN -> "doc-mini-ktp";
        };
        String docLabel = switch (seg) {
            case UMKM_QRIS -> "NIB • QRIS";
            case GIG_ECONOMY -> "SURVEI MITRA";
            case KORPORASI -> "AKTA • GIRO";
            case KARYAWAN -> "e-KTP • PAYROLL";
        };

        Span tag = new Span(docLabel);
        tag.addClassName("doc-mini-tag");
        Span holder = new Span(s.getApplicantName().toUpperCase());
        holder.addClassName("doc-mini-name");
        Span nik = new Span(s.getNikMasked());
        nik.addClassName("doc-mini-nik");

        Div miniCard = new Div(tag, new Div(holder, nik));
        miniCard.addClassNames("doc-mini-card", cardTheme);
        miniCard.addClickListener(e -> onInspect.accept(s));
        return miniCard;
    }

    private Component identityCell(KycSubmission s) {
        Span name = new Span(s.getApplicantName());
        name.addClassName("cell-title");
        String occ = s.getOccupation() != null && !s.getOccupation().isBlank() ? s.getOccupation() : s.getSegment().label();
        Span meta = new Span(s.getNikMasked() + " • " + occ);
        meta.addClassName("cell-meta");
        return new Div(name, new Div(meta));
    }

    private Component riskCell(KycSubmission s) {
        Span score = new Span(KycPresenter.score(s) + " | " + s.getRiskLevel().label());
        score.addClassNames("badge", KycPresenter.riskCssClass(s.getRiskLevel()));
        Div box = new Div(score);
        if (s.getClusterSize() > 1) {
            Span cluster = new Span(KycPresenter.clusterLabel(s));
            cluster.addClassNames("badge", "badge-cluster");
            box.add(cluster);
        }
        return box;
    }

    private Component tierCell(KycSubmission s) {
        Span tierText = new Span(s.getComplianceTier().label());
        tierText.addClassName("cell-title");
        Span limit = new Span(KycPresenter.limit(s.getRecommendedLimit()));
        limit.addClassName("cell-meta");
        return new Div(tierText, new Div(limit));
    }

    private Component statusCell(KycSubmission s) {
        Span dot = new Span();
        dot.addClassName("status-dot");
        Span badge = new Span(dot, new Span(s.getStatus().label()));
        badge.addClassNames("badge", "status-" + s.getStatus().name().toLowerCase());
        return badge;
    }

    private Component actionCell(KycSubmission s) {
        Button inspect = new Button("Inspeksi", new Icon(VaadinIcon.EYE), e -> onInspect.accept(s));
        inspect.addThemeVariants(ButtonVariant.LUMO_SMALL);
        HorizontalLayout actions = new HorizontalLayout(inspect);
        if (onEdit != null && s.getStatus() == KycStatus.PENDING) {
            Button edit = new Button(new Icon(VaadinIcon.EDIT), e -> onEdit.accept(s));
            edit.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
            edit.setAriaLabel("Ubah berkas " + s.getApplicantName());
            actions.add(edit);
        }
        if (onDelete != null) {
            Button delete = new Button(new Icon(VaadinIcon.TRASH), e -> confirmDelete(s));
            delete.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
            delete.setAriaLabel("Hapus berkas " + s.getApplicantName());
            actions.add(delete);
        }
        return actions;
    }

    private void confirmDelete(KycSubmission s) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Hapus berkas?");
        dialog.add(new Span("Berkas " + s.getApplicantName() + " akan dihapus. Jejak audit tetap tersimpan."));
        Button cancel = new Button("Batal", e -> dialog.close());
        Button confirm = new Button("Hapus", e -> {
            dialog.close();
            onDelete.accept(s);
        });
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        dialog.getFooter().add(cancel, confirm);
        dialog.open();
    }
}
