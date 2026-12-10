package com.plusqk.audioeditor.server.service.impl;

import com.plusqk.audioeditor.server.exception.AlreadyExistsException;
import com.plusqk.audioeditor.server.exception.BadRequestException;
import com.plusqk.audioeditor.server.exception.NotFoundException;
import com.plusqk.audioeditor.server.model.ProjectEntity;
import com.plusqk.audioeditor.server.model.TrackEntity;
import com.plusqk.audioeditor.server.repo.ProjectRepository;
import com.plusqk.audioeditor.server.repo.TrackRepository;
import com.plusqk.audioeditor.server.service.TrackService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TrackServiceImpl implements TrackService {

    private static final int MAX_TRACKS = 32;

    private final TrackRepository trackRepo;
    private final ProjectRepository projectRepo;

    public TrackServiceImpl(TrackRepository trackRepo, ProjectRepository projectRepo) {
        this.trackRepo = trackRepo;
        this.projectRepo = projectRepo;
    }

    @Override
    public List<TrackEntity> getTracksByProject(Long projectId) {
        ProjectEntity project = projectRepo.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));
        return trackRepo.findByProjectOrderByTrackOrderAsc(project);
    }

    @Override
    @Transactional
    public TrackEntity createTrack(Long projectId, String name) {
        ProjectEntity project = projectRepo.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));

        long currentCount = trackRepo.countByProject(project);
        if (currentCount >= MAX_TRACKS) {
            throw new BadRequestException(
                    "Track limit reached (" + MAX_TRACKS + "). Cannot create more."
            );
        }

        int nextOrder = trackRepo.nextOrderForProject(project);
        String baseName = (name == null || name.isBlank())
                ? "Track " + nextOrder
                : name.trim();

        if (trackRepo.existsByProjectAndTrackName(project, baseName)) {
            throw new AlreadyExistsException(
                    "Track with name '" + baseName + "' already exists in this project"
            );
        }

        TrackEntity newTrack = new TrackEntity(project, baseName, nextOrder);
        return trackRepo.save(newTrack);
    }

    @Override
    @Transactional
    public String deleteTrack(Long trackId) {
        TrackEntity track = trackRepo.findById(trackId)
                .orElseThrow(() -> new NotFoundException("Track not found"));

        trackRepo.delete(track);
        return "Deleted";
    }

    @Override
    @Transactional
    public TrackEntity updateTrack(Long trackId, Double volume, String name) {
        TrackEntity track = trackRepo.findById(trackId)
                .orElseThrow(() -> new NotFoundException("Track not found"));

        if (volume != null) {
            track.setVolume(volume);
        }

        if (name != null && !name.isBlank()) {
            String trimmed = name.trim();
            ProjectEntity project = track.getProject();
            if (!trimmed.equals(track.getTrackName())
                    && trackRepo.existsByProjectAndTrackName(project, trimmed)) {
                throw new AlreadyExistsException(
                        "Track with name '" + trimmed + "' already exists in this project"
                );
            }

            track.setTrackName(trimmed);
        }

        return trackRepo.save(track);
    }
}
