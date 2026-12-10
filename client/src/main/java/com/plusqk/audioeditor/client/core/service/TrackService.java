package com.plusqk.audioeditor.client.core.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.plusqk.audioeditor.client.config.AppConfig;
import com.plusqk.audioeditor.client.net.ApiClient;
import com.plusqk.audioeditor.common.dto.NameRequest;
import com.plusqk.audioeditor.common.dto.TrackDTO;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class TrackService {
    private final ApiClient api = ApiClient.getInstance();
    private final ObjectMapper mapper = AppConfig.get().getObjectMapper();

    public List<TrackDTO> getTracks(Long projectId) throws Exception {
        String resp = api.get("/projects/" + projectId + "/tracks");
        return mapper.readValue(resp, new TypeReference<>() {});
    }

    public TrackDTO createTrack(Long projectId, String name) throws Exception {
        NameRequest req = new NameRequest(name);
        String url = "/projects/" + projectId + "/tracks";
        String resp = api.postJson(url, req);
        return mapper.readValue(resp, TrackDTO.class);
    }

    public void renameTrack(Long trackId, String newName) throws Exception {
        String encodedName = URLEncoder.encode(newName, StandardCharsets.UTF_8);
        api.put("/tracks/" + trackId + "?name=" + encodedName);
    }

    public void updateVolume(Long trackId, double volume) throws Exception {
        api.put("/tracks/" + trackId + "?volume=" + volume);
    }
    public String deleteTrack(Long trackId) throws Exception {
        return api.delete("/tracks/" + trackId);
    }
}