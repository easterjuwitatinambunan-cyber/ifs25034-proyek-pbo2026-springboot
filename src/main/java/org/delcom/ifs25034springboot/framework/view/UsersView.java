package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.domain.entity.ListQuery;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.framework.auth.AuthSession;
import org.delcom.ifs25034springboot.usecase.KycUseCase;
import org.delcom.ifs25034springboot.usecase.UserUseCase;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.util.List;

@Route(value = "users", layout = MainLayout.class)
@PageTitle("Pengguna | Smart E-KYC")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {
    private final UserUseCase users;
    private final KycUseCase kyc;
    private final AuthSession session;
    private final Grid<User> grid = new Grid<>();
    private final Span countBadge = new Span("0 petugas");

    public UsersView(UserUseCase users, KycUseCase kyc, AuthSession session) {
        this.users = users;
        this.kyc = kyc;
        this.session = session;
        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("min-height", "calc(100vh - 64px)");

        Div banner = buildAdminBanner();

        H2 tableTitle = new H2("Daftar Petugas KYC & Supervisor");
        tableTitle.addClassName("grid-card-title");
        countBadge.addClassName("grid-count-badge");
        HorizontalLayout leftHead = new HorizontalLayout(new Icon(VaadinIcon.USERS), tableTitle);
        leftHead.setAlignItems(FlexComponent.Alignment.CENTER);
        leftHead.setPadding(false);

        Div header = new Div(leftHead, countBadge);
        header.addClassName("grid-card-header");

        grid.addThemeVariants(GridVariant.LUMO_NO_BORDER);
        grid.setAllRowsVisible(true);
        grid.addColumn(User::getId).setHeader("ID").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(User::getName).setHeader("Nama Petugas").setAutoWidth(true).setFlexGrow(1);
        grid.addColumn(User::getUsername).setHeader("Username").setAutoWidth(true).setFlexGrow(1);
        grid.addComponentColumn(u -> {
            Span pill = new Span(u.getRole().name());
            pill.addClassNames("badge", u.getRole().name().equals("ADMIN") ? "badge-cluster" : "badge-neutral");
            return pill;
        }).setHeader("Peran").setAutoWidth(true);
        grid.addColumn(u -> kyc.listOf(session.require(), u.getId(), ListQuery.defaults()).size() + " berkas")
                .setHeader("Jumlah Berkas").setAutoWidth(true);
        grid.addComponentColumn(u -> {
            Button open = new Button("Audit Berkas (Read-Only)", new Icon(VaadinIcon.EYE),
                    e -> UI.getCurrent().navigate(UserSubmissionsView.class, u.getId()));
            open.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_PRIMARY);
            return open;
        }).setHeader("Aksi").setAutoWidth(true);

        Div gridCard = new Div(header, grid);
        gridCard.addClassName("grid-card");

        VerticalLayout content = new VerticalLayout(banner, gridCard);
        content.addClassName("page-container");
        content.setPadding(false);

        Main mainLandmark = new Main(content);
        mainLandmark.setWidthFull();

        add(mainLandmark, MainLayout.createPortalFooter());
        expand(mainLandmark);
    }

    private static Div buildAdminBanner() {
        Div iconBox = new Div(new Icon(VaadinIcon.SHIELD));
        iconBox.addClassNames("kpi-icon-box", "kpi-icon-indigo");

        H1 title = new H1("Mode Compliance Supervisor (Role: ADMIN)");
        title.addClassName("admin-banner-title");
        Paragraph desc = new Paragraph("Anda dapat mengaudit seluruh data pengajuan nasabah milik Staf KYC secara Read-Only tanpa mengubah status maupun menghapus berkas.");
        desc.addClassName("admin-banner-desc");

        HorizontalLayout left = new HorizontalLayout(iconBox, new Div(title, desc));
        left.setAlignItems(FlexComponent.Alignment.CENTER);
        left.setPadding(false);

        Span badge = new Span(new Icon(VaadinIcon.LOCK), new Span("Hak Akses Audit: Read-Only"));
        badge.addClassName("readonly-pill");

        HorizontalLayout row = new HorizontalLayout(left, badge);
        row.setWidthFull();
        row.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        row.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        row.getStyle().set("flex-wrap", "wrap");

        Div banner = new Div(row);
        banner.addClassName("admin-banner");
        return banner;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!session.isAdmin()) {
            event.forwardTo(KycView.class);
        }
    }

    @Override
    protected void onAttach(AttachEvent event) {
        super.onAttach(event);
        try {
            List<User> list = users.listUsers(session.require());
            grid.setItems(list);
            countBadge.setText(list.size() + " akun terdaftar");
        } catch (DomainException e) {
            Notify.error(e);
        }
    }
}
