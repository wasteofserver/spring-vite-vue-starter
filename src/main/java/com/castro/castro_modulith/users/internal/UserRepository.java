package com.castro.castro_modulith.users.internal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<CastroUser, Long> {

    Optional<CastroUser> findByUsername(String username);

    Optional<CastroUser> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    List<CastroUser> findAllByOrderByUsernameAsc();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE users
            SET enabled = 0
            WHERE id = :id
              AND enabled = 1
              AND (
                  UPPER(REPLACE(role, 'ROLE_', '')) <> 'ADMIN'
                  OR EXISTS (
                      SELECT 1
                      FROM users remaining_admin
                      WHERE remaining_admin.enabled = 1
                        AND UPPER(REPLACE(remaining_admin.role, 'ROLE_', '')) = 'ADMIN'
                        AND remaining_admin.id <> :id
                  )
              )
            """, nativeQuery = true)
    int disableUnlessLastEnabledAdmin(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE users
        SET enabled = 1
        WHERE id = :id
          AND enabled = 0
        """, nativeQuery = true)
    int enableById(@Param("id") Long id);

}
