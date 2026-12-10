package com.plusqk.audioeditor.server.controller;

import com.plusqk.audioeditor.common.dto.CreateProjectRequest;
import com.plusqk.audioeditor.common.dto.FullProjectDTO;
import com.plusqk.audioeditor.common.dto.NameRequest;
import com.plusqk.audioeditor.common.dto.ProjectResponse;
import com.plusqk.audioeditor.server.mapper.ProjectMapper;
import com.plusqk.audioeditor.server.service.ProjectService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectMapper projectMapper;

    public ProjectController(ProjectService projectService, ProjectMapper projectMapper) {
        this.projectService = projectService;
        this.projectMapper = projectMapper;
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> create(@RequestBody CreateProjectRequest req) {
        var project = projectService.createProject(req.userId(), req.projectName());
        return ResponseEntity.ok(projectMapper.toProjectResponse(project));
    }

    @GetMapping("/by-user/{userId}")
    public ResponseEntity<List<ProjectResponse>> byUser(@PathVariable("userId") Long userId) {
        var projects = projectService.listByUser(userId);
        return ResponseEntity.ok(projects.stream()
                .map(projectMapper::toProjectResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/{projectId}")
    public ResponseEntity<FullProjectDTO> get(@PathVariable("projectId") Long projectId) {
        var project = projectService.getProject(projectId);
        return ResponseEntity.ok(projectMapper.toFullProjectDTO(project));
    }

    @DeleteMapping("/{projectId}")
    public ResponseEntity<Void> deleteProject(@PathVariable Long projectId) {
        projectService.deleteProject(projectId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{projectId}")
    public ResponseEntity<ProjectResponse> renameProject(@PathVariable Long projectId,
                                                         @RequestBody NameRequest req) {
        var project = projectService.renameProject(projectId, req.name());
        return ResponseEntity.ok(projectMapper.toProjectResponse(project));
    }
}