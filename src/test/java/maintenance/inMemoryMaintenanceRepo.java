package maintenance;
import common.FakeInventoryService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class inMemoryMaintenanceRepo implements MaintenanceRepo{
    private final FakeInventoryService inventory;
    private final Map<Integer, Maintenance> rows=new LinkedHashMap<>();
    private int nextId=1;
    public inMemoryMaintenanceRepo(FakeInventoryService inventory){
        this.inventory=inventory;
    }
    public Maintenance seed(int itemId, LocalDate last, LocalDate next) {
        return insert(new Maintenance(0, itemId, inventory.nameOf(itemId), last, next, ""));
    }

    public int size(){
        return rows.size();
    }
    @Override
    public List<Maintenance> findAllByUser(int userId){
        List<Maintenance> result=new ArrayList<>();
        for (Maintenance record:rows.values()){
            if (inventory.ownerOf(record.getItemId())==userId){
                result.add(record);
            }
        }
        return result;
    }
    @Override
    public Optional<Maintenance> findByIdAndUser(int maintenanceId, int userId){
        Maintenance record=rows.get(maintenanceId);
        return record!=null && inventory.ownerOf(record.getItemId())==userId
                ? Optional.of(record) : Optional.empty();
    }
    @Override
    public Maintenance insert(Maintenance maintenance){
        Maintenance saved=maintenance.withId(nextId++);
        rows.put(saved.getMaintenanceId(), saved);
        return saved;
    }
    @Override
    public boolean update(Maintenance maintenance, int userId){
        if (findByIdAndUser(maintenance.getMaintenanceId(), userId).isEmpty() || inventory.ownerOf(maintenance.getItemId())!=userId){
            return false;
        }
        rows.put(maintenance.getMaintenanceId(), maintenance);
        return true;
    }
    @Override
    public boolean delete(int maintenanceId, int userId){
        if (findByIdAndUser(maintenanceId, userId).isEmpty()){
            return false;
        }
        rows.remove(maintenanceId);
        return true;
    }
}
