package lending;
import java.time.LocalDate;

public final class Lending{
    private final int lendingId;
    private final int itemId;
    private final String itemName;
    private final String personName;
    private final LocalDate dateLent;
    private final LocalDate dueDate;
    private final LendingStatus status;

    public Lending(int lendingId, int itemId, String itemName, String personName,LocalDate dateLent, LocalDate dueDate, LendingStatus status) {
        this.lendingId = lendingId;
        this.itemId = itemId;
        this.itemName = itemName;
        this.personName = personName;
        this.dateLent = dateLent;
        this.dueDate = dueDate;
        this.status = status;
    }
    public int getLendingId(){
        return lendingId;
    }
    public int getItemId(){
        return itemId;
    }

    public String getItemName(){
        return itemName;
    }

    public String getPersonName(){
        return personName;
    }

    public LocalDate getDateLent(){
        return dateLent;
    }

    public LocalDate getDueDate(){
        return dueDate;
    }

    public LendingStatus getStatus(){
        return status;
    }

    public boolean isPending(){
        return status==LendingStatus.PENDING;
    }

    Lending withId(int newLendingId){
        return new Lending(newLendingId, itemId, itemName, personName, dateLent, dueDate, status);
    }
    Lending withStatus(LendingStatus newStatus) {
        return new Lending(lendingId, itemId, itemName, personName, dateLent, dueDate, newStatus);
    }
    @Override
    public String toString() {
        return "Lending{id=" + lendingId + ", item=" + itemId + ", person='"+personName+"', lent=" + dateLent + ", due=" + dueDate + ", status=" + status + '}';
    }
}
