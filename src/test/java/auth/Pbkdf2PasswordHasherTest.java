package auth;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Pbkdf2PasswordHasherTest {
    private final PasswordHasher hasher = new Pbkdf2PasswordHasher();

    @Test void randomSaltsProduceDistinctHashes() {
        String first = hasher.hash("same password");
        String second = hasher.hash("same password");
        assertNotEquals(first, second);
        assertTrue(first.length() <= 255);
        assertTrue(hasher.matches("same password", first));
        assertTrue(hasher.matches("same password", second));
        assertFalse(hasher.matches("wrong password", first));
    }

    @Test void malformedAndUnknownFormatsFailClosed() {
        assertFalse(hasher.matches("password", "password"));
        assertFalse(hasher.matches("password", "$pims$bad"));
        assertFalse(hasher.matches("password", "$pims$pbkdf2-sha256$600000$!$!"));
        assertFalse(hasher.matches("password", "$pims$pbkdf2-sha256$1$AA==$AA=="));
    }
}
