package com.nhauyen.flower.repository;

import com.nhauyen.flower.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    User findByUsername(String username);

    User findByEmail(String email);

    User findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    User findByResetPasswordToken(String token);
}
