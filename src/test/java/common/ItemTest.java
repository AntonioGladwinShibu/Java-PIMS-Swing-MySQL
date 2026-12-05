package common;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@DisplayName("Item.isExpired")
class ItemTest{
    private static final LocalDate TODAY=LocalDate.of(2026, 12, 2);
    private static Item expiringOn(LocalDate expiry){
        return new Item(1, 1, "Milk", "Food", TODAY.minusDays(30), expiry, 1, "Good");
    }
    @ParameterizedTest(name="expiry = today {0} day(s) -> expired: {1}")
    @CsvSource({"-1, true", "0, false", "1, false"})
    @DisplayName("boundary around today")
    void expiryBoundaries(int daysFromToday, boolean expired){
        assertEquals(expired, expiringOn(TODAY.plusDays(daysFromToday)).isExpired(TODAY));
    }
    @Test
    @DisplayName("an item without expiry date never expires")
    void noExpiryDate(){
        assertFalse(expiringOn(null).isExpired(TODAY));
    }
}
