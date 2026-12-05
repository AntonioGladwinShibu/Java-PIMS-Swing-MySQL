package maintenance;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class Maintenance{
    private final int maintenanceId;
    private final int itemId;
    private final String itemName;
    private final LocalDate lastMaintenance;
    private final LocalDate nextMaintenance;
    private final String notes;

    public Maintenance(int maintenanceId, int itemId, String itemName, LocalDate lastMaintenance, LocalDate nextMaintenance,String notes){
        this.maintenanceId=maintenanceId;
        this.itemId=itemId;
        this.itemName=itemName;
        this.lastMaintenance=lastMaintenance;
        this.nextMaintenance=nextMaintenance;
        this.notes=notes;
    }
    public int getMaintenanceId(){
        return maintenanceId;
    }
    public int getItemId(){
        return itemId;
    }
    public String getItemName(){
        return itemName;
    }
    public LocalDate getLastMaintenance(){
        return lastMaintenance;
    }
    public LocalDate getNextMaintenance(){
        return nextMaintenance;
    }
    public String getNotes(){
        return notes;
    }
    public long daysUntilNext(LocalDate today){
        if (nextMaintenance==null){
            throw new IllegalStateException("No next maintenance date");
        }
        return ChronoUnit.DAYS.between(today, nextMaintenance);
    }
    Maintenance withId(int newMaintenanceId){
        return new Maintenance(newMaintenanceId, itemId, itemName, lastMaintenance, nextMaintenance, notes);
    }
    @Override
    public String toString(){
        return "Maintenance{id="+maintenanceId+", item="+itemId+", last="+lastMaintenance+", next="+nextMaintenance+'}';
    }
}
