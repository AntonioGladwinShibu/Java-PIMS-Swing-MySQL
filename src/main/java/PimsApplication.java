import javafx.application.Application;
import javafx.stage.Stage;
import ui.Navigator;

public final class PimsApplication extends Application {
    @Override public void start(Stage primaryStage) {
        AppContext context = AppContext.getInstance();
        Navigator navigator = new Navigator(primaryStage, context.getSession(), context::createController);
        navigator.showLogin();
    }

    @Override public void stop() {
        AppContext.getInstance().getSession().clear();
    }
}
