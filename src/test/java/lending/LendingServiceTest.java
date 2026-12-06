package lending;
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
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("LendingService")
class LendingServiceTest{
    private static final int ME=1;
    private static final int OTHER_USER=2;
    private static final LocalDate DEC_1=LocalDate.of(2026, 12, 1);
    private static final LocalDate DEC_10=LocalDate.of(2026, 12, 10);
    private FakeInventoryService inventory;
    private InMemoryLendingRepo repository;
    private DataObserverSpy observer;
    private LendingService service;

    @BeforeEach
    void setUp(){
        inventory=new FakeInventoryService();
        inventory.addItem(10,ME,"Drill",1);
        inventory.addItem(11,ME,"Chairs",3);
        inventory.addItem(20, OTHER_USER, "Someone else's bike", 1);
        repository=new InMemoryLendingRepo(inventory);
        DataChangeNotifier notifier=new DataChangeNotifier();
        observer=new DataObserverSpy();
        notifier.attach(observer);
        service=new LendingService(repository, inventory, notifier);
    }

    @Test
    @DisplayName("lending an item saves a Pending record and notifies the observers")
    void lendItem_savesPendingRecord(){
        Lending saved = service.lendItem(ME, 10, "  Sara  ", DEC_1, DEC_10);
        assertTrue(saved.getLendingId() > 0);
        assertEquals("Sara", saved.getPersonName());
        assertEquals("Drill", saved.getItemName());
        assertEquals(LendingStatus.PENDING, saved.getStatus());
        assertEquals(1, repository.size());
        assertEquals(List.of(DataChange.LENDING), observer.received);
    }
    @ParameterizedTest(name = "due date = date lent + {0} day(s) is accepted")
    @ValueSource(ints = {0, 1})
    @DisplayName("due date on or after the date lent is accepted")
    void lendItem_acceptsDueDateOnOrAfterDateLent(int daysAfterLent) {
        Lending saved = service.lendItem(ME, 10, "Sara", DEC_1, DEC_1.plusDays(daysAfterLent));
        assertEquals(DEC_1.plusDays(daysAfterLent), saved.getDueDate());
    }
    @Test
    @DisplayName("due date one day before the date lent is refused")
    void lendItem_refusesDueDateBeforeDateLent(){
        assertThrows(ValidationException.class,
                () -> service.lendItem(ME, 10, "Sara", DEC_1, DEC_1.minusDays(1)));
        assertEquals(0, repository.size());
    }
    @ParameterizedTest(name="a name of {0} character(s) is accepted")
    @ValueSource(ints={1, LendingService.MAX_PERSON_NAME_LENGTH})
    @DisplayName("name length on the valid boundaries is accepted")
    void lendItem_acceptsNameLengthBoundaries(int length){
        Lending saved = service.lendItem(ME, 11, "x".repeat(length), DEC_1, DEC_10);
        assertEquals(length, saved.getPersonName().length());
    }
    @ParameterizedTest(name = "a name of {0} character(s) is refused")
    @ValueSource(ints = {0, LendingService.MAX_PERSON_NAME_LENGTH + 1})
    @DisplayName("name length just outside the valid range is refused")
    void lendItem_refusesNameLengthOutsideBoundaries(int length){
        assertThrows(ValidationException.class,
                () -> service.lendItem(ME, 11, "x".repeat(length), DEC_1, DEC_10));
    }
    @Test
    @DisplayName("missing item, blank name or missing dates are refused, nothing is saved or notified")
    void lendItem_rejectsMissingInput(){
        assertThrows(ValidationException.class, () -> service.lendItem(ME, null, "Sara", DEC_1, DEC_10));
        assertThrows(ValidationException.class, () -> service.lendItem(ME, 10, "   ", DEC_1, DEC_10));
        assertThrows(ValidationException.class, () -> service.lendItem(ME, 10, null, DEC_1, DEC_10));
        assertThrows(ValidationException.class, () -> service.lendItem(ME, 10, "Sara", null, DEC_10));
        assertThrows(ValidationException.class, () -> service.lendItem(ME, 10, "Sara", DEC_1, null));
        assertEquals(0, repository.size());
        assertTrue(observer.received.isEmpty());
    }
    @Test
    @DisplayName("regression: an item of another user cannot be lent (security bug of LendingFrame)")
    void lendItem_rejectsItemOfAnotherUser(){
        ValidationException e = assertThrows(ValidationException.class, () -> service.lendItem(ME, 20, "Sara", DEC_1, DEC_10));
        assertEquals("This item was not found in your inventory.", e.getMessage());
        assertEquals(0, repository.size());
    }

    @Test
    @DisplayName("basis path 1: unknown record (or record of another user) -> refused")
    void markAsReturned_path1_recordNotFound(){
        Lending othersLoan = repository.seed(20, "Ali", DEC_1, DEC_10, LendingStatus.PENDING);
        assertThrows(ValidationException.class, () -> service.markAsReturned(ME, 999));
        assertThrows(ValidationException.class, () -> service.markAsReturned(ME, othersLoan.getLendingId()));
        assertTrue(repository.findByIdAndUser(othersLoan.getLendingId(), OTHER_USER).orElseThrow().isPending());
    }
    @Test
    @DisplayName("basis path 2: record already returned -> refused")
    void markAsReturned_path2_alreadyReturned(){
        Lending returned=repository.seed(10, "Sara", DEC_1, DEC_10, LendingStatus.RETURNED);
        ValidationException e=assertThrows(ValidationException.class,() -> service.markAsReturned(ME, returned.getLendingId()));
        assertEquals("This item has already been marked as returned.", e.getMessage());
    }
    @Test
    @DisplayName("basis path 4: pending record -> Returned, observers notified")
    void markAsReturned_path4_success(){
        Lending lending = service.lendItem(ME, 10, "Sara", DEC_1, DEC_10);
        observer.received.clear();
        service.markAsReturned(ME,lending.getLendingId());
        assertEquals(LendingStatus.RETURNED,repository.findByIdAndUser(lending.getLendingId(), ME).orElseThrow().getStatus());
        assertEquals(List.of(DataChange.LENDING), observer.received);
    }
    @Test
    @DisplayName("a user only sees their own lending records")
    void getLendings_onlyReturnsMyRecords(){
        service.lendItem(ME, 10, "Sara", DEC_1, DEC_10);
        repository.seed(20, "Ali", DEC_1, DEC_10, LendingStatus.PENDING);
        assertEquals(1, service.getLendings(ME).size());
        assertEquals(1, service.getLendings(OTHER_USER).size());
    }
    @Test
    @DisplayName("items currently lent = different items with at least one Pending loan")
    void countItemsCurrentlyLent_countsDistinctPendingItems(){
        service.lendItem(ME, 11, "A", DEC_1, DEC_10);
        service.lendItem(ME, 11, "B", DEC_1, DEC_10);
        Lending drill = service.lendItem(ME, 10, "C", DEC_1, DEC_10);
        assertEquals(2, service.countItemsCurrentlyLent(ME));
        service.markAsReturned(ME, drill.getLendingId());
        assertEquals(1, service.countItemsCurrentlyLent(ME));
        assertEquals(0, service.countItemsCurrentlyLent(OTHER_USER));
    }
    @Test
    @DisplayName("an item cannot be lent more times than its quantity")
    void lendItem_refusesWhenAllUnitsAreLent() {

        service.lendItem(
                ME, 10, "Sara", DEC_1, DEC_10
        );

        assertThrows(
                ValidationException.class,
                () -> service.lendItem(
                        ME, 10, "Ali", DEC_1, DEC_10
                )
        );

        assertEquals(1, repository.size());

        assertEquals(
                List.of(DataChange.LENDING),
                observer.received
        );
    }
    @Test
    @DisplayName("multiple units can be lent up to the item quantity")
    void lendItem_respectsQuantityOfMultipleUnits() {

        service.lendItem(ME, 11, "Sara", DEC_1, DEC_10);
        service.lendItem(ME, 11, "Ali", DEC_1, DEC_10);
        service.lendItem(ME, 11, "Omar", DEC_1, DEC_10);

        assertThrows(
                ValidationException.class,
                () -> service.lendItem(
                        ME, 11, "Amine", DEC_1, DEC_10
                )
        );

        assertEquals(3, repository.size());
    }
    @Test
    @DisplayName("a returned unit can be lent again")
    void lendItem_acceptsLoanAfterReturn() {

        Lending first = service.lendItem(
                ME, 10, "Sara", DEC_1, DEC_10
        );

        service.markAsReturned(
                ME, first.getLendingId()
        );

        Lending second = service.lendItem(
                ME, 10, "Ali", DEC_1, DEC_10
        );

        assertTrue(second.isPending());
        assertEquals(2, repository.size());
    }

}
