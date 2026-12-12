package org.delcom.ifs25034springboot.framework.auth;

import org.delcom.ifs25034springboot.domain.AuthToken;
import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.usecase.UserUseCase;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalInt;
import org.springframework.stereotype.Component;

/**
 * Sesi login: VaadinSession (bertahan setelah refresh) ditambah cookie HttpOnly bertanda tangan HMAC untuk memulihkan sesi.
 * LOGGED_OUT_KEY mencegah login otomatis kembali setelah pengguna menekan Keluar.
 */
@Component
public class AuthSession {
    static final String USER_KEY = "smartekyc.current-user";
    static final String LOGGED_OUT_KEY = "smartekyc.logged-out";
    static final String COOKIE_NAME = "SMARTEKYC_AUTH";
    static final Duration COOKIE_TTL = Duration.ofDays(7);

    private final AuthToken tokens;
    private final UserUseCase users;

    public AuthSession(AuthToken tokens, UserUseCase users) {
        this.tokens = tokens;
        this.users = users;
    }

    public void login(User user) {
        VaadinSession session = VaadinSession.getCurrent();
        session.setAttribute(USER_KEY, user);
        session.setAttribute(LOGGED_OUT_KEY, null);
        String token = tokens.issue(user.getId(), Instant.now().plus(COOKIE_TTL).getEpochSecond());
        writeCookie(token, (int) COOKIE_TTL.getSeconds());
    }

    public Optional<User> current() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return Optional.empty();
        }
        User user = (User) session.getAttribute(USER_KEY);
        if (user == null && session.getAttribute(LOGGED_OUT_KEY) == null) {
            user = restoreFromCookie();
            if (user != null) {
                session.setAttribute(USER_KEY, user);
            }
        }
        return Optional.ofNullable(user);
    }

    public User require() {
        return current().orElseThrow(() -> new IllegalStateException("Belum login"));
    }

    public boolean isLoggedIn() {
        return current().isPresent();
    }

    public boolean isAdmin() {
        return current().map(u -> u.getRole() == Role.ADMIN).orElse(false);
    }

    public void logout() {
        VaadinSession session = VaadinSession.getCurrent();
        session.setAttribute(USER_KEY, null);
        session.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
        writeCookie("", 0);
        UI.getCurrent().getPage().setLocation("/login");
        session.getSession().invalidate();
    }

    private User restoreFromCookie() {
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request == null || request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                OptionalInt id = tokens.verify(cookie.getValue(), Instant.now().getEpochSecond());
                if (id.isPresent()) {
                    try {
                        return users.getById(id.getAsInt());
                    } catch (DomainException e) {
                        return null;
                    }
                }
            }
        }
        return null;
    }

    private void writeCookie(String value, int maxAgeSeconds) {
        VaadinResponse response = VaadinService.getCurrentResponse();
        if (response == null) {
            return;
        }
        Cookie cookie = new Cookie(COOKIE_NAME, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(maxAgeSeconds);
        VaadinRequest request = VaadinService.getCurrentRequest();
        cookie.setSecure(request != null && request.isSecure());
        response.addCookie(cookie);
    }
}
