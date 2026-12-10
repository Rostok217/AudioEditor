package com.plusqk.audioeditor.client.core.observer;

import com.plusqk.audioeditor.client.core.event.EditorEvent;
import com.plusqk.audioeditor.client.core.mediator.EditorMediator;

public class MediatorObserver implements Observer {
    private final EditorMediator mediator;
    public MediatorObserver(EditorMediator mediator) { this.mediator = mediator; }
    @Override public void update(EditorEvent e) { mediator.onEvent(null, e); }
}
