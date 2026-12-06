package ui;

import auth.AuthService;
import auth.UserSession;
import common.Dialogs;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public final class LoginController {
    @FXML private VBox form;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    private final AuthService auth;
    private final UserSession session;
    private final Navigator navigator;

    public LoginController(AuthService auth, UserSession session, Navigator navigator) {
        this.auth = auth;
        this.session = session;
        this.navigator = navigator;
    }

    @FXML private void onLogin() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        passwordField.clear();
        AuthTaskRunner.run(form, () -> auth.login(username, password), authenticated -> {
            if (!authenticated) {
                Dialogs.warning("Login failed", "Invalid username or password.");
                return;
            }
            try {
                navigator.showDashboard();
            } catch (RuntimeException e) {
                session.clear();
                throw e;
            }
        });
    }

    @FXML private void onSignup() {
        try { navigator.showSignup(); }
        catch (RuntimeException e) { Dialogs.error("Navigation error", e.getMessage()); }
    }
}
