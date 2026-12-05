package maintenance;
import common.DataAccessException;
import common.DateFields;
import common.Dialogs;
import common.InventoryService;
import common.Item;
import common.ItemChoices;
import common.ValidationException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import java.time.LocalDate;
import java.util.function.IntSupplier;
import java.util.List;


public class MaintenanceFrame{
    @FXML private ComboBox<Item> itemComboBox;
    @FXML private DatePicker lastDatePicker;
    @FXML private DatePicker nextDatePicker;
    @FXML private TextArea notesArea;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;
    @FXML private Label summaryLabel;
    @FXML private TableView<Maintenance> maintenanceTable;
    @FXML private TableColumn<Maintenance, Integer> maintenanceIdColumn;
    @FXML private TableColumn<Maintenance, Integer> itemIdColumn;
    @FXML private TableColumn<Maintenance, String> itemNameColumn;
    @FXML private TableColumn<Maintenance, LocalDate> lastDateColumn;
    @FXML private TableColumn<Maintenance, LocalDate> nextDateColumn;
    @FXML private TableColumn<Maintenance, String> notesColumn;

    private final MaintenanceService maintenanceService;
    private final InventoryService inventoryService;

    private final IntSupplier currentUser;
    public MaintenanceFrame(MaintenanceService maintenanceService, InventoryService inventoryService, IntSupplier currentUser) {
        this.maintenanceService=maintenanceService;
        this.inventoryService=inventoryService;
        this.currentUser=currentUser;
    }
    @FXML
    private void initialize(){
        maintenanceIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getMaintenanceId()));
        itemIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getItemId()));
        itemNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getItemName()));
        lastDateColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getLastMaintenance()));
        nextDateColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getNextMaintenance()));
        notesColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getNotes() == null ? "" : cell.getValue().getNotes()));
        maintenanceTable.setPlaceholder(new Label("No maintenance records yet."));
        maintenanceTable.getSelectionModel().selectedItemProperty().addListener((observable, oldSelection, selection) -> onRecordSelected(selection));
        ItemChoices.configure(itemComboBox);
        DateFields.useIsoFormat(lastDatePicker);
        DateFields.useIsoFormat(nextDatePicker);
        resetForm();
        refreshAll();
    }
    @FXML
    private void onAddRecord(){
        try{
            maintenanceService.addRecord(currentUserId(), selectedItemId(), DateFields.read(lastDatePicker, "Last maintenance date"),
                    DateFields.read(nextDatePicker, "Next maintenance date"),
                    notesArea.getText());
            Dialogs.info("Success", "Maintenance record added.");
            resetForm();
            refreshTable();
        }catch(ValidationException e){
            Dialogs.warning("Cannot add the maintenance record", e.getMessage());
        }catch(DataAccessException e){
            Dialogs.databaseError(e);
        }
    }
    @FXML
    private void onUpdateRecord() {
        Maintenance selected = maintenanceTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.warning("No record selected", "Select the record to update in the table first.");
            return;
        }
        try {
            maintenanceService.updateRecord(currentUserId(), selected.getMaintenanceId(), selectedItemId(),
                    DateFields.read(lastDatePicker, "Last maintenance date"),
                    DateFields.read(nextDatePicker, "Next maintenance date"),
                    notesArea.getText());
            Dialogs.info("Success", "Maintenance record updated.");
            resetForm();
            refreshTable();
        } catch (ValidationException e) {
            Dialogs.warning("Cannot update the maintenance record", e.getMessage());
        } catch (DataAccessException e) {
            Dialogs.databaseError(e);
        }
    }

    @FXML
    private void onDeleteRecord() {
        Maintenance selected = maintenanceTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.warning("No record selected", "Select the record to delete in the table first.");
            return;
        }
        if (!Dialogs.confirm("Confirm delete", "Delete maintenance record #" + selected.getMaintenanceId()
                + " of \"" + selected.getItemName() + "\"?")) {
            return;
        }
        try {
            maintenanceService.deleteRecord(currentUserId(), selected.getMaintenanceId());
            Dialogs.info("Success", "Maintenance record deleted.");
            resetForm();
            refreshTable();
        } catch (ValidationException e) {
            Dialogs.warning("Cannot delete the maintenance record", e.getMessage());
        } catch (DataAccessException e) {
            Dialogs.databaseError(e);
        }
    }
    @FXML
    private void onCheckReminders() {
        try {
            List<Maintenance> reminders = maintenanceService.getReminders(currentUserId());
            if (reminders.isEmpty()) {
                Dialogs.info("Maintenance check", "No maintenance due in the next "
                        + MaintenanceService.REMINDER_WINDOW_DAYS + " days. You're all set!");
                return;
            }
            LocalDate today = maintenanceService.today();
            StringBuilder message = new StringBuilder("Items due within "
                    + MaintenanceService.REMINDER_WINDOW_DAYS + " days or overdue:\n\n");
            for (Maintenance reminder : reminders) {
                message.append(reminderLine(reminder, today)).append('\n');
            }
            Dialogs.warning("Maintenance reminders (" + reminders.size() + ")", message.toString());
        } catch (DataAccessException e){
            Dialogs.databaseError(e);
        }
    }
    @FXML
    private void onRefresh(){
        refreshAll();
    }
    @FXML
    private void onClearForm(){
        resetForm();
    }
    @FXML
    private void onClose(){
        maintenanceTable.getScene().getWindow().hide();
    }
    private void onRecordSelected(Maintenance selection) {
        updateButton.setDisable(selection == null);
        deleteButton.setDisable(selection == null);
        if (selection != null) {
            ItemChoices.select(itemComboBox, selection.getItemId());
            DateFields.set(lastDatePicker, selection.getLastMaintenance());
            DateFields.set(nextDatePicker, selection.getNextMaintenance());
            notesArea.setText(selection.getNotes() == null ? "" : selection.getNotes());
        }
    }

    private void refreshAll() {
        try {
            ItemChoices.setItems(itemComboBox, inventoryService.getItemsByUser(currentUserId()));
            refreshTable();
        } catch (DataAccessException e) {
            Dialogs.databaseError(e);
        }
    }
    private void refreshTable() {
        List<Maintenance> records = maintenanceService.getRecords(currentUserId());
        maintenanceTable.setItems(FXCollections.observableArrayList(records));
        int due = maintenanceService.countItemsDueForMaintenance(currentUserId());
        summaryLabel.setText(records.size() + " record(s)  |  " + due + " item(s) due within "
                + MaintenanceService.REMINDER_WINDOW_DAYS + " days or overdue");
    }
    private void resetForm() {
        maintenanceTable.getSelectionModel().clearSelection();
        ItemChoices.select(itemComboBox, null);
        DateFields.set(lastDatePicker, null);
        DateFields.set(nextDatePicker, null);
        notesArea.clear();
        updateButton.setDisable(true);
        deleteButton.setDisable(true);
    }
    private Integer selectedItemId() {
        Item item=itemComboBox.getValue();
        return item==null?null:item.getItemId();
    }
    private static String reminderLine(Maintenance reminder, LocalDate today){
        long days=reminder.daysUntilNext(today);
        if (days<0) {
            return String.format("- %s: OVERDUE by %d day(s) (was due %s)",
                    reminder.getItemName(), -days, reminder.getNextMaintenance());
        }
        if (days==0) {
            return String.format("- %s: due TODAY", reminder.getItemName());
        }
        return String.format("- %s: due on %s (in %d day(s))",
                reminder.getItemName(), reminder.getNextMaintenance(), days);
    }
    private int currentUserId() {
        return currentUser.getAsInt();
    }
}
