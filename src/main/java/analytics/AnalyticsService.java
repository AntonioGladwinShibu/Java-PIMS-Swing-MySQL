package analytics;
import lending.LendingService;
import maintenance.MaintenanceService;
import shared.InventoryService;
import shared.Item;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public class AnalyticsService{
    private final InventoryService inventoryService;
    private final LendingService lendingService;
    private final MaintenanceService maintenanceService;
    private final Clock clock;
    public AnalyticsService(InventoryService inventoryService, LendingService lendingService,MaintenanceService maintenanceService) {
        this(inventoryService, lendingService, maintenanceService, Clock.systemDefaultZone());
    }
    public AnalyticsService(InventoryService inventoryService, LendingService lendingService,MaintenanceService maintenanceService, Clock clock) {
        this.inventoryService = inventoryService;
        this.lendingService = lendingService;
        this.maintenanceService = maintenanceService;
        this.clock = clock;
    }
    public AnalyticsSummary getSummary(int userId){
        LocalDate today = LocalDate.now(clock);
        List<Item> items = inventoryService.getItemsByUser(userId);
        int totalItems = items.size();
        int expiredItems = (int) items.stream().filter(item -> item.isExpired(today)).count();
        int lentItems = lendingService.countItemsCurrentlyLent(userId);
        int maintenanceDueItems = maintenanceService.countItemsDueForMaintenance(userId);
        return new AnalyticsSummary(totalItems, lentItems, expiredItems, maintenanceDueItems);
    }
}
