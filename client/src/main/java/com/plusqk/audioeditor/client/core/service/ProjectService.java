package com.plusqk.audioeditor.client.core.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.plusqk.audioeditor.client.config.AppConfig;
import com.plusqk.audioeditor.client.net.ApiClient;
import com.plusqk.audioeditor.common.dto.CreateProjectRequest;
import com.plusqk.audioeditor.common.dto.NameRequest;
import com.plusqk.audioeditor.common.dto.ProjectResponse;

import java.util.List;

public class ProjectService {
    private final ApiClient api = ApiClient.getInstance();
    private final ObjectMapper mapper = AppConfig.get().getObjectMapper();

    public List<ProjectResponse> getUserProjects(Long userId) throws Exception {
        String json = api.get("/projects/by-user/" + userId);
        return mapper.readValue(json, new TypeReference<>() {});
    }

    public ProjectResponse createProject(Long userId, String name) throws Exception {
        CreateProjectRequest req = new CreateProjectRequest(userId, name);
        String resp = api.postJson("/projects", req);
        return mapper.readValue(resp, ProjectResponse.class);
    }

    public void renameProject(Long projectId, String newName) throws Exception {
        NameRequest req = new NameRequest(newName);
        api.putJson("/projects/" + projectId, req);
    }

    public void deleteProject(Long projectId) throws Exception {
        api.delete("/projects/" + projectId);
    }
}