package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.adapter.storage.FileStorage;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.framework.auth.AuthSession;
import org.delcom.ifs25034springboot.usecase.AuthUseCase;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil | Smart E-KYC")
public class ProfileView extends VerticalLayout {
    private final AuthUseCase auth;
    private final FileStorage storage;
    private final AuthSession session;
    private final TextField name = new TextField("Nama Lengkap Petugas");
    private final PasswordField password = new PasswordField("Password Baru (min. 8 karakter, kosongkan bila tidak diganti)");
    private final ImageUpload photo = new ImageUpload();
    private final Avatar avatar = new Avatar();
    private final Span roleLabel = new Span();

    public ProfileView(AuthUseCase auth, FileStorage storage, AuthSession session) {
        this.auth = auth;
        this.storage = storage;
        this.session = session;
        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("min-height", "calc(100vh - 64px)");

        avatar.setWidth("64px");
        avatar.setHeight("64px");

        H1 title = new H1("Pengaturan Profil Pengguna");
        title.getStyle().set("margin", "0").set("font-size", "1.1rem").set("color", "#0f2544");
        roleLabel.addClassName("cell-meta");

        HorizontalLayout profileHead = new HorizontalLayout(avatar, new Div(title, roleLabel));
        profileHead.setAlignItems(FlexComponent.Alignment.CENTER);

        name.setWidthFull();
        password.setWidthFull();

        Button back = new Button("Kembali", e -> UI.getCurrent().navigate(KycView.class));
        Button save = new Button("Simpan Profil", e -> save());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        HorizontalLayout actions = new HorizontalLayout(back, save);

        VerticalLayout card = new VerticalLayout(
                profileHead,
                name,
                password,
                new Paragraph("Foto profil (/uploads/**, PNG/JPG/WEBP maks 2 MB):"),
                photo,
                actions
        );
        card.addClassName("lumo-card");
        card.setMaxWidth("560px");
        card.setWidthFull();
        card.getStyle().set("padding", "1.5rem").set("margin", "1.75rem auto");

        Main mainLandmark = new Main(card);
        mainLandmark.setWidthFull();

        add(mainLandmark, MainLayout.createPortalFooter());
        expand(mainLandmark);
    }

    @Override
    protected void onAttach(AttachEvent event) {
        super.onAttach(event);
        User user = session.require();
        name.setValue(user.getName());
        roleLabel.setText("@" + user.getUsername() + " • " + user.getRole().name());
        avatar.setName(user.getName());
        if (user.getPhotoPath() != null && !user.getPhotoPath().isBlank()) {
            avatar.setImage(user.getPhotoPath());
        }
    }

    private void save() {
        try {
            User user = session.require();
            User updated = auth.updateProfile(user.getId(), name.getValue(), password.getValue(), photo.storeIfPresent(storage));
            session.login(updated);
            Notify.success("Profil diperbarui");
            UI.getCurrent().getPage().reload();
        } catch (DomainException e) {
            Notify.error(e);
        }
    }
}
