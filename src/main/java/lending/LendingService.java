package lending;
import common.DataChange;
import common.DataSubject;
import common.InventoryService;
import common.Item;
import common.ValidationException;
import java.time.LocalDate;
import java.util.List;

public class LendingService{
    public static final int MAX_PERSON_NAME_LENGTH = 255;
    private final LendingRepo LendingRepo;
    private final InventoryService inventoryService;
    private final DataSubject dataChanges;

    public LendingService(LendingRepo LendingRepo, InventoryService inventoryService, DataSubject dataChanges){
        this.LendingRepo=LendingRepo;
        this.inventoryService=inventoryService;
        this.dataChanges=dataChanges;
    }
    public List<Lending> getLendings(int userId){
        return LendingRepo.findAllByUser(userId);
    }
    public Lending lendItem(int userId, Integer itemId, String personName, LocalDate dateLent, LocalDate dueDate){
        if (itemId==null) {
            throw new ValidationException("Please select the item you are lending.");
        }
        String person=personName == null ? "" : personName.trim();
        if (person.isEmpty()){
            throw new ValidationException("Please enter the name of the person borrowing the item.");
        }
        if (person.length() > MAX_PERSON_NAME_LENGTH) {
            throw new ValidationException("The person's name cannot be longer than " +MAX_PERSON_NAME_LENGTH + " characters.");
        }
        if (dateLent==null){
            throw new ValidationException("Please choose the date the item was lent.");
        }
        if (dueDate == null){
            throw new ValidationException("Please choose the due date.");
        }
        if (dueDate.isBefore(dateLent)){
            throw new ValidationException("The due date cannot be before the date lent.");
        }
        Item item = inventoryService.getItemById(userId, itemId).orElseThrow(() -> new ValidationException("This item was not found in your inventory."));
        long alreadyLent = LendingRepo.findAllByUser(userId)
                .stream()
                .filter(lending -> lending.isPending()
                        && lending.getItemId() == item.getItemId())
                .count();

        if (alreadyLent >= item.getQuantity()) {
            throw new ValidationException(
                    "All units of this item are already lent. "
                            + "Mark a loan as returned first."
            );
        }
        Lending newLending = new Lending(0, item.getItemId(), item.getName(), person,
                dateLent, dueDate, LendingStatus.PENDING);
        Lending saved = LendingRepo.insert(newLending);
        dataChanges.notifyObservers(DataChange.LENDING);
        return saved;
    }
    public void markAsReturned(int userId, int lendingId){
        Lending lending = LendingRepo.findByIdAndUser(lendingId, userId).orElseThrow(() -> new ValidationException("This lending record was not found."));
        if (!lending.isPending()) {
            throw new ValidationException("This item has already been marked as returned.");
        }
        if (!LendingRepo.markReturned(lendingId, userId)) {
            throw new ValidationException("The record could not be updated. Please refresh and try again.");
        }
        dataChanges.notifyObservers(DataChange.LENDING);
    }
    public int countItemsCurrentlyLent(int userId){
        return (int) LendingRepo.findAllByUser(userId).stream()
                .filter(Lending::isPending)
                .map(Lending::getItemId)
                .distinct()
                .count();
    }
}
