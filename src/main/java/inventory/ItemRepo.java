package inventory;

import common.Item;
import java.util.List;
import java.util.Optional;

public interface ItemRepo {
    List<Item> findAllByUser(int userId);
    Optional<Item> findByIdAndUser(int itemId, int userId);
    Item insert(Item item);
    boolean update(Item item);
    boolean delete(int itemId, int userId);
}
