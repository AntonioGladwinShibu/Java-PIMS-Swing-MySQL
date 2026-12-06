import common.*;
import inventory.*;
import java.time.LocalDate;
import java.util.*;
import java.sql.SQLException;

public class PimsBatch1Smoke {
    static class FakeRepo implements ItemRepo {
        private final Map<Integer, Item> items = new HashMap<>();
        public List<Item> findAllByUser(int user) { return items.values().stream().filter(i -> i.getUserId() == user).toList(); }
        public Optional<Item> findByIdAndUser(int id, int user) { return Optional.ofNullable(items.get(id)).filter(i -> i.getUserId() == user); }
        public Item insert(Item item) { Item saved = new Item(1,item.getUserId(),item.getName(),item.getCategory(),item.getPurchaseDate(),item.getExpiryDate(),item.getQuantity(),item.getConditionStatus()); items.put(1,saved); return saved; }
        public boolean update(Item item) { if (findByIdAndUser(item.getItemId(),item.getUserId()).isEmpty()) return false; items.put(item.getItemId(),item); return true; }
        public boolean delete(int id,int user) { if (findByIdAndUser(id,user).isEmpty()) return false; items.remove(id); return true; }
    }
    static Item item(int id,int user,int quantity) { return new Item(id,user,"Drill","Tools",LocalDate.of(2026,1,1),null,quantity,"Good"); }
    static void check(boolean ok,String name) { if (!ok) throw new AssertionError(name); System.out.println("PASS: "+name); }
    static void rejects(Runnable r,String name) { try { r.run(); throw new AssertionError(name); } catch(ValidationException expected) { System.out.println("PASS: "+name); } }
    public static void main(String[] args) throws Exception {
        FakeRepo repo = new FakeRepo(); DataChangeNotifier events = new DataChangeNotifier(); List<DataChange> log = new ArrayList<>(); events.attach(log::add);
        InventoryServiceImpl service = new InventoryServiceImpl(repo,events);
        rejects(() -> service.addItem(2,item(0,2,-1)),"negative quantity rejected");
        rejects(() -> service.addItem(2,item(0,3,1)),"wrong owner rejected");
        Item saved = service.addItem(2,item(0,2,1));
        check(saved.getItemId()==1 && log.equals(List.of(DataChange.INVENTORY)),"insert and notification");
        check(service.getItemById(3,1).isEmpty() && service.getItemsByUser(3).isEmpty(),"read ownership");
        rejects(() -> service.deleteItem(3,1),"cross-user deletion rejected");
        check(log.size()==1,"no notification after failed deletion");
        service.updateItem(2,item(1,2,0));
        check(service.getItemById(2,1).orElseThrow().getQuantity()==0 && log.size()==2,"update and notification");
        service.deleteItem(2,1);
        check(service.getItemsByUser(2).isEmpty() && log.size()==3,"delete and notification");
        JdbcItemRepo failed = new JdbcItemRepo(() -> { throw new SQLException("simulated outage"); });
        try { failed.findAllByUser(2); throw new AssertionError("expected exception"); } catch(DataAccessException e) { check(e.getCause() instanceof SQLException,"JDBC failure translated"); }
        try { DBConnection.getConnection(); throw new AssertionError("expected missing configuration"); } catch(SQLException e) { check(e.getMessage().contains("PIMS_DB_PASSWORD"),"missing DB password fails explicitly"); }
    }
}
