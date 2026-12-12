package org.delcom.ifs25034springboot.adapter.repository;

import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.repository.IUserRepository;
import java.util.Optional;

public class InMemoryUserRepository extends InMemoryRepository<User> implements IUserRepository {
    @Override
    public synchronized Optional<User> findByUsername(String username) {
        return store.values().stream().filter(u -> u.getUsername().equals(username)).findFirst();
    }
}
