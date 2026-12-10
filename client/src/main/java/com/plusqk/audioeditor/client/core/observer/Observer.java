package com.plusqk.audioeditor.client.core.observer;

import com.plusqk.audioeditor.client.core.event.EditorEvent;

public interface Observer {
    void update(EditorEvent event);
}