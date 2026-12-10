package com.plusqk.audioeditor.client.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.plusqk.audioeditor.client.config.AppConfig;
import com.plusqk.audioeditor.client.model.ProjectTrack;
import com.plusqk.audioeditor.client.model.composite.*;
import com.plusqk.audioeditor.client.net.ApiClient;
import com.plusqk.audioeditor.client.util.PcmUtils;
import com.plusqk.audioeditor.common.dto.FullProjectDTO;
import com.plusqk.audioeditor.common.dto.SegmentDTO;
import com.plusqk.audioeditor.common.dto.TrackDTO;

import javax.sound.sampled.AudioFormat;
import java.io.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class ProjectService {
    private final ApiClient api = ApiClient.getInstance();
    private final ObjectMapper mapper = AppConfig.get().getObjectMapper();

    public record LoadedProjectData(AudioProject audioProject, List<ProjectTrack> uiTracks) {}

    public CompletableFuture<Integer> saveProject(AudioProject project) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                int savedCount = 0;
                for (AudioComponent t : project.getChildren()) {
                    if (t instanceof AudioTrack track) {
                        for (AudioComponent s : track.getChildren()) {
                            if (s instanceof AudioSegment seg) {
                                if (seg.getId() > 0) {
                                    File temp = File.createTempFile("save-" + seg.getName(), ".wav");
                                    seg.exportTo(temp, "wav");
                                    api.postMultipart("/segments/" + seg.getId() + "/upload", Map.of(), temp);
                                    temp.delete();
                                    savedCount++;
                                }
                            }
                        }
                    }
                }
                return savedCount;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    public CompletableFuture<LoadedProjectData> loadProject(long projectId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String json = api.get("/projects/" + projectId);
                FullProjectDTO dto = mapper.readValue(json, FullProjectDTO.class);

                AudioProject reconstructed = new AudioProject(dto.projectName());
                List<ProjectTrack> uiTracks = new ArrayList<>();

                if (dto.tracks() != null) {
                    for (TrackDTO tDto : dto.tracks()) {
                        AudioTrack audioTrack = new AudioTrack(tDto.name());
                        audioTrack.setVolume(tDto.volume());
                        uiTracks.add(new ProjectTrack(tDto.id(), tDto.name(), tDto.order()));

                        if (tDto.segments() != null) {
                            for (SegmentDTO sDto : tDto.segments()) {
                                if (sDto.wavPath() != null && !sDto.wavPath().isBlank()) {
                                    File tempWav = File.createTempFile("restored-", "_" + sDto.name());
                                    api.downloadFile(sDto.wavPath(), tempWav);
                                    AudioFormat[] fmt = new AudioFormat[1];
                                    float[][] samples = PcmUtils.readWavStereo(tempWav, fmt);
                                    AudioSegment seg = new AudioSegment(sDto.name(), samples, fmt[0]);
                                    seg.setId(sDto.id());
                                    audioTrack.add(seg);
                                    tempWav.delete();
                                }
                            }
                        }
                        reconstructed.add(audioTrack);
                    }
                }
                return new LoadedProjectData(reconstructed, uiTracks);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

}