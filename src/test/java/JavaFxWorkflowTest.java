import common.DataChangeNotifier;
import common.Item;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import ui.Navigator;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

/** Real FXML/controller/Stage smoke test. Uses disposable MySQL accounts and a display. */
@EnabledIfEnvironmentVariable(named = "PIMS_FX_IT", matches = "true")
class JavaFxWorkflowTest {
    private static final String PASSWORD = "PimsUiTest-12345";

    @BeforeAll static void startToolkit() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(() -> { Platform.setImplicitExit(false); started.countDown(); });
        assertTrue(started.await(20, TimeUnit.SECONDS), "JavaFX toolkit did not start");
    }

    @AfterAll static void stopToolkit() { Platform.exit(); }

    @Test void loginInventoryModulesAndLogout() throws Exception {
        AppContext context = AppContext.getInstance();
        String suffix = UUID.randomUUID().toString().replace("-", "");
        String first = "fx_a_" + suffix;
        String second = "fx_b_" + suffix;
        Stage[] main = new Stage[1];
        try {
            context.getSession().clear();
            context.getAuthService().register(first, PASSWORD);
            context.getAuthService().register(second, PASSWORD);
            fx(() -> {
                main[0] = new Stage();
                Navigator nav = new Navigator(main[0], context.getSession(), context::createController);
                assertThrows(IllegalStateException.class, nav::showDashboard);
                assertThrows(IllegalStateException.class, () -> nav.open(Navigator.Module.INVENTORY));
                nav.showLogin();
                button(main[0], "signupButton").fire();
                assertEquals("PIMS — Signup", main[0].getTitle());
                button(main[0], "backButton").fire();
                assertEquals("PIMS — Login", main[0].getTitle());
                enterCredentials(main[0], first);
                return null;
            });
            awaitTitle(main[0], "PIMS — Dashboard");
            int owner = context.getSession().requireUserId();
            DataChangeNotifier notifier = (DataChangeNotifier) context.getDataChanges();
            fx(() -> {
                button(main[0], "analyticsButton").fire();
                Stage analytics = visible("PIMS — Analytics");
                assertEquals(1, notifier.countObservers());
                button(main[0], "analyticsButton").fire();
                assertSame(analytics, visible("PIMS — Analytics"));
                button(main[0], "lendingButton").fire();
                visible("PIMS — Lending");
                button(main[0], "maintenanceButton").fire();
                visible("PIMS — Maintenance");
                button(main[0], "inventoryButton").fire();
                Stage inventory = visible("PIMS — Inventory");
                TableView<Item> table = table(inventory);
                assertTrue(table.getItems().isEmpty());
                assertTrue(button(inventory, "updateButton").isDisabled());
                assertTrue(button(inventory, "deleteButton").isDisabled());
                fill(inventory, "UI test drill");
                button(inventory, "addButton").fire();
                assertEquals(1, table.getItems().size());
                assertEquals("1", ((Label) analytics.getScene().lookup("#totalItemsLabel")).getText());
                table.getSelectionModel().select(0);
                assertFalse(button(inventory, "updateButton").isDisabled());
                text(inventory, "nameField").setText("Updated drill");
                text(inventory, "quantityField").setText("3");
                button(inventory, "updateButton").fire();
                assertEquals("Updated drill", table.getItems().get(0).getName());
                assertEquals(3, table.getItems().get(0).getQuantity());
                assertNull(table.getItems().get(0).getExpiryDate());
                fill(inventory, "Temporary item");
                button(inventory, "addButton").fire();
                assertEquals(2, table.getItems().size());
                table.getSelectionModel().select(table.getItems().stream()
                        .filter(item -> item.getName().equals("Temporary item")).findFirst().orElseThrow());
                confirmNextDialog();
                button(inventory, "deleteButton").fire();
                assertEquals(1, table.getItems().size());
                assertEquals("Updated drill", table.getItems().get(0).getName());
                confirmNextDialog();
                button(main[0], "logoutButton").fire();
                assertFalse(context.getSession().isAuthenticated());
                assertEquals(0, notifier.countObservers());
                assertEquals("PIMS — Login", main[0].getTitle());
                assertTrue(Window.getWindows().stream().noneMatch(w -> w instanceof Stage s && s.getOwner() == main[0] && s.isShowing()));
                enterCredentials(main[0], second);
                return null;
            });
            awaitTitle(main[0], "PIMS — Dashboard");
            assertNotEquals(owner, context.getSession().requireUserId());
            fx(() -> {
                button(main[0], "inventoryButton").fire();
                assertTrue(table(visible("PIMS — Inventory")).getItems().isEmpty());
                main[0].close();
                assertFalse(context.getSession().isAuthenticated());
                return null;
            });
            assertEquals(1, context.getInventoryService().getItemsByUser(owner).size());
        } finally {
            try {
                if (main[0] != null) fx(() -> {
                    for (Window window : new ArrayList<>(Window.getWindows())) window.hide();
                    return null;
                });
            } finally {
                context.getSession().clear();
                try (Connection c = DBConnection.getConnection();
                     PreparedStatement s = c.prepareStatement("DELETE FROM users WHERE username IN (?, ?)")) {
                    s.setString(1, first); s.setString(2, second); s.executeUpdate();
                }
            }
        }
    }

    private static void enterCredentials(Stage stage, String username) {
        text(stage, "usernameField").setText(username);
        text(stage, "passwordField").setText(PASSWORD);
        button(stage, "loginButton").fire();
    }

    private static void fill(Stage stage, String name) {
        text(stage, "nameField").setText(name);
        text(stage, "categoryField").setText("Tools");
        text(stage, "quantityField").setText("1");
        text(stage, "conditionField").setText("Good");
        ((DatePicker) stage.getScene().lookup("#purchasePicker")).setValue(LocalDate.of(2026, 12, 2));
    }

    private static void confirmNextDialog() {
        Platform.runLater(() -> {
            for (Window window : new ArrayList<>(Window.getWindows())) {
                if (window.isShowing() && window.getScene() != null
                        && window.getScene().getRoot() instanceof DialogPane pane
                        && pane.lookupButton(ButtonType.YES) instanceof Button yes) {
                    yes.fire();
                    return;
                }
            }
        });
    }

    private static Stage visible(String title) {
        return Window.getWindows().stream().filter(w -> w instanceof Stage s && s.isShowing() && title.equals(s.getTitle()))
                .map(w -> (Stage) w).findFirst().orElseThrow(() -> new AssertionError("Missing window: " + title));
    }

    private static Button button(Stage stage, String id) {
        return (Button) java.util.Objects.requireNonNull(stage.getScene().lookup("#" + id), id);
    }
    private static TextField text(Stage stage, String id) {
        return (TextField) java.util.Objects.requireNonNull(stage.getScene().lookup("#" + id), id);
    }
    @SuppressWarnings("unchecked") private static TableView<Item> table(Stage stage) {
        return (TableView<Item>) stage.getScene().lookup("#table");
    }

    private static void awaitTitle(Stage stage, String title) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        do {
            if (fx(() -> title.equals(stage.getTitle()))) return;
            Thread.sleep(50);
        } while (System.nanoTime() < deadline);
        fail("Timed out waiting for " + title);
    }

    private static <T> T fx(Callable<T> operation) throws Exception {
        FutureTask<T> task = new FutureTask<>(operation);
        Platform.runLater(task);
        return task.get(30, TimeUnit.SECONDS);
    }
}
