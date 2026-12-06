package ui;

import auth.UserSession;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;

/** Owns navigation and the lifetime of all authenticated module windows. FX thread only. */
public final class Navigator {
    public enum Module {
        INVENTORY("InventoryView.fxml", "Inventory"),
        LENDING("LendingFrame.fxml", "Lending"),
        MAINTENANCE("MaintenanceFrame.fxml", "Maintenance"),
        ANALYTICS("AnalyticsFrame.fxml", "Analytics");
        private final String resource;
        private final String title;
        Module(String resource, String title) {
            this.resource = resource;
            this.title = title;
        }
    }

    private final Stage primary;
    private final UserSession session;
    private final BiFunction<Class<?>, Navigator, Object> factory;
    private final Map<Module, Stage> windows = new EnumMap<>(Module.class);

    public Navigator(Stage primary, UserSession session,
                     BiFunction<Class<?>, Navigator, Object> factory) {
        this.primary = Objects.requireNonNull(primary);
        this.session = Objects.requireNonNull(session);
        this.factory = Objects.requireNonNull(factory);
        primary.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> endSession());
    }

    public void showLogin() {
        if (session.isAuthenticated()) throw new IllegalStateException("Log out first.");
        showPrimary("LoginView.fxml", "PIMS — Login");
    }

    public void showSignup() {
        if (session.isAuthenticated()) throw new IllegalStateException("Log out first.");
        showPrimary("SignupView.fxml", "PIMS — Signup");
    }

    public void showDashboard() {
        session.requireUserId();
        showPrimary("DashboardView.fxml", "PIMS — Dashboard");
    }

    public void open(Module module) {
        session.requireUserId();
        Stage existing = windows.get(module);
        if (existing != null && existing.isShowing()) {
            existing.toFront();
            existing.requestFocus();
            return;
        }
        Parent root = load(module.resource);
        Stage stage = new Stage();
        stage.initOwner(primary);
        stage.setTitle("PIMS — " + module.title);
        stage.setScene(new Scene(root));
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> windows.remove(module, stage));
        windows.put(module, stage);
        try {
            stage.show();
        } catch (RuntimeException e) {
            windows.remove(module, stage);
            stage.hide();
            throw e;
        }
    }

    public void logout() {
        // Load the replacement view before invalidating the current session.
        Parent login = load("LoginView.fxml");
        endSession();
        display(login, "PIMS — Login");
    }

    public void exit() { primary.close(); }

    private void endSession() {
        // Analytics detaches on WINDOW_HIDDEN; close observers before clearing identity.
        for (Stage window : new ArrayList<>(windows.values())) window.close();
        windows.clear();
        session.clear();
    }

    private void showPrimary(String resource, String title) { display(load(resource), title); }

    private void display(Parent root, String title) {
        primary.setTitle(title);
        primary.setScene(new Scene(root));
        primary.sizeToScene();
        if (!primary.isShowing()) primary.show();
        primary.centerOnScreen();
    }

    private Parent load(String resource) {
        URL url = Navigator.class.getResource("/" + resource);
        if (url == null) throw new IllegalStateException("Missing view: " + resource);
        FXMLLoader loader = new FXMLLoader(url);
        loader.setControllerFactory(type -> factory.apply(type, this));
        try {
            return loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Could not load view: " + resource, e);
        }
    }
}
