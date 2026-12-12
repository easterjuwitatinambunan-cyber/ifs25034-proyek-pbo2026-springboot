package org.delcom.ifs25034springboot.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.delcom.ifs25034springboot.TestData;
import org.delcom.ifs25034springboot.adapter.repository.InMemoryUserRepository;
import org.delcom.ifs25034springboot.domain.PasswordHasher;
import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25034springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25034springboot.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthAndUserUseCaseTest {
    private InMemoryUserRepository users;
    private AuthUseCase auth;
    private UserUseCase userUseCase;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        auth = new AuthUseCase(users);
        userUseCase = new UserUseCase(users);
    }

    @Test
    void registerAndLogin() {
        User u = auth.register("  Rina.K ", "rahasia12", " Rina Kusuma ");
        assertEquals("rina.k", u.getUsername());
        assertEquals("Rina Kusuma", u.getName());
        assertEquals(Role.USER, u.getRole());
        assertTrue(PasswordHasher.matches("rahasia12", u.getPasswordHash()));
        assertEquals(u.getId(), auth.login("RINA.K", "rahasia12").getId());
    }

    @Test
    void registerValidation() {
        assertThrows(ValidationException.class, () -> auth.register(null, "rahasia12", "N"));
        assertThrows(ValidationException.class, () -> auth.register("ab", "rahasia12", "N"));
        assertThrows(ValidationException.class, () -> auth.register("Spasi Nama", "rahasia12", "N"));
        assertThrows(ValidationException.class, () -> auth.register("rina", null, "N"));
        assertThrows(ValidationException.class, () -> auth.register("rina", "1234567", "N"));
        assertThrows(ValidationException.class, () -> auth.register("rina", "rahasia12", null));
        assertThrows(ValidationException.class, () -> auth.register("rina", "rahasia12", "  "));
        auth.register("rina", "rahasia12", "Rina");
        assertThrows(ValidationException.class, () -> auth.register("rina", "rahasia12", "Rina Lagi"));
    }

    @Test
    void loginFailures() {
        auth.register("rina", "rahasia12", "Rina");
        assertThrows(ValidationException.class, () -> auth.login(null, "rahasia12"));
        assertThrows(ValidationException.class, () -> auth.login("tidakada", "rahasia12"));
        assertThrows(ValidationException.class, () -> auth.login("rina", null));
        assertThrows(ValidationException.class, () -> auth.login("rina", "salah-salah"));
    }

    @Test
    void seedAdminIsIdempotent() {
        User a = auth.seedAdmin("admin", "admin", "Supervisor");
        User b = auth.seedAdmin("admin", "lain", "Lain");
        assertEquals(Role.ADMIN, a.getRole());
        assertEquals(a.getId(), b.getId());
        assertEquals(1, users.findAll().size());
        assertTrue(PasswordHasher.matches("admin", b.getPasswordHash()));
    }

    @Test
    void updateProfile() {
        User u = auth.register("rina", "rahasia12", "Rina");
        User same = auth.updateProfile(u.getId(), "Rina Baru", "", null);
        assertEquals("Rina Baru", same.getName());
        assertTrue(PasswordHasher.matches("rahasia12", same.getPasswordHash()));
        assertEquals(null, same.getPhotoPath());
        User same2 = auth.updateProfile(u.getId(), "Rina Baru", null, "/uploads/a.png");
        assertEquals("/uploads/a.png", same2.getPhotoPath());
        assertTrue(PasswordHasher.matches("rahasia12", same2.getPasswordHash()));
        User changed = auth.updateProfile(u.getId(), "Rina Baru", "sandibaru1", "/uploads/b.png");
        assertTrue(PasswordHasher.matches("sandibaru1", changed.getPasswordHash()));
        assertEquals("/uploads/b.png", changed.getPhotoPath());
        assertThrows(ValidationException.class, () -> auth.updateProfile(u.getId(), "  ", null, null));
        assertThrows(ValidationException.class, () -> auth.updateProfile(u.getId(), null, null, null));
        assertThrows(ValidationException.class, () -> auth.updateProfile(u.getId(), "Rina", "123", null));
        assertThrows(EntityNotFoundException.class, () -> auth.updateProfile(999, "Rina", null, null));
    }

    @Test
    void userUseCase() {
        User admin = auth.seedAdmin("admin", "admin", "Supervisor");
        User petugas = auth.register("rina", "rahasia12", "Rina");
        assertEquals(2, userUseCase.listUsers(admin).size());
        assertThrows(ForbiddenException.class, () -> userUseCase.listUsers(petugas));
        assertEquals("Rina", userUseCase.getById(petugas.getId()).getName());
        assertThrows(EntityNotFoundException.class, () -> userUseCase.getById(404));
        assertNotNull(TestData.user(1, Role.USER));
        assertFalse(TestData.user(1, Role.ADMIN).getRole() == Role.USER);
    }
}
