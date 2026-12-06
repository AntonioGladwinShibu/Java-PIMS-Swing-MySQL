package lending;
import common.DataAccessException;
import common.DataChange;
import common.DataSubject;
import common.InventoryService;
import common.Item;
import common.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("LendingService with Mockito stubs and mocks")
class LendingServiceMockTest{
    private static final int ME=1;
    private static final LocalDate DEC_1=LocalDate.of(2026, 12, 1);
    private static final LocalDate DEC_10=LocalDate.of(2026, 12, 10);
    private static final Item DRILL = new Item(10, ME, "Drill", "Tools", DEC_1, null, 1, "Good");
    private LendingRepo repository;
    private InventoryService inventory;
    private DataSubject dataChanges;
    private LendingService service;

    @BeforeEach
    void setUp(){
        repository=mock(LendingRepo.class);
        inventory=mock(InventoryService.class);
        dataChanges=mock(DataSubject.class);
        service=new LendingService(repository, inventory, dataChanges);
    }
    @Test
    @DisplayName("basis path 3: the UPDATE changes no row (record changed meanwhile) -> refused, no notification")
    void markAsReturned_path3_updateChangesNoRow(){
        Lending pending = new Lending(5, 10, "Drill", "Sara", DEC_1, DEC_10, LendingStatus.PENDING);
        when(repository.findByIdAndUser(5, ME)).thenReturn(Optional.of(pending));
        when(repository.markReturned(5, ME)).thenReturn(false);
        ValidationException e = assertThrows(ValidationException.class, () -> service.markAsReturned(ME, 5));
        assertEquals("The record could not be updated. Please refresh and try again.", e.getMessage());
        verify(dataChanges, never()).notifyObservers(any());
    }
    @Test
    @DisplayName("invalid input: the repository is never asked to insert (mock verification)")
    void lendItem_invalidInput_neverTouchesTheDatabase(){
        assertThrows(ValidationException.class, () -> service.lendItem(ME, 10, " ", DEC_1, DEC_10));
        verify(repository, never()).insert(any());
        verify(dataChanges, never()).notifyObservers(any());
    }
    @Test
    @DisplayName("successful loan")
    void lendItem_success_insertsOnceAndNotifiesOnce(){
        when(inventory.getItemById(ME,10)).thenReturn(Optional.of(DRILL));
        Lending saved=new Lending(7, 10, "Drill", "Sara", DEC_1, DEC_10, LendingStatus.PENDING);
        when(repository.insert(any())).thenReturn(saved);
        Lending result=service.lendItem(ME, 10, "Sara", DEC_1, DEC_10);
        assertEquals(7, result.getLendingId());
        verify(repository, times(1)).insert(any());
        verify(dataChanges, times(1)).notifyObservers(DataChange.LENDING);
    }
    @Test
    @DisplayName("database down: nothing is notified")
    void lendItem_databaseError_isPropagated(){
        when(inventory.getItemById(ME, 10)).thenReturn(Optional.of(DRILL));
        when(repository.insert(any())).thenThrow(new DataAccessException("Could not save the lending record.", null));
        assertThrows(DataAccessException.class, () -> service.lendItem(ME, 10, "Sara", DEC_1, DEC_10));
        verify(dataChanges, never()).notifyObservers(any());
    }
}
