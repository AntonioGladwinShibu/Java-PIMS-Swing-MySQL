package lending;
import shared.ConnectionProvider;
import shared.DataAccessException;
import shared.JdbcDates;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


public class JdbcLendingRepo implements LendingRepo{

    private static final String SELECT_COLUMNS =
            "SELECT l.lending_id, l.item_id, i.item_name, l.person_name, l.date_lent, l.due_date, l.return_status " + "FROM lending l JOIN items i ON l.item_id = i.item_id ";

    private static final String FIND_ALL_BY_USER=
            SELECT_COLUMNS + "WHERE i.user_id = ? ORDER BY l.lending_id";

    private static final String FIND_BY_ID_AND_USER =
            SELECT_COLUMNS + "WHERE l.lending_id = ? AND i.user_id = ?";

    private static final String INSERT =
            "INSERT INTO lending (item_id, person_name, date_lent, due_date, return_status) VALUES (?, ?, ?, ?, ?)";
    private static final String MARK_RETURNED =
            "UPDATE lending SET return_status = ? "
                    + "WHERE lending_id = ? AND return_status = ? "
                    + "AND item_id IN (SELECT item_id FROM items WHERE user_id = ?)";

    private final ConnectionProvider connections;
    public JdbcLendingRepo(ConnectionProvider connections){
        this.connections=connections;
    }
    @Override
    public List<Lending> findAllByUser(int userId){
        try {
            Connection connection = connections.getConnection();
            try (PreparedStatement statement = connection.prepareStatement(FIND_ALL_BY_USER)){
                statement.setInt(1, userId);
                try (ResultSet rs = statement.executeQuery()) {
                    List<Lending> result = new ArrayList<>();
                    while (rs.next()) {
                        result.add(mapRow(rs));
                    }
                    return result;
                }
            }
        } catch (SQLException e){
            throw new DataAccessException("Could not load lending records.", e);
        }
    }

    @Override
    public Optional<Lending> findByIdAndUser(int lendingId, int userId){
        try {
            Connection connection = connections.getConnection();
            try (PreparedStatement statement = connection.prepareStatement(FIND_BY_ID_AND_USER)) {
                statement.setInt(1, lendingId);
                statement.setInt(2, userId);
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the lending record.",e);
        }
    }
    @Override
    public Lending insert(Lending lending){
        try {
            Connection connection=connections.getConnection();
            try (PreparedStatement statement=connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
                statement.setInt(1, lending.getItemId());
                statement.setString(2, lending.getPersonName());
                JdbcDates.setDateOrNull(statement, 3, lending.getDateLent());
                JdbcDates.setDateOrNull(statement, 4, lending.getDueDate());
                statement.setString(5, lending.getStatus().getDatabaseValue());
                statement.executeUpdate();
                try (ResultSet keys=statement.getGeneratedKeys()){
                    if (keys.next()){
                        return lending.withId(keys.getInt(1));
                    }
                }
                throw new SQLException("The database did not return the new lending id.");
            }
        } catch (SQLException e){
            throw new DataAccessException("Could not save the lending record.",e);
        }
    }
    @Override
    public boolean markReturned(int lendingId, int userId){
        try {
            Connection connection=connections.getConnection();
            try (PreparedStatement statement=connection.prepareStatement(MARK_RETURNED)){
                statement.setString(1,LendingStatus.RETURNED.getDatabaseValue());
                statement.setInt(2,lendingId);
                statement.setString(3,LendingStatus.PENDING.getDatabaseValue());
                statement.setInt(4, userId);
                return statement.executeUpdate() == 1;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the lending record.", e);
        }
    }
    private static Lending mapRow(ResultSet rs) throws SQLException {
        LendingStatus status;
        try {
            status = LendingStatus.fromDatabaseValue(rs.getString("return_status"));
        } catch (IllegalArgumentException e) {
            throw new SQLException(e.getMessage(), e);
        }
        return new Lending(
                rs.getInt("lending_id"),
                rs.getInt("item_id"),
                rs.getString("item_name"),
                rs.getString("person_name"),
                JdbcDates.toLocalDate(rs.getDate("date_lent")),
                JdbcDates.toLocalDate(rs.getDate("due_date")),
                status);
    }
}
