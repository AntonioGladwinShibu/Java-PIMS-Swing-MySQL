package common;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

public final class Dialogs{
    private Dialogs(){

    }
    public static void info(String title, String message){
        show(Alert.AlertType.INFORMATION, title, message);
    }
    public static void warning(String title, String message){
        show(Alert.AlertType.WARNING, title, message);
    }
    public static void error(String title, String message){
        show(Alert.AlertType.ERROR, title, message);
    }
    public static void databaseError(DataAccessException e){
        e.printStackTrace();
        String details=e.getCause()!=null?e.getCause().getMessage():"";
        error("Database error",e.getMessage()+"\n\nCheck that the MySQL service is running and that PIMS_DB_URL, PIMS_DB_USER and PIMS_DB_PASSWORD are correct."+(details == null || details.isBlank() ? "" : "\n\nDetails: " + details));
    }
    public static boolean confirm(String title, String message){
        Alert alert=new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setTitle(title);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.YES).isPresent();
    }
    private static void show(Alert.AlertType type, String title, String message){
        Alert alert=new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
