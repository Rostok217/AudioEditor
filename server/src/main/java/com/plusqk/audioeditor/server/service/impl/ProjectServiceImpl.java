package com.plusqk.audioeditor.server.service.impl;

import com.plusqk.audioeditor.server.exception.AlreadyExistsException;
import com.plusqk.audioeditor.server.exception.BadRequestException;
import com.plusqk.audioeditor.server.exception.NotFoundException;
import com.plusqk.audioeditor.server.model.AppUser;
import com.plusqk.audioeditor.server.model.ProjectEntity;
import com.plusqk.audioeditor.server.repo.AppUserRepository;
import com.plusqk.audioeditor.server.repo.ProjectRepository;
import com.plusqk.audioeditor.server.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepo;
    private final AppUserRepository userRepo;

    public ProjectServiceImpl(ProjectRepository projectRepo, AppUserRepository userRepo) {
        this.projectRepo = projectRepo;
        this.userRepo = userRepo;
    }

    @Override
    @Transactional
    public ProjectEntity createProject(Long userId, String projectName) {
        if (projectName == null || projectName.trim().isEmpty()) {
            throw new BadRequestException("Project name cannot be empty");
        }
        String trimmedName = projectName.trim();

        AppUser user = userRepo.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found: id=" + userId));

        if (projectRepo.existsByProjectNameAndUser(trimmedName, user)) {
            throw new AlreadyExistsException(
                    "Project with name '" + trimmedName + "' already exists for this user"
            );
        }

        ProjectEntity project = new ProjectEntity(trimmedName, user);
        return projectRepo.save(project);
    }

    @Override
    public List<ProjectEntity> listByUser(Long userId) {
        AppUser user = userRepo.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found: id=" + userId));
        return projectRepo.findByUser(user);
    }

    @Override
    public ProjectEntity getProject(Long projectId) {
        return projectRepo.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found: id=" + projectId));
    }

    @Override
    @Transactional
    public void deleteProject(Long projectId) {
        if (!projectRepo.existsById(projectId)) {
            throw new NotFoundException("Project not found: id=" + projectId);
        }
        projectRepo.deleteById(projectId);
    }

    @Override
    @Transactional
    public ProjectEntity renameProject(Long projectId, String newName) {
        if (newName == null || newName.trim().isEmpty()) {
            throw new BadRequestException("Name cannot be empty");
        }
        String trimmedName = newName.trim();

        ProjectEntity project = getProject(projectId);
        AppUser user = project.getUser();

        if (!trimmedName.equals(project.getProjectName())
                && projectRepo.existsByProjectNameAndUser(trimmedName, user)) {
            throw new AlreadyExistsException(
                    "Project with name '" + trimmedName + "' already exists for this user"
            );
        }

        project.setProjectName(trimmedName);
        return projectRepo.save(project);
    }
}
