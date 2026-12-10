package com.plusqk.audioeditor.client.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

/**
 * Екран входу та реєстрації.
 * Теплий градієнтний фон, напівпрозора "скляна" картка з формою по центру
 * і перемикач режимів "Sign in / Sign up" угорі картки.
 */
public class LoginView {

    public enum Mode { LOGIN, REGISTER }

    // --- Кольори теми ---
    private static final String ACCENT = "#ff7a59";
    private static final String TEXT_MAIN = "white";
    private static final String OK_COLOR = "#bbf7d0";
    private static final String ERR_COLOR = "#fecaca";

    private static final String FIELD_STYLE = """
            -fx-background-color: rgba(255,255,255,0.92);
            -fx-background-radius: 12;
            -fx-border-color: transparent;
            -fx-border-radius: 12;
            -fx-padding: 10 14;
            -fx-font-size: 13px;
            -fx-prompt-text-fill: #9a7b70;
            """;

    private static final String TAB_ACTIVE = """
            -fx-background-color: white;
            -fx-text-fill: %s;
            -fx-font-weight: bold;
            -fx-background-radius: 18;
            -fx-padding: 7 22;
            -fx-cursor: hand;
            """.formatted(ACCENT);

    private static final String TAB_INACTIVE = """
            -fx-background-color: transparent;
            -fx-text-fill: rgba(255,255,255,0.85);
            -fx-background-radius: 18;
            -fx-padding: 7 22;
            -fx-cursor: hand;
            """;

    private final StackPane root = new StackPane();

    private final Label title = new Label();
    private final Label subtitle = new Label();

    private final Button loginTab = new Button("Sign in");
    private final Button registerTab = new Button("Sign up");

    private final TextField nameField = new TextField();
    private final TextField emailField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final PasswordField confirmField = new PasswordField();

    private final Label nameStatus = new Label();
    private final Label emailStatus = new Label();
    private final Label passwordStatus = new Label();
    private final Label confirmStatus = new Label();

    private final Label errorLabel = new Label();
    private final Button submitButton = new Button();

    private final VBox nameBox = new VBox(4);
    private final VBox confirmBox = new VBox(4);

    private Mode mode = Mode.LOGIN;

    public LoginView() {
        setupLayout();
        setMode(Mode.LOGIN);
    }

    private void setupLayout() {
        // --- Фон: теплий градієнт ---
        root.setPadding(new Insets(32));
        root.setStyle("""
            -fx-background-color: linear-gradient(to bottom right, #ff9a56, #ff6a88, #c86dd7);
            -fx-font-family: 'Segoe UI', sans-serif;
        """);

        // --- Заголовок ---
        title.setStyle("""
            -fx-text-fill: white;
            -fx-font-size: 28px;
            -fx-font-weight: bold;
        """);
        subtitle.setStyle("-fx-text-fill: rgba(255,255,255,0.85); -fx-font-size: 13px;");

        // --- Перемикач режимів ---
        HBox tabs = new HBox(4, loginTab, registerTab);
        tabs.setAlignment(Pos.CENTER);
        tabs.setPadding(new Insets(4));
        tabs.setMaxWidth(Region.USE_PREF_SIZE);
        tabs.setStyle("-fx-background-color: rgba(255,255,255,0.22); -fx-background-radius: 22;");

        // --- Поля ---
        nameField.setPromptText("Your name");
        emailField.setPromptText("Email");
        passwordField.setPromptText("Password (min 6 characters)");
        confirmField.setPromptText("Repeat password");

        for (TextField f : new TextField[]{nameField, emailField, passwordField, confirmField}) {
            f.setStyle(FIELD_STYLE);
            f.setMaxWidth(300);
        }
        for (Label l : new Label[]{nameStatus, emailStatus, passwordStatus, confirmStatus}) {
            l.setStyle("-fx-font-size: 11px;");
            l.setTextFill(Color.web(TEXT_MAIN));
        }

        nameBox.getChildren().addAll(nameField, nameStatus);
        VBox emailBox = new VBox(4, emailField, emailStatus);
        VBox passwordBox = new VBox(4, passwordField, passwordStatus);
        confirmBox.getChildren().addAll(confirmField, confirmStatus);

        // --- Кнопка ---
        submitButton.setMaxWidth(300);
        submitButton.setDefaultButton(true); // Enter = натиснути
        submitButton.setStyle("""
            -fx-background-color: white;
            -fx-text-fill: %s;
            -fx-font-size: 14px;
            -fx-font-weight: bold;
            -fx-background-radius: 22;
            -fx-padding: 11 22;
            -fx-cursor: hand;
        """.formatted(ACCENT));

        errorLabel.setTextFill(Color.web(ERR_COLOR));
        errorLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");
        errorLabel.setWrapText(true);
        errorLabel.setMaxWidth(300);

        VBox form = new VBox(8, nameBox, emailBox, passwordBox, confirmBox, submitButton, errorLabel);
        form.setAlignment(Pos.CENTER);
        form.setMaxWidth(300);

        // --- "Скляна" картка ---
        VBox card = new VBox(18, title, subtitle, tabs, form);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(34, 40, 30, 40));
        card.setMaxWidth(400);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setStyle("""
            -fx-background-color: rgba(255,255,255,0.16);
            -fx-background-radius: 24;
            -fx-border-color: rgba(255,255,255,0.45);
            -fx-border-radius: 24;
            -fx-border-width: 1;
        """);
        card.setEffect(new DropShadow(30, Color.rgb(90, 20, 60, 0.35)));

        root.getChildren().add(card);
        StackPane.setAlignment(card, Pos.CENTER);
    }

    /** Перемикає вигляд форми між входом і реєстрацією. */
    public void setMode(Mode newMode) {
        this.mode = newMode;
        boolean register = newMode == Mode.REGISTER;

        title.setText(register ? "Create account" : "Welcome back");
        subtitle.setText(register
                ? "Sign up to save your projects on the server"
                : "Sign in to continue to Audio Editor");
        submitButton.setText(register ? "Create account" : "Sign in");

        loginTab.setStyle(register ? TAB_INACTIVE : TAB_ACTIVE);
        registerTab.setStyle(register ? TAB_ACTIVE : TAB_INACTIVE);

        // Ім'я та підтвердження пароля потрібні тільки при реєстрації
        nameBox.setVisible(register);
        nameBox.setManaged(register);
        confirmBox.setVisible(register);
        confirmBox.setManaged(register);

        clearStatuses();
        setError("");
    }

    public void clearStatuses() {
        for (Label l : new Label[]{nameStatus, emailStatus, passwordStatus, confirmStatus}) {
            l.setText("");
        }
    }

    public Mode getMode() { return mode; }
    public Parent getRoot() { return root; }
    public TextField getNameField() { return nameField; }
    public TextField getEmailField() { return emailField; }
    public PasswordField getPasswordField() { return passwordField; }
    public PasswordField getConfirmField() { return confirmField; }
    public Button getSubmitButton() { return submitButton; }
    public Button getLoginTab() { return loginTab; }
    public Button getRegisterTab() { return registerTab; }

    public void setError(String msg) {
        errorLabel.setText(msg);
    }

    public void setBusy(boolean busy) {
        submitButton.setDisable(busy);
        loginTab.setDisable(busy);
        registerTab.setDisable(busy);
        if (busy) submitButton.setText("Please wait...");
        else submitButton.setText(mode == Mode.REGISTER ? "Create account" : "Sign in");
    }

    public void updateNameStatus(boolean isValid) {
        setStatus(nameStatus, isValid, "Valid name", "Only letters and spaces (min 2 chars)");
    }

    public void updateEmailStatus(boolean isValid) {
        setStatus(emailStatus, isValid, "Valid email", "Invalid email format");
    }

    public void updatePasswordStatus(boolean isValid) {
        setStatus(passwordStatus, isValid, "Password OK", "At least 6 characters");
    }

    public void updateConfirmStatus(boolean isValid) {
        setStatus(confirmStatus, isValid, "Passwords match", "Passwords do not match");
    }

    private void setStatus(Label label, boolean ok, String okText, String errText) {
        label.setText(ok ? okText : errText);
        label.setTextFill(Color.web(ok ? OK_COLOR : ERR_COLOR));
    }
}
