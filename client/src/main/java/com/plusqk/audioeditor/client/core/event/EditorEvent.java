package com.plusqk.audioeditor.client.core.event;

import java.util.HashMap;
import java.util.Map;

public class EditorEvent {
    public final EditorEventType type;
    public final Map<String, Object> data = new HashMap<>();

    public EditorEvent(EditorEventType type) {
        this.type = type;
    }

    public EditorEvent with(String key, Object value) {
        data.put(key, value);
        return this;
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String key) {
        return (T) data.get(key);
    }

}
