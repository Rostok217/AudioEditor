package com.plusqk.audioeditor.client.core.observer;

import com.plusqk.audioeditor.client.core.event.EditorEvent;

public interface Subject {
    void attach(Observer o);
    void detach(Observer o);
    void notifyObservers(EditorEvent event);
}