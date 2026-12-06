package auth;

/** Strategy contract: application logic is independent of the hashing algorithm. */
public interface PasswordHasher {
    // All encoded credentials use this reserved prefix; algorithm-specific data follows.
    String ENCODED_PREFIX = "$pims$";
    String hash(String password);
    boolean matches(String password, String encoded);
}
