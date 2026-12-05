import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens a new connection per request; callers own and close it. */
public final class DBConnection {
    private DBConnection() { }

    public static Connection getConnection() throws SQLException {
        String url = System.getenv().getOrDefault("PIMS_DB_URL", "jdbc:mysql://localhost:3306/personal_inventory");
        String user = System.getenv().getOrDefault("PIMS_DB_USER", "root");
        String password = System.getenv("PIMS_DB_PASSWORD");
        if (password == null) {
            throw new SQLException("Set PIMS_DB_PASSWORD before connecting to MySQL (empty is allowed).");
        }
        return DriverManager.getConnection(url, user, password);
    }
}
