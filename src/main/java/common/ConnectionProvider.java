package common;
import java.sql.Connection;
import java.sql.SQLException;

/** Returns a new connection owned by the caller, which must close it. */
@FunctionalInterface
public interface ConnectionProvider{
    Connection getConnection() throws SQLException;
}
