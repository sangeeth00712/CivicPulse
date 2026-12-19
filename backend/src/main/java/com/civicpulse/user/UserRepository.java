package com.civicpulse.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.department WHERE LOWER(u.email) = LOWER(:email)")
    Optional<User> findByEmailWithDepartment(@Param("email") String email);

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.department WHERE u.id = :id")
    Optional<User> findByIdWithDepartment(@Param("id") Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole(Role role);

    @Query("""
            SELECT u FROM User u LEFT JOIN FETCH u.department
            WHERE u.role = :role
              AND (:departmentId IS NULL OR u.department.id = :departmentId)
              AND (:active IS NULL OR u.active = :active)
            ORDER BY u.fullName ASC
            """)
    List<User> findWorkersFiltered(@Param("role") Role role,
                                   @Param("departmentId") Long departmentId,
                                   @Param("active") Boolean active);

    List<User> findByRoleAndActiveTrue(Role role);
}
