package com.apimonitor.auth;
import java.time.Instant;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    @Modifying
    @Query("delete from User u where u.guest = true and u.createdAt < :cutoff")
    int deleteExpiredGuests(@Param("cutoff") Instant cutoff);
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}