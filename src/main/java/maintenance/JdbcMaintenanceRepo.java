package maintenance;
import common.ConnectionProvider;
import common.DataAccessException;
import common.JdbcDates;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
public class JdbcMaintenanceRepo implements MaintenanceRepo{
    private static final String SELECT_COLUMNS="SELECT m.maintenance_id, m.item_id, i.item_name, m.last_maintenance, m.next_maintenance, m.notes "+"FROM maintenance m JOIN items i ON m.item_id=i.item_id ";
    private static final String FIND_ALL_BY_USER=SELECT_COLUMNS+"WHERE i.user_id= ? ORDER BY m.maintenance_id";
    private static final String FIND_BY_ID_AND_USER=SELECT_COLUMNS+"WHERE m.maintenance_id = ? AND i.user_id = ?";
    private static final String INSERT="INSERT INTO maintenance (item_id, last_maintenance, next_maintenance, notes) VALUES (?, ?, ?, ?)";
    private static final String UPDATE="UPDATE maintenance SET item_id=?, last_maintenance = ?, next_maintenance = ?, notes = ? "
                    +"WHERE maintenance_id = ? "
                    +"AND item_id IN (SELECT item_id FROM items WHERE user_id = ?) "
                    +"AND ? IN (SELECT item_id FROM items WHERE user_id = ?)";
    private static final String DELETE= "DELETE FROM maintenance WHERE maintenance_id = ? "
                    +"AND item_id IN (SELECT item_id FROM items WHERE user_id = ?)";
    private final ConnectionProvider connections;
    public JdbcMaintenanceRepo(ConnectionProvider connections){
        this.connections=connections;
    }
    @Override
    public List<Maintenance> findAllByUser(int userId){
        try {
            Connection connection = connections.getConnection();
            try (PreparedStatement statement = connection.prepareStatement(FIND_ALL_BY_USER)){
                statement.setInt(1, userId);
                try (ResultSet rs = statement.executeQuery()) {
                    List<Maintenance> result = new ArrayList<>();
                    while (rs.next()) {
                        result.add(mapRow(rs));
                    }
                    return result;
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load maintenance records.", e);
        }
    }
    @Override
    public Optional<Maintenance> findByIdAndUser(int maintenanceId, int userId){
        try {
            Connection connection=connections.getConnection();
            try (PreparedStatement statement=connection.prepareStatement(FIND_BY_ID_AND_USER)){
                statement.setInt(1, maintenanceId);
                statement.setInt(2, userId);
                try (ResultSet rs=statement.executeQuery()) {
                    return rs.next() ? Optional.of(mapRow(rs)):Optional.empty();
                }
            }
        } catch (SQLException e){
            throw new DataAccessException("Could not load the maintenance record.",e);
        }
    }
    @Override
    public Maintenance insert(Maintenance maintenance){
        try {
            Connection connection=connections.getConnection();
            try (PreparedStatement statement=connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
                statement.setInt(1, maintenance.getItemId());
                JdbcDates.setDateOrNull(statement, 2, maintenance.getLastMaintenance());
                JdbcDates.setDateOrNull(statement, 3, maintenance.getNextMaintenance());
                statement.setString(4, maintenance.getNotes());
                statement.executeUpdate();
                try (ResultSet keys=statement.getGeneratedKeys()){
                    if (keys.next()){
                        return maintenance.withId(keys.getInt(1));
                    }
                }
                throw new SQLException("The database did not return the new maintenance id.");
            }
        } catch (SQLException e){
            throw new DataAccessException("Could not save the maintenance record.",e);
        }
    }
    @Override
    public boolean update(Maintenance maintenance, int userId){
        try{
            Connection connection=connections.getConnection();
            try (PreparedStatement statement=connection.prepareStatement(UPDATE)){
                statement.setInt(1, maintenance.getItemId());
                JdbcDates.setDateOrNull(statement, 2, maintenance.getLastMaintenance());
                JdbcDates.setDateOrNull(statement, 3, maintenance.getNextMaintenance());
                statement.setString(4, maintenance.getNotes());
                statement.setInt(5, maintenance.getMaintenanceId());
                statement.setInt(6, userId);
                statement.setInt(7, maintenance.getItemId());
                statement.setInt(8, userId);
                return statement.executeUpdate()==1;
            }
        } catch(SQLException e){
            throw new DataAccessException("Could not update the maintenance record.", e);
        }
    }
    @Override
    public boolean delete(int maintenanceId, int userId){
        try {
            Connection connection = connections.getConnection();
            try (PreparedStatement statement=connection.prepareStatement(DELETE)) {
                statement.setInt(1, maintenanceId);
                statement.setInt(2, userId);
                return statement.executeUpdate()==1;
            }
        } catch (SQLException e){
            throw new DataAccessException("Could not delete the maintenance record.", e);
        }
    }
    private static Maintenance mapRow(ResultSet rs) throws SQLException{
        return new Maintenance(
                rs.getInt("maintenance_id"),
                rs.getInt("item_id"),
                rs.getString("item_name"),
                JdbcDates.toLocalDate(rs.getDate("last_maintenance")),
                JdbcDates.toLocalDate(rs.getDate("next_maintenance")),
                rs.getString("notes"));
    }
}
