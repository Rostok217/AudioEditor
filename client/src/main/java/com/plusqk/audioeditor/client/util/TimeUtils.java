package com.plusqk.audioeditor.client.util;

import java.util.Locale;

public class TimeUtils {

    private TimeUtils() {
    }

    public static String formatTime(double seconds) {
        long ms = (long) (seconds * 1000);
        long minutes = ms / 60000;
        long sec = (ms % 60000) / 1000;
        long millis = ms % 1000;
        return String.format(Locale.US, "%02d:%02d.%03d", minutes, sec, millis);
    }
}
