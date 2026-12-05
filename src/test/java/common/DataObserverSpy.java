package common;
import java.util.ArrayList;
import java.util.List;

public class DataObserverSpy implements DataObserver{
    public final List<DataChange> received=new ArrayList<>();
    @Override
    public void update(DataChange change){
        received.add(change);
    }
}
