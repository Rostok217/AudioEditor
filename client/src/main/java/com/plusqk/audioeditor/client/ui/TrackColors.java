package com.plusqk.audioeditor.client.ui;

import javafx.scene.paint.Color;

/**
 * Палітра кольорів доріжок: кожна доріжка проєкту отримує свій колір
 * за порядковим номером (1-ша — помаранчева, 2-га — рожева, ...).
 * Якщо доріжок більше, ніж кольорів, палітра починається спочатку.
 */
public final class TrackColors {

    private static final Color[] PALETTE = {
            Color.web("#ff8a4c"), // помаранчевий
            Color.web("#ff5c8a"), // рожевий
            Color.web("#b57bff"), // фіолетовий
            Color.web("#38bdf8"), // блакитний
            Color.web("#34d399"), // зелений
            Color.web("#facc15"), // жовтий
    };

    private TrackColors() {}

    public static Color forIndex(int index) {
        if (index < 0) index = 0;
        return PALETTE[index % PALETTE.length];
    }

    /** Колір у форматі "#rrggbb" для використання в CSS-стилях. */
    public static String toHex(Color c) {
        return String.format("#%02x%02x%02x",
                (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
    }
}
