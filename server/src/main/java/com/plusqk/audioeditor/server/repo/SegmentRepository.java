package com.plusqk.audioeditor.server.repo;

import com.plusqk.audioeditor.server.model.SegmentEntity;
import com.plusqk.audioeditor.server.model.TrackEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SegmentRepository extends JpaRepository<SegmentEntity, Long> {

    List<SegmentEntity> findByTrackOrderByStartTimeSecAsc(TrackEntity track);
}