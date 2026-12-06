package common;
import java.util.ArrayList;
import java.util.List;

public class DataChangeNotifier implements DataSubject{
    private final List<DataObserver> observers=new ArrayList<>();
    @Override
    public void attach(DataObserver observer){
        if (!observers.contains(observer)){
            observers.add(observer);
        }
    }
    @Override
    public void detach(DataObserver observer){
        observers.remove(observer);
    }
    @Override
    public void notifyObservers(DataChange change){
        for (DataObserver observer : new ArrayList<>(observers)){
            observer.update(change);
        }
    }
    public int countObservers(){
        return observers.size();
    }
}
