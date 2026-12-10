package com.plusqk.audioeditor.client.state;

import com.plusqk.audioeditor.client.model.ProjectModel;
import com.plusqk.audioeditor.client.model.ProjectTrack;
import com.plusqk.audioeditor.client.model.composite.AudioProject;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import com.plusqk.audioeditor.client.ui.TrackColors;
import javafx.stage.Stage;

import java.util.List;
import java.util.Map;

public interface EditorContext {
    long getUserId();
    ProjectModel getProject();
    void setProject(ProjectModel pm);
    AudioProject getAudioProject();


    TreeItem<String> getRootItem();
    TreeView<String> getTree();
    VBox getTracksPane();
    void setCurrentProjectNode(TreeItem<String> node);
    TreeItem<String> getCurrentProjectNode();
    Stage getStage();
    String getActiveTrackName();
    void setActiveTrackName(String name);

    Map<Long, List<ProjectTrack>> getTrackCache();
    Map<String, Selection> getSelections();
    void setActiveTrackCursor(double frac);
    double getActiveTrackCursor();

    void drawWaveform(Canvas c, String trackName);
    
    default Color getTrackColor(String trackName) {
        ProjectModel project = getProject();
        if (project == null) return TrackColors.forIndex(0);
        List<ProjectTrack> tracks = getTrackCache().get(project.id);
        if (tracks == null) return TrackColors.forIndex(0);
        for (int i = 0; i < tracks.size(); i++) {
            if (tracks.get(i).getTrackName().equals(trackName)) return TrackColors.forIndex(i);
        }
        return TrackColors.forIndex(tracks.size());
    }
    void drawEmptyBackground(Canvas c, String msg);
    void redrawTrack(String trackName);

    Parent getRoot();

    void toast(String msg);
    void alertInfo(String msg);
    void alertWarn(String msg);
    void alertError(String msg);
    void pushHistorySnapshot(String reason);

    class Selection {

        public double xStart = -1;
        public double xEnd = -1;

        public void clear() {
            xStart = -1;
            xEnd = -1;
        }

        public boolean isActive() {
            return xStart >= 0 && xEnd >= 0 && xStart != xEnd;
        }

        public double left()  { return Math.min(xStart, xEnd); }
        public double right() { return Math.max(xStart, xEnd); }

        public double width() { return Math.abs(xEnd - xStart); }

    }

}