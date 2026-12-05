import analytics.AnalyticsFrame;
import inventory.InventoryServiceImpl;
import inventory.JdbcItemRepo;
import analytics.AnalyticsService;
import lending.JdbcLendingRepo;
import lending.LendingFrame;
import lending.LendingService;
import maintenance.JdbcMaintenanceRepo;
import maintenance.MaintenanceFrame;
import maintenance.MaintenanceService;
import common.ConnectionProvider;
import common.DataChangeNotifier;
import common.DataSubject;
import java.util.function.IntSupplier;

public final class AppContext{
    private static AppContext instance;
    private final DataSubject dataChanges;
    private final InventoryServiceImpl inventoryService;
    private final LendingService lendingService;
    private final MaintenanceService maintenanceService;
    private final AnalyticsService analyticsService;
    private final IntSupplier currentUser;

    private AppContext(){
        ConnectionProvider connections=DBConnection::getConnection;
        this.dataChanges=new DataChangeNotifier();
        this.currentUser=AppContext::loggedInUserId;
        this.inventoryService=new InventoryServiceImpl(new JdbcItemRepo(connections), dataChanges);
        this.lendingService=new LendingService(new JdbcLendingRepo(connections), inventoryService, dataChanges);
        this.maintenanceService=new MaintenanceService(new JdbcMaintenanceRepo(connections), inventoryService, dataChanges);
        this.analyticsService=new AnalyticsService(inventoryService, lendingService, maintenanceService);
    }
    public static synchronized AppContext getInstance(){
        if (instance==null){
            instance=new AppContext();
        }
        return instance;
    }

    public Object createController(Class<?> type){
        if (type == LendingFrame.class){
            return new LendingFrame(lendingService, inventoryService, currentUser);
        }
        if (type == MaintenanceFrame.class){
            return new MaintenanceFrame(maintenanceService, inventoryService, currentUser);
        }
        if (type == AnalyticsFrame.class){
            return new AnalyticsFrame(analyticsService, dataChanges, currentUser);
        }
        throw new IllegalArgumentException("AppContext cannot create a controller of type "+type.getName());
    }

    public DataSubject getDataChanges(){
        return dataChanges;
    }
    public InventoryServiceImpl getInventoryService(){
        return inventoryService;
    }
    public LendingService getLendingService(){
        return lendingService;
    }
    public MaintenanceService getMaintenanceService(){
        return maintenanceService;
    }
    public AnalyticsService getAnalyticsService(){
        return analyticsService;
    }
    private static int loggedInUserId(){
        if (LoginFrame.currentUserId<=0){
            throw new IllegalStateException("No user is logged in.");
        }
        return LoginFrame.currentUserId;
    }
}
