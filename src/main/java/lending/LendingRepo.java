package lending;
import java.util.List;
import java.util.Optional;

public interface LendingRepo{
    List<Lending> findAllByUser(int userId);
    Optional<Lending> findByIdAndUser(int lendingId, int userId);
    Lending insert(Lending lending);
    boolean markReturned(int lendingId, int userId);
}
