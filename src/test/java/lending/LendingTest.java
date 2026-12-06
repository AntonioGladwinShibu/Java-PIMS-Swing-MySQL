package lending;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Lending model")
class LendingTest{
    @Test
    @DisplayName("the status is read from the text stored in the database")
    void statusIsReadFromTheDatabaseText(){
        assertEquals(LendingStatus.PENDING, LendingStatus.fromDatabaseValue("Pending"));
        assertEquals(LendingStatus.RETURNED, LendingStatus.fromDatabaseValue("returned"));
        assertEquals(LendingStatus.PENDING, LendingStatus.fromDatabaseValue(null));
        assertEquals("Returned", LendingStatus.RETURNED.getDatabaseValue());
        assertThrows(IllegalArgumentException.class, () -> LendingStatus.fromDatabaseValue("Lost"));
    }
}
