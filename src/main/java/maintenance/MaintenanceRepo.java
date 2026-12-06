package maintenance;
import java.util.List;
import java.util.Optional;
public interface MaintenanceRepo{
    List<Maintenance> findAllByUser(int userId);
    Optional<Maintenance> findByIdAndUser(int maintenanceId, int userId);
    Maintenance insert(Maintenance maintenance);
    boolean update(Maintenance maintenance, int userId);
    boolean delete(int maintenanceId, int userId);
}
