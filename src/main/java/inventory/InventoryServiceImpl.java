package inventory;

import common.DataChange;
import common.DataSubject;
import common.InventoryService;
import common.Item;
import common.ValidationException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class InventoryServiceImpl implements InventoryService {
    private final ItemRepo repo;
    private final DataSubject changes;

    public InventoryServiceImpl(ItemRepo repo, DataSubject changes) {
        this.repo = Objects.requireNonNull(repo);
        this.changes = Objects.requireNonNull(changes);
    }

    @Override
    public List<Item> getItemsByUser(int userId) {
        requireUser(userId);
        return repo.findAllByUser(userId);
    }

    @Override
    public Optional<Item> getItemById(int userId, int itemId) {
        requireUser(userId);
        requireItemId(itemId);
        return repo.findByIdAndUser(itemId, userId);
    }

    public Item addItem(int userId, Item item) {
        validate(userId, item);
        if (item.getItemId() != 0) throw new ValidationException("New items must not have an ID.");
        Item saved = repo.insert(item);
        changes.notifyObservers(DataChange.INVENTORY);
        return saved;
    }

    public void updateItem(int userId, Item item) {
        validate(userId, item);
        requireItemId(item.getItemId());
        if (!repo.update(item)) throw new ValidationException("Item not found or not owned by this user.");
        changes.notifyObservers(DataChange.INVENTORY);
    }

    public void deleteItem(int userId, int itemId) {
        requireUser(userId);
        requireItemId(itemId);
        if (!repo.delete(itemId, userId)) throw new ValidationException("Item not found or not owned by this user.");
        changes.notifyObservers(DataChange.INVENTORY);
    }

    private static void validate(int userId, Item item) {
        requireUser(userId);
        if (item == null || item.getUserId() != userId) throw new ValidationException("Invalid item owner.");
        required(item.getName(), 255, "Name");
        required(item.getCategory(), 100, "Category");
        if (item.getPurchaseDate() == null) throw new ValidationException("Purchase date is required.");
        if (item.getQuantity() < 0) throw new ValidationException("Quantity cannot be negative.");
        if (item.getConditionStatus() != null && item.getConditionStatus().length() > 50)
            throw new ValidationException("Condition cannot exceed 50 characters.");
    }

    private static void required(String value, int max, String field) {
        if (value == null || value.isBlank() || value.length() > max)
            throw new ValidationException(field + " is required and must not exceed " + max + " characters.");
    }

    private static void requireUser(int userId) {
        if (userId <= 0) throw new ValidationException("A valid user is required.");
    }

    private static void requireItemId(int itemId) {
        if (itemId <= 0) throw new ValidationException("A valid item ID is required.");
    }
}
