package com.plusqk.audioeditor.client.core.observer;

import com.plusqk.audioeditor.client.core.event.EditorEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AudioEditor implements Subject {
    private static final Logger logger = Logger.getLogger(AudioEditor.class.getName());

    private static final AudioEditor INSTANCE = new AudioEditor();
    private final List<Observer> observers = new ArrayList<>();

    private AudioEditor() { }

    public static AudioEditor getInstance() { return INSTANCE; }

    @Override
    public synchronized void attach(Observer o) {
        if (!observers.contains(o)) observers.add(o);
    }

    @Override
    public synchronized void detach(Observer o) {
        observers.remove(o);
    }

    @Override
    public synchronized void notifyObservers(EditorEvent event) {
        List<Observer> snapshot = new ArrayList<>(observers);
        for (Observer o : snapshot) {
            try {
                o.update(event);
            } catch (Exception ex) {
                logger.log(Level.SEVERE, "Error while notifying observer", ex);
            }
        }
    }
}