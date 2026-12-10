package com.plusqk.audioeditor.server.repo;
import com.plusqk.audioeditor.server.model.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUserEmail(String email);
}