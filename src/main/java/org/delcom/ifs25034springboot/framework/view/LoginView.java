package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.framework.auth.AuthSession;
import org.delcom.ifs25034springboot.usecase.AuthUseCase;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

@Route("login")
@PageTitle("Masuk | Smart E-KYC")
public class LoginView extends Main implements BeforeEnterObserver {
    private final AuthUseCase auth;
    private final AuthSession session;
    private final Input username = new Input();
    private final Input password = new Input();
    private final ProgressBar progress = new ProgressBar();
    private final NativeButton submit = new NativeButton("Masuk ke Portal KYC");

    public LoginView(AuthUseCase auth, AuthSession session) {
        this.auth = auth;
        this.session = session;
        addClassName("login-page");

        Div badge = new Div(new Icon(VaadinIcon.SHIELD), new Span("Portal Internal Bank • KYC & Kepatuhan"));
        badge.addClassName("login-header-badge");

        H1 title = new H1("Sistem Verifikasi Calon Nasabah");
        Paragraph subtitle = new Paragraph("Masuk menggunakan akun Staf KYC atau Compliance Supervisor.");

        username.setId("login-username");
        username.setType("text");
        username.setPlaceholder("Username");
        username.setValueChangeMode(ValueChangeMode.EAGER);
        username.getElement().setAttribute("aria-label", "Username");
        username.getElement().setAttribute("autocomplete", "username");

        password.setId("login-password");
        password.setType("password");
        password.setPlaceholder("Password");
        password.setValueChangeMode(ValueChangeMode.EAGER);
        password.getElement().setAttribute("aria-label", "Password");
        password.getElement().setAttribute("autocomplete", "current-password");

        progress.setIndeterminate(true);
        progress.setVisible(false);
        submit.addClickListener(e -> submit());
        submit.setId("login-submit");
        submit.addClassName("login-submit");

        Span hint = new Span("Belum punya akun petugas? ");
        hint.getStyle().set("font-size", "0.82rem").set("color", "#5b6c82");
        hint.add(new RouterLink("Daftar Akun Baru", RegisterView.class));

        Div card = new Div(badge, title, subtitle, username, password, progress, submit, hint);
        card.addClassName("login-card");
        add(card);
        Shortcuts.addShortcutListener(this, this::submit, Key.ENTER);
    }

    private void submit() {
        UI ui = UI.getCurrent();
        progress.setVisible(true);
        submit.setEnabled(false);
        ui.push();
        try {
            User user = auth.login(username.getValue(), password.getValue());
            session.login(user);
            ui.navigate(KycView.class);
        } catch (DomainException e) {
            Notify.error(e);
        } finally {
            progress.setVisible(false);
            submit.setEnabled(true);
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (session.isLoggedIn()) {
            event.forwardTo(KycView.class);
        }
    }
}
