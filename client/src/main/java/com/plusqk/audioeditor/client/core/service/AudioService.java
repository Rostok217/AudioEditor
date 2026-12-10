package com.plusqk.audioeditor.client.core.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.plusqk.audioeditor.client.config.AppConfig;
import com.plusqk.audioeditor.client.net.ApiClient;
import com.plusqk.audioeditor.common.dto.ExportResponseDTO;
import com.plusqk.audioeditor.common.dto.SegmentDTO;

import java.io.File;
import java.util.Map;

public class AudioService {
    private final ApiClient api = ApiClient.getInstance();
    private final ObjectMapper mapper = AppConfig.get().getObjectMapper();

    public SegmentDTO importAudio(Long trackId, File file) throws Exception {
        String jsonResponse = api.postMultipart("/segments/import/" + trackId, Map.of(), file);
        return mapper.readValue(jsonResponse, SegmentDTO.class);
    }

    public ExportResponseDTO exportAudio(Long userId, Long projectId, String trackName, String format, File wavFile) throws Exception {
        String response = api.postMultipart(
                "/export",
                Map.of(
                        "userId", String.valueOf(userId),
                        "projectId", String.valueOf(projectId),
                        "trackName", trackName,
                        "format", format
                ),
                wavFile
        );
        return mapper.readValue(response, ExportResponseDTO.class);
    }

    public void downloadFile(String serverPath, File destination) throws Exception {
        api.downloadFile(serverPath, destination);
    }
}