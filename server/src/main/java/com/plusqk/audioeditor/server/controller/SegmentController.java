package com.plusqk.audioeditor.server.controller;

import com.plusqk.audioeditor.common.dto.SegmentDTO;
import com.plusqk.audioeditor.server.mapper.SegmentMapper;
import com.plusqk.audioeditor.server.service.SegmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/segments")
public class SegmentController {

    private final SegmentService segmentService;
    private final SegmentMapper segmentMapper;

    public SegmentController(SegmentService segmentService, SegmentMapper segmentMapper) {
        this.segmentService = segmentService;
        this.segmentMapper = segmentMapper;
    }

    @PostMapping("/import/{trackId}")
    public ResponseEntity<SegmentDTO> importAudio(@PathVariable Long trackId,
                                                  @RequestParam("file") MultipartFile file) {
        var segment = segmentService.importAudio(trackId, file);
        return ResponseEntity.ok(segmentMapper.toDto(segment));
    }

    @PostMapping("/{id}/upload")
    public ResponseEntity<String> updateSegmentAudio(@PathVariable Long id,
                                                     @RequestParam("file") MultipartFile file) {
        segmentService.updateSegmentAudio(id, file);
        return ResponseEntity.ok("Saved");
    }

    @GetMapping("/by-track/{trackId}")
    public ResponseEntity<List<SegmentDTO>> byTrack(@PathVariable Long trackId) {
        var segments = segmentService.getSegmentsByTrack(trackId);
        return ResponseEntity.ok(segments.stream()
                .map(segmentMapper::toDto)
                .collect(Collectors.toList()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        segmentService.deleteSegment(id);
        return ResponseEntity.ok().build();
    }
}