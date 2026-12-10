package com.plusqk.audioeditor.client.core.controller;

import com.plusqk.audioeditor.client.core.observer.AudioEditor;
import com.plusqk.audioeditor.client.core.event.EditorEvent;
import com.plusqk.audioeditor.client.core.event.EditorEventType;
import com.plusqk.audioeditor.client.core.mediator.AbstractColleague;
import com.plusqk.audioeditor.client.core.service.AudioService;
import com.plusqk.audioeditor.client.core.service.TrackService;
import com.plusqk.audioeditor.client.model.ProjectTrack;
import com.plusqk.audioeditor.client.model.composite.*;
import com.plusqk.audioeditor.client.state.EditorContext;
import com.plusqk.audioeditor.client.util.PcmUtils;
import com.plusqk.audioeditor.common.dto.SegmentDTO;
import com.plusqk.audioeditor.common.dto.TrackDTO;
import javafx.application.Platform;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import javax.sound.sampled.AudioFormat;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ImportModule extends AbstractColleague {

    private final EditorContext ctx;
    private final AudioService audioService;
    private final TrackService trackService;

    private static final long MAX_FILE_SIZE_BYTES = 50 * 1024 * 1024;
    private static final String NEW_TRACK_OPTION = "<Create New Track>";

    public ImportModule(EditorContext ctx) {
        this.ctx = ctx;
        this.audioService = new AudioService();
        this.trackService = new TrackService();
    }

    @Override
    public String key() { return "Import"; }

    @Override
    public void receive(EditorEvent e) {
        if (e.type != EditorEventType.IMPORT_REQUEST) return;
        onImportRequest();
    }

    private void onImportRequest() {
        try {
            if (ctx.getProject() == null || ctx.getProject().id <= 0) {
                ctx.alertWarn("First select or create a project.");
                return;
            }

            Stage stage = ctx.getStage();
            FileChooser fc = new FileChooser();
            fc.setTitle("Select Audio File");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Audio Files", "*.wav", "*.mp3", "*.flac", "*.ogg"));
            File selectedFile = fc.showOpenDialog(stage);

            if (selectedFile == null) return;

            if (selectedFile.length() > MAX_FILE_SIZE_BYTES) {
                ctx.alertError("Error: File is too large (>50MB).");
                return;
            }

            List<String> trackNames = new ArrayList<>();
            trackNames.add(NEW_TRACK_OPTION);
            trackNames.addAll(getTrackNamesFromPane());

            ChoiceDialog<String> dialog = new ChoiceDialog<>(trackNames.get(0), trackNames);
            dialog.setHeaderText("Select Destination Track");
            dialog.setContentText("Track:");
            String selection = dialog.showAndWait().orElse(null);

            if (selection == null) return;

            ctx.toast("Processing...");

            new Thread(() -> {
                try {
                    long targetTrackId;
                    String targetTrackName;
                    boolean isNewTrack = false;

                    if (selection.equals(NEW_TRACK_OPTION)) {
                        isNewTrack = true;
                        String newTrackName = "Track " + (getTrackNamesFromPane().size() + 1);
                        TrackDTO newTrackDto = trackService.createTrack(ctx.getProject().id, newTrackName);

                        targetTrackId = newTrackDto.id();
                        targetTrackName = newTrackName;
                        System.out.println("Created new track ID: " + targetTrackId);

                    } else {
                        targetTrackId = findTrackIdByName(selection);
                        targetTrackName = selection;
                    }

                    if (targetTrackId == -1) throw new RuntimeException("Track ID error");
                    SegmentDTO dto = audioService.importAudio(targetTrackId, selectedFile);

                    if (isNewTrack) {
                        final long newId = targetTrackId;
                        final String newName = targetTrackName;

                        Platform.runLater(() -> {
                            AudioProject project = ctx.getAudioProject();
                            if (project != null) {
                                AudioTrack newAudioTrack = new AudioTrack(newName);
                                project.add(newAudioTrack);
                            }

                            List<ProjectTrack> tracks = ctx.getTrackCache().get(ctx.getProject().id);
                            if (tracks != null) {
                                tracks.add(new ProjectTrack(newId, newName, tracks.size()));
                            }

                            AudioEditor.getInstance().notifyObservers(
                                    new EditorEvent(EditorEventType.TRACKS_REFRESH_REQUEST)
                                            .with("projectNode", ctx.getCurrentProjectNode())
                            );
                        });
                    }

                    processLocalUpdate(targetTrackName, dto);

                } catch (Exception ex) {
                    System.err.println("Import failed: " + ex.getMessage());
                    String msg = ex.getMessage();
                    if (msg != null && msg.contains("Format not supported")) {
                        Platform.runLater(() -> ctx.alertError("Import failed: Unsupported file format."));
                    } else {
                        Platform.runLater(() -> ctx.alertError("Import error: " + msg));
                    }
                }
            }).start();

        } catch (Exception ex) {
            System.err.println("Error initializing import: " + ex.getMessage());
        }
    }

    private void processLocalUpdate(String trackName, SegmentDTO dto) throws Exception {
        File downloadedWav = File.createTempFile("server_converted_", ".wav");

        if (dto.wavPath() != null && !dto.wavPath().isEmpty()) {
            audioService.downloadFile(dto.wavPath(), downloadedWav);
        } else {
            throw new RuntimeException("Server did not return file path");
        }

        AudioFormat[] fmt = new AudioFormat[1];
        float[][] samples = PcmUtils.readWavStereo(downloadedWav, fmt);

        Platform.runLater(() -> {
            try {
                addToTrack(trackName, dto, samples, fmt[0]);
                ctx.toast("Import successful!");
            } catch (Exception uiEx) {
                System.err.println("UI update failed: " + uiEx.getMessage());
            }
        });

        downloadedWav.deleteOnExit();
    }

    private void addToTrack(String trackName, SegmentDTO dto, float[][] samples, AudioFormat fmt) {
        AudioProject project = ctx.getAudioProject();
        if (project == null) {
            System.err.println("Project not loaded in context");
            return;
        }

        AudioTrack track = (AudioTrack) project.getChildren().stream()
                .filter(c -> c.getName().equals(trackName))
                .findFirst().orElse(null);

        if (track != null) {
            ctx.pushHistorySnapshot("Import / replace audio on track " + trackName);

            List<AudioComponent> existing = new ArrayList<>(track.getChildren());
            for (AudioComponent c : existing) track.remove(c);

            AudioSegment segment = new AudioSegment(dto.name(), samples, fmt);
            segment.setId(dto.id());
            track.add(segment);

            AudioEditor.getInstance().notifyObservers(
                    new EditorEvent(EditorEventType.AUDIO_IMPORTED).with("trackName", trackName));
        } else {
            System.err.println("Warning: Track not found in model: " + trackName);
        }
    }


    private long findTrackIdByName(String name) {
        var cache = ctx.getTrackCache().get(ctx.getProject().id);
        if (cache == null) return -1;
        return cache.stream().filter(t -> t.getTrackName().equals(name))
                .findFirst().map(com.plusqk.audioeditor.client.model.ProjectTrack::getId).orElse(-1L);
    }

    private List<String> getTrackNamesFromPane() {
        var names = new ArrayList<String>();
        ctx.getTracksPane().getChildren().forEach(node -> {
            if (node instanceof VBox box && !box.getChildren().isEmpty() && box.getChildren().get(0) instanceof Label lbl) {
                names.add(lbl.getText().trim());
            }
        });
        return names;
    }
}