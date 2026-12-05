package auth;

import java.util.Objects;

/** Persistence model; credentials must never be included in logs or UI. */
public final class User {
    private final int userId;
    private final String username;
    private final String storedCredential;

    public User(int userId, String username, String storedCredential) {
        if (userId <= 0) throw new IllegalArgumentException("Invalid user ID");
        this.userId = userId;
        this.username = Objects.requireNonNull(username);
        this.storedCredential = Objects.requireNonNull(storedCredential);
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getStoredCredential() { return storedCredential; }
}
