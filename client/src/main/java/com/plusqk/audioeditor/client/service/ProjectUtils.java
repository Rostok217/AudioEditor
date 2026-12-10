package com.plusqk.audioeditor.client.service;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ProjectUtils {
    public static String generateUniqueName(String requested, Set<String> existingNames) {
        String base = requested.trim();
        String prefix = base;
        int startNumber = 1;

        Matcher m = Pattern.compile("^(.*?)(\\s(\\d+))$").matcher(base);
        if (m.matches()) {
            prefix = m.group(1);
            startNumber = Integer.parseInt(m.group(3));
        }

        if (!existingNames.contains(base)) return base;

        int n = startNumber + 1;
        String candidate;
        do {
            candidate = prefix + " " + n++;
        } while (existingNames.contains(candidate));

        return candidate;
    }
}