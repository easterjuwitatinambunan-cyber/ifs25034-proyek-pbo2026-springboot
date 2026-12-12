package org.delcom.ifs25034springboot.domain.repository;

import org.delcom.ifs25034springboot.domain.entity.Identifiable;
import java.util.List;
import java.util.Optional;

/** Port generik. Implementasi: InMemory (unit test) dan JDBC (runtime). */
public interface IRepository<T extends Identifiable<ID>, ID> {
    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    boolean deleteById(ID id);
}
