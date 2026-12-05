package auth;

import common.DataAccessException;
import common.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.sql.SQLException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private static final String PASSWORD = "a long test password";
    private static final String HASH = "$pims$test-encoded";
    private UserRepo repo;
    private PasswordHasher hasher;
    private UserSession session;
    private AuthService service;

    @BeforeEach void setup() {
        repo = mock(UserRepo.class);
        hasher = mock(PasswordHasher.class);
        session = new UserSession();
        service = new AuthService(repo, hasher, session);
    }

    @Test void registrationStoresHashNotPassword() {
        when(hasher.hash(PASSWORD)).thenReturn(HASH);
        service.register("alice", PASSWORD);
        verify(repo).insert("alice", HASH);
        assertFalse(session.isAuthenticated());
    }

    @Test void invalidRegistrationDoesNotReachRepository() {
        assertThrows(ValidationException.class, () -> service.register(" ", PASSWORD));
        assertThrows(ValidationException.class, () -> service.register("alice", "short"));
        assertThrows(ValidationException.class, () -> service.register("a".repeat(51), PASSWORD));
        assertThrows(ValidationException.class, () -> service.register("alice", "a".repeat(129)));
        verifyNoInteractions(repo, hasher);
    }

    @Test void duplicateUsernamePropagatesValidationFailure() {
        when(hasher.hash(PASSWORD)).thenReturn(HASH);
        doThrow(new ValidationException("Username already exists.")).when(repo).insert("alice", HASH);
        assertThrows(ValidationException.class, () -> service.register("alice", PASSWORD));
        assertFalse(session.isAuthenticated());
    }

    @Test void hashedLoginEstablishesIdentity() {
        when(repo.findByUsername("alice")).thenReturn(Optional.of(new User(7, "alice", HASH)));
        when(hasher.matches(PASSWORD, HASH)).thenReturn(true);
        assertTrue(service.login("alice", PASSWORD));
        assertEquals(7, session.requireUserId());
        verify(repo, never()).replaceCredential(anyInt(), anyString(), anyString());
    }

    @Test void wrongPasswordDoesNotAuthenticate() {
        when(repo.findByUsername("alice")).thenReturn(Optional.of(new User(7, "alice", HASH)));
        assertFalse(service.login("alice", "wrong"));
        assertFalse(session.isAuthenticated());
        assertThrows(IllegalStateException.class, session::requireUserId);
    }

    @Test void unknownUserDoesNotAuthenticate() {
        when(repo.findByUsername("missing")).thenReturn(Optional.empty());
        assertFalse(service.login("missing", PASSWORD));
        assertFalse(session.isAuthenticated());
    }

    @Test void legacyLoginUpgradesBeforeEstablishingSession() {
        when(repo.findByUsername("alice")).thenReturn(Optional.of(new User(7, "alice", "old")));
        when(hasher.hash("old")).thenReturn(HASH);
        when(repo.replaceCredential(7, "old", HASH)).thenReturn(true);
        assertTrue(service.login("alice", "old"));
        assertEquals(7, session.requireUserId());
        verify(repo).replaceCredential(7, "old", HASH);
    }

    @Test void failedLegacyUpgradeDoesNotAuthenticate() {
        when(repo.findByUsername("alice")).thenReturn(Optional.of(new User(7, "alice", "old")));
        when(hasher.hash("old")).thenReturn(HASH);
        assertFalse(service.login("alice", "old"));
        assertFalse(session.isAuthenticated());
    }

    @Test void wrongLegacyPasswordDoesNotUpgrade() {
        when(repo.findByUsername("alice")).thenReturn(Optional.of(new User(7, "alice", "old")));
        assertFalse(service.login("alice", "wrong"));
        verifyNoInteractions(hasher);
        verify(repo, never()).replaceCredential(anyInt(), anyString(), anyString());
    }

    @Test void encodedCredentialNeverFallsBackToPlaintext() {
        when(repo.findByUsername("alice")).thenReturn(Optional.of(new User(7, "alice", HASH)));
        assertFalse(service.login("alice", HASH));
        assertFalse(session.isAuthenticated());
    }

    @Test void databaseFailureDoesNotAuthenticate() {
        when(repo.findByUsername("alice")).thenThrow(new DataAccessException("Unavailable", new SQLException()));
        assertThrows(DataAccessException.class, () -> service.login("alice", PASSWORD));
        assertFalse(session.isAuthenticated());
    }

    @Test void clearingSessionRevokesIdentity() {
        session.establish(7);
        session.clear();
        assertFalse(session.isAuthenticated());
        assertThrows(IllegalStateException.class, session::requireUserId);
    }
}
