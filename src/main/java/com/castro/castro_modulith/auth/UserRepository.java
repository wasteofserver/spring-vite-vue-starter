package com.castro.castro_modulith.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<CastroUser, Long> {

    Optional<CastroUser> findByUsername(String username);

    Optional<CastroUser> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

}
