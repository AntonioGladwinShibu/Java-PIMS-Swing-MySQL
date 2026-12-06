package auth;

import common.ConnectionProvider;
import common.DataAccessException;
import common.ValidationException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

public final class JdbcUserRepo implements UserRepo {
    private final ConnectionProvider connections;

    public JdbcUserRepo(ConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT user_id, username, password FROM users WHERE username=?";
        try (Connection c = connections.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, username);
            try (ResultSet rows = s.executeQuery()) {
                return rows.next() ? Optional.of(new User(rows.getInt("user_id"),
                        rows.getString("username"), rows.getString("password"))) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not retrieve account.", e);
        }
    }

    @Override
    public void insert(String username, String passwordHash) {
        try (Connection c = connections.getConnection();
             PreparedStatement s = c.prepareStatement("INSERT INTO users (username, password) VALUES (?, ?)")) {
            s.setString(1, username);
            s.setString(2, passwordHash);
            s.executeUpdate();
        } catch (SQLException e) {
            // MySQL duplicate key: the unique constraint also handles concurrent signups.
            if (e.getErrorCode() == 1062) {
                throw new ValidationException("Username already exists.");
            }
            throw new DataAccessException("Could not create account.", e);
        }
    }

    @Override
    public boolean replaceCredential(int userId, String expectedCredential, String passwordHash) {
        String sql = "UPDATE users SET password=? WHERE user_id=? AND CAST(password AS BINARY)=CAST(? AS BINARY)";
        try (Connection c = connections.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, passwordHash);
            s.setInt(2, userId);
            s.setString(3, expectedCredential);
            return s.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not upgrade account credentials.", e);
        }
    }
}
