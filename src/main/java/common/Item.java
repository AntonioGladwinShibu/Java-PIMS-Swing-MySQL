package common;
import java.time.LocalDate;
import java.util.Objects;

public final class Item{
    private final int itemId;
    private final int userId;
    private final String name;
    private final String category;
    private final LocalDate purchaseDate;
    private final LocalDate expiryDate;
    private final int quantity;
    private final String conditionStatus;

    public Item(int itemId, int userId, String name, String category, LocalDate purchaseDate,
                LocalDate expiryDate, int quantity, String conditionStatus){
        this.itemId=itemId;
        this.userId=userId;
        this.name=name;
        this.category=category;
        this.purchaseDate=purchaseDate;
        this.expiryDate=expiryDate;
        this.quantity=quantity;
        this.conditionStatus=conditionStatus;
    }
    public int getItemId(){
        return itemId;
    }
    public int getUserId(){
        return userId;
    }
    public String getName(){
        return name;
    }
    public String getCategory(){
        return category;
    }
    public LocalDate getPurchaseDate(){
        return purchaseDate;
    }
    public LocalDate getExpiryDate(){
        return expiryDate;
    }
    public int getQuantity(){
        return quantity;
    }
    public String getConditionStatus(){
        return conditionStatus;
    }
    public boolean isExpired(LocalDate today){
        return expiryDate != null && expiryDate.isBefore(today);
    }
    @Override
    public boolean equals(Object o){
        if (this==o){
            return true;
        }
        if (!(o instanceof Item)){
            return false;
        }
        return itemId==((Item) o).itemId;
    }
    @Override
    public int hashCode(){
        return Objects.hash(itemId);
    }
    @Override
    public String toString(){
        return "#"+itemId+" - "+name;
    }
}
