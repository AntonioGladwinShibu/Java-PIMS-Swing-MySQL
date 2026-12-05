import common.Dialogs;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URL;

/** Compatibility entry point: development screens now require ordinary login. */
public final class DevLauncher {
    static final String LENDING_VIEW="/LendingFrame.fxml";
    static final String MAINTENANCE_VIEW="/MaintenanceFrame.fxml";
    static final String ANALYTICS_VIEW="/AnalyticsFrame.fxml";

    private DevLauncher() { }

    public static void main(String[] args) {
        Main.main(args);
    }

    public static class DevApp {
        static void open(String fxmlPath, String title){
            AppContext.getInstance().getSession().requireUserId();
            URL location=DevLauncher.class.getResource(fxmlPath);
            if (location==null) {
                Dialogs.error("Cannot open screen", "FXML file not found: "+fxmlPath);
                return;
            }
            try{
                FXMLLoader loader=new FXMLLoader(location);
                loader.setControllerFactory(AppContext.getInstance()::createController);
                Parent root=loader.load();
                Stage window=new Stage();
                window.setTitle(title);
                window.setScene(new Scene(root));
                window.show();
            }catch(IOException | RuntimeException e){
                e.printStackTrace();
                Dialogs.error("Cannot open screen", e.getMessage());
            }
        }
    }
}
