package common;
import javafx.scene.control.DatePicker;
import javafx.util.StringConverter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;


public final class DateFields{
    public static final DateTimeFormatter FORMAT=DateTimeFormatter.ISO_LOCAL_DATE;
    private DateFields(){
    }
    public static void useIsoFormat(DatePicker picker){
        picker.setPromptText("yyyy-MM-dd");
        picker.setConverter(new StringConverter<LocalDate>(){
            @Override
            public String toString(LocalDate date){
                return date==null?"":FORMAT.format(date);
            }
            @Override
            public LocalDate fromString(String text){
                if (text==null||text.isBlank()){
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(),FORMAT);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
    }
    public static LocalDate read(DatePicker picker, String fieldLabel){
        String text=picker.getEditor().getText();
        if (text==null||text.isBlank()){
            picker.setValue(null);
            return null;
        }
        try {
            LocalDate date=LocalDate.parse(text.trim(),FORMAT);
            picker.setValue(date);
            return date;
        } catch (DateTimeParseException e){
            throw new ValidationException(fieldLabel+" must be a valid date in the format yyyy-MM-dd (for example 2026-12-31).");
        }
    }
    public static void set(DatePicker picker, LocalDate date){
        picker.setValue(date);
        picker.getEditor().setText(date==null?"":FORMAT.format(date));
    }
}
