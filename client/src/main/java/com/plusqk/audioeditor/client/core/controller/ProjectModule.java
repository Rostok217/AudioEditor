package com.plusqk.audioeditor.client.core.controller;

import com.plusqk.audioeditor.client.core.EditorController;
import com.plusqk.audioeditor.client.core.event.EditorEvent;
import com.plusqk.audioeditor.client.core.event.EditorEventType;
import com.plusqk.audioeditor.client.core.mediator.AbstractColleague;
import com.plusqk.audioeditor.client.core.service.ProjectService;
import com.plusqk.audioeditor.client.core.service.TrackService;
import com.plusqk.audioeditor.client.model.ProjectModel;
import com.plusqk.audioeditor.client.state.EditorContext;
import com.plusqk.audioeditor.client.ui.tree.ProjectTreeItem;
import com.plusqk.audioeditor.common.dto.ProjectResponse;
import javafx.application.Platform;
import javafx.scene.control.*;

import java.util.List;

public class ProjectModule extends AbstractColleague {
    private final EditorContext ctx;
    private final ProjectService projectService;
    private final TrackService trackService;

    public ProjectModule(EditorContext ctx) {
        this.ctx = ctx;
        this.projectService = new ProjectService();
        this.trackService = new TrackService();

        setupContextMenu();
        loadUserProjects();
    }

    @Override public String key() { return "Project"; }

    @Override
    public void receive(EditorEvent e) {
        try {
            switch (e.type) {
                case PROJECT_CREATE_REQUEST -> onCreateProject(e);
                case PROJECT_SELECTED -> onProjectSelected(e);
                default -> {}
            }
        } catch (Exception ex) {
            ctx.alertError("Project error: " + ex.getMessage());
        }
    }

    private void onCreateProject(EditorEvent e) {
        long userId = ctx.getUserId();
        String name = e.get("name");

        new Thread(() -> {
            try {
                ProjectResponse res = projectService.createProject(userId, name);

                long id = res.id();
                String pname = (res.projectName() != null) ? res.projectName() : name;
                trackService.createTrack(id, "Track 1");

                Platform.runLater(() -> {
                    ProjectTreeItem item = new ProjectTreeItem(id, pname);
                    ctx.getRootItem().getChildren().add(item);

                    var pm = new ProjectModel();
                    pm.id = id; pm.name = pname; pm.userId = userId;
                    ctx.setProject(pm);
                    ctx.setCurrentProjectNode(item);

                    ctx.toast("Project created: " + pname);
                    send(new EditorEvent(EditorEventType.TRACKS_REFRESH_REQUEST).with("projectNode", item));
                });

            } catch (Exception ex) {
                Platform.runLater(() -> ctx.alertError("Creation failed: " + ex.getMessage()));
            }
        }).start();
    }

    private void loadUserProjects() {
        new Thread(() -> {
            try {
                long userId = ctx.getUserId();
                if (userId == 0) return;

                List<ProjectResponse> list = projectService.getUserProjects(userId);

                Platform.runLater(() -> {
                    ctx.getRootItem().getChildren().clear();
                    for (ProjectResponse p : list) {
                        ctx.getRootItem().getChildren().add(new ProjectTreeItem(p.id(), p.projectName()));
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                System.err.println("Failed to load projects: " + e.getMessage());
            }
        }).start();
    }

    private void onProjectSelected(EditorEvent e) {
        long pid = e.get("projectId");
        String pname = e.get("projectName");
        TreeItem<String> node = e.get("projectNode");

        var pm = new ProjectModel();
        pm.id = pid; pm.name = pname; pm.userId = ctx.getUserId();
        ctx.setProject(pm);
        ctx.setCurrentProjectNode(node);

        if (ctx instanceof EditorController controller) {
            controller.hydrateProjectFromServer(pid);
        }
    }

    private void setupContextMenu() {
        ContextMenu contextMenu = new ContextMenu();

        MenuItem renameItem = new MenuItem("Rename");
        renameItem.setOnAction(e -> {
            TreeItem<String> selected = ctx.getTree().getSelectionModel().getSelectedItem();
            if (selected instanceof ProjectTreeItem pItem) askAndRename(pItem);
        });

        MenuItem deleteItem = new MenuItem("Delete");
        deleteItem.setStyle("-fx-text-fill: red;");
        deleteItem.setOnAction(e -> {
            TreeItem<String> selected = ctx.getTree().getSelectionModel().getSelectedItem();
            if (selected instanceof ProjectTreeItem pItem) deleteProject(pItem);
        });

        contextMenu.getItems().addAll(renameItem, new SeparatorMenuItem(), deleteItem);
        ctx.getTree().setContextMenu(contextMenu);
    }

    private void askAndRename(ProjectTreeItem item) {
        TextInputDialog dialog = new TextInputDialog(item.getValue());
        dialog.setTitle("Rename Project");
        dialog.setHeaderText("Enter new name:");

        dialog.showAndWait().ifPresent(newName -> {
            String trimmed = newName.trim();
            if (trimmed.isBlank() || trimmed.equals(item.getValue())) return;

            new Thread(() -> {
                try {
                    projectService.renameProject(item.getProjectId(), trimmed);

                    Platform.runLater(() -> {
                        item.setValue(trimmed);
                        if (ctx.getProject().id == item.getProjectId()) {
                            ctx.getProject().name = trimmed;
                            if (ctx.getAudioProject() != null) ctx.getAudioProject().rename(trimmed);
                        }
                        ctx.toast("Renamed to: " + trimmed);
                    });

                } catch (Exception ex) {
                    Platform.runLater(() -> ctx.alertError("Rename failed: " + ex.getMessage()));
                }
            }).start();
        });
    }

    private void deleteProject(ProjectTreeItem item) {
        new Thread(() -> {
            try {
                projectService.deleteProject(item.getProjectId());

                Platform.runLater(() -> {
                    if (item.getParent() != null) {
                        item.getParent().getChildren().remove(item);
                    }

                    if (ctx.getProject() != null && ctx.getProject().id == item.getProjectId()) {
                        ctx.getTracksPane().getChildren().clear();
                        ctx.setProject(new ProjectModel());
                        ctx.setCurrentProjectNode(null);
                    }

                    ctx.toast("Project deleted.");
                });
            } catch (Exception ex) {
                Platform.runLater(() -> ctx.alertError("Delete failed: " + ex.getMessage()));
            }
        }).start();
    }
}