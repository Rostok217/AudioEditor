package com.plusqk.audioeditor.client.core;

import com.plusqk.audioeditor.client.core.controller.*;
import com.plusqk.audioeditor.client.core.event.EditorEvent;
import com.plusqk.audioeditor.client.core.event.EditorEventType;
import com.plusqk.audioeditor.client.core.mediator.ConcreteEditorMediator;
import com.plusqk.audioeditor.client.core.mediator.EditorMediator;
import com.plusqk.audioeditor.client.core.observer.AudioEditor;
import com.plusqk.audioeditor.client.model.ProjectModel;
import com.plusqk.audioeditor.client.model.ProjectTrack;
import com.plusqk.audioeditor.client.model.composite.AudioProject;
import com.plusqk.audioeditor.client.model.composite.AudioSegment;
import com.plusqk.audioeditor.client.model.composite.AudioTrack;
import com.plusqk.audioeditor.client.service.ProjectService;
import com.plusqk.audioeditor.client.service.ProjectUtils;
import com.plusqk.audioeditor.client.state.EditorContext;
import com.plusqk.audioeditor.client.state.EditorState;
import com.plusqk.audioeditor.client.state.HistoryManager;
import com.plusqk.audioeditor.client.ui.EditorView;
import com.plusqk.audioeditor.client.ui.controls.EditorToolbar;
import com.plusqk.audioeditor.client.ui.tree.ProjectTreeItem;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class EditorController implements EditorContext {

    private final Stage stage;
    private final EditorView view;
    private final EditorState state;

    private final HistoryManager historyManager;
    private final ProjectService projectService;

    /** Спостерігач, якого ми підписали на події; при виході його треба відписати. */
    private com.plusqk.audioeditor.client.core.observer.MediatorObserver mediatorObserver;

    public EditorController(Stage stage, long userId) {
        this(stage, userId, "User");
    }

    public EditorController(Stage stage, long userId, String userName) {
        this.stage = stage;
        this.state = new EditorState(userId);
        this.view = new EditorView();

        this.historyManager = new HistoryManager(this);
        this.projectService = new ProjectService();

        setupToolbar();
        setupMediator();
        setupInputHandlers();
        view.setUserInfo(userName, this::logout);

        view.drawPlaceholder();
    }

    /**
     * Вихід із системи: за потреби пропонує зберегти зміни,
     * потім повертає користувача на екран входу.
     */
    private void logout() {
        if (state.getAudioProject() != null && state.isDirty()) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setHeaderText("Save changes before logging out?");
            ButtonType saveBtn = new ButtonType("Save", ButtonBar.ButtonData.YES);
            ButtonType dontBtn = new ButtonType("Do not save", ButtonBar.ButtonData.NO);
            ButtonType cancelBtn = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
            alert.getButtonTypes().setAll(saveBtn, dontBtn, cancelBtn);

            Optional<ButtonType> res = alert.showAndWait();
            if (res.isEmpty() || res.get() == cancelBtn) return;

            if (res.get() == saveBtn) {
                toast("Saving before logout...");
                projectService.saveProject(state.getAudioProject())
                        .thenAccept(count -> Platform.runLater(this::finishLogout))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> alertError("Save failed: " + ex.getMessage()));
                            return null;
                        });
                return;
            }
        } else {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Log out?", ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText(null);
            if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        }
        finishLogout();
    }

    private void finishLogout() {
        // Зупиняємо будь-яке відтворення
        notifyEvent(EditorEventType.PLAYBACK_STOP, "trackName", state.getActiveTrackName());
        stopComposite();

        // Відписуємо медіатор цього редактора від подій (Observer),
        // інакше після повторного входу старий редактор продовжував би реагувати на події
        if (mediatorObserver != null) {
            AudioEditor.getInstance().detach(mediatorObserver);
            mediatorObserver = null;
        }

        stage.setOnCloseRequest(null);
        LoginController login = new LoginController(stage);
        stage.setScene(new javafx.scene.Scene(login.getUiRoot(), 960, 640));
        toast("Logged out.");
    }

    public Parent getUiRoot() {
        return view.getRoot();
    }

    private void setupToolbar() {
        EditorToolbar toolbar = new EditorToolbar(
                this::createNewProject,
                this::addTrack,
                this::importAudio,
                this::exportAudio,
                () -> { state.setExitAfterSave(false); saveAllChanges(); },
                this::refreshProject,
                this::playComposite,
                this::stopComposite
        );
        view.setToolbar(toolbar);
    }

    private void setupMediator() {
        var editor = AudioEditor.getInstance();
        EditorMediator mediator = new ConcreteEditorMediator();
        mediator.register("Project",      new ProjectModule(this));
        mediator.register("Track",        new TrackModule(this));
        mediator.register("Import",       new ImportModule(this));
        mediator.register("Waveform",     new WaveformModule(this));
        mediator.register("Playback",     new PlaybackModule(this));
        mediator.register("Export",       new ExportModule(this));
        mediator.register("Notification", new NotificationModule(this));
        mediator.register("Clipboard",    new ClipboardModule(this));

        mediatorObserver = new com.plusqk.audioeditor.client.core.observer.MediatorObserver(mediator);
        editor.attach(mediatorObserver);
    }

    private void setupInputHandlers() {
        view.getTree().getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel instanceof ProjectTreeItem pItem) {
                AudioEditor.getInstance().notifyObservers(
                        new EditorEvent(EditorEventType.PROJECT_SELECTED)
                                .with("projectId", pItem.getProjectId())
                                .with("projectName", pItem.getValue())
                                .with("projectNode", pItem)
                );
            }
        });

        view.getRoot().addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (state.getCurrentProjectNode() == null || state.getActiveTrackName() == null) return;
            String trackName = state.getActiveTrackName();

            if (e.isControlDown()) {
                switch (e.getCode()) {
                    case C -> notifyEvent(EditorEventType.CLIPBOARD_COPY, "trackName", trackName);
                    case V -> {
                        state.setActiveTrackName(trackName);
                        AudioEditor.getInstance().notifyObservers(
                                new EditorEvent(EditorEventType.CLIPBOARD_PASTE)
                                        .with("projectId", state.getProject().id)
                                        .with("trackName", trackName)
                                        .with("cursorFrac", state.getActiveTrackCursorFrac())
                        );
                    }
                    case X -> notifyEvent(EditorEventType.CLIPBOARD_CUT, "trackName", trackName);
                    case S -> { state.setExitAfterSave(false); saveAllChanges(); }
                    case Z -> {
                        if (e.isShiftDown()) historyManager.redo();
                        else historyManager.undo();
                    }
                }
                if (List.of(KeyCode.C, KeyCode.V, KeyCode.X, KeyCode.S, KeyCode.Z).contains(e.getCode())) e.consume();
            } else if (e.getCode() == KeyCode.DELETE) {
                notifyEvent(EditorEventType.CLIPBOARD_DELETE, "trackName", trackName);
                e.consume();
            }
        });

        stage.setOnCloseRequest(ev -> {
            ev.consume();
            if (confirmSaveBeforeExit()) {
                if (state.isDirty() && state.isExitAfterSave()) return;
                stage.close();
            }
        });
    }

    private void createNewProject() {
        Set<String> existing = getRootItem().getChildren().stream()
                .map(TreeItem::getValue).collect(Collectors.toSet());
        String name = ProjectUtils.generateUniqueName("My Project", existing);

        TextInputDialog d = new TextInputDialog(name);
        d.setHeaderText("New Project");

        d.showAndWait().ifPresent(n -> {
            String trimmed = n.trim();

            if (existing.contains(trimmed)) {
                alertWarn("Project name '" + trimmed + "' already exists. Please choose another one.");
                return;
            }

            if (!trimmed.isBlank()) {
                notifyEvent(EditorEventType.PROJECT_CREATE_REQUEST, "name", trimmed);
            }
        });
    }

    private void addTrack() {
        if (state.getProject().id == 0) {
            alertWarn("Select project first");
            return;
        }
        Set<String> existingNames = new HashSet<>();
        if (state.getAudioProject() != null) {
            state.getAudioProject().getChildren().forEach(c -> existingNames.add(c.getName()));
        }
        String safeName = ProjectUtils.generateUniqueName("Track 1", existingNames);

        AudioEditor.getInstance().notifyObservers(
                new EditorEvent(EditorEventType.TRACK_ADD_REQUEST)
                        .with("projectId", state.getProject().id)
                        .with("trackName", safeName)
        );
    }

    private void importAudio() {
        notifyEvent(EditorEventType.IMPORT_REQUEST, "stage", stage);
    }

    private void exportAudio() {
        notifyEvent(EditorEventType.EXPORT_REQUEST, "stage", stage);
    }

    private void refreshProject() {
        if (state.getCurrentProjectNode() != null) hydrateProjectFromServer(state.getProject().id);
    }

    public void saveAllChanges() {
        if (state.getAudioProject() == null) return;
        toast("Saving...");
        projectService.saveProject(state.getAudioProject())
                .thenAccept(count -> Platform.runLater(() -> {
                    alertInfo("Saved " + count + " segments.");
                    state.setDirty(false);
                    if (state.isExitAfterSave()) {
                        state.setExitAfterSave(false);
                        stage.close();
                    }
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        alertError("Save failed: " + ex.getMessage());
                        state.setExitAfterSave(false);
                    });
                    return null;
                });
    }

    public void hydrateProjectFromServer(long projectId) {
        toast("Loading...");
        projectService.loadProject(projectId)
                .thenAccept(data -> Platform.runLater(() -> {
                    state.setAudioProject(data.audioProject());
                    state.getProjectCache().put(projectId, data.audioProject());
                    state.getTrackCache().put(projectId, data.uiTracks());
                    state.setDirty(false);

                    AudioEditor.getInstance().notifyObservers(
                            new EditorEvent(EditorEventType.TRACKS_REFRESH_REQUEST)
                                    .with("projectNode", state.getCurrentProjectNode())
                    );
                    toast("Project restored!");
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> alertError("Load failed: " + ex.getMessage()));
                    return null;
                });
    }

    public void playComposite() {
        if (state.getAudioProject() != null) {
            CompletableFuture.runAsync(() -> {
                try { state.getAudioProject().play(); }
                catch (Exception e) { Platform.runLater(() -> alertError("Playback error: " + e.getMessage())); }
            });
        }
    }

    public void stopComposite() {
        if (state.getAudioProject() != null) state.getAudioProject().stop();
    }

    private void notifyEvent(EditorEventType type, String key, Object val) {
        AudioEditor.getInstance().notifyObservers(new EditorEvent(type).with(key, val));
    }

    private boolean confirmSaveBeforeExit() {
        if (state.getAudioProject() == null || !state.isDirty()) {
            state.setExitAfterSave(false);
            return true;
        }
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setHeaderText("Save changes before exiting?");
        ButtonType saveBtn = new ButtonType("Save", ButtonBar.ButtonData.YES);
        ButtonType dontBtn = new ButtonType("Do not save", ButtonBar.ButtonData.NO);
        ButtonType cancelBtn = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(saveBtn, dontBtn, cancelBtn);
        Optional<ButtonType> res = alert.showAndWait();
        if (res.isEmpty() || res.get() == cancelBtn) {
            state.setExitAfterSave(false);
            return false;
        }
        if (res.get() == saveBtn) {
            state.setExitAfterSave(true);
            saveAllChanges();
            return true;
        }
        state.setExitAfterSave(false);
        state.setDirty(false);
        return true;
    }

    private AudioTrack getTrack(String name) {
        if (state.getAudioProject() == null) return null;
        return (AudioTrack) state.getAudioProject().getChildren().stream()
                .filter(c -> c.getName().equals(name)).findFirst().orElse(null);
    }

    private AudioSegment getMainSegment(String name) {
        AudioTrack t = getTrack(name);
        return (t != null && !t.getChildren().isEmpty()) ? (AudioSegment) t.getChildren().get(0) : null;
    }

    @Override public long getUserId() { return state.getUserId(); }
    @Override public ProjectModel getProject() { return state.getProject(); }
    @Override public void setProject(ProjectModel pm) {
        state.setProject(pm);
        if (state.getProjectCache().containsKey(pm.id)) {
            state.setAudioProject(state.getProjectCache().get(pm.id));
        } else {
            state.setAudioProject(new AudioProject(pm.name));
            state.getProjectCache().put(pm.id, state.getAudioProject());
        }
        state.setDirty(false);
    }
    @Override public AudioProject getAudioProject() { return state.getAudioProject(); }
    @Override public TreeItem<String> getRootItem() { return view.getRootItem(); }
    @Override public TreeView<String> getTree() { return view.getTree(); }
    @Override public VBox getTracksPane() { return view.getTracksPane(); }
    @Override public void setCurrentProjectNode(TreeItem<String> node) { state.setCurrentProjectNode(node); }
    @Override public TreeItem<String> getCurrentProjectNode() { return state.getCurrentProjectNode(); }
    @Override public Stage getStage() { return stage; }
    @Override public String getActiveTrackName() { return state.getActiveTrackName(); }
    @Override public void setActiveTrackName(String name) { state.setActiveTrackName(name); }
    @Override public Map<Long, List<ProjectTrack>> getTrackCache() { return state.getTrackCache(); }
    @Override public Map<String, Selection> getSelections() { return state.getSelections(); }
    @Override public void setActiveTrackCursor(double frac) { state.setActiveTrackCursorFrac(frac); }
    @Override public double getActiveTrackCursor() { return state.getActiveTrackCursorFrac(); }
    @Override public void drawWaveform(Canvas c, String trackName) {
        AudioSegment seg = getMainSegment(trackName);
        var sel = state.getSelections().computeIfAbsent(trackName, k -> new Selection());

        double vol = 1.0;
        AudioTrack t = getTrack(trackName);
        if (t != null) vol = t.getVolume();

        view.getRenderer().render(c, seg, sel, vol, getTrackColor(trackName));
    }

    @Override public void drawEmptyBackground(Canvas c, String msg) {
        view.getRenderer().render(c, null, null, 1.0);
    }
    @Override public void redrawTrack(String trackName) {
        for (var node : view.getTracksPane().getChildren()) {
            if (node instanceof VBox box && !box.getChildren().isEmpty()
                    && box.getChildren().get(0) instanceof Label lbl
                    && lbl.getText().equals(trackName)) {

                if (box.getChildren().size() > 1 && box.getChildren().get(1) instanceof Canvas c) {
                    drawWaveform(c, trackName);
                    return;
                }
            }
        }
    }
    @Override public Parent getRoot() { return view.getRoot(); }
    @Override public void toast(String m) { System.out.println("ℹ " + m); }
    @Override public void alertInfo(String m) { new Alert(Alert.AlertType.INFORMATION, m).showAndWait(); }
    @Override public void alertWarn(String m) { new Alert(Alert.AlertType.WARNING, m).showAndWait(); }
    @Override public void alertError(String m) { new Alert(Alert.AlertType.ERROR, m).showAndWait(); }
    @Override public void pushHistorySnapshot(String reason) {
        state.setDirty(true);
        historyManager.pushSnapshot(reason);
    }

}