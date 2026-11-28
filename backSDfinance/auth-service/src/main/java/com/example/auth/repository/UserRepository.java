package com.example.auth.repository;

import com.example.auth.model.User;
import com.example.common.model.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    List<User> findByRoleAndEnabledTrue(UserRole role);

    List<User> findByEnabledTrueOrderByUsernameAsc();

    List<User> findByEmailIgnoreCase(String email);

    @Query("SELECT u FROM User u WHERE :groupeId MEMBER OF u.groupeIds ORDER BY u.username")
    List<User> findByGroupeId(@Param("groupeId") Long groupeId);
}
