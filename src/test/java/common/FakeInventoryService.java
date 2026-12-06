package common;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class FakeInventoryService implements InventoryService{
    private final Map<Integer, Item> items=new LinkedHashMap<>();
    public Item addItem(int itemId, int userId, String name, int quantity){
        return addItem(itemId, userId, name, quantity, null);
    }
    public Item addItem(int itemId, int userId, String name, int quantity, LocalDate expiryDate){
        Item item = new Item(itemId, userId, name, "General", LocalDate.of(2026, 1, 1),
                expiryDate, quantity, "Good");
        items.put(itemId, item);
        return item;
    }
    public int ownerOf(int itemId){
        Item item=items.get(itemId);
        return item==null?-1:item.getUserId();
    }
    public String nameOf(int itemId){
        Item item=items.get(itemId);
        return item==null?null:item.getName();
    }
    @Override
    public List<Item> getItemsByUser(int userId){
        List<Item> result=new ArrayList<>();
        for (Item item:items.values()){
            if (item.getUserId()==userId){
                result.add(item);
            }
        }
        return result;
    }
    @Override
    public Optional<Item> getItemById(int userId, int itemId){
        Item item=items.get(itemId);
        return item!=null && item.getUserId()==userId?Optional.of(item):Optional.empty();
    }
}
