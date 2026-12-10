package com.plusqk.audioeditor.client.core;

import com.plusqk.audioeditor.client.net.ApiException;
import com.plusqk.audioeditor.client.service.AuthService;
import com.plusqk.audioeditor.client.ui.LoginView;
import com.plusqk.audioeditor.common.dto.UserDTO;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

/**
 * Логіка екрана входу/реєстрації:
 * перевірка полів, відправка запиту на сервер, перехід у редактор.
 */
public class LoginController {

    private static final int MIN_PASSWORD_LENGTH = 6;

    private final Stage stage;
    private final LoginView view;
    private final AuthService authService;

    public LoginController(Stage stage) {
        this.stage = stage;
        this.view = new LoginView();
        this.authService = new AuthService();

        setupHandlers();
    }

    public Parent getUiRoot() {
        return view.getRoot();
    }

    private void setupHandlers() {
        // Перемикання режимів
        view.getLoginTab().setOnAction(e -> view.setMode(LoginView.Mode.LOGIN));
        view.getRegisterTab().setOnAction(e -> view.setMode(LoginView.Mode.REGISTER));

        // Перевірка полів "на льоту"
        view.getNameField().textProperty().addListener((obs, o, n) ->
                view.updateNameStatus(isValidName(n)));

        view.getEmailField().textProperty().addListener((obs, o, n) ->
                view.updateEmailStatus(isValidEmail(n)));

        view.getPasswordField().textProperty().addListener((obs, o, n) -> {
            view.updatePasswordStatus(isValidPassword(n));
            if (!view.getConfirmField().getText().isEmpty()) {
                view.updateConfirmStatus(n.equals(view.getConfirmField().getText()));
            }
        });

        view.getConfirmField().textProperty().addListener((obs, o, n) ->
                view.updateConfirmStatus(n.equals(view.getPasswordField().getText())));

        view.getSubmitButton().setOnAction(e -> handleSubmit());
    }

    private void handleSubmit() {
        String name = view.getNameField().getText().trim();
        String email = view.getEmailField().getText().trim();
        String password = view.getPasswordField().getText();
        String confirm = view.getConfirmField().getText();
        boolean register = view.getMode() == LoginView.Mode.REGISTER;

        // --- Перевірка на клієнті ---
        if (register && !isValidName(name)) {
            view.setError("Please enter a valid name.");
            return;
        }
        if (!isValidEmail(email)) {
            view.setError("Please enter a valid email.");
            return;
        }
        if (!isValidPassword(password)) {
            view.setError("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
            return;
        }
        if (register && !password.equals(confirm)) {
            view.setError("Passwords do not match.");
            return;
        }

        view.setError("");
        view.setBusy(true);

        // --- Запит на сервер у фоновому потоці, щоб вікно не "зависало" ---
        Thread worker = new Thread(() -> {
            try {
                UserDTO user = register
                        ? authService.register(name, email, password)
                        : authService.login(email, password);

                Platform.runLater(() -> onSuccess(user, register));

            } catch (ApiException ex) {
                Platform.runLater(() -> {
                    view.setBusy(false);
                    view.setError(ex.getMessage());
                });
            } catch (Exception ex) {
                ex.printStackTrace();
                Platform.runLater(() -> {
                    view.setBusy(false);
                    view.setError("Failed to connect to server. Please try again.");
                });
            }
        }, "auth-request");
        worker.setDaemon(true);
        worker.start();
    }

    private void onSuccess(UserDTO user, boolean registered) {
        view.setBusy(false);

        String header = registered ? "Account created!" : "Welcome back!";
        alertInfo(header + "\nName: " + user.userName() + "\nEmail: " + user.userEmail());

        EditorController editorController = new EditorController(stage, user.id(), user.userName());
        stage.setScene(new Scene(editorController.getUiRoot(), 1200, 800));
    }

    private boolean isValidName(String name) {
        return name != null && name.matches("[A-Za-zА-Яа-яІіЇїЄєҐґ'\\s]{2,}");
    }

    private boolean isValidEmail(String email) {
        return email != null && email.matches("^[\\w._%+-]+@[\\w.-]+\\.[A-Za-z]{2,}$");
    }

    private boolean isValidPassword(String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH;
    }

    private void alertInfo(String msg) {
        new Alert(Alert.AlertType.INFORMATION, msg).showAndWait();
    }
}
