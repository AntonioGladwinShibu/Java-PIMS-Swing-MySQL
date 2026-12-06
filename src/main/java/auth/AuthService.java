package auth;

import common.ValidationException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;
import java.util.Optional;

public final class AuthService {
    private final UserRepo repo;
    private final PasswordHasher hasher;
    private final UserSession session;

    public AuthService(UserRepo repo, PasswordHasher hasher, UserSession session) {
        this.repo = Objects.requireNonNull(repo);
        this.hasher = Objects.requireNonNull(hasher);
        this.session = Objects.requireNonNull(session);
    }

    public void register(String username, String password) {
        validateUsername(username);
        if (password == null || password.isBlank() || password.length() < 12 || password.length() > 128) {
            throw new ValidationException("Password must contain 12 to 128 characters and not be blank.");
        }
        repo.insert(username, hasher.hash(password));
    }

    public boolean login(String username, String password) {
        validateUsername(username);
        // Legacy accounts may have shorter passwords; never truncate credentials.
        if (password == null || password.isEmpty() || password.length() > 510) {
            throw new ValidationException("Enter a valid password.");
        }
        Optional<User> found = repo.findByUsername(username);
        if (found.isEmpty()) return false;
        User user = found.get();
        String stored = user.getStoredCredential();
        if (stored.startsWith(PasswordHasher.ENCODED_PREFIX)) {
            // Reserved prefix: malformed or unknown encodings fail closed.
            if (!hasher.matches(password, stored)) return false;
        } else {
            // Transitional compatibility for existing plaintext accounts only.
            if (!MessageDigest.isEqual(password.getBytes(StandardCharsets.UTF_8),
                    stored.getBytes(StandardCharsets.UTF_8))) return false;
            if (!repo.replaceCredential(user.getUserId(), stored, hasher.hash(password))) return false;
        }
        session.establish(user.getUserId());
        return true;
    }

    private static void validateUsername(String username) {
        if (username == null || username.isBlank() || username.length() > 50) {
            throw new ValidationException("Username must contain 1 to 50 characters and not be blank.");
        }
    }
}
