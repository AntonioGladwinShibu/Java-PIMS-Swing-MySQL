package analytics;
import lending.InMemoryLendingRepo;
import lending.LendingService;
import lending.LendingStatus;
import maintenance.inMemoryMaintenanceRepo;
import maintenance.MaintenanceService;
import common.DataChangeNotifier;
import common.FakeInventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("AnalyticsService")
class AnalyticsServiceTest{
    private static final int ME=1;
    private static final int OTHER_USER=2;
    private static final LocalDate TODAY=LocalDate.of(2026, 12, 2);
    private static final Clock FIXED_CLOCK=Clock.fixed(Instant.parse("2026-12-02T09:00:00Z"), ZoneOffset.UTC);
    private FakeInventoryService inventory;
    private InMemoryLendingRepo LendingRepo;
    private inMemoryMaintenanceRepo MaintenanceRepo;
    private AnalyticsService service;

    @BeforeEach
    void setUp(){
        inventory=new FakeInventoryService();
        LendingRepo=new InMemoryLendingRepo(inventory);
        MaintenanceRepo=new inMemoryMaintenanceRepo(inventory);
        DataChangeNotifier notifier=new DataChangeNotifier();
        LendingService lendingService=new LendingService(LendingRepo, inventory, notifier);
        MaintenanceService maintenanceService=new MaintenanceService(MaintenanceRepo, inventory, notifier, FIXED_CLOCK);
        service=new AnalyticsService(inventory, lendingService, maintenanceService, FIXED_CLOCK);
    }
    @Test
    @DisplayName("an empty inventory gives four zeros")
    void emptyInventoryGivesZeros(){
        assertEquals(new AnalyticsSummary(0, 0, 0, 0), service.getSummary(ME));
    }
    @Test
    @DisplayName("the four statistics follow the same rules as the other screens")
    void countsAllFourStatistics(){
        inventory.addItem(1, ME, "Milk", 1, TODAY.minusDays(1));
        inventory.addItem(2, ME, "Yogurt", 1, TODAY);
        inventory.addItem(3, ME, "Drill", 1, null);
        inventory.addItem(4, ME, "Car", 1, null);
        inventory.addItem(9, OTHER_USER, "Not mine", 1, TODAY.minusDays(9));
        LendingRepo.seed(3, "Sara", TODAY.minusDays(3), TODAY.plusDays(3), LendingStatus.PENDING);
        LendingRepo.seed(4, "Omar", TODAY.minusDays(9), TODAY.minusDays(2), LendingStatus.RETURNED);
        LendingRepo.seed(9, "Ali", TODAY, TODAY, LendingStatus.PENDING);
        MaintenanceRepo.seed(4, TODAY.minusMonths(6), TODAY.plusDays(10));
        MaintenanceRepo.seed(3, TODAY.minusMonths(1), TODAY.plusMonths(5));
        AnalyticsSummary summary=service.getSummary(ME);
        assertEquals(4, summary.totalItems());
        assertEquals(1, summary.lentItems());
        assertEquals(1, summary.expiredItems());
        assertEquals(1, summary.maintenanceDueItems());
    }
}
