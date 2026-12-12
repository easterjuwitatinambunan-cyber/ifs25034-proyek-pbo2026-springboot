package org.delcom.ifs25034springboot.usecase;

import org.delcom.ifs25034springboot.domain.PasswordHasher;
import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25034springboot.domain.exception.ValidationException;
import org.delcom.ifs25034springboot.domain.repository.IUserRepository;

public class AuthUseCase {
    private final IUserRepository users;

    public AuthUseCase(IUserRepository users) {
        this.users = users;
    }

    public User register(String username, String password, String name) {
        String uname = username == null ? "" : username.trim().toLowerCase();
        if (!uname.matches("[a-z0-9._]{3,30}")) {
            throw new ValidationException("Username 3-30 karakter: huruf kecil, angka, titik, atau garis bawah");
        }
        if (password == null || password.length() < 8) {
            throw new ValidationException("Password minimal 8 karakter");
        }
        if (name == null || name.isBlank()) {
            throw new ValidationException("Nama wajib diisi");
        }
        if (users.findByUsername(uname).isPresent()) {
            throw new ValidationException("Username sudah dipakai");
        }
        User user = new User();
        user.setUsername(uname);
        user.setPasswordHash(PasswordHasher.hash(password));
        user.setName(name.trim());
        user.setRole(Role.USER);
        return users.save(user);
    }

    public User login(String username, String password) {
        String uname = username == null ? "" : username.trim().toLowerCase();
        User user = users.findByUsername(uname).orElse(null);
        if (user == null || password == null || !PasswordHasher.matches(password, user.getPasswordHash())) {
            throw new ValidationException("Username atau password salah");
        }
        return user;
    }

    /** Membuat admin dari ROOT_USERNAME/ROOT_PASSWORD bila belum ada. Aman dipanggil berulang. */
    public User seedAdmin(String username, String password, String name) {
        return users.findByUsername(username).orElseGet(() -> {
            User admin = new User();
            admin.setUsername(username);
            admin.setPasswordHash(PasswordHasher.hash(password));
            admin.setName(name);
            admin.setRole(Role.ADMIN);
            return users.save(admin);
        });
    }

    /** newPassword kosong = tidak diganti; photoPath null = foto tidak diubah. */
    public User updateProfile(int userId, String name, String newPassword, String photoPath) {
        User user = users.findById(userId).orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan"));
        if (name == null || name.isBlank()) {
            throw new ValidationException("Nama wajib diisi");
        }
        user.setName(name.trim());
        if (newPassword != null && !newPassword.isEmpty()) {
            if (newPassword.length() < 8) {
                throw new ValidationException("Password minimal 8 karakter");
            }
            user.setPasswordHash(PasswordHasher.hash(newPassword));
        }
        if (photoPath != null) {
            user.setPhotoPath(photoPath);
        }
        return users.save(user);
    }
}
