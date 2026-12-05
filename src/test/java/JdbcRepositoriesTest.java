import lending.JdbcLendingRepo;
import lending.Lending;
import lending.LendingStatus;
import maintenance.JdbcMaintenanceRepo;
import maintenance.Maintenance;
import common.ConnectionProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotEquals;


@EnabledIfEnvironmentVariable(named="PIMS_DB_IT", matches="true")
class JdbcRepositoriesTest{
    private static final LocalDate DAY=LocalDate.of(2026, 12, 2);
    private final ConnectionProvider connections = DBConnection::getConnection;
    private final JdbcLendingRepo LendingRepo = new JdbcLendingRepo(connections);
    private final JdbcMaintenanceRepo MaintenanceRepo = new JdbcMaintenanceRepo(connections);
    private int me;
    private int otherUser;
    private int myItem;
    private int mySecondItem;
    private int othersItem;

    @BeforeEach
    void createTestData() throws SQLException{
        String suffix=String.valueOf(System.nanoTime());
        me=insertUser("it_me_" + suffix);
        otherUser=insertUser("it_other_" + suffix);
        myItem=insertItem(me, "IT drill");
        mySecondItem=insertItem(me, "IT ladder");
        othersItem=insertItem(otherUser, "IT other bike");
    }
    @AfterEach
    void deleteTestData() throws SQLException{
        try (Connection conn=connection(); PreparedStatement statement=conn.prepareStatement("DELETE FROM users WHERE user_id IN (?, ?)")) {
            statement.setInt(1, me);
            statement.setInt(2, otherUser);
            statement.executeUpdate();
        }
    }
    @Test
    void lending_insertFindAndMarkReturned(){
        Lending saved=LendingRepo.insert(new Lending(0, myItem, null, "Sara", DAY, DAY.plusDays(7), LendingStatus.PENDING));
        assertTrue(saved.getLendingId() > 0);
        List<Lending> mine=LendingRepo.findAllByUser(me);
        assertEquals(1, mine.size());
        assertEquals("IT drill", mine.get(0).getItemName());
        assertEquals(DAY.plusDays(7), mine.get(0).getDueDate());
        assertTrue(LendingRepo.findAllByUser(otherUser).isEmpty());
        assertFalse(LendingRepo.markReturned(saved.getLendingId(), otherUser), "other user must not update it");
        assertTrue(LendingRepo.markReturned(saved.getLendingId(), me));
        assertFalse(LendingRepo.markReturned(saved.getLendingId(), me), "already returned");
        assertEquals(LendingStatus.RETURNED,LendingRepo.findByIdAndUser(saved.getLendingId(), me).orElseThrow().getStatus());
        assertTrue(LendingRepo.findByIdAndUser(saved.getLendingId(), otherUser).isEmpty());
    }

    @Test
    void lending_nullDatesDoNotCrash(){
        Lending saved=LendingRepo.insert(new Lending(0, myItem, null, "Sara", null, null, LendingStatus.PENDING));
        Lending loaded=LendingRepo.findByIdAndUser(saved.getLendingId(), me).orElseThrow();
        assertNull(loaded.getDateLent());
        assertNull(loaded.getDueDate());
    }

    @Test
    void maintenance_insertUpdateDelete_respectOwnership(){
        Maintenance saved=MaintenanceRepo.insert(new Maintenance(0, myItem, null, DAY, DAY.plusDays(30),"Oil"));
        assertTrue(saved.getMaintenanceId() > 0);
        assertEquals(1, MaintenanceRepo.findAllByUser(me).size());
        assertTrue(MaintenanceRepo.findAllByUser(otherUser).isEmpty());
        Maintenance moved=new Maintenance(saved.getMaintenanceId(),mySecondItem,null,DAY,DAY.plusDays(60), "Moved");
        assertTrue(MaintenanceRepo.update(moved, me));
        Maintenance loaded=MaintenanceRepo.findByIdAndUser(saved.getMaintenanceId(), me).orElseThrow();
        assertEquals(mySecondItem, loaded.getItemId());
        assertEquals("IT ladder", loaded.getItemName());
        assertEquals("Moved", loaded.getNotes());
        Maintenance toOthersItem=new Maintenance(saved.getMaintenanceId(), othersItem, null,DAY,DAY,"x");
        assertFalse(MaintenanceRepo.update(toOthersItem, me),"cannot move to another user's item");
        assertFalse(MaintenanceRepo.update(moved, otherUser),"other user cannot update it");
        assertFalse(MaintenanceRepo.delete(saved.getMaintenanceId(), otherUser), "other user cannot delete it");
        assertTrue(MaintenanceRepo.delete(saved.getMaintenanceId(), me));
        assertTrue(MaintenanceRepo.findAllByUser(me).isEmpty());
    }
    @Test
    void inventoryCrudRespectsOwnershipAndNullableExpiry() {
        inventory.JdbcItemRepo repo = new inventory.JdbcItemRepo(connections);
        common.Item saved = repo.insert(new common.Item(0, me, "New item", "Test", DAY, null, 1, "Good"));
        assertTrue(saved.getItemId() > 0);
        assertNull(repo.findByIdAndUser(saved.getItemId(), me).orElseThrow().getExpiryDate());
        assertTrue(repo.findByIdAndUser(saved.getItemId(), otherUser).isEmpty());
        assertFalse(repo.update(new common.Item(saved.getItemId(), otherUser, "Wrong", "Test", DAY, null, 1, "Good")));
        assertTrue(repo.update(new common.Item(saved.getItemId(), me, "Updated", "Test", DAY, DAY.plusDays(5), 2, "Good")));
        assertEquals("Updated", repo.findByIdAndUser(saved.getItemId(), me).orElseThrow().getName());
        assertFalse(repo.delete(saved.getItemId(), otherUser));
        assertTrue(repo.delete(saved.getItemId(), me));
        assertTrue(repo.findByIdAndUser(saved.getItemId(), me).isEmpty());
    }
    @Test
    void authenticationRegistersHashesAndUpgradesLegacyAccounts() throws SQLException {
        auth.JdbcUserRepo repo = new auth.JdbcUserRepo(connections);
        auth.UserSession session = new auth.UserSession();
        auth.AuthService service = new auth.AuthService(repo, new auth.Pbkdf2PasswordHasher(), session);
        String username = "it_auth_" + System.nanoTime();
        String password = "integration password";
        try {
            service.register(username, password);
            auth.User user = repo.findByUsername(username).orElseThrow();
            assertNotEquals(password, user.getStoredCredential());
            assertFalse(service.login(username, "wrong"));
            assertTrue(service.login(username, password));
            assertEquals(user.getUserId(), session.requireUserId());
            assertThrows(common.ValidationException.class, () -> service.register(username, password));
            session.clear();
            String legacyUsername;
            try (Connection c = connection(); PreparedStatement s = c.prepareStatement("SELECT username FROM users WHERE user_id=?")) {
                s.setInt(1, me);
                try (ResultSet rows = s.executeQuery()) {
                    assertTrue(rows.next());
                    legacyUsername = rows.getString(1);
                }
            }
            assertTrue(service.login(legacyUsername, "test"));
            assertEquals(me, session.requireUserId());
            assertTrue(repo.findByUsername(legacyUsername).orElseThrow().getStoredCredential().startsWith(auth.Pbkdf2PasswordHasher.PREFIX));
            session.clear();
            assertTrue(service.login(legacyUsername, "test"));
        } finally {
            session.clear();
            try (Connection c = connection(); PreparedStatement s = c.prepareStatement("DELETE FROM users WHERE username=?")) {
                s.setString(1, username);
                s.executeUpdate();
            }
        }
    }
    private Connection connection() throws SQLException{
        return connections.getConnection();
    }
    private int insertUser(String username) throws SQLException{
        try (Connection conn=connection(); PreparedStatement statement=conn.prepareStatement("INSERT INTO users (username, password) VALUES (?, 'test')",Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1,username);
            statement.executeUpdate();
            return generatedKey(statement);
        }
    }
    private int insertItem(int userId, String name) throws SQLException{
        try (Connection conn=connection(); PreparedStatement statement=conn.prepareStatement("INSERT INTO items (user_id, item_name, category, purchase_date, quantity, condition_status) " +"VALUES (?, ?, 'Test', '2026-01-01', 1, 'Good')", Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, userId);
            statement.setString(2, name);
            statement.executeUpdate();
            return generatedKey(statement);
        }
    }
    private static int generatedKey(Statement statement) throws SQLException{
        try (ResultSet keys=statement.getGeneratedKeys()){
            if (!keys.next()){
                throw new SQLException("No generated key");
            }
            return keys.getInt(1);
        }
    }
}
