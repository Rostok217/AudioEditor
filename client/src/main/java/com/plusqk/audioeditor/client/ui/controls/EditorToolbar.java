package com.plusqk.audioeditor.client.ui.controls;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;

public class EditorToolbar extends HBox {

    public EditorToolbar(Runnable onNew,
                         Runnable onAddTrack,
                         Runnable onImport,
                         Runnable onExport,
                         Runnable onSave,
                         Runnable onRefresh,
                         Runnable onPlay,
                         Runnable onStop) {

        this.setSpacing(10);
        this.setAlignment(Pos.CENTER_LEFT);

        Button newProjectBtn = new Button("+ New Project");
        newProjectBtn.setOnAction(e -> onNew.run());

        Button addTrackBtn = new Button("+ Add Track");
        addTrackBtn.setOnAction(e -> onAddTrack.run());

        Button importBtn = new Button("Import Audio");
        importBtn.setOnAction(e -> onImport.run());

        Button exportBtn = new Button("Export Mix");
        exportBtn.setOnAction(e -> onExport.run());

        Button saveBtn = new Button("Save Project");
        saveBtn.setStyle("-fx-background-color: #22c55e; -fx-text-fill: white; -fx-font-weight: bold;");
        saveBtn.setOnAction(e -> onSave.run());

        Button refreshBtn = new Button("Refresh");
        refreshBtn.setOnAction(e -> onRefresh.run());

        Button playBtn = new Button("Play Project");
        playBtn.setOnAction(e -> onPlay.run());

        Button stopBtn = new Button("Stop Project");
        stopBtn.setOnAction(e -> onStop.run());

        this.getChildren().addAll(
                newProjectBtn, saveBtn, new Separator(),
                addTrackBtn, importBtn, exportBtn, refreshBtn,
                new Separator(),
                playBtn, stopBtn
        );
    }
}