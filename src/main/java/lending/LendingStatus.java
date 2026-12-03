package lending;

public enum LendingStatus{
    PENDING("Pending"),
    RETURNED("Returned");
    private final String databaseValue;
    LendingStatus(String databaseValue){
        this.databaseValue=databaseValue;
    }
    public String getDatabaseValue(){
        return databaseValue;
    }

    public static LendingStatus fromDatabaseValue(String value){
        if (value==null){
            return PENDING;
        }
        for (LendingStatus status : values()){
            if (status.databaseValue.equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown lending status in database: '"+value+"'");
    }
    @Override
    public String toString(){
        return databaseValue;
    }
}
