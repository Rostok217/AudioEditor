package com.plusqk.audioeditor.server.service;

import com.plusqk.audioeditor.server.model.TrackEntity;
import java.util.List;

public interface TrackService {
    List<TrackEntity> getTracksByProject(Long projectId);
    TrackEntity createTrack(Long projectId, String name);
    String deleteTrack(Long trackId);
    TrackEntity updateTrack(Long trackId, Double volume, String name);
}