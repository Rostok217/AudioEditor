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

import javax.sound.sampled.AudioFormat;
import java.io.File;

import static com.plusqk.audioeditor.client.state.EditorContext.Selection;

public class WaveformModule extends AbstractColleague {

    private final EditorContext ctx;

    public WaveformModule(EditorContext ctx) {
        this.ctx = ctx;
    }

    @Override
    public String key() {
        return "Waveform";
    }

    @Override
    public void receive(EditorEvent e) {
        EditorEventType t = e.type;
        switch (t) {
            case AUDIO_IMPORTED    -> ctx.redrawTrack(e.get("trackName"));
            case WAVEFORM_REDRAW   -> onWaveformFx(e);
            default -> {}
        }
    }

    private void onWaveformFx(EditorEvent e) {
        String trackName = e.get("trackName");
        String fx        = e.get("fx");

        AudioSegment mainSegment = getMainSegment(trackName);
        if (mainSegment == null) {
            ctx.alertWarn("No audio segment found for this track.");
            return;
        }

        var sel = ctx.getSelections().get(trackName);
        if (sel == null || !sel.isActive()) {
            return;
        }

        Canvas cv = findCanvasForTrack(trackName);
        if (cv == null) {
            ctx.alertError("Internal error: canvas not found for track " + trackName);
            return;
        }
        String fxLabel = (fx == null) ? "unknown" : fx;
        ctx.pushHistorySnapshot("Waveform FX '" + fxLabel + "' on track " + trackName);

        File inWav = null;
        File outWav = null;

        try {
            int[] range = selectionToSampleRange(sel, mainSegment, cv.getWidth());
            float[][] samples = mainSegment.getSamples();
            float[][] newSamples = null;

            if ("reverse".equals(fx)) {
                newSamples = PcmUtils.reverse(samples, range[0], range[1]);

            } else if (fx != null && fx.startsWith("atempo:")) {
                double k = Double.parseDouble(fx.substring("atempo:".length()));

                float[][] slice = PcmUtils.slice(samples, range[0], range[1]);

                inWav = File.createTempFile("seg-tempo-in-", ".wav");
                PcmUtils.writeWav(slice, mainSegment.getFormat(), inWav);

                outWav = File.createTempFile("seg-tempo-out-", ".wav");

                String ffmpegPath = System.getProperty("launcher.ffmpeg.path");

                if (ffmpegPath == null) {
                    File[] possiblePaths = {
                            new File("tools/ffmpeg.exe"),
                            new File("../tools/ffmpeg.exe"),
                            new File("../../tools/ffmpeg.exe"),
                            new File("E:/AudioEditor/tools/ffmpeg.exe")
                    };
                    for (File f : possiblePaths) {
                        if (f.exists()) {
                            ffmpegPath = f.getAbsolutePath();
                            System.out.println("[WaveformModule] Found FFMPEG automatically: " + ffmpegPath);
                            break;
                        }
                    }
                }

                if (ffmpegPath == null) ffmpegPath = "ffmpeg";

                var cmd = java.util.List.of(
                        ffmpegPath, "-y",
                        "-i", inWav.getAbsolutePath(),
                        "-filter:a", "atempo=" + k,
                        outWav.getAbsolutePath()
                );

                int code = runProcess(cmd);
                if (code != 0) {
                    throw new RuntimeException("ffmpeg atempo failed with exit code " + code);
                }

                AudioFormat[] fmt = new AudioFormat[1];
                float[][] newSlice = PcmUtils.readWavStereo(outWav, fmt);

                newSamples = PcmUtils.splice(samples, newSlice, range[0], range[1]);
            }

            if (newSamples != null) {
                mainSegment.setSamples(newSamples);
            }

            sel.clear();
            ctx.redrawTrack(trackName);

        } catch (Exception ex) {
            ex.printStackTrace();
            ctx.alertError("Waveform effect failed: " + ex.getMessage());
        } finally {
            if (inWav != null && inWav.exists()) inWav.delete();
            if (outWav != null && outWav.exists()) outWav.delete();
        }
    }

    private int[] selectionToSampleRange(Selection sel, AudioSegment seg, double canvasWidth) {
        if (canvasWidth < 2) return new int[]{0, 1};

        double L = Math.max(0, Math.min(sel.left(), canvasWidth));
        double R = Math.max(0, Math.min(sel.right(), canvasWidth));

        if (R < L) {
            double tmp = L;
            L = R;
            R = tmp;
        }

        double fracL = L / canvasWidth;
        double fracR = R / canvasWidth;

        int total = seg.getSamples()[0].length;

        int start = (int) Math.round(total * fracL);
        int end   = (int) Math.round(total * fracR);

        if (start < 0) start = 0;
        if (end > total) end = total;
        if (end <= start) end = Math.min(start + 1, total);

        return new int[]{start, end};
    }

    private Canvas findCanvasForTrack(String trackName) {
        for (Node node : ctx.getTracksPane().getChildren()) {
            if (node instanceof VBox box && !box.getChildren().isEmpty()) {
                if (box.getChildren().get(0) instanceof Label lbl && lbl.getText().equals(trackName)) {
                    if (box.getChildren().size() > 1 && box.getChildren().get(1) instanceof Canvas cv) {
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

    private int runProcess(java.util.List<String> cmd) throws java.io.IOException, InterruptedException {
        var pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        var p = pb.start();

        try (var br = new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = br.readLine()) != null) {
                System.out.println("[FFMPEG]: " + line);
            }
        }
        return p.waitFor();
    }
}