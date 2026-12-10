package com.plusqk.audioeditor.client.ui.renderer;

import com.plusqk.audioeditor.client.model.composite.AudioSegment;
import com.plusqk.audioeditor.client.state.EditorContext;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

public class WaveformRenderer implements TrackRenderer {

    private static final Color BG_COLOR = Color.web("#0b0f14");
    private static final Color DEFAULT_WAVE_COLOR = Color.web("#38bdf8");
    private static final Color GRID_COLOR = Color.web("#1e2a38");
    private static final Color TEXT_COLOR = Color.web("#94a3b8");

    @Override
    public void render(Canvas canvas, AudioSegment segment, EditorContext.Selection selection, double volume, Color waveColor) {
        Color color = (waveColor != null) ? waveColor : DEFAULT_WAVE_COLOR;
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();

        drawBackground(g, w, h);

        if (segment == null) {
            drawEmptyMessage(g, "No audio data.");
            return;
        }

        float[][] samples = segment.getSamples();
        if (samples == null || samples.length == 0 || samples[0].length == 0) {
            drawEmptyMessage(g, "Empty.");
            return;
        }

        drawTimeline(g, w, h, segment.getDurationSec());
        drawWaveformLines(g, samples, w, h, volume, color);
        if (selection != null && selection.isActive()) {
            drawSelection(g, selection, h, color);
        }
    }

    private void drawBackground(GraphicsContext g, double w, double h) {
        g.setFill(BG_COLOR);
        g.fillRoundRect(0, 0, w, h, 16, 16);
    }

    private void drawEmptyMessage(GraphicsContext g, String msg) {
        g.setStroke(GRID_COLOR);
        g.setFill(Color.web("#666"));
        g.fillText(msg, 12, 18);
        for (int x = 0; x < g.getCanvas().getWidth(); x += 40) {
            g.strokeLine(x, 0, x, g.getCanvas().getHeight());
        }
    }

    private void drawTimeline(GraphicsContext g, double w, double h, double duration) {
        g.setStroke(GRID_COLOR);
        for (int x = 0; x < w; x += 40) {
            g.strokeLine(x, 0, x, h);
        }
        g.setFill(TEXT_COLOR);
        g.fillText("0s", 6, 14);

        int marks = Math.max(1, (int) Math.floor(w / 100.0));
        for (int i = 1; i <= marks; i++) {
            double px = i * (w / marks);
            double sec = i * (duration / marks);
            g.fillText(String.format("%.1fs", sec), px - 10, 14);
        }
    }

    private void drawWaveformLines(GraphicsContext g, float[][] samples, double w, double h, double volume, Color color) {
        g.setStroke(color);
        g.setLineWidth(1.0);

        double mid = h / 2.0;
        double heightScale = (mid - 2) / 3.0;

        float[] leftChannel = samples[0];
        int totalSamples = leftChannel.length;
        int samplesPerPixel = Math.max(1, (int)(totalSamples / w));

        for (int x = 0; x < w; x++) {
            float min = 1.0f;
            float max = -1.0f;
            int startSample = x * samplesPerPixel;

            for (int i = 0; i < samplesPerPixel; i++) {
                int idx = startSample + i;
                if (idx >= totalSamples) break;
                float val = leftChannel[idx] * (float) volume;
                if (val < min) min = val;
                if (val > max) max = val;
            }

            if (max >= min) {
                double yMax = mid - (max * heightScale);
                double yMin = mid - (min * heightScale);
                yMax = Math.max(0, Math.min(h, yMax));
                yMin = Math.max(0, Math.min(h, yMin));
                g.strokeLine(x, yMin, x, yMax);
            }
        }
    }

    private void drawSelection(GraphicsContext g, EditorContext.Selection sel, double h, Color color) {
        // Виділення — той самий колір доріжки, але напівпрозорий
        g.setFill(color.deriveColor(0, 1, 1, 0.25));
        g.fillRect(sel.left(), 0, sel.width(), h);
        g.setStroke(color.brighter());
        g.strokeRect(sel.left() + 0.5, 0.5, sel.width() - 1, h - 1);
    }
}