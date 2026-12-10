package com.plusqk.audioeditor.client.core.mediator;

import com.plusqk.audioeditor.client.core.event.EditorEvent;

public abstract class AbstractColleague implements EditorColleague {
    protected EditorMediator mediator;

    @Override public void setMediator(EditorMediator mediator) { this.mediator = mediator; }
    @Override public EditorMediator getMediator() { return mediator; }

    protected final void send(EditorEvent e) {
        if (mediator != null) mediator.onEvent(this, e);
    }

    @Override public abstract void receive(EditorEvent event);
    @Override public abstract String key();
}