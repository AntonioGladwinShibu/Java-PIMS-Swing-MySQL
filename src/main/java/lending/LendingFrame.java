package lending;
import shared.DataAccessException;
import shared.DateFields;
import shared.Dialogs;
import shared.InventoryService;
import shared.Item;
import shared.ItemChoices;
import shared.ValidationException;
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
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.util.function.IntSupplier;
import java.util.List;

public class LendingFrame{
    @FXML private ComboBox<Item> itemComboBox;
    @FXML private TextField personNameField;
    @FXML private DatePicker dateLentPicker;
    @FXML private DatePicker dueDatePicker;
    @FXML private Button markReturnedButton;
    @FXML private Label summaryLabel;
    @FXML private TableView<Lending> lendingTable;
    @FXML private TableColumn<Lending, Integer> lendingIdColumn;
    @FXML private TableColumn<Lending, Integer> itemIdColumn;
    @FXML private TableColumn<Lending, String> itemNameColumn;
    @FXML private TableColumn<Lending, String> personColumn;
    @FXML private TableColumn<Lending, LocalDate> dateLentColumn;
    @FXML private TableColumn<Lending, LocalDate> dueDateColumn;
    @FXML private TableColumn<Lending, String> statusColumn;

    private final LendingService lendingService;
    private final InventoryService inventoryService;
    private final IntSupplier currentUser;
    public LendingFrame(LendingService lendingService, InventoryService inventoryService, IntSupplier currentUser){
        this.lendingService = lendingService;
        this.inventoryService = inventoryService;
        this.currentUser = currentUser;
    }
    @FXML
    private void initialize(){
        lendingIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getLendingId()));
        itemIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getItemId()));
        itemNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getItemName()));
        personColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getPersonName()));
        dateLentColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getDateLent()));
        dueDateColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getDueDate()));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getStatus().toString()));

        lendingTable.setPlaceholder(new Label("No lending records yet."));
        markReturnedButton.setDisable(true);
        lendingTable.getSelectionModel().selectedItemProperty().addListener((observable, oldSelection, selection) -> markReturnedButton.setDisable(selection == null||!selection.isPending()));
        ItemChoices.configure(itemComboBox);
        DateFields.useIsoFormat(dateLentPicker);
        DateFields.useIsoFormat(dueDatePicker);
        resetForm();
        refreshAll();
    }
    @FXML
    private void onAddLending(){
        try {
            Item item = itemComboBox.getValue();
            LocalDate dateLent = DateFields.read(dateLentPicker, "Date lent");
            LocalDate dueDate = DateFields.read(dueDatePicker, "Due date");
            lendingService.lendItem(currentUserId(), item == null ? null : item.getItemId(), personNameField.getText(), dateLent, dueDate);
            Dialogs.info("Success", "Lending record added.");
            resetForm();
            refreshTable();
        } catch (ValidationException e) {
            Dialogs.warning("Cannot add the lending record", e.getMessage());
        } catch (DataAccessException e) {
            Dialogs.databaseError(e);
        }
    }
    @FXML
    private void onMarkReturned(){
        Lending selected=lendingTable.getSelectionModel().getSelectedItem();
        if (selected == null){
            Dialogs.warning("No record selected", "Select a pending record in the table first.");
            return;
        }
        try {
            lendingService.markAsReturned(currentUserId(), selected.getLendingId());
            Dialogs.info("Success", "\"" + selected.getItemName() + "\" was marked as returned.");
            refreshTable();
        } catch (ValidationException e) {
            Dialogs.warning("Cannot mark as returned", e.getMessage());
        } catch (DataAccessException e) {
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
        lendingTable.getScene().getWindow().hide();
    }

    private void refreshAll() {
        try {
            ItemChoices.setItems(itemComboBox, inventoryService.getItemsByUser(currentUserId()));
            refreshTable();
        } catch (DataAccessException e) {
            Dialogs.databaseError(e);
        }
    }
    private void refreshTable(){
        List<Lending> lendings = lendingService.getLendings(currentUserId());
        lendingTable.setItems(FXCollections.observableArrayList(lendings));
        long pending = lendings.stream().filter(Lending::isPending).count();
        summaryLabel.setText(lendings.size() + " record(s)  |  "+pending+" pending");
    }
    private void resetForm(){
        ItemChoices.select(itemComboBox, null);
        personNameField.clear();
        DateFields.set(dateLentPicker, LocalDate.now());
        DateFields.set(dueDatePicker, null);
        lendingTable.getSelectionModel().clearSelection();
    }
    private int currentUserId(){
        return currentUser.getAsInt();
    }
}
