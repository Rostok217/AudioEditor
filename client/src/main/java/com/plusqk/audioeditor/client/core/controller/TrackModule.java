package com.plusqk.audioeditor.client.core.controller;

import com.plusqk.audioeditor.client.core.observer.AudioEditor;
import com.plusqk.audioeditor.client.core.event.EditorEvent;
import com.plusqk.audioeditor.client.core.event.EditorEventType;
import com.plusqk.audioeditor.client.core.mediator.AbstractColleague;
import com.plusqk.audioeditor.client.core.service.TrackService;
import com.plusqk.audioeditor.client.model.ProjectTrack;
import com.plusqk.audioeditor.client.model.composite.AudioComponent;
import com.plusqk.audioeditor.client.model.composite.AudioProject;
import com.plusqk.audioeditor.client.model.composite.AudioSegment;
import com.plusqk.audioeditor.client.model.composite.AudioTrack;
import com.plusqk.audioeditor.client.state.EditorContext;
import com.plusqk.audioeditor.client.ui.controls.TrackControl;
import com.plusqk.audioeditor.client.util.TimeUtils;
import com.plusqk.audioeditor.common.dto.TrackDTO;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;

import java.util.*;
import java.util.stream.Collectors;

public class TrackModule extends AbstractColleague {

    private final EditorContext ctx;
    private final TrackService trackService;

    private final Map<String, Canvas> canvases = new HashMap<>();
    private final Map<String, Slider> cursors  = new HashMap<>();

    private static final int MAX_TRACKS = 20;

    public TrackModule(EditorContext ctx) {
        this.ctx = ctx;
        this.trackService = new TrackService();
    }

    @Override
    public String key() {
        return "Track";
    }

    @Override
    public void receive(EditorEvent e) {
        try {
            switch (e.type) {
                case TRACK_ADD_REQUEST      -> onAddTrack(e);
                case TRACKS_REFRESH_REQUEST -> onRefreshTracks(e);
                case AUDIO_IMPORTED         -> onAudioImported(e);
                case PLAYBACK_PROGRESS      -> onPlaybackProgress(e);
                case PLAYBACK_FINISHED      -> onPlaybackFinished(e);
                default -> {}
            }
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : "Unknown Error";
            ctx.alertError("Track error: " + msg);
            ex.printStackTrace();
        }
    }

    private void onAddTrack(EditorEvent e) throws Exception {
        long pid = e.get("projectId");
        if (ctx.getTracksPane().getChildren().size() >= MAX_TRACKS) {
            ctx.alertWarn("Maximum number of tracks (" + MAX_TRACKS + ") reached.");
            return;
        }

        String name = e.get("trackName").toString().trim();

        try {
            trackService.createTrack(pid, name);

            send(new EditorEvent(EditorEventType.TRACKS_REFRESH_REQUEST)
                    .with("projectNode", ctx.getCurrentProjectNode()));
        } catch (Exception ex) {
            ctx.alertError(ex.getMessage());
        }
    }

    private void onRefreshTracks(EditorEvent e) throws Exception {
        TreeItem<String> node = e.get("projectNode");
        if (node == null) return;
        long pid = ctx.getProject().id;
        List<TrackDTO> dtos = trackService.getTracks(pid);

        List<ProjectTrack> list = dtos.stream()
                .map(dto -> new ProjectTrack(dto.id(), dto.name(), dto.order()))
                .collect(Collectors.toList());

        ctx.getTrackCache().put(pid, list);

        Platform.runLater(() -> {
            AudioProject audioProj = ctx.getAudioProject();
            if (audioProj != null) {
                Set<String> serverTrackNames = list.stream()
                        .map(ProjectTrack::getTrackName)
                        .collect(Collectors.toSet());

                List<AudioComponent> toRemove = new ArrayList<>();
                for (AudioComponent c : audioProj.getChildren()) {
                    if (!serverTrackNames.contains(c.getName())) {
                        toRemove.add(c);
                    }
                }
                toRemove.forEach(audioProj::remove);

                for (ProjectTrack pt : list) {
                    boolean exists = audioProj.getChildren().stream()
                            .anyMatch(c -> c.getName().equals(pt.getTrackName()));
                    if (!exists) {
                        audioProj.add(new AudioTrack(pt.getTrackName()));
                    }
                }
            }

            rebuildTrackListUI();

            node.getChildren().clear();
            for (ProjectTrack t : list) {
                node.getChildren().add(new TreeItem<>(t.getTrackName()));
            }
            node.setExpanded(true);
        });
    }

    private void rebuildTrackListUI() {
        ctx.getTracksPane().getChildren().clear();
        canvases.clear();
        cursors.clear();

        long pid = ctx.getProject().id;
        List<ProjectTrack> tracks = ctx.getTrackCache().get(pid);

        if (tracks != null) {
            for (ProjectTrack t : tracks) {
                TrackControl control = buildTrackControl(t.getTrackName());
                ctx.getTracksPane().getChildren().add(control);
            }
        }
    }

    private TrackControl buildTrackControl(String trackName) {
        double initVol = 1.0;
        if (ctx.getAudioProject() != null) {
            var t = (AudioTrack) ctx.getAudioProject().getChildren().stream()
                    .filter(c -> c.getName().equals(trackName)).findFirst().orElse(null);
            if (t != null) initVol = t.getVolume();
        }

        TrackControl control = new TrackControl(trackName, initVol);

        // Кожна доріжка має свій колір: назва + кольорова смужка зліва
        String hex = com.plusqk.audioeditor.client.ui.TrackColors.toHex(ctx.getTrackColor(trackName));
        control.getTitleLabel().setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: " + hex + ";");
        control.setStyle("-fx-border-color: transparent transparent #2c3e50 " + hex + ";"
                + " -fx-border-width: 0 0 1 4; -fx-padding: 6 6 6 10;");
        canvases.put(trackName, control.getCanvas());
        cursors.put(trackName, control.getCursorSlider());

        setupCanvasLogic(trackName, control);
        HBox controlsBar = buildControlBar(trackName, control);
        control.addControlBar(controlsBar);

        return control;
    }

    private void setupCanvasLogic(String trackName, TrackControl control) {
        Canvas canvas = control.getCanvas();
        control.widthProperty().addListener((obs, oldVal, newVal) -> {
            double newWidth = newVal.doubleValue() - 20;
            if (newWidth > 0) {
                canvas.setWidth(newWidth);
                ctx.drawWaveform(canvas, trackName);
                drawCursorLine(trackName);
            }
        });

        control.getTitleLabel().setOnMouseClicked(ev -> ctx.setActiveTrackName(trackName));
        setupMouseSelectionAndCursor(trackName, canvas);
        ctx.drawWaveform(canvas, trackName);
        drawCursorLine(trackName);
    }

    private HBox buildControlBar(String trackName, TrackControl control) {
        HBox bar = new HBox(8);
        bar.setPadding(new Insets(4, 0, 4, 0));
        bar.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(bar, Priority.ALWAYS);

        Slider volSlider = control.getVolumeSlider();
        Slider cursorSlider = control.getCursorSlider();
        Label timeLabel = control.getTimeLabel();

        Button btnPlay = new Button("▶");
        Button btnStop = new Button("⏹");
        Button btnCopy = new Button("⧉");
        Button btnCut = new Button("✂");
        Button btnPaste = new Button("⤓");
        Button btnDeleteSeg = new Button("🗑");
        Button btnRev = new Button("↺");

        ChoiceBox<String> speed = new ChoiceBox<>();
        speed.getItems().addAll("0.5x", "1x", "1.5x", "2x");
        speed.setValue("1x");
        control.setSpeedBox(speed);

        Button btnDelTrack = new Button("X");
        btnDelTrack.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-font-weight: bold;");
        btnDelTrack.setTooltip(new Tooltip("Delete Track"));

        Button btnRename = new Button("Rename");

        volSlider.setOnMousePressed(e ->
                ctx.pushHistorySnapshot("Change volume of track " + trackName)
        );

        volSlider.valueProperty().addListener((obs, oldV, newV) -> {
            AudioProject currentProject = ctx.getAudioProject();
            if (currentProject != null) {
                var t = (AudioTrack) currentProject.getChildren().stream()
                        .filter(c -> c.getName().equals(trackName))
                        .findFirst().orElse(null);
                if (t != null) t.setVolume(newV.doubleValue());
            }
            ctx.redrawTrack(trackName);
        });
        volSlider.setOnMouseReleased(e -> updateTrackVolumeOnServer(trackName, volSlider.getValue()));

        btnPlay.setOnAction(ev -> {
            ctx.setActiveTrackName(trackName);
            AudioSegment seg = getMainSegment(trackName);
            if (seg == null || seg.getDurationSec() <= 0) {
                ctx.alertWarn("Import audio first.");
                return;
            }
            double frac = cursorSlider.getValue();
            ctx.setActiveTrackCursor(frac);

            AudioEditor.getInstance().notifyObservers(
                    new EditorEvent(EditorEventType.PLAYBACK_START)
                            .with("trackName", trackName)
                            .with("startAtSec", frac * seg.getDurationSec())
            );
        });

        btnStop.setOnAction(ev ->
                AudioEditor.getInstance().notifyObservers(
                        new EditorEvent(EditorEventType.PLAYBACK_STOP).with("trackName", trackName)
                )
        );

        cursorSlider.setOnMouseReleased(ev -> {
            ctx.setActiveTrackName(trackName);
            AudioSegment seg = getMainSegment(trackName);
            if (seg != null && seg.getDurationSec() > 0) {
                double frac = cursorSlider.getValue();
                ctx.setActiveTrackCursor(frac);
                AudioEditor.getInstance().notifyObservers(
                        new EditorEvent(EditorEventType.PLAYBACK_START)
                                .with("trackName", trackName)
                                .with("startAtSec", frac * seg.getDurationSec())
                );
            }
        });

        cursorSlider.valueProperty().addListener((obs, o, n) -> {
            if (trackName.equals(ctx.getActiveTrackName())) {
                ctx.setActiveTrackCursor(n.doubleValue());
            }
            AudioSegment seg = getMainSegment(trackName);
            double posSec = (seg == null ? 0.0 : n.doubleValue() * seg.getDurationSec());
            timeLabel.setText(formatTime(posSec));
            drawCursorLine(trackName);
        });

        btnCopy.setOnAction(ev -> notifySimple(EditorEventType.CLIPBOARD_COPY, trackName));
        btnCut.setOnAction(ev -> notifySimple(EditorEventType.CLIPBOARD_CUT, trackName));
        btnDeleteSeg.setOnAction(ev -> notifySimple(EditorEventType.CLIPBOARD_DELETE, trackName));

        btnPaste.setOnAction(ev -> {
            ctx.setActiveTrackName(trackName);
            ctx.setActiveTrackCursor(cursorSlider.getValue());
            AudioEditor.getInstance().notifyObservers(
                    new EditorEvent(EditorEventType.CLIPBOARD_PASTE)
                            .with("trackName", trackName)
                            .with("cursorFrac", ctx.getActiveTrackCursor())
            );
        });

        btnRev.setOnAction(ev ->
                AudioEditor.getInstance().notifyObservers(
                        new EditorEvent(EditorEventType.WAVEFORM_REDRAW)
                                .with("trackName", trackName).with("fx", "reverse")
                )
        );

        speed.setOnAction(ev -> {
            double k = Double.parseDouble(speed.getValue().replace("x", ""));
            AudioEditor.getInstance().notifyObservers(
                    new EditorEvent(EditorEventType.WAVEFORM_REDRAW)
                            .with("trackName", trackName).with("fx", "atempo:" + k)
            );
        });

        btnDelTrack.setOnAction(ev -> {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Delete '" + trackName + "'?", ButtonType.YES, ButtonType.NO);
            alert.showAndWait().ifPresent(resp -> {
                if (resp == ButtonType.YES) deleteTrack(trackName);
            });
        });

        btnRename.setOnAction(ev -> askAndRenameTrack(trackName));

        bar.getChildren().addAll(
                btnDelTrack, btnRename, new Separator(),
                btnPlay, btnStop, new Separator(),
                new Label("Vol:"), volSlider, new Separator(),
                btnCopy, btnCut, btnPaste, btnDeleteSeg, new Separator(),
                btnRev, new Label("Speed:"), speed, new Separator(),
                new Label("Pos:"), cursorSlider, timeLabel
        );
        return bar;
    }

    private void onAudioImported(EditorEvent e) {
        String trackName = e.get("trackName");
        Platform.runLater(() -> {
            ctx.redrawTrack(trackName);
            drawCursorLine(trackName);
        });
    }

    private void onPlaybackProgress(EditorEvent e) {
        String tName = e.get("trackName");
        Double frac = e.get("fraction");
        if (tName == null || frac == null || !tName.equals(ctx.getActiveTrackName())) return;

        Slider sl = cursors.get(tName);
        if (sl != null) {
            Platform.runLater(() -> {
                sl.setValue(Math.max(0, Math.min(1, frac)));
                ctx.setActiveTrackCursor(frac);
            });
        }
    }

    private void onPlaybackFinished(EditorEvent e) {
        String tName = e.get("trackName");
        if (tName != null && tName.equals(ctx.getActiveTrackName())) {
            Slider sl = cursors.get(tName);
            if (sl != null) Platform.runLater(() -> {
                sl.setValue(1.0);
                ctx.setActiveTrackCursor(1.0);
            });
        }
    }

    private void askAndRenameTrack(String currentName) {
        TextInputDialog dialog = new TextInputDialog(currentName);
        dialog.setTitle("Rename Track");
        dialog.setHeaderText("Enter new name:");

        dialog.showAndWait().ifPresent(newName -> {
            String trimmed = newName.trim();
            if (trimmed.isEmpty()) {
                ctx.alertWarn("Name cannot be empty.");
                return;
            }
            if (trimmed.equals(currentName)) return;
            long pid = ctx.getProject().id;
            var tracks = ctx.getTrackCache().get(pid);

            boolean exists = false;
            if (tracks != null) {
                exists = tracks.stream()
                        .anyMatch(t -> t.getTrackName().equalsIgnoreCase(trimmed));
            }

            if (exists) {
                ctx.alertWarn("A track with name '" + trimmed + "' already exists in this project. Please choose another name.");
                return;
            }
            renameTrack(currentName, trimmed);
        });
    }

    private void renameTrack(String oldName, String newName) {
        new Thread(() -> {
            try {
                long pid = ctx.getProject().id;
                var tracks = ctx.getTrackCache().get(pid);
                Long trackId = null;
                ProjectTrack pTrackEntry = null;

                if (tracks != null) {
                    for (var t : tracks) {
                        if (t.getTrackName().equals(oldName)) {
                            trackId = t.getId();
                            pTrackEntry = t;
                            break;
                        }
                    }
                }

                if (trackId != null) {
                    trackService.renameTrack(trackId, newName);

                    if (ctx.getAudioProject() != null) {
                        ctx.getAudioProject().getChildren().stream()
                                .filter(c -> c.getName().equals(oldName))
                                .findFirst().ifPresent(c -> c.rename(newName));
                    }
                    if (pTrackEntry != null) pTrackEntry.setTrackName(newName);

                    var sel = ctx.getSelections().remove(oldName);
                    if (sel != null) ctx.getSelections().put(newName, sel);

                    Platform.runLater(() -> {
                        rebuildTrackListUI();
                        ctx.toast("Renamed to: " + newName);
                    });
                }
            } catch (Exception e) {
                Platform.runLater(() -> ctx.alertError("Rename failed: " + e.getMessage()));
            }
        }).start();
    }

    private void deleteTrack(String trackName) {
        new Thread(() -> {
            try {
                long pid = ctx.getProject().id;
                var tracks = ctx.getTrackCache().get(pid);
                Long trackId = null;
                if (tracks != null) {
                    for (var t : tracks) {
                        if (t.getTrackName().equals(trackName)) {
                            trackId = t.getId();
                            break;
                        }
                    }
                }
                if (trackId != null) {
                    String result = trackService.deleteTrack(trackId);

                    Platform.runLater(() -> {
                        if ("Replaced".equals(result)) {
                            ctx.toast("Last track reset.");
                            try {
                                send(new EditorEvent(EditorEventType.TRACKS_REFRESH_REQUEST)
                                        .with("projectNode", ctx.getCurrentProjectNode()));
                            } catch (Exception ignore) {}
                        } else {
                            if (ctx.getAudioProject() != null) {
                                var child = ctx.getAudioProject().getChildren().stream()
                                        .filter(c -> c.getName().equals(trackName)).findFirst().orElse(null);
                                if (child != null) ctx.getAudioProject().remove(child);
                            }
                            try {
                                send(new EditorEvent(EditorEventType.TRACKS_REFRESH_REQUEST)
                                        .with("projectNode", ctx.getCurrentProjectNode()));
                                ctx.toast("Track deleted.");
                            } catch (Exception e) { e.printStackTrace(); }
                        }
                    });
                }
            } catch (Exception e) {
                Platform.runLater(() -> ctx.alertError("Delete failed: " + e.getMessage()));
            }
        }).start();
    }

    private void updateTrackVolumeOnServer(String trackName, double volume) {
        new Thread(() -> {
            try {
                long pid = ctx.getProject().id;
                var tracks = ctx.getTrackCache().get(pid);
                if (tracks != null) {
                    for (var t : tracks) {
                        if (t.getTrackName().equals(trackName)) {
                            trackService.updateVolume(t.getId(), volume);
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {}
        }).start();
    }

    private void setupMouseSelectionAndCursor(String trackName, Canvas canvas) {
        canvas.setOnMousePressed(ev -> {
            ctx.setActiveTrackName(trackName);
            var sel = ctx.getSelections().computeIfAbsent(trackName, k -> new EditorContext.Selection());
            sel.xStart = sel.xEnd = clamp(ev.getX(), 0, canvas.getWidth());
            ctx.redrawTrack(trackName);
            drawCursorLine(trackName);
        });

        canvas.setOnMouseDragged(ev -> {
            var sel = ctx.getSelections().get(trackName);
            if (sel != null) {
                sel.xEnd = clamp(ev.getX(), 0, canvas.getWidth());
                ctx.redrawTrack(trackName);
                drawCursorLine(trackName);
            }
        });

        canvas.setOnMouseReleased(ev -> {
            var sel = ctx.getSelections().get(trackName);
            if (sel != null) {
                sel.xEnd = clamp(ev.getX(), 0, canvas.getWidth());
                if (Math.abs(sel.xEnd - sel.xStart) < 3.0) {
                    double frac = clamp(ev.getX() / canvas.getWidth(), 0, 1);
                    ctx.setActiveTrackCursor(frac);
                    Slider sl = cursors.get(trackName);
                    if (sl != null) sl.setValue(frac);
                }
                ctx.redrawTrack(trackName);
                drawCursorLine(trackName);
            }
        });

        canvas.setOnMouseClicked(ev -> {
            ctx.setActiveTrackName(trackName);
            if (ev.isControlDown()) {
                double frac = clamp(ev.getX() / canvas.getWidth(), 0, 1);
                Slider sl = cursors.get(trackName);
                if (sl != null) sl.setValue(frac);
                ctx.setActiveTrackCursor(frac);

                AudioSegment seg = getMainSegment(trackName);
                if (seg != null && seg.getDurationSec() > 0) {
                    AudioEditor.getInstance().notifyObservers(
                            new EditorEvent(EditorEventType.PLAYBACK_START)
                                    .with("trackName", trackName)
                                    .with("startAtSec", frac * seg.getDurationSec())
                    );
                }
                drawCursorLine(trackName);
            }
        });
    }

    private void drawCursorLine(String trackName) {
        Canvas cv = canvases.get(trackName);
        if (cv == null) return;

        ctx.drawWaveform(cv, trackName);

        Slider sl = cursors.get(trackName);
        double val = (sl == null) ? 0 : sl.getValue();

        GraphicsContext g = cv.getGraphicsContext2D();
        double x = val * cv.getWidth();
        g.setStroke(Color.WHITE);
        g.setLineWidth(1.0);
        g.strokeLine(x, 0, x, cv.getHeight());
    }

    private void notifySimple(EditorEventType type, String trackName) {
        ctx.setActiveTrackName(trackName);
        AudioEditor.getInstance().notifyObservers(
                new EditorEvent(type).with("trackName", trackName)
        );
    }

    private AudioSegment getMainSegment(String name) {
        if (ctx.getAudioProject() == null) return null;
        AudioTrack t = (AudioTrack) ctx.getAudioProject().getChildren().stream()
                .filter(c -> c.getName().equals(name)).findFirst().orElse(null);
        return (t != null && !t.getChildren().isEmpty()) ? (AudioSegment) t.getChildren().get(0) : null;
    }

    private String formatTime(double sec) {
        return TimeUtils.formatTime(sec);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}