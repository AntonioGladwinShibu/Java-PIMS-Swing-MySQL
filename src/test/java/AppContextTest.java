import analytics.AnalyticsFrame;
import lending.LendingFrame;
import maintenance.MaintenanceFrame;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AppContext")
class AppContextTest{
    @Test
    @DisplayName("there is exactly one AppContext, and it always hands out the same services")
    void exactlyOneInstanceSharingItsServices(){
        AppContext context = AppContext.getInstance();
        assertSame(context, AppContext.getInstance());
        assertNotNull(context.getLendingService());
        assertSame(context.getLendingService(), AppContext.getInstance().getLendingService());
        assertSame(context.getMaintenanceService(), AppContext.getInstance().getMaintenanceService());
        assertSame(context.getAnalyticsService(), AppContext.getInstance().getAnalyticsService());
        assertSame(context.getDataChanges(), AppContext.getInstance().getDataChanges());
    }
    @Test
    @DisplayName("the controller factory builds each screen's controller and refuses unknown types")
    void controllerFactory(){
        AppContext context=AppContext.getInstance();
        assertTrue(context.createController(LendingFrame.class) instanceof LendingFrame);
        assertTrue(context.createController(MaintenanceFrame.class) instanceof MaintenanceFrame);
        assertTrue(context.createController(AnalyticsFrame.class) instanceof AnalyticsFrame);
        assertThrows(IllegalArgumentException.class, () -> context.createController(String.class));
    }
}
