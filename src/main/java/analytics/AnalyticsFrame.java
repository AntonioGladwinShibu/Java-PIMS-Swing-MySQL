package analytics;
import shared.DataAccessException;
import shared.DataChange;
import shared.DataObserver;
import shared.DataSubject;
import shared.Dialogs;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.function.IntSupplier;


public class AnalyticsFrame implements DataObserver{
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String TOTAL_COLOR = "#3cb371";
    private static final String LENT_COLOR = "#ffa500";
    private static final String EXPIRED_COLOR = "#dc143c";
    private static final String MAINTENANCE_COLOR = "#4682b4";

    @FXML private Label totalItemsLabel;
    @FXML private Label lentItemsLabel;
    @FXML private Label expiredItemsLabel;
    @FXML private Label maintenanceDueLabel;
    @FXML private Label lastUpdatedLabel;
    @FXML private BarChart<String, Number> statsChart;
    @FXML private NumberAxis countAxis;

    private final AnalyticsService analyticsService;
    private final DataSubject dataChanges;
    private final IntSupplier currentUser;
    public AnalyticsFrame(AnalyticsService analyticsService, DataSubject dataChanges, IntSupplier currentUser) {
        this.analyticsService=analyticsService;
        this.dataChanges=dataChanges;
        this.currentUser=currentUser;
    }
    @FXML
    private void initialize(){
        statsChart.setAnimated(false);
        statsChart.setLegendVisible(false);
        countAxis.setAutoRanging(false);
        countAxis.setMinorTickVisible(false);
        refresh();
        dataChanges.attach(this);
        stopObservingWhenClosed();
    }
    @Override
    public void update(DataChange change) {
        refresh();
    }

    private void stopObservingWhenClosed() {
        statsChart.sceneProperty().addListener((observable, oldScene, scene) ->{
            if (scene == null) {
                dataChanges.detach(this);
                return;
            }
            dataChanges.attach(this);
            if (scene.getWindow() != null) {
                detachWhenHidden(scene.getWindow());
            }
            scene.windowProperty().addListener((o, oldWindow, window) ->{
                if (window != null) {
                    detachWhenHidden(window);
                }
            });
        });
    }
    private int currentUserId() {
        return currentUser.getAsInt();
    }
    private void detachWhenHidden(Window window) {
        window.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> dataChanges.detach(this));
    }
    @FXML
    private void onRefresh(){
        refresh();
    }
    @FXML
    private void onClose() {
        statsChart.getScene().getWindow().hide();
    }
    private void refresh() {
        try {
            AnalyticsSummary summary = analyticsService.getSummary(currentUserId());
            totalItemsLabel.setText(String.valueOf(summary.totalItems()));
            lentItemsLabel.setText(String.valueOf(summary.lentItems()));
            expiredItemsLabel.setText(String.valueOf(summary.expiredItems()));
            maintenanceDueLabel.setText(String.valueOf(summary.maintenanceDueItems()));
            updateChart(summary);
            lastUpdatedLabel.setText("Last updated: " + LocalTime.now().format(TIME_FORMAT));
        } catch (DataAccessException e) {
            Dialogs.databaseError(e);
        }
    }
    private void updateChart(AnalyticsSummary summary) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        addBar(series, "Total", summary.totalItems(), TOTAL_COLOR);
        addBar(series, "Lent", summary.lentItems(), LENT_COLOR);
        addBar(series, "Expired", summary.expiredItems(), EXPIRED_COLOR);
        addBar(series, "Maintenance", summary.maintenanceDueItems(), MAINTENANCE_COLOR);

        statsChart.getData().clear();
        statsChart.getData().add(series);

        int max = Math.max(Math.max(summary.totalItems(), summary.lentItems()),Math.max(summary.expiredItems(), summary.maintenanceDueItems()));
        int tickUnit=Math.max(1,(int) Math.ceil((max+1)/10.0));
        int upperBound = Math.max(5, ((max / tickUnit) + 1) * tickUnit);
        countAxis.setLowerBound(0);
        countAxis.setUpperBound(upperBound);
        countAxis.setTickUnit(tickUnit);
    }
    private static void addBar(XYChart.Series<String, Number> series, String label, int value, String color) {
        XYChart.Data<String, Number> bar = new XYChart.Data<>(label, value);
        String style = "-fx-bar-fill: " + color + ";";
        bar.nodeProperty().addListener((observable, oldNode, newNode) -> {
            if (newNode != null) {
                newNode.setStyle(style);
            }
        });
        series.getData().add(bar);
    }
}
