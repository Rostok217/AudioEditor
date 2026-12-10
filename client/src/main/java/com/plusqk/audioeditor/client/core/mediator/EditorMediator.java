package com.plusqk.audioeditor.client.core.mediator;

import com.plusqk.audioeditor.client.core.event.EditorEvent;

public interface EditorMediator {
    void register(String key, EditorColleague colleague);
    void onEvent(EditorColleague source, EditorEvent event);
}
