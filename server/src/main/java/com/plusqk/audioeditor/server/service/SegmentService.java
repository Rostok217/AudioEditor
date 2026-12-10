package com.plusqk.audioeditor.server.service;

import com.plusqk.audioeditor.server.model.SegmentEntity;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface SegmentService {
    SegmentEntity importAudio(Long trackId, MultipartFile file);
    List<SegmentEntity> getSegmentsByTrack(Long trackId);
    void deleteSegment(Long segmentId);
    void updateSegmentAudio(Long segmentId, MultipartFile file);
}