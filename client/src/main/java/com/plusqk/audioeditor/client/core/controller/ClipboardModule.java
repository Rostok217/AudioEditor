package com.plusqk.audioeditor.client.core.controller;

import com.plusqk.audioeditor.client.core.event.EditorEvent;
import com.plusqk.audioeditor.client.core.event.EditorEventType;
import com.plusqk.audioeditor.client.core.mediator.AbstractColleague;
import com.plusqk.audioeditor.client.model.composite.AudioProject;
import com.plusqk.audioeditor.client.model.composite.AudioSegment;
import com.plusqk.audioeditor.client.model.composite.AudioTrack;
import com.plusqk.audioeditor.client.util.PcmUtils;
import com.plusqk.audioeditor.client.state.EditorContext;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class ClipboardModule extends AbstractColleague {

    private final EditorContext ctx;
    private static AudioSegment clipboardSegment = null;

    public ClipboardModule(EditorContext ctx) {
        this.ctx = ctx;
    }

    @Override
    public String key() {
        return "Clipboard";
    }

    @Override
    public void receive(EditorEvent e) {
        try {
            EditorEventType type = e.type;
            switch (type) {
                case CLIPBOARD_COPY   -> onCopy(e);
                case CLIPBOARD_CUT    -> onCut(e);
                case CLIPBOARD_PASTE  -> onPaste(e);
                case CLIPBOARD_DELETE -> onDelete(e);
                default -> {}
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            ctx.alertError("Clipboard error: " + ex.getMessage());
        }
    }

    private void onCopy(EditorEvent e) {
        String trackName         = e.get("trackName");
        AudioSegment mainSegment = getMainSegment(trackName);
        var sel                  = ctx.getSelections().get(trackName);

        if (mainSegment == null || sel == null || !sel.isActive()) {
            ctx.alertWarn("Select a segment to copy.");
            return;
        }

        Canvas cv = findCanvasForTrack(trackName);
        if (cv == null) {
            ctx.alertError("Internal error: canvas not found for track " + trackName);
            return;
        }

        int[] range      = selectionToSampleRange(sel, mainSegment, cv.getWidth());
        float[][] slice  = PcmUtils.slice(mainSegment.getSamples(), range[0], range[1]);

        clipboardSegment = new AudioSegment("clip", slice, mainSegment.getFormat());
        ctx.toast("Copied " + slice[0].length + " samples.");
    }

    private void onCut(EditorEvent e) {
        String trackName         = e.get("trackName");
        AudioSegment mainSegment = getMainSegment(trackName);
        var sel                  = ctx.getSelections().get(trackName);

        if (mainSegment == null || sel == null || !sel.isActive()) {
            ctx.alertWarn("Select a segment to cut.");
            return;
        }

        Canvas cv = findCanvasForTrack(trackName);
        if (cv == null) {
            ctx.alertError("Internal error: canvas not found for track " + trackName);
            return;
        }

        ctx.pushHistorySnapshot("Cut segment on track " + trackName);

        int[] range      = selectionToSampleRange(sel, mainSegment, cv.getWidth());
        float[][] slice  = PcmUtils.slice(mainSegment.getSamples(), range[0], range[1]);
        clipboardSegment = new AudioSegment("clip", slice, mainSegment.getFormat());
        ctx.toast("Cut " + slice[0].length + " samples.");

        float[][] remaining = PcmUtils.cut(mainSegment.getSamples(), range[0], range[1]);
        mainSegment.setSamples(remaining);
        sel.clear();
        ctx.redrawTrack(trackName);
    }

    private void onPaste(EditorEvent e) throws Exception {
        String trackName         = e.get("trackName");
        AudioSegment mainSegment = getMainSegment(trackName);

        if (mainSegment == null) {
            ctx.alertWarn("No track audio to paste into.");
            return;
        }
        if (clipboardSegment == null) {
            ctx.alertWarn("Clipboard is empty.");
            return;
        }

        float[][] clipSamples = clipboardSegment.getSamples();
        float[][] mainSamples = mainSegment.getSamples();

        var sel = ctx.getSelections().get(trackName);
        float[][] newSamples;
        ctx.pushHistorySnapshot("Paste segment into track " + trackName);

        if (sel != null && sel.isActive()) {
            Canvas cv = findCanvasForTrack(trackName);
            if (cv == null) {
                ctx.alertError("Internal error: canvas not found for track " + trackName);
                return;
            }
            int[] range = selectionToSampleRange(sel, mainSegment, cv.getWidth());
            newSamples  = PcmUtils.splice(mainSamples, clipSamples, range[0], range[1]);
            sel.clear();
        } else {
            Double cursorFrac = e.get("cursorFrac");
            double frac = (cursorFrac == null) ? 0.0 : Math.max(0.0, Math.min(1.0, cursorFrac));
            int totalSamples = mainSamples[0].length;
            int samplePos    = (int) Math.round(totalSamples * frac);
            newSamples       = PcmUtils.splice(mainSamples, clipSamples, samplePos, samplePos);
        }

        mainSegment.setSamples(newSamples);
        ctx.redrawTrack(trackName);
        ctx.toast("Pasted " + clipSamples[0].length + " samples.");
    }

    private void onDelete(EditorEvent e) {
        String trackName = e.get("trackName");
        AudioSegment main = getMainSegment(trackName);
        var sel           = ctx.getSelections().get(trackName);

        if (main == null || sel == null || !sel.isActive()) {
            ctx.alertWarn("Select a segment to delete.");
            return;
        }

        Canvas cv = findCanvasForTrack(trackName);
        if (cv == null) {
            ctx.alertError("Internal error: canvas not found for track " + trackName);
            return;
        }

        ctx.pushHistorySnapshot("Delete segment on track " + trackName);

        int[] range = selectionToSampleRange(sel, main, cv.getWidth());
        float[][] newSamples = PcmUtils.cut(main.getSamples(), range[0], range[1]);

        main.setSamples(newSamples);
        sel.clear();
        ctx.redrawTrack(trackName);
        ctx.toast("Segment removed.");
    }

    private int[] selectionToSampleRange(EditorContext.Selection sel, AudioSegment seg, double canvasWidth) {
        double L = Math.max(0, Math.min(sel.left(),  canvasWidth));
        double R = Math.max(0, Math.min(sel.right(), canvasWidth));

        if (R < L) {
            double tmp = L;
            L = R;
            R = tmp;
        }

        double fracL = L / canvasWidth;
        double fracR = R / canvasWidth;

        int total = seg.getSamples()[0].length;
        int start = (int) Math.floor(total * fracL);
        int end   = (int) Math.ceil (total * fracR);

        if (end <= start) end = start + 1;
        if (end > total)  end = total;

        return new int[]{start, end};
    }

    private Canvas findCanvasForTrack(String trackName) {
        for (Node node : ctx.getTracksPane().getChildren()) {
            if (node instanceof VBox box && !box.getChildren().isEmpty()) {
                if (box.getChildren().get(0) instanceof Label lbl
                        && lbl.getText().equals(trackName)) {
                    if (box.getChildren().size() > 1
                            && box.getChildren().get(1) instanceof Canvas cv) {
                        return cv;
                    }
                }
            }
        }
        return null;
    }

    private AudioTrack getTrack(String name) {
        AudioProject project = ctx.getAudioProject();
        if (project == null) return null;
        return (AudioTrack) project.getChildren().stream()
                .filter(c -> c instanceof AudioTrack && c.getName().equals(name))
                .findFirst()
                .orElse(null);
    }

    private AudioSegment getMainSegment(String trackName) {
        AudioTrack track = getTrack(trackName);
        if (track == null || track.getChildren().isEmpty()) return null;
        return (AudioSegment) track.getChildren().get(0);
    }

}
