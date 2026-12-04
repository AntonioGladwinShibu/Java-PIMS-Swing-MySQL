package maintenance;
import shared.DataChange;
import shared.DataSubject;
import shared.InventoryService;
import shared.Item;
import shared.ValidationException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
public class MaintenanceService{
    public static final int REMINDER_WINDOW_DAYS=30;
    private static final Comparator<Maintenance> MOST_RECENT_FIRST = Comparator.comparing(Maintenance::getLastMaintenance, Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder())).thenComparingInt(Maintenance::getMaintenanceId).reversed();
    private final MaintenanceRepository maintenanceRepository;
    private final InventoryService inventoryService;
    private final DataSubject dataChanges;
    private final Clock clock;
    public MaintenanceService(MaintenanceRepository maintenanceRepository, InventoryService inventoryService, DataSubject dataChanges){
        this(maintenanceRepository, inventoryService, dataChanges, Clock.systemDefaultZone());
    }
    public MaintenanceService(MaintenanceRepository maintenanceRepository, InventoryService inventoryService, DataSubject dataChanges, Clock clock){
        this.maintenanceRepository=maintenanceRepository;
        this.inventoryService=inventoryService;
        this.dataChanges=dataChanges;
        this.clock=clock;
    }
    public List<Maintenance> getRecords(int userId) {
        return maintenanceRepository.findAllByUser(userId);
    }
    public Maintenance addRecord(int userId, Integer itemId, LocalDate lastMaintenance, LocalDate nextMaintenance, String notes){
        Maintenance record=validate(userId,0, itemId, lastMaintenance, nextMaintenance, notes);
        Maintenance saved=maintenanceRepository.insert(record);
        dataChanges.notifyObservers(DataChange.MAINTENANCE);
        return saved;
    }
    public void updateRecord(int userId, int maintenanceId, Integer itemId, LocalDate lastMaintenance, LocalDate nextMaintenance, String notes){
        maintenanceRepository.findByIdAndUser(maintenanceId, userId).orElseThrow(() -> new ValidationException("This maintenance record was not found."));
        Maintenance record=validate(userId, maintenanceId, itemId, lastMaintenance, nextMaintenance, notes);
        if (!maintenanceRepository.update(record, userId)) {
            throw new ValidationException("The record could not be updated. Please refresh and try again.");
        }
        dataChanges.notifyObservers(DataChange.MAINTENANCE);
    }
    public void deleteRecord(int userId, int maintenanceId){
        if (!maintenanceRepository.delete(maintenanceId,userId)){
            throw new ValidationException("This maintenance record was not found.");
        }
        dataChanges.notifyObservers(DataChange.MAINTENANCE);
    }
    public List<Maintenance> getReminders(int userId){
        LocalDate limit=today().plusDays(REMINDER_WINDOW_DAYS);
        Map<Integer, Maintenance> latestPerItem=new LinkedHashMap<>();
        maintenanceRepository.findAllByUser(userId).stream().sorted(MOST_RECENT_FIRST).forEach(record->latestPerItem.putIfAbsent(record.getItemId(),record));
        return latestPerItem.values().stream().filter(record -> record.getNextMaintenance() != null)
                .filter(record -> !record.getNextMaintenance().isAfter(limit))
                .sorted(Comparator.comparing(Maintenance::getNextMaintenance))
                .collect(Collectors.toList());
    }
    public int countItemsDueForMaintenance(int userId){
        return getReminders(userId).size();
    }
    public LocalDate today(){
        return LocalDate.now(clock);
    }
    private Maintenance validate(int userId, int maintenanceId, Integer itemId, LocalDate lastMaintenance, LocalDate nextMaintenance, String notes){
        if (itemId==null){
            throw new ValidationException("Please select an item.");
        }
        if (lastMaintenance==null){
            throw new ValidationException("Please choose the date of the last maintenance.");
        }
        if (nextMaintenance==null){
            throw new ValidationException("Please choose the date of the next maintenance.");
        }
        if (nextMaintenance.isBefore(lastMaintenance)) {
            throw new ValidationException("The next maintenance cannot be before the last maintenance.");
        }
        String cleanNotes=notes==null?"":notes.trim();
        Item item=inventoryService.getItemById(userId, itemId).orElseThrow(() -> new ValidationException("This item was not found in your inventory."));
        return new Maintenance(maintenanceId, item.getItemId(), item.getName(), lastMaintenance, nextMaintenance, cleanNotes);
    }
}
