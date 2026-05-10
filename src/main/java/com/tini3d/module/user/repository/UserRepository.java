package com.tini3d.module.user.repository;

import com.tini3d.module.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    @Query("""
            SELECT u FROM User u
             WHERE :search IS NULL
                OR LOWER(u.name)  LIKE LOWER(CONCAT('%', :search, '%'))
                OR (u.email IS NOT NULL AND LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
                OR (u.phone IS NOT NULL AND       u.phone  LIKE             CONCAT('%', :search, '%'))
            """)
    Page<User> search(@Param("search") String search, Pageable pageable);
}
