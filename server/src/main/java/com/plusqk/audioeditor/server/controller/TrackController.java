package com.plusqk.audioeditor.server.controller;

import com.plusqk.audioeditor.common.dto.NameRequest;
import com.plusqk.audioeditor.common.dto.TrackDTO;
import com.plusqk.audioeditor.server.mapper.TrackMapper;
import com.plusqk.audioeditor.server.service.TrackService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class TrackController {

    private final TrackService trackService;
    private final TrackMapper trackMapper;

    public TrackController(TrackService trackService, TrackMapper trackMapper) {
        this.trackService = trackService;
        this.trackMapper = trackMapper;
    }

    @GetMapping("/projects/{projectId}/tracks")
    public ResponseEntity<List<TrackDTO>> getTracksByProject(@PathVariable Long projectId) {
        var tracks = trackService.getTracksByProject(projectId);
        return ResponseEntity.ok(tracks.stream()
                .map(trackMapper::toDto)
                .collect(Collectors.toList()));
    }

    @PostMapping("/projects/{projectId}/tracks")
    public ResponseEntity<TrackDTO> createTrack(@PathVariable Long projectId, @RequestBody NameRequest req) {
        var newTrack = trackService.createTrack(projectId, req.name());
        return ResponseEntity.ok(trackMapper.toDto(newTrack));
    }

    @DeleteMapping("/tracks/{trackId}")
    public ResponseEntity<?> deleteTrack(@PathVariable Long trackId) {
        String result = trackService.deleteTrack(trackId);
        if ("Replaced".equals(result)) {
            return ResponseEntity.ok().body("Replaced");
        }
        return ResponseEntity.ok().build();
    }

    @PutMapping("/tracks/{trackId}")
    public ResponseEntity<TrackDTO> updateTrack(@PathVariable Long trackId,
                                                @RequestParam(required = false) Double volume,
                                                @RequestParam(required = false) String name) {
        var updated = trackService.updateTrack(trackId, volume, name);
        return ResponseEntity.ok(trackMapper.toDto(updated));
    }
}