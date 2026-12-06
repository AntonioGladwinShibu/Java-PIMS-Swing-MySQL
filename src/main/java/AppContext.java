import auth.AuthService;
import ui.Navigator;
import ui.LoginController;
import ui.SignupController;
import ui.DashboardController;
import inventory.InventoryController;
import auth.JdbcUserRepo;
import auth.Pbkdf2PasswordHasher;
import auth.UserSession;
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
    private final UserSession session;
    private final AuthService authService;

    private AppContext(){
        ConnectionProvider connections=DBConnection::getConnection;
        this.dataChanges=new DataChangeNotifier();
        this.session=new UserSession();
        this.authService=new AuthService(new JdbcUserRepo(connections), new Pbkdf2PasswordHasher(), session);
        this.currentUser=session::requireUserId;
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

    public Object createController(Class<?> type, Navigator navigator){
        if (type == LoginController.class) return new LoginController(authService, session, navigator);
        if (type == SignupController.class) return new SignupController(authService, navigator);
        if (type == DashboardController.class) return new DashboardController(navigator);
        if (type == InventoryController.class) return new InventoryController(inventoryService, currentUser);
        return createController(type);
    }

    /** Existing Member B factory contract, also used by AppContextTest. */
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
    public AuthService getAuthService(){
        return authService;
    }
    public UserSession getSession(){
        return session;
    }
}
