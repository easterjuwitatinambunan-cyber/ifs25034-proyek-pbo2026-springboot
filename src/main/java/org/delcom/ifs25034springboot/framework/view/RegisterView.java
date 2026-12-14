package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.framework.auth.AuthSession;
import org.delcom.ifs25034springboot.usecase.AuthUseCase;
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
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

@Route("register")
@PageTitle("Daftar | Smart E-KYC")
public class RegisterView extends Main implements BeforeEnterObserver {
    private final AuthUseCase auth;
    private final AuthSession session;
    private final TextField name = new TextField("Nama Lengkap Petugas");
    private final TextField username = new TextField("Username");
    private final PasswordField password = new PasswordField("Password");
    private final ProgressBar progress = new ProgressBar();
    private final Button register = new Button("Daftar Akun Petugas", e -> submit());

    public RegisterView(AuthUseCase auth, AuthSession session) {
        this.auth = auth;
        this.session = session;
        addClassName("login-page");

        Div badge = new Div(new Icon(VaadinIcon.SHIELD), new Span("Registrasi Staf KYC"));
        badge.addClassName("login-header-badge");

        H1 title = new H1("Daftar Petugas KYC");
        Paragraph subtitle = new Paragraph("Buat akun Staf KYC baru untuk mengelola verifikasi calon nasabah.");

        username.setHelperText("3-30 karakter: huruf kecil, angka, titik, atau garis bawah");
        password.setHelperText("Minimal 8 karakter");
        progress.setIndeterminate(true);
        progress.setVisible(false);
        name.setWidthFull();
        username.setWidthFull();
        password.setWidthFull();
        register.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        register.setWidthFull();

        Span hint = new Span("Sudah punya akun? ");
        hint.getStyle().set("font-size", "0.82rem").set("color", "#5b6c82");
        hint.add(new RouterLink("Masuk di sini", LoginView.class));

        Div card = new Div(badge, title, subtitle, name, username, password, progress, register, hint);
        card.addClassName("login-card");
        add(card);
    }

    private void submit() {
        UI ui = UI.getCurrent();
        progress.setVisible(true);
        register.setEnabled(false);
        ui.push();
        try {
            auth.register(username.getValue(), password.getValue(), name.getValue());
            Notify.success("Pendaftaran berhasil, silakan masuk");
            ui.navigate(LoginView.class);
        } catch (DomainException e) {
            Notify.error(e);
        } finally {
            progress.setVisible(false);
            register.setEnabled(true);
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (session.isLoggedIn()) {
            event.forwardTo(KycView.class);
        }
    }
}
