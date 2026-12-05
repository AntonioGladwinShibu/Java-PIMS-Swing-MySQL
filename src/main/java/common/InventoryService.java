package common;
import java.util.List;
import java.util.Optional;

public interface InventoryService{
    List<Item> getItemsByUser(int userId);
    Optional<Item> getItemById(int userId, int itemId);
}
