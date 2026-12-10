package com.plusqk.audioeditor.client.core.controller;

import com.plusqk.audioeditor.client.core.event.EditorEvent;
import com.plusqk.audioeditor.client.core.event.EditorEventType;
import com.plusqk.audioeditor.client.core.mediator.AbstractColleague;
import com.plusqk.audioeditor.client.core.service.AudioService;
import com.plusqk.audioeditor.client.model.composite.AudioComponent;
import com.plusqk.audioeditor.client.model.composite.AudioProject;
import com.plusqk.audioeditor.client.model.composite.AudioTrack;
import com.plusqk.audioeditor.client.state.EditorContext;
import com.plusqk.audioeditor.common.dto.ExportResponseDTO;
import javafx.application.Platform;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.TextInputDialog;
import javafx.stage.FileChooser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.*;

public class ExportModule extends AbstractColleague {

    private static final Logger log = LoggerFactory.getLogger(ExportModule.class);

    private final EditorContext ctx;
    private final AudioService audioService;

    public ExportModule(EditorContext ctx) {
        this.ctx = ctx;
        this.audioService = new AudioService();
    }

    @Override
    public String key() {
        return "Export";
    }

    @Override
    public void receive(EditorEvent e) {
        if (e.type == EditorEventType.EXPORT_REQUEST) {
            onExport();
        }
    }

    private void onExport() {
        AudioProject project = ctx.getAudioProject();
        if (project == null) {
            ctx.alertWarn("No active project to export! Please open a project first.");
            return;
        }

        List<String> exportChoices = new ArrayList<>();
        String mixOption = "Entire Project (Mixed)";
        exportChoices.add(mixOption);
        exportChoices.addAll(project.getChildren().stream()
                .map(AudioComponent::getName)
                .toList()
        );

        ChoiceDialog<String> exportDlg = new ChoiceDialog<>(exportChoices.get(0), exportChoices);
        exportDlg.setHeaderText("Select what to export");
        Optional<String> exportSel = exportDlg.showAndWait();
        if (exportSel.isEmpty()) return;

        String selectedChoice = exportSel.get();

        ChoiceDialog<String> fmtDlg = new ChoiceDialog<>("mp3", List.of("mp3", "ogg", "flac", "wav"));
        fmtDlg.setHeaderText("Select export format");
        Optional<String> fmtSel = fmtDlg.showAndWait();
        if (fmtSel.isEmpty()) return;

        String format = fmtSel.get();

        String defaultName = selectedChoice.equals(mixOption)
                ? project.getName() + " (Mix)"
                : selectedChoice;

        TextInputDialog nameDlg = new TextInputDialog(defaultName);
        nameDlg.setHeaderText("Enter file name (without extension)");
        Optional<String> nameSel = nameDlg.showAndWait();
        if (nameSel.isEmpty() || nameSel.get().isBlank()) return;

        String exportName = nameSel.get().trim();

        new Thread(() -> {
            File wavToSend = null;

            try {
                if (selectedChoice.equals(mixOption)) {
                    wavToSend = File.createTempFile("proj-mix-", ".wav");
                    ctx.toast("Mixing project... Please wait.");
                    project.exportTo(wavToSend, "wav");
                } else {
                    AudioTrack track = (AudioTrack) project.getChildren().stream()
                            .filter(c -> c.getName().equals(selectedChoice))
                            .findFirst()
                            .orElse(null);

                    if (track == null)
                        throw new RuntimeException("Track not found");

                    wavToSend = File.createTempFile("track-export-", ".wav");
                    ctx.toast("Exporting track... Please wait.");
                    track.exportTo(wavToSend, "wav");
                }

                ctx.toast("Uploading to server for conversion...");

                ExportResponseDTO resDTO = audioService.exportAudio(
                        ctx.getUserId(),
                        ctx.getProject().id,
                        exportName,
                        format,
                        wavToSend
                );

                String serverPath = resDTO.downloadUrl();

                Platform.runLater(() -> {
                    FileChooser chooser = new FileChooser();
                    chooser.setTitle("Save Exported File");
                    chooser.setInitialFileName(exportName + "." + format);
                    chooser.getExtensionFilters().add(
                            new FileChooser.ExtensionFilter(format.toUpperCase() + " Audio", "*." + format)
                    );

                    File dest = chooser.showSaveDialog(ctx.getStage());

                    if (dest != null) {
                        downloadExportedFile(serverPath, dest);
                    } else {
                        ctx.toast("Export cancelled by user.");
                    }
                });

                send(new EditorEvent(EditorEventType.EXPORT_FINISHED).with("ok", true));

            } catch (Exception ex) {
                log.error("Export failed", ex);

                Platform.runLater(() ->
                        ctx.alertError("Export failed: " + ex.getMessage())
                );

            } finally {
                if (wavToSend != null && wavToSend.exists()) {
                    if (!wavToSend.delete()) {
                        log.warn("Failed to delete temp file: {}", wavToSend.getAbsolutePath());
                    }
                }
            }

        }).start();
    }

    private void downloadExportedFile(String serverPath, File destination) {
        ctx.toast("Downloading file to " + destination.getName() + "...");

        new Thread(() -> {
            try {
                audioService.downloadFile(serverPath, destination);

                Platform.runLater(() ->
                        ctx.alertInfo("File saved successfully!\nLocation: " + destination.getAbsolutePath())
                );

            } catch (Exception ex) {
                log.error("Failed to download exported file", ex);

                Platform.runLater(() ->
                        ctx.alertError("Download failed: " + ex.getMessage())
                );
            }
        }).start();
    }
}