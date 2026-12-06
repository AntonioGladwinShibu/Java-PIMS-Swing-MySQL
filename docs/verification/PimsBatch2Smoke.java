import auth.*;
import common.*;
import java.sql.SQLException;
import java.util.*;

/** Dependency-free executable smoke test; does not substitute for JUnit or MySQL tests. */
public class PimsBatch2Smoke {
    static int passed;
    static void check(boolean result, String name) {
        if (!result) throw new AssertionError(name);
        System.out.println("PASS " + name);
        passed++;
    }
    static final class FakeRepo implements UserRepo {
        Map<String, User> users = new HashMap<>();
        boolean allowUpgrade = true;
        public Optional<User> findByUsername(String name) { return Optional.ofNullable(users.get(name)); }
        public void insert(String name, String hash) {
            if (users.containsKey(name)) throw new ValidationException("Duplicate");
            users.put(name, new User(users.size()+1, name, hash));
        }
        public boolean replaceCredential(int id, String expected, String hash) {
            if (!allowUpgrade) return false;
            for (User u : users.values()) {
                if (u.getUserId() == id && u.getStoredCredential().equals(expected)) {
                    users.put(u.getUsername(), new User(id, u.getUsername(), hash));
                    return true;
                }
            }
            return false;
        }
    }
    public static void main(String[] args) {
        FakeRepo repo = new FakeRepo();
        PasswordHasher hasher = new Pbkdf2PasswordHasher();
        UserSession session = new UserSession();
        AuthService service = new AuthService(repo, hasher, session);
        String pw = "a long test password";
        service.register("alice", pw);
        String encoded = repo.users.get("alice").getStoredCredential();
        check(!pw.equals(encoded) && encoded.length() <= 255, "registration stores a schema-compatible hash");
        check(!encoded.equals(hasher.hash(pw)), "random salt");
        check(!session.isAuthenticated(), "signup does not authenticate");
        check(!service.login("alice", "wrong") && !session.isAuthenticated(), "wrong password rejected");
        check(service.login("alice", pw) && session.requireUserId() == 1, "valid login establishes identity");
        session.clear();
        try { session.requireUserId(); throw new AssertionError(); }
        catch (IllegalStateException expected) { check(true, "cleared session rejects access"); }
        check(!service.login("unknown", pw), "unknown account rejected");
        repo.insert("legacy", "old");
        check(!service.login("legacy", "wrong"), "wrong legacy password rejected");
        repo.allowUpgrade = false;
        check(!service.login("legacy", "old") && !session.isAuthenticated(), "failed upgrade does not log in");
        repo.allowUpgrade = true;
        check(service.login("legacy", "old") && repo.users.get("legacy").getStoredCredential().startsWith(Pbkdf2PasswordHasher.PREFIX), "legacy password upgraded");
        session.clear();
        check(service.login("legacy", "old"), "upgraded account works again");
        session.clear();
        repo.insert("malformed", "$pims$bad");
        check(!service.login("malformed", "$pims$bad"), "malformed hash fails closed");
        try { service.register("bob", "short"); throw new AssertionError(); }
        catch (ValidationException expected) { check(!repo.users.containsKey("bob"), "invalid signup rejected"); }
        try { service.register("alice", pw); throw new AssertionError(); }
        catch (ValidationException expected) { check(true, "duplicate signup rejected"); }
        try { new JdbcUserRepo(() -> {throw new SQLException("simulated");}).findByUsername("alice"); throw new AssertionError(); }
        catch (DataAccessException expected) { check(true, "JDBC failure translated"); }
        System.out.println("PASS total: " + passed);
    }
}
