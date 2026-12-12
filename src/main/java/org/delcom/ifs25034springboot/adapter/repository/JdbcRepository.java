package org.delcom.ifs25034springboot.adapter.repository;

import org.delcom.ifs25034springboot.domain.entity.Identifiable;
import org.delcom.ifs25034springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25034springboot.domain.repository.IRepository;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.ArgumentPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

/** Basis repository JDBC (PostgreSQL saat runtime, H2 saat tes). Subclass hanya mendefinisikan tabel, kolom, dan pemetaan baris. */
public abstract class JdbcRepository<T extends Identifiable<Integer>> implements IRepository<T, Integer> {
    protected final JdbcTemplate jdbc;

    protected JdbcRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    protected abstract String table();

    protected abstract String[] columns();

    protected abstract Object[] params(T entity);

    protected abstract RowMapper<T> mapper();

    @Override
    public T save(T entity) {
        Object[] values = params(entity);
        if (entity.getId() == null) {
            String sql = "INSERT INTO " + table() + " (" + String.join(", ", columns()) + ") VALUES ("
                    + String.join(", ", Collections.nCopies(columns().length, "?")) + ")";
            KeyHolder keys = new GeneratedKeyHolder();
            jdbc.update(con -> {
                java.sql.PreparedStatement ps = con.prepareStatement(sql, new String[]{"id"});
                new ArgumentPreparedStatementSetter(values).setValues(ps);
                return ps;
            }, keys);
            entity.setId(keys.getKey().intValue());
            return entity;
        }
        String sql = "UPDATE " + table() + " SET " + String.join(" = ?, ", columns()) + " = ? WHERE id = ?";
        Object[] args = Arrays.copyOf(values, values.length + 1);
        args[values.length] = entity.getId();
        if (jdbc.update(sql, args) == 0) {
            throw new EntityNotFoundException("Data tidak ditemukan: " + table() + " #" + entity.getId());
        }
        return entity;
    }

    @Override
    public Optional<T> findById(Integer id) {
        List<T> rows = jdbc.query("SELECT * FROM " + table() + " WHERE id = ?", mapper(), id);
        return rows.stream().findFirst();
    }

    @Override
    public List<T> findAll() {
        return jdbc.query("SELECT * FROM " + table() + " ORDER BY id", mapper());
    }

    @Override
    public boolean deleteById(Integer id) {
        return jdbc.update("DELETE FROM " + table() + " WHERE id = ?", id) > 0;
    }
}
