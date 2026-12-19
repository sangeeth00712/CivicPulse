package com.civicpulse.department;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    @Query("SELECT c FROM Category c JOIN FETCH c.defaultDepartment WHERE c.active = true ORDER BY c.name ASC")
    List<Category> findAllActiveWithDepartment();

    @Query("SELECT c FROM Category c JOIN FETCH c.defaultDepartment WHERE c.id = :id")
    Optional<Category> findByIdWithDepartment(@Param("id") Long id);

    @Query("SELECT c FROM Category c JOIN FETCH c.defaultDepartment WHERE UPPER(c.code) = UPPER(:code)")
    Optional<Category> findByCodeWithDepartment(@Param("code") String code);
}
