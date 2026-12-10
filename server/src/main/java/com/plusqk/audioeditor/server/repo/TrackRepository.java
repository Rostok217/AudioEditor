package com.plusqk.audioeditor.server.repo;

import com.plusqk.audioeditor.server.model.ProjectEntity;
import com.plusqk.audioeditor.server.model.TrackEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TrackRepository extends JpaRepository<TrackEntity, Long> {

    List<TrackEntity> findByProjectOrderByTrackOrderAsc(ProjectEntity project);
    @Query("select coalesce(max(t.trackOrder), 0) + 1 from TrackEntity t where t.project = :project")
    int nextOrderForProject(@Param("project") ProjectEntity project);
    long countByProject(ProjectEntity project);
    boolean existsByProjectAndTrackName(ProjectEntity project, String trackName);
}
