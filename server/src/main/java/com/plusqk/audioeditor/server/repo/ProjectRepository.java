package com.plusqk.audioeditor.server.repo;

import com.plusqk.audioeditor.server.model.ProjectEntity;
import com.plusqk.audioeditor.server.model.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProjectRepository extends JpaRepository<ProjectEntity, Long> {
    List<ProjectEntity> findByUser(AppUser user);
    boolean existsByProjectNameAndUser(String projectName, AppUser user);
}