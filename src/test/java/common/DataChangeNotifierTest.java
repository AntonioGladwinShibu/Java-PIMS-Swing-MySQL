package common;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("DataChangeNotifier (Observer pattern)")
class DataChangeNotifierTest{
    private DataChangeNotifier subject;
    private DataObserverSpy analytics;
    private DataObserverSpy otherScreen;
    @BeforeEach
    void setUp(){
        subject=new DataChangeNotifier();
        analytics=new DataObserverSpy();
        otherScreen=new DataObserverSpy();
    }
    @Test
    @DisplayName("every attached observer is notified, a detached one is not")
    void attachNotifyDetach(){
        subject.attach(analytics);
        subject.attach(otherScreen);
        subject.notifyObservers(DataChange.LENDING);
        subject.detach(otherScreen);
        subject.notifyObservers(DataChange.MAINTENANCE);
        assertEquals(List.of(DataChange.LENDING, DataChange.MAINTENANCE), analytics.received);
        assertEquals(List.of(DataChange.LENDING), otherScreen.received);
    }
    @Test
    @DisplayName("attaching the same observer twice notifies it only once")
    void attachTwice(){
        subject.attach(analytics);
        subject.attach(analytics);
        subject.notifyObservers(DataChange.INVENTORY);
        assertEquals(1, subject.countObservers());
        assertEquals(1, analytics.received.size());
    }
    @Test
    @DisplayName("an observer may detach itself while being notified")
    void detachDuringNotification(){
        DataObserver selfRemoving=new DataObserver(){
            @Override
            public void update(DataChange change){
                subject.detach(this);
            }
        };
        subject.attach(selfRemoving);
        subject.attach(analytics);
        subject.notifyObservers(DataChange.LENDING);
        assertEquals(1, subject.countObservers());
        assertEquals(1, analytics.received.size());
    }
    @Test
    @DisplayName("with no observer, notifying does nothing")
    void noObserver(){
        subject.notifyObservers(DataChange.LENDING);
        assertTrue(analytics.received.isEmpty());
    }
}
