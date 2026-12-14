package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.framework.auth.AuthSession;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Footer;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLink;

public class MainLayout extends AppLayout implements BeforeEnterObserver {
    private final AuthSession session;
    private final Header header = new Header();

    public MainLayout(AuthSession session) {
        this.session = session;
        header.addClassName("portal-navbar");
        addToNavbar(header);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!session.isLoggedIn()) {
            event.forwardTo(LoginView.class);
            return;
        }
        buildHeader(session.require());
    }

    private void buildHeader(User user) {
        header.removeAll();

        Div shieldBadge = new Div(new Icon(VaadinIcon.SHIELD));
        shieldBadge.addClassName("portal-shield-badge");

        Span title = new Span("Sistem Verifikasi Calon Nasabah");
        title.addClassName("portal-title");
        Span techPill = new Span("Vaadin 25 • JDBC");
        techPill.addClassName("portal-tech-pill");
        Div titleRow = new Div(title, techPill);
        titleRow.addClassName("portal-title-row");

        Span subtitle = new Span("Portal Internal Know Your Customer (KYC) & Kepatuhan");
        subtitle.addClassName("portal-subtitle");

        Div brandText = new Div(titleRow, subtitle);
        Div brandGroup = new Div(shieldBadge, brandText);
        brandGroup.addClassName("portal-brand-group");

        Nav nav = new Nav();
        nav.addClassName("portal-nav-links");
        nav.getElement().setAttribute("aria-label", "Navigasi Utama");
        nav.add(new RouterLink("Berkas KYC", KycView.class));
        if (session.isAdmin()) {
            nav.add(new RouterLink("Pengguna", UsersView.class));
        }

        Button archBtn = new Button("Arsitektur Sistem", new Icon(VaadinIcon.CUBES), e -> openArchitectureModal());
        archBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);
        archBtn.addClassName("arch-btn");

        boolean isAdmin = session.isAdmin();
        Span rolePill = new Span(isAdmin ? "ADMIN: Supervisor" : "USER: Staf KYC");
        rolePill.addClassNames("role-pill", isAdmin ? "role-pill-admin" : "role-pill-user");

        Avatar avatar = new Avatar(user.getName());
        if (user.getPhotoPath() != null && !user.getPhotoPath().isBlank()) {
            avatar.setImage(user.getPhotoPath());
        }
        Span nameSpan = new Span(user.getName());
        nameSpan.addClassName("user-menu-name");
        Span unitSpan = new Span(isAdmin ? "Compliance Supervisor" : "Staf KYC Officer");
        unitSpan.addClassName("user-menu-role");
        Div userText = new Div(nameSpan, new Div(unitSpan));

        Div trigger = new Div(avatar, userText);
        trigger.addClassName("user-menu-trigger");

        MenuBar menu = new MenuBar();
        menu.addThemeVariants(MenuBarVariant.LUMO_TERTIARY);
        var root = menu.addItem(trigger);
        root.getElement().setAttribute("aria-label", "Menu akun " + user.getName());
        root.getSubMenu().addItem("Profil & Foto", e -> getUI().ifPresent(ui -> ui.navigate(ProfileView.class)));
        root.getSubMenu().addItem("Keluar", e -> session.logout());

        Div rightControls = new Div(nav, archBtn, rolePill, menu);
        rightControls.addClassName("portal-right-controls");

        Div inner = new Div(brandGroup, rightControls);
        inner.addClassName("portal-navbar-inner");
        header.add(inner);
    }

    private void openArchitectureModal() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Arsitektur Clean Architecture (Spring Boot 4 + Vaadin 25 + JDBC)");
        dialog.setWidth("860px");
        dialog.setMaxWidth("96vw");

        Paragraph intro = new Paragraph(
                "Alur ketergantungan mengarah ke dalam (Dependency Rule). Layer domain dan usecase ditulis menggunakan Java murni tanpa ketergantungan Spring maupun Vaadin.");

        Div layers = new Div(
                layerCard("1. Framework (UI)", "#dbeafe", "#1e40af", "Vaadin 25 Views",
                        "KycView, UsersView, InspectionDialog, ZoomImage, AuthSession."),
                layerCard("2. UseCase (Pure Java)", "#e0e7ff", "#3730a3", "KycUseCase & Ports",
                        "Orkestrasi generate AI, verifikasi keputusan, audit trail, dan kontrak port."),
                layerCard("3. Domain (Pure Java)", "#dcfce7", "#166534", "KycSubmission & Rules",
                        "RiskScorer, ClusterDetector, ComplianceRuleEngine, PiiMasker, PiiHasher."),
                layerCard("4. Adapter & DB", "#fef3c7", "#92400e", "AI & PostgreSQL",
                        "OpenAiKycService, JdbcKycRepository, FileStorage (/uploads).")
        );
        layers.addClassName("arch-grid");

        String schemaSql = String.join("\n",
                "-- Skema Tabel Utama PostgreSQL (JDBC)",
                "CREATE TABLE kyc_submissions (",
                "  id                BIGSERIAL PRIMARY KEY,",
                "  user_id           BIGINT NOT NULL REFERENCES users(id),",
                "  applicant_name    VARCHAR(160) NOT NULL,",
                "  nik_masked        VARCHAR(32) NOT NULL,",
                "  phone_hash        VARCHAR(128) NOT NULL,",
                "  risk_score        INT NOT NULL,",
                "  compliance_tier   VARCHAR(16) NOT NULL, -- SDD | CDD | EDD",
                "  status            VARCHAR(16) NOT NULL, -- PENDING | VERIFIED | REJECTED",
                "  doc_path          VARCHAR(255)",
                ");"
        );
        Pre sql = new Pre(schemaSql);
        sql.addClassName("sql-box");

        VerticalLayout body = new VerticalLayout(intro, layers, sql);
        body.setPadding(false);
        dialog.add(body);

        Button close = new Button("Tutup", e -> dialog.close());
        close.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(close);
        dialog.open();
    }

    private static Div layerCard(String badge, String bg, String fg, String heading, String desc) {
        Span pill = new Span(badge);
        pill.addClassName("arch-layer-pill");
        pill.getStyle().set("background", bg).set("color", fg);
        H3 title = new H3(heading);
        title.getStyle().set("margin", "0.35rem 0 0.2rem 0").set("font-size", "0.92rem").set("color", "#0f2544");
        Paragraph text = new Paragraph(desc);
        text.getStyle().set("margin", "0").set("font-size", "0.78rem").set("color", "#5b6c82");
        Div card = new Div(pill, title, text);
        card.addClassName("arch-layer-card");
        return card;
    }

    static Footer createPortalFooter() {
        Span left = new Span("© 2026 Sistem Verifikasi Calon Nasabah • Arsitektur Spring Boot 4 + Vaadin 25 + JDBC PostgreSQL");
        Span right = new Span("Clean Architecture: domain • usecase • adapter • framework");
        Div inner = new Div(left, right);
        inner.addClassName("portal-footer-inner");
        Footer footer = new Footer(inner);
        footer.addClassName("portal-footer");
        return footer;
    }
}
