package auth;

/** Application-scoped identity, shared safely by the JavaFX thread and background authentication work. */
public final class UserSession {
    private volatile int userId;

    // Only the authentication package may establish an authenticated identity.
    void establish(int id) {
        if (id <= 0) throw new IllegalArgumentException("Invalid user ID");
        userId = id;
    }

    public boolean isAuthenticated() { return userId > 0; }

    public int requireUserId() {
        int id = userId;
        if (id <= 0) throw new IllegalStateException("No user is logged in.");
        return id;
    }

    public void clear() { userId = 0; }
}
