package ui;

import auth.AuthService;
import common.Dialogs;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public final class SignupController {
    @FXML private VBox form;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    private final AuthService auth;
    private final Navigator navigator;

    public SignupController(AuthService auth, Navigator navigator) {
        this.auth = auth;
        this.navigator = navigator;
    }

    @FXML private void onRegister() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        passwordField.clear();
        AuthTaskRunner.run(form, () -> { auth.register(username, password); return null; }, ignored -> {
            Dialogs.info("Account created", "Your account is ready. Please sign in.");
            navigator.showLogin();
        });
    }

    @FXML private void onBack() {
        try { navigator.showLogin(); }
        catch (RuntimeException e) { Dialogs.error("Navigation error", e.getMessage()); }
    }
}
