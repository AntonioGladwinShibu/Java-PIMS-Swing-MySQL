package maintenance;
import common.DataChange;
import common.DataChangeNotifier;
import common.DataObserverSpy;
import common.FakeInventoryService;
import common.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("MaintenanceService")
class MaintenanceServiceTest{
    private static final int ME=1;
    private static final int OTHER_USER=2;
    private static final LocalDate TODAY=LocalDate.of(2026, 12, 2);
    private static final Clock FIXED_CLOCK=Clock.fixed(Instant.parse("2026-12-02T15:30:00Z"), ZoneOffset.UTC);
    private FakeInventoryService inventory;
    private inMemoryMaintenanceRepo repository;
    private DataObserverSpy observer;
    private MaintenanceService service;

    @BeforeEach
    void setUp(){
        inventory=new FakeInventoryService();
        inventory.addItem(10, ME, "Car", 1);
        inventory.addItem(11, ME, "Boiler", 1);
        inventory.addItem(12, ME, "Bike", 1);
        inventory.addItem(20, OTHER_USER, "Someone else's car", 1);
        repository=new inMemoryMaintenanceRepo(inventory);
        DataChangeNotifier notifier=new DataChangeNotifier();
        observer = new DataObserverSpy();
        notifier.attach(observer);

        service = new MaintenanceService(repository, inventory, notifier, FIXED_CLOCK);
    }

    @Test
    @DisplayName("adding a record saves it with trimmed notes and notifies the observers")
    void addRecord_savesAndNotifies(){
        Maintenance saved=service.addRecord(ME, 10, TODAY, TODAY.plusMonths(6), "Oil change");
        assertTrue(saved.getMaintenanceId() > 0);
        assertEquals("Oil change", saved.getNotes());
        assertEquals("Car", saved.getItemName());
        assertEquals(List.of(DataChange.MAINTENANCE), observer.received);
    }
    @Test
    @DisplayName("notes are optional")
    void addRecord_acceptsEmptyNotes(){
        assertEquals("", service.addRecord(ME, 10, TODAY, TODAY, null).getNotes());
    }
    @Test
    @DisplayName("missing item or dates are refused, nothing saved or notified")
    void addRecord_rejectsMissingFields(){
        assertThrows(ValidationException.class, () -> service.addRecord(ME, null, TODAY, TODAY, ""));
        assertThrows(ValidationException.class, () -> service.addRecord(ME, 10, null, TODAY, ""));
        assertThrows(ValidationException.class, () -> service.addRecord(ME, 10, TODAY, null, ""));
        assertEquals(0, repository.size());
        assertTrue(observer.received.isEmpty());
    }
    @Test
    @DisplayName("next maintenance one day before the last one is refused")
    void addRecord_refusesNextBeforeLast(){
        assertThrows(ValidationException.class, () -> service.addRecord(ME, 10, TODAY, TODAY.minusDays(1), ""));
    }
    @Test
    @DisplayName("next maintenance on the same day as the last one is accepted")
    void addRecord_acceptsNextOnSameDay() {
        assertEquals(TODAY, service.addRecord(ME, 10, TODAY, TODAY, "").getNextMaintenance());
    }
    @Test
    @DisplayName("regression: a log cannot be attached to another user's item (MaintenanceFrame bug)")
    void addRecord_rejectsItemOfAnotherUser(){
        assertThrows(ValidationException.class, () -> service.addRecord(ME, 20, TODAY, TODAY, ""));
        assertEquals(0, repository.size());
    }
    @Test
    @DisplayName("regression: updating changes the existing row instead of inserting a duplicate")
    void updateRecord_changesExistingRow(){
        Maintenance saved=service.addRecord(ME, 10, TODAY, TODAY.plusDays(90), "Old");
        observer.received.clear();
        service.updateRecord(ME, saved.getMaintenanceId(),11,TODAY,TODAY.plusDays(10), "New");
        Maintenance updated=repository.findByIdAndUser(saved.getMaintenanceId(), ME).orElseThrow();
        assertEquals(1, repository.size());
        assertEquals(11, updated.getItemId());
        assertEquals("New", updated.getNotes());
        assertEquals(List.of(DataChange.MAINTENANCE), observer.received);
    }

    @Test
    @DisplayName("updating an unknown record, another user's record, or moving it to another user's item is refused")
    void updateRecord_refusesForeignOrUnknownRecords(){
        Maintenance others=repository.seed(20, TODAY, TODAY.plusDays(5));
        Maintenance mine=service.addRecord(ME, 10, TODAY, TODAY, "");
        assertThrows(ValidationException.class, () -> service.updateRecord(ME, 999, 10, TODAY, TODAY, ""));
        assertThrows(ValidationException.class, () -> service.updateRecord(ME, others.getMaintenanceId(), 10, TODAY, TODAY, ""));
        assertThrows(ValidationException.class, () -> service.updateRecord(ME, mine.getMaintenanceId(), 20, TODAY, TODAY, ""));
    }
    @Test
    @DisplayName("a user can delete their own record but not another user's")
    void deleteRecord_onlyOwnRecords(){
        Maintenance mine=service.addRecord(ME, 10, TODAY, TODAY, "");
        Maintenance others=repository.seed(20, TODAY, TODAY);
        assertThrows(ValidationException.class, () -> service.deleteRecord(ME, others.getMaintenanceId()));
        service.deleteRecord(ME, mine.getMaintenanceId());
        assertEquals(1, repository.size());
    }
    @ParameterizedTest(name = "next maintenance in {0} day(s) -> reminder")
    @ValueSource(ints = {-1, 0, 1, 30})
    @DisplayName("items due within 30 days, today, or overdue get a reminder")
    void reminders_includeDaysInsideTheWindow(int daysFromToday){
        repository.seed(10, TODAY.minusMonths(6), TODAY.plusDays(daysFromToday));
        List<Maintenance> reminders = service.getReminders(ME);
        assertEquals(1, reminders.size());
        assertEquals(daysFromToday, reminders.get(0).daysUntilNext(TODAY));
    }

    @ParameterizedTest(name = "next maintenance in {0} days -> no reminder")
    @ValueSource(ints = {31, 365})
    @DisplayName("items due after 30 days get no reminder")
    void reminders_excludeDaysOutsideTheWindow(int daysFromToday){
        repository.seed(10, TODAY.minusMonths(6), TODAY.plusDays(daysFromToday));
        assertTrue(service.getReminders(ME).isEmpty());
    }
    @Test
    @DisplayName("reminders are sorted most urgent first")
    void reminders_sortedMostUrgentFirst(){
        repository.seed(10, TODAY.minusMonths(6), TODAY.plusDays(30));
        repository.seed(11, TODAY.minusMonths(6), TODAY.minusDays(3));
        repository.seed(12, TODAY.minusMonths(6), TODAY);
        List<Maintenance> reminders=service.getReminders(ME);
        assertEquals(11, reminders.get(0).getItemId());
        assertEquals(12, reminders.get(1).getItemId());
        assertEquals(10, reminders.get(2).getItemId());
    }
    @Test
    @DisplayName("regression: only the most recent log of an item counts (old overdue logs are ignored)")
    void reminders_useOnlyTheMostRecentLog() {
        repository.seed(10, TODAY.minusMonths(7), TODAY.minusMonths(1));
        repository.seed(10, TODAY.minusDays(5), TODAY.plusMonths(6));
        assertTrue(service.getReminders(ME).isEmpty());
        assertEquals(0, service.countItemsDueForMaintenance(ME));
    }

    @Test
    @DisplayName("other users' items never appear in my reminders")
    void reminders_ignoreOtherUsersItems() {
        repository.seed(20, TODAY.minusMonths(6), TODAY);
        assertTrue(service.getReminders(ME).isEmpty());
    }

    @Test
    @DisplayName("today comes from the injected clock")
    void todayComesFromTheInjectedClock(){
        assertEquals(TODAY, service.today());
    }
}
