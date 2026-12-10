package com.plusqk.audioeditor.client.state;

import com.plusqk.audioeditor.client.model.composite.AudioComponent;
import com.plusqk.audioeditor.client.model.composite.AudioProject;
import com.plusqk.audioeditor.client.model.composite.AudioSegment;
import com.plusqk.audioeditor.client.model.composite.AudioTrack;
import com.plusqk.audioeditor.client.ui.controls.TrackControl;

import javafx.scene.Node;
import javafx.scene.layout.VBox;

import java.util.*;

public class HistoryManager {

    private final Deque<HistoryEntry> undoStack = new ArrayDeque<>();
    private final Deque<HistoryEntry> redoStack = new ArrayDeque<>();
    private final EditorContext ctx;

    public HistoryManager(EditorContext ctx) {
        this.ctx = ctx;
    }

    public void pushSnapshot(String reason) {
        if (ctx.getAudioProject() == null) return;
        undoStack.push(createSnapshot());
        redoStack.clear();
        System.out.println("History push: " + reason);
    }

    public void undo() {
        if (undoStack.isEmpty()) {
            ctx.toast("Nothing to undo.");
            return;
        }
        if (ctx.getAudioProject() == null) return;

        HistoryEntry current = createSnapshot();
        HistoryEntry prev = undoStack.pop();
        redoStack.push(current);
        applySnapshot(prev);
        ctx.toast("Undo");
    }

    public void redo() {
        if (redoStack.isEmpty()) {
            ctx.toast("Nothing to redo.");
            return;
        }
        if (ctx.getAudioProject() == null) return;

        HistoryEntry current = createSnapshot();
        HistoryEntry next = redoStack.pop();
        undoStack.push(current);
        applySnapshot(next);
        ctx.toast("Redo");
    }

    private HistoryEntry createSnapshot() {
        HistoryEntry snap = new HistoryEntry();
        AudioProject project = ctx.getAudioProject();
        if (project == null) return snap;

        for (AudioComponent c : project.getChildren()) {
            if (c instanceof AudioTrack t) {
                String name = t.getName();

                snap.trackVolume.put(name, t.getVolume());

                if (!t.getChildren().isEmpty() && t.getChildren().get(0) instanceof AudioSegment seg) {
                    float[][] src = seg.getSamples();
                    if (src != null) {
                        float[][] copy = new float[src.length][];
                        for (int ch = 0; ch < src.length; ch++) {
                            copy[ch] = Arrays.copyOf(src[ch], src[ch].length);
                        }
                        snap.trackSamples.put(name, copy);
                    }
                }
            }
        }

        VBox tracksPane = ctx.getTracksPane();

        for (Node node : tracksPane.getChildren()) {
            if (node instanceof TrackControl control) {
                String trackName = control.getTrackName();

                snap.uiVolumeSlider.put(trackName, control.getVolumeSlider().getValue());
                snap.uiCursorSlider.put(trackName, control.getCursorSlider().getValue());

                if (control.getSpeedBox() != null) {
                    int idx = control.getSpeedBox().getSelectionModel().getSelectedIndex();
                    snap.uiSpeedChoice.put(trackName, idx);
                }
            }
        }

        return snap;
    }

    private void applySnapshot(HistoryEntry snap) {
        AudioProject project = ctx.getAudioProject();
        if (project == null || snap == null) return;

        for (AudioComponent c : project.getChildren()) {
            if (c instanceof AudioTrack t) {
                String name = t.getName();

                if (snap.trackVolume.containsKey(name)) {
                    t.setVolume(snap.trackVolume.get(name));
                }

                if (snap.trackSamples.containsKey(name)) {
                    float[][] data = snap.trackSamples.get(name);

                    if (!t.getChildren().isEmpty() && t.getChildren().get(0) instanceof AudioSegment seg) {
                        float[][] copy = new float[data.length][];
                        for (int ch = 0; ch < data.length; ch++) {
                            copy[ch] = Arrays.copyOf(data[ch], data[ch].length);
                        }
                        seg.setSamples(copy);
                    }
                }

                ctx.redrawTrack(name);
            }
        }

        VBox tracksPane = ctx.getTracksPane();

        for (Node node : tracksPane.getChildren()) {
            if (node instanceof TrackControl control) {
                String trackName = control.getTrackName();

                if (snap.uiVolumeSlider.containsKey(trackName))
                    control.getVolumeSlider().setValue(snap.uiVolumeSlider.get(trackName));

                if (snap.uiCursorSlider.containsKey(trackName))
                    control.getCursorSlider().setValue(snap.uiCursorSlider.get(trackName));

                if (snap.uiSpeedChoice.containsKey(trackName)
                        && control.getSpeedBox() != null) {

                    int idx = snap.uiSpeedChoice.get(trackName);
                    if (idx >= 0 && idx < control.getSpeedBox().getItems().size()) {
                        control.getSpeedBox().getSelectionModel().select(idx);
                    }
                }
            }
        }
    }

    public static class HistoryEntry {
        final Map<String, float[][]> trackSamples = new HashMap<>();
        final Map<String, Double> trackVolume = new HashMap<>();

        final Map<String, Double> uiVolumeSlider = new HashMap<>();
        final Map<String, Double> uiCursorSlider = new HashMap<>();
        final Map<String, Integer> uiSpeedChoice = new HashMap<>();
    }
}
