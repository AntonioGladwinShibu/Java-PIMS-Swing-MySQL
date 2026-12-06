package inventory;

import common.DataAccessException;
import common.DateFields;
import common.Dialogs;
import common.Item;
import common.ValidationException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.time.LocalDate;
import java.util.function.Function;
import java.util.function.IntSupplier;

/** Presentation only: all persistence and business validation are delegated to the service. */
public final class InventoryController {
    @FXML private TableView<Item> table;
    @FXML private TableColumn<Item, Integer> idColumn, quantityColumn;
    @FXML private TableColumn<Item, String> nameColumn, categoryColumn, conditionColumn;
    @FXML private TableColumn<Item, LocalDate> purchaseColumn, expiryColumn;
    @FXML private TextField idField, nameField, categoryField, quantityField, conditionField;
    @FXML private DatePicker purchasePicker, expiryPicker;
    @FXML private Button updateButton, deleteButton;
    @FXML private Label statusLabel;
    private final InventoryServiceImpl service;
    private final IntSupplier currentUser;

    public InventoryController(InventoryServiceImpl service, IntSupplier currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @FXML private void initialize() {
        bind(idColumn, Item::getItemId);
        bind(nameColumn, Item::getName);
        bind(categoryColumn, Item::getCategory);
        bind(purchaseColumn, Item::getPurchaseDate);
        bind(expiryColumn, Item::getExpiryDate);
        bind(quantityColumn, Item::getQuantity);
        bind(conditionColumn, Item::getConditionStatus);
        DateFields.useIsoFormat(purchasePicker);
        DateFields.useIsoFormat(expiryPicker);
        table.setPlaceholder(new Label("No inventory items"));
        updateButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        deleteButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        table.getSelectionModel().selectedItemProperty().addListener((o, old, item) -> {
            if (item != null) populate(item);
            else resetForm();
        });
        refresh();
    }

    private static <T> void bind(TableColumn<Item, T> column, Function<Item, T> getter) {
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
    }

    @FXML private void onAdd() {
        mutate(() -> {
            int user = currentUser.getAsInt();
            service.addItem(user, readItem(0, user));
        }, "Item added.");
    }

    @FXML private void onUpdate() {
        mutate(() -> {
            int user = currentUser.getAsInt();
            service.updateItem(user, readItem(selected().getItemId(), user));
        }, "Item updated.");
    }

    @FXML private void onDelete() {
        Item item = table.getSelectionModel().getSelectedItem();
        if (item == null) return;
        if (Dialogs.confirm("Delete item", "Delete this item and its associated lending and maintenance records?")) {
            mutate(() -> service.deleteItem(currentUser.getAsInt(), item.getItemId()), "Item deleted.");
        }
    }

    @FXML private void onRefresh() { refresh(); }
    @FXML private void onClear() { table.getSelectionModel().clearSelection(); resetForm(); }
    @FXML private void onClearExpiry() { DateFields.set(expiryPicker, null); }
    @FXML private void onClose() { table.getScene().getWindow().hide(); }

    private Item readItem(int id, int user) {

        int quantity;

        try {
            quantity = Integer.parseInt(
                    quantityField.getText().trim()
            );
        } catch (NumberFormatException e) {
            throw new ValidationException(
                    "Quantity must be a whole number."
            );
        }

        return new Item(
                id,
                user,
                nameField.getText(),
                categoryField.getText(),
                DateFields.read(
                        purchasePicker, "Purchase date"
                ),
                DateFields.read(
                        expiryPicker, "Expiry date"
                ),
                quantity,
                conditionField.getText()
        );
    }

    private Item selected() {
        Item item = table.getSelectionModel().getSelectedItem();
        if (item == null) throw new ValidationException("Select an item first.");
        return item;
    }

    private void populate(Item item) {
        idField.setText(Integer.toString(item.getItemId()));
        nameField.setText(item.getName());
        categoryField.setText(item.getCategory());
        quantityField.setText(Integer.toString(item.getQuantity()));
        conditionField.setText(item.getConditionStatus());
        DateFields.set(purchasePicker, item.getPurchaseDate());
        DateFields.set(expiryPicker, item.getExpiryDate());
    }

    private void resetForm() {
        idField.clear(); nameField.clear(); categoryField.clear(); quantityField.clear(); conditionField.clear();
        DateFields.set(purchasePicker, null);
        DateFields.set(expiryPicker, null);
    }

    private boolean refresh() {
        try {
            table.setItems(FXCollections.observableArrayList(service.getItemsByUser(currentUser.getAsInt())));
            onClear();
            statusLabel.setText(table.getItems().size() + " item(s)");
            return true;
        } catch (DataAccessException e) {
            statusLabel.setText("Refresh failed. Displayed data may be outdated.");
            Dialogs.databaseError(e);
        } catch (ValidationException | IllegalStateException e) {
            Dialogs.warning("Inventory unavailable", e.getMessage());
        }
        return false;
    }

    private void mutate(Runnable action, String message) {
        try { action.run(); }
        catch (ValidationException | IllegalStateException e) {
            Dialogs.warning("Inventory", e.getMessage()); return;
        } catch (DataAccessException e) {
            Dialogs.databaseError(e); return;
        }
        // Persistence succeeded. A failed read must not be reported as a failed write.
        if (refresh()) statusLabel.setText(message + " " + table.getItems().size() + " item(s)");
        else statusLabel.setText(message + " Refresh failed; use Refresh to reload.");
    }
}
