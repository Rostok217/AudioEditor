package com.plusqk.audioeditor.client.state;

import com.plusqk.audioeditor.client.model.ProjectModel;
import com.plusqk.audioeditor.client.model.ProjectTrack;
import com.plusqk.audioeditor.client.model.composite.AudioProject;
import javafx.scene.control.TreeItem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EditorState {
    private final long userId;
    private ProjectModel project = new ProjectModel();
    private AudioProject audioProject;

    private final Map<Long, List<ProjectTrack>> trackCache = new HashMap<>();
    private final Map<Long, AudioProject> projectCache = new HashMap<>();

    private final Map<String, EditorContext.Selection> selectionsStore = new HashMap<>();
    private String activeTrackName = null;
    private TreeItem<String> currentProjectNode;
    private double activeTrackCursorFrac = 0.0;

    private boolean dirty = false;
    private boolean exitAfterSave = false;

    public EditorState(long userId) {
        this.userId = userId;
    }


    public long getUserId() { return userId; }

    public ProjectModel getProject() { return project; }
    public void setProject(ProjectModel project) { this.project = project; }

    public AudioProject getAudioProject() { return audioProject; }
    public void setAudioProject(AudioProject audioProject) { this.audioProject = audioProject; }

    public Map<Long, List<ProjectTrack>> getTrackCache() { return trackCache; }
    public Map<Long, AudioProject> getProjectCache() { return projectCache; }


    public Map<String, EditorContext.Selection> getSelections() {
        return selectionsStore;
    }

    public String getActiveTrackName() { return activeTrackName; }
    public void setActiveTrackName(String activeTrackName) { this.activeTrackName = activeTrackName; }

    public TreeItem<String> getCurrentProjectNode() { return currentProjectNode; }
    public void setCurrentProjectNode(TreeItem<String> currentProjectNode) { this.currentProjectNode = currentProjectNode; }

    public double getActiveTrackCursorFrac() { return activeTrackCursorFrac; }
    public void setActiveTrackCursorFrac(double activeTrackCursorFrac) { this.activeTrackCursorFrac = activeTrackCursorFrac; }

    public boolean isDirty() { return dirty; }
    public void setDirty(boolean dirty) { this.dirty = dirty; }

    public boolean isExitAfterSave() { return exitAfterSave; }
    public void setExitAfterSave(boolean exitAfterSave) { this.exitAfterSave = exitAfterSave; }
}