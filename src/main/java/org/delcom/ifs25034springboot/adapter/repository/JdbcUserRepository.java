package org.delcom.ifs25034springboot.adapter.repository;

import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.repository.IUserRepository;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

public class JdbcUserRepository extends JdbcRepository<User> implements IUserRepository {
    private static final String[] COLUMNS = {"username", "password_hash", "full_name", "role", "photo_path"};

    public JdbcUserRepository(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String table() {
        return "users";
    }

    @Override
    protected String[] columns() {
        return COLUMNS;
    }

    @Override
    protected Object[] params(User u) {
        return new Object[]{u.getUsername(), u.getPasswordHash(), u.getName(), u.getRole().name(), u.getPhotoPath()};
    }

    @Override
    protected RowMapper<User> mapper() {
        return (rs, row) -> {
            User u = new User();
            u.setId(rs.getInt("id"));
            u.setUsername(rs.getString("username"));
            u.setPasswordHash(rs.getString("password_hash"));
            u.setName(rs.getString("full_name"));
            u.setRole(Role.valueOf(rs.getString("role")));
            u.setPhotoPath(rs.getString("photo_path"));
            return u;
        };
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return jdbc.query("SELECT * FROM users WHERE username = ?", mapper(), username).stream().findFirst();
    }
}
