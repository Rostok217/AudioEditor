package com.plusqk.audioeditor.client.core.mediator;

import com.plusqk.audioeditor.client.core.event.EditorEvent;

public interface EditorColleague {
    void setMediator(EditorMediator mediator);
    EditorMediator getMediator();
    void receive(EditorEvent event);
    String key();
}
