package org.delcom.ifs25034springboot.framework.view;

import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.NativeButton;
import org.delcom.ifs25034springboot.adapter.repository.InMemoryUserRepository;
import org.delcom.ifs25034springboot.domain.AuthToken;
import org.delcom.ifs25034springboot.framework.auth.AuthSession;
import org.delcom.ifs25034springboot.usecase.AuthUseCase;
import org.delcom.ifs25034springboot.usecase.UserUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tes UI dengan Karibu Testing (framework/view dikecualikan dari JaCoCo, tetapi tetap diuji untuk elemen uji penting). */
class LoginViewTest {
    @BeforeEach
    void setUp() {
        Routes routes = new Routes();
        routes.getRoutes().add(LoginView.class);
        routes.getRoutes().add(RegisterView.class);
        MockVaadin.setup(routes);
    }

    @AfterEach
    void tearDown() {
        MockVaadin.tearDown();
    }

    @Test
    void loginFormExposesTestIds() {
        InMemoryUserRepository users = new InMemoryUserRepository();
        AuthSession session = new AuthSession(new AuthToken("sesi-uji"), new UserUseCase(users));
        UI.getCurrent().removeAll();
        UI.getCurrent().add(new LoginView(new AuthUseCase(users), session));
        assertEquals("login-username", _get(Input.class, spec -> spec.withId("login-username")).getId().orElseThrow());
        assertEquals("login-password", _get(Input.class, spec -> spec.withId("login-password")).getId().orElseThrow());
        assertEquals("login-submit", _get(NativeButton.class, spec -> spec.withId("login-submit")).getId().orElseThrow());
    }
}