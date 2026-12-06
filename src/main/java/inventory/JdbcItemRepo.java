package inventory;

import common.ConnectionProvider;
import common.DataAccessException;
import common.Item;
import common.JdbcDates;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class JdbcItemRepo implements ItemRepo {
    private static final String SELECT = "SELECT item_id, user_id, item_name, category, purchase_date, expiry_date, quantity, condition_status FROM items ";
    private final ConnectionProvider connections;

    public JdbcItemRepo(ConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections);
    }

    @Override
    public List<Item> findAllByUser(int userId) {
        try (Connection c = connections.getConnection();
             PreparedStatement s = c.prepareStatement(SELECT + "WHERE user_id=? ORDER BY item_id")) {
            s.setInt(1, userId);
            try (ResultSet rs = s.executeQuery()) {
                List<Item> result = new ArrayList<>();
                while (rs.next()) result.add(mapRow(rs));
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load inventory.", e);
        }
    }

    @Override
    public Optional<Item> findByIdAndUser(int itemId, int userId) {
        try (Connection c = connections.getConnection();
             PreparedStatement s = c.prepareStatement(SELECT + "WHERE item_id=? AND user_id=?")) {
            s.setInt(1, itemId);
            s.setInt(2, userId);
            try (ResultSet rs = s.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load item.", e);
        }
    }

    @Override
    public Item insert(Item item) {
        String sql = "INSERT INTO items (item_name, category, purchase_date, expiry_date, quantity, condition_status, user_id) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = connections.getConnection();
             PreparedStatement s = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindFields(s, item);
            s.setInt(7, item.getUserId());
            if (s.executeUpdate() != 1) throw new SQLException("Item was not inserted.");
            try (ResultSet keys = s.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Missing generated item ID.");
                return new Item(keys.getInt(1), item.getUserId(), item.getName(), item.getCategory(),
                        item.getPurchaseDate(), item.getExpiryDate(), item.getQuantity(), item.getConditionStatus());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not add item.", e);
        }
    }

    @Override
    public boolean update(Item item) {
        String sql = "UPDATE items SET item_name=?, category=?, purchase_date=?, expiry_date=?, quantity=?, condition_status=? WHERE item_id=? AND user_id=?";
        try (Connection c = connections.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            bindFields(s, item);
            s.setInt(7, item.getItemId());
            s.setInt(8, item.getUserId());
            return s.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not update item.", e);
        }
    }

    @Override
    public boolean delete(int itemId, int userId) {
        try (Connection c = connections.getConnection();
             PreparedStatement s = c.prepareStatement("DELETE FROM items WHERE item_id=? AND user_id=?")) {
            s.setInt(1, itemId);
            s.setInt(2, userId);
            return s.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete item.", e);
        }
    }

    private static void bindFields(PreparedStatement s, Item item) throws SQLException {
        s.setString(1, item.getName());
        s.setString(2, item.getCategory());
        JdbcDates.setDateOrNull(s, 3, item.getPurchaseDate());
        JdbcDates.setDateOrNull(s, 4, item.getExpiryDate());
        s.setInt(5, item.getQuantity());
        s.setString(6, item.getConditionStatus());
    }

    private static Item mapRow(ResultSet rs) throws SQLException {
        return new Item(rs.getInt("item_id"), rs.getInt("user_id"), rs.getString("item_name"),
                rs.getString("category"), JdbcDates.toLocalDate(rs.getDate("purchase_date")),
                JdbcDates.toLocalDate(rs.getDate("expiry_date")), rs.getInt("quantity"), rs.getString("condition_status"));
    }
}
