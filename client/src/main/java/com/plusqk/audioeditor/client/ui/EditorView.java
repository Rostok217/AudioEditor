package com.plusqk.audioeditor.client.ui;

import com.plusqk.audioeditor.client.ui.controls.EditorToolbar;
import com.plusqk.audioeditor.client.ui.renderer.TrackRenderer;
import com.plusqk.audioeditor.client.ui.renderer.WaveformRenderer;
import com.plusqk.audioeditor.client.ui.tree.ProjectTreeItem;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

public class EditorView {
    private final BorderPane root = new BorderPane();
    private final VBox tracksPane = new VBox(15);
    private final ProjectTreeItem rootItem = new ProjectTreeItem(-1, "Projects");
    private final TreeView<String> tree = new TreeView<>(rootItem);
    private final TrackRenderer renderer = new WaveformRenderer();

    public EditorView() {
        setupLayout();
    }

    private void setupLayout() {
        root.setStyle("-fx-background-color: #101319; -fx-text-fill: white;");
        root.setPadding(new Insets(12));
        tree.setShowRoot(false);
        tree.setPrefWidth(260);
        rootItem.setExpanded(true);
        root.setLeft(tree);

        VBox center = new VBox(10);
        center.setPadding(new Insets(10));

        Label waveformLabel = new Label("Waveform View");
        waveformLabel.setTextFill(Color.WHITE);
        waveformLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        tracksPane.setPadding(new Insets(10));
        tracksPane.setBackground(new Background(new BackgroundFill(Color.web("#0b0f14"), new CornerRadii(10), Insets.EMPTY)));

        ScrollPane scroll = new ScrollPane(tracksPane);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #0b0f14; -fx-background-color: #0b0f14;");

        center.getChildren().addAll(waveformLabel, scroll);
        root.setCenter(center);
    }

    private final Label userLabel = new Label();
    private final Button logoutButton = new Button("Log out");

    public void setToolbar(EditorToolbar toolbar) {
        // Справа від панелі кнопок — ім'я користувача та кнопка виходу
        userLabel.setStyle("-fx-text-fill: #fbd5c5; -fx-font-size: 13px; -fx-font-weight: bold;");
        logoutButton.setStyle("""
            -fx-background-color: linear-gradient(to right, #ff9a56, #ff6a88);
            -fx-text-fill: white;
            -fx-font-weight: bold;
            -fx-background-radius: 14;
            -fx-padding: 5 14;
            -fx-cursor: hand;
        """);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox userBox = new HBox(10, userLabel, logoutButton);
        userBox.setAlignment(Pos.CENTER_RIGHT);

        HBox top = new HBox(toolbar, spacer, userBox);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(0, 0, 8, 0));
        root.setTop(top);
    }

    /** Показує, хто увійшов, і що робити при натисканні "Log out". */
    public void setUserInfo(String userName, Runnable onLogout) {
        userLabel.setText("Signed in as " + userName);
        logoutButton.setOnAction(e -> onLogout.run());
    }

    public Parent getRoot() { return root; }
    public VBox getTracksPane() { return tracksPane; }
    public TreeView<String> getTree() { return tree; }
    public ProjectTreeItem getRootItem() { return rootItem; }
    public TrackRenderer getRenderer() { return renderer; }

    public void drawPlaceholder() {
        tracksPane.getChildren().clear();
        tracksPane.getChildren().add(new Label("Select project"));
    }
}