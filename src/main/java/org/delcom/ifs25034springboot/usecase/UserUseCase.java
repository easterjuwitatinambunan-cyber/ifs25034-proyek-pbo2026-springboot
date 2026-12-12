package org.delcom.ifs25034springboot.usecase;

import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25034springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25034springboot.domain.repository.IUserRepository;
import java.util.List;

public class UserUseCase {
    private final IUserRepository users;

    public UserUseCase(IUserRepository users) {
        this.users = users;
    }

    public List<User> listUsers(User actor) {
        if (actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Hanya admin yang dapat melihat daftar pengguna");
        }
        return users.findAll();
    }

    public User getById(int id) {
        return users.findById(id).orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan"));
    }
}
