import common.Dialogs;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URL;

public final class DevLauncher{
    static final String LENDING_VIEW="/LendingFrame.fxml";
    static final String MAINTENANCE_VIEW="/MaintenanceFrame.fxml";
    static final String ANALYTICS_VIEW="/AnalyticsFrame.fxml";

    private DevLauncher(){

    }
    public static void main(String[] args){
        Application.launch(DevApp.class, args);
    }

    public static class DevApp extends Application{
        @Override
        public void start(Stage stage){
            int userId=parseUserId(getParameters().getNamed().get("user"));
            LoginFrame.currentUserId=userId;
            Label title=new Label("Developer B – test launcher (user id "+userId+")");
            Button lending=new Button("Lending & Borrowing");
            Button maintenance=new Button("Maintenance Tracker");
            Button analytics=new Button("System Analytics");
            lending.setOnAction(event -> open(LENDING_VIEW, "Lending & Borrowing"));
            maintenance.setOnAction(event -> open(MAINTENANCE_VIEW, "Maintenance Tracker"));
            analytics.setOnAction(event -> open(ANALYTICS_VIEW, "System Analytics"));
            for (Button button : new Button[]{lending, maintenance, analytics}){
                button.setMaxWidth(Double.MAX_VALUE);
            }
            VBox root=new VBox(12, title, lending, maintenance, analytics);
            root.setPadding(new Insets(20));
            root.setAlignment(Pos.CENTER);
            stage.setTitle("PIMS – Developer B launcher");
            stage.setScene(new Scene(root, 380, 220));
            stage.show();
        }
        @Override
        public void stop(){
            DBConnection.getInstance().close();
        }
        private static void open(String fxmlPath, String title){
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
        private static int parseUserId(String value){
            if (value==null || value.isBlank()){
                return 1;
            }
            try{
                return Integer.parseInt(value.trim());
            }catch(NumberFormatException e){
                return 1;
            }
        }
    }
}
