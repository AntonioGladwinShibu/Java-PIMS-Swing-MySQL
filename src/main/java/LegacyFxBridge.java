import javafx.application.Platform;

/** Temporary bridge until the legacy Swing dashboard is migrated. */
final class LegacyFxBridge {
    private static boolean started;
    private LegacyFxBridge() { }

    static synchronized void open(String path, String title) {
        if (!started) {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                DevLauncher.DevApp.open(path, title);
            });
            started = true;
        } else {
            Platform.runLater(() -> DevLauncher.DevApp.open(path, title));
        }
    }
}
