package auth;

import java.util.Optional;

public interface UserRepo {
    Optional<User> findByUsername(String username);
    void insert(String username, String passwordHash);

    /** Replace only the credential that was actually verified. */
    boolean replaceCredential(int userId, String expectedCredential, String passwordHash);
}
