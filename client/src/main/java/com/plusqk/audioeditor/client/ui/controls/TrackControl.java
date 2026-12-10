package com.plusqk.audioeditor.client.ui.controls;

import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

public class TrackControl extends VBox {

    private final String trackName;
    private final Canvas canvas;
    private final Slider volumeSlider;
    private final Slider cursorSlider;
    private final Label timeLabel;
    private ChoiceBox<String> speedBox;


    public TrackControl(String trackName, double initialVol) {
        this.trackName = trackName;
        this.setPadding(new Insets(6));
        this.setSpacing(6);
        this.setStyle("-fx-border-color: #2c3e50; -fx-border-width: 0 0 1 0;");

        Label title = new Label(trackName);
        title.setTextFill(Color.WHITE);
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        this.canvas = new Canvas(100, 160);

        this.volumeSlider = new Slider(0, 3.0, initialVol);
        this.volumeSlider.setPrefWidth(80);

        this.cursorSlider = new Slider(0, 1, 0);
        this.cursorSlider.setPrefWidth(300);

        this.timeLabel = new Label("00:00.000");
        timeLabel.setTextFill(Color.web("#cbd5e1"));

        this.getChildren().addAll(title, canvas);
    }

    public void addControlBar(HBox bar) {
        this.getChildren().add(bar);
    }

    public String getTrackName() {
        return trackName;
    }

    public Canvas getCanvas() {
        return canvas;
    }

    public Slider getVolumeSlider() {
        return volumeSlider;
    }

    public Slider getCursorSlider() {
        return cursorSlider;
    }

    public Label getTimeLabel() {
        return timeLabel;
    }

    public Label getTitleLabel() {
        return (Label) this.getChildren().get(0);
    }
    public ChoiceBox<String> getSpeedBox() {
        return speedBox;
    }
    public void setSpeedBox(ChoiceBox<String> speedBox) {
        this.speedBox = speedBox;
    }

}
