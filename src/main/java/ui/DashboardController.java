package ui;

import common.Dialogs;
import javafx.fxml.FXML;

public final class DashboardController {
    private final Navigator navigator;
    public DashboardController(Navigator navigator) { this.navigator = navigator; }

    @FXML private void onInventory() { open(Navigator.Module.INVENTORY); }
    @FXML private void onLending() { open(Navigator.Module.LENDING); }
    @FXML private void onMaintenance() { open(Navigator.Module.MAINTENANCE); }
    @FXML private void onAnalytics() { open(Navigator.Module.ANALYTICS); }

    @FXML private void onLogout() {
        if (Dialogs.confirm("Log out", "Close all module windows and return to login?")) {
            navigate(navigator::logout);
        }
    }

    @FXML private void onExit() {
        if (Dialogs.confirm("Exit", "Close PIMS?")) navigate(navigator::exit);
    }

    private void open(Navigator.Module module) { navigate(() -> navigator.open(module)); }
    private void navigate(Runnable action) {
        try { action.run(); }
        catch (RuntimeException e) { Dialogs.error("Navigation error", e.getMessage()); }
    }
}
