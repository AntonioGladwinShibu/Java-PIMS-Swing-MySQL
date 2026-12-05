package lending;
import common.FakeInventoryService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryLendingRepo implements LendingRepo{
    private final FakeInventoryService inventory;
    private final Map<Integer, Lending> rows = new LinkedHashMap<>();
    private int nextId=1;
    public InMemoryLendingRepo(FakeInventoryService inventory){
        this.inventory=inventory;
    }
    public Lending seed(int itemId, String person, java.time.LocalDate lent, java.time.LocalDate due,LendingStatus status){
        return insert(new Lending(0, itemId, inventory.nameOf(itemId), person, lent, due, status));
    }
    public int size(){
        return rows.size();
    }
    @Override
    public List<Lending> findAllByUser(int userId){
        List<Lending> result=new ArrayList<>();
        for (Lending lending:rows.values()){
            if (inventory.ownerOf(lending.getItemId())==userId){
                result.add(lending);
            }
        }
        return result;
    }
    @Override
    public Optional<Lending> findByIdAndUser(int lendingId,int userId){
        Lending lending=rows.get(lendingId);
        return lending!=null && inventory.ownerOf(lending.getItemId())==userId?Optional.of(lending):Optional.empty();
    }
    @Override
    public Lending insert(Lending lending){
        Lending saved = lending.withId(nextId++);
        rows.put(saved.getLendingId(), saved);
        return saved;
    }
    @Override
    public boolean markReturned(int lendingId, int userId){
        Optional<Lending> found = findByIdAndUser(lendingId, userId);
        if (found.isEmpty() || !found.get().isPending()) {
            return false;
        }
        rows.put(lendingId, found.get().withStatus(LendingStatus.RETURNED));
        return true;
    }
}
