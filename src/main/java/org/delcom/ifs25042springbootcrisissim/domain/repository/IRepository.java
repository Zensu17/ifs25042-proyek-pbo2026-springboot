package org.delcom.ifs25042springbootcrisissim.domain.repository;

import java.util.List;
import java.util.Optional;

public interface IRepository<T, K> {

    T save(T entity);

    Optional<T> findById(K id);

    List<T> findAll();

    void deleteById(K id);
}

