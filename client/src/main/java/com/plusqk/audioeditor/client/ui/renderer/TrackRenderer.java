package com.plusqk.audioeditor.client.ui.renderer;

import com.plusqk.audioeditor.client.model.composite.AudioSegment;
import com.plusqk.audioeditor.client.state.EditorContext;
import javafx.scene.canvas.Canvas;
import javafx.scene.paint.Color;

public interface TrackRenderer {
    /** Малює хвилю заданим кольором доріжки. */
    void render(Canvas canvas, AudioSegment segment, EditorContext.Selection selection, double volume, Color waveColor);

    /** Варіант без кольору — малює кольором за замовчуванням. */
    default void render(Canvas canvas, AudioSegment segment, EditorContext.Selection selection, double volume) {
        render(canvas, segment, selection, volume, null);
    }
}