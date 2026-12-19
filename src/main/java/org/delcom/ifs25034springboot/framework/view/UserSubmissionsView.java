package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.framework.auth.AuthSession;
import org.delcom.ifs25034springboot.usecase.KycUseCase;
import org.delcom.ifs25034springboot.usecase.UserUseCase;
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
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@Route(value = "user-submissions", layout = MainLayout.class)
@PageTitle("Audit Berkas Pengguna | Smart E-KYC")
public class UserSubmissionsView extends VerticalLayout implements HasUrlParameter<Integer>, BeforeEnterObserver {
    private final KycUseCase kyc;
    private final UserUseCase users;
    private final AuthSession session;
    private final H1 bannerTitle = new H1("Audit Berkas Staf KYC (Read-Only)");
    private int userId;
    private final SubmissionGrid grid;

    public UserSubmissionsView(KycUseCase kyc, UserUseCase users, AuthSession session) {
        this.kyc = kyc;
        this.users = users;
        this.session = session;
        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("min-height", "calc(100vh - 64px)");

        Div banner = buildBanner();

        grid = new SubmissionGrid(q -> kyc.listOf(session.require(), userId, q), s -> {
            try {
                new InspectionDialog(session.require(), kyc.get(session.require(), s.getId()), kyc, false, () -> { }).open();
            } catch (DomainException e) {
                Notify.error(e);
            }
        }, null, null);

        VerticalLayout content = new VerticalLayout(banner, grid);
        content.addClassName("page-container");
        content.setPadding(false);

        Main mainLandmark = new Main(content);
        mainLandmark.setWidthFull();

        add(mainLandmark, MainLayout.createPortalFooter());
        expand(mainLandmark);
    }

    private Div buildBanner() {
        Div iconBox = new Div(new Icon(VaadinIcon.SHIELD));
        iconBox.addClassNames("kpi-icon-box", "kpi-icon-indigo");

        bannerTitle.addClassName("admin-banner-title");
        Paragraph desc = new Paragraph("Mode Compliance Supervisor: Anda dapat memeriksa detail dokumen (Zoom) dan skor risiko secara Read-Only.");
        desc.addClassName("admin-banner-desc");

        HorizontalLayout left = new HorizontalLayout(iconBox, new Div(bannerTitle, desc));
        left.setAlignItems(FlexComponent.Alignment.CENTER);
        left.setPadding(false);

        Button back = new Button("Daftar Pengguna", new Icon(VaadinIcon.ARROW_LEFT),
                e -> UI.getCurrent().navigate(UsersView.class));
        back.addThemeVariants(ButtonVariant.LUMO_SMALL);

        Span badge = new Span(new Icon(VaadinIcon.LOCK), new Span("Read-Only Audit"));
        badge.addClassName("readonly-pill");

        HorizontalLayout right = new HorizontalLayout(badge, back);
        right.setAlignItems(FlexComponent.Alignment.CENTER);

        HorizontalLayout row = new HorizontalLayout(left, right);
        row.setWidthFull();
        row.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        row.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        row.getStyle().set("flex-wrap", "wrap");

        Div banner = new Div(row);
        banner.addClassName("admin-banner");
        return banner;
    }

    @Override
    public void setParameter(BeforeEvent event, Integer parameter) {
        try {
            this.userId = parameter;
            User target = users.getById(parameter);
            bannerTitle.setText("Audit Berkas Nasabah Milik: " + target.getName() + " (@" + target.getUsername() + ")");
            grid.setHeading("Daftar Berkas Pengajuan Milik " + target.getName());
        } catch (DomainException e) {
            event.forwardTo(UsersView.class);
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!session.isAdmin()) {
            event.forwardTo(KycView.class);
        }
    }
}
