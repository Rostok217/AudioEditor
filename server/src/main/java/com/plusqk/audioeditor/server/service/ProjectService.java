package com.plusqk.audioeditor.server.service;

import com.plusqk.audioeditor.server.model.ProjectEntity;
import java.util.List;

public interface ProjectService {
    ProjectEntity createProject(Long userId, String projectName);
    List<ProjectEntity> listByUser(Long userId);
    ProjectEntity getProject(Long projectId);
    void deleteProject(Long projectId);
    ProjectEntity renameProject(Long projectId, String newName);
}