package inventory;

import common.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InventoryServiceTest {
    private ItemRepo repo;
    private DataSubject changes;
    private InventoryServiceImpl service;

    @BeforeEach void setup() {
        repo = mock(ItemRepo.class);
        changes = mock(DataSubject.class);
        service = new InventoryServiceImpl(repo, changes);
    }

    private Item item(int id, int user, int quantity) {
        return new Item(id, user, "Drill", "Tools", LocalDate.of(2026, 1, 1), null, quantity, "Good");
    }

    @Test void readsAreScopedToUser() {
        Item saved = item(7, 2, 1);
        when(repo.findAllByUser(2)).thenReturn(List.of(saved));
        when(repo.findByIdAndUser(7, 2)).thenReturn(Optional.of(saved));
        assertEquals(List.of(saved), service.getItemsByUser(2));
        assertSame(saved, service.getItemById(2, 7).orElseThrow());
        verifyNoInteractions(changes);
    }

    @Test void addNotifiesAfterSuccessfulInsert() {
        Item draft = item(0, 2, 1), saved = item(7, 2, 1);
        when(repo.insert(draft)).thenReturn(saved);
        assertSame(saved, service.addItem(2, draft));
        var order = inOrder(repo, changes);
        order.verify(repo).insert(draft);
        order.verify(changes).notifyObservers(DataChange.INVENTORY);
    }

    @Test void rejectsNegativeQuantityAndWrongOwner() {
        assertThrows(ValidationException.class, () -> service.addItem(2, item(0, 2, -1)));
        assertThrows(ValidationException.class, () -> service.updateItem(2, item(7, 3, 1)));
        verifyNoInteractions(repo, changes);
    }

    @Test void rejectsMissingRequiredFields() {
        Item invalid = new Item(0, 2, " ", "Tools", null, null, 1, "Good");
        assertThrows(ValidationException.class, () -> service.addItem(2, invalid));
        verifyNoInteractions(repo, changes);
    }

    @Test void updateAndDeleteNotifyOnSuccess() {
        Item saved = item(7, 2, 0);
        when(repo.update(saved)).thenReturn(true);
        when(repo.delete(7, 2)).thenReturn(true);
        service.updateItem(2, saved);
        service.deleteItem(2, 7);
        verify(changes, times(2)).notifyObservers(DataChange.INVENTORY);
    }

    @Test void noNotificationForMissingItemOrDatabaseFailure() {
        Item saved = item(7, 2, 1);
        assertThrows(ValidationException.class, () -> service.updateItem(2, saved));
        assertThrows(ValidationException.class, () -> service.deleteItem(2, 7));
        when(repo.insert(any())).thenThrow(new DataAccessException("Unavailable", new java.sql.SQLException()));
        assertThrows(DataAccessException.class, () -> service.addItem(2, item(0, 2, 1)));
        verifyNoInteractions(changes);
    }

    @Test void rejectsInvalidUserAndIdBeforeAccess() {
        assertThrows(ValidationException.class, () -> service.getItemsByUser(0));
        assertThrows(ValidationException.class, () -> service.getItemById(2, 0));
        verifyNoInteractions(repo, changes);
    }
}
