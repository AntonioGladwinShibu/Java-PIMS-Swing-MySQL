import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
import ui.Navigator;

public final class PimsApplication extends Application {
    @Override public void start(Stage primaryStage) {
        AppContext context = AppContext.getInstance();
        Navigator navigator = new Navigator(primaryStage, context.getSession(), context::createController);
        navigator.showLogin();
        // Release smoke test: load the real login FXML, then exit without authentication.
        if (getParameters().getRaw().contains("--smoke-test")) {
            Platform.runLater(() -> {
                if (!primaryStage.isShowing() || primaryStage.getScene() == null) {
                    throw new IllegalStateException("Packaged login view did not open");
                }
                System.out.println("PIMS_PACKAGED_SMOKE_OK");
                Platform.exit();
            });
        }
    }

    @Override public void stop() {
        AppContext.getInstance().getSession().clear();
    }
}
