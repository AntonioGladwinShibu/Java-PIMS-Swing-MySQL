package common;

public interface DataSubject{
    void attach(DataObserver observer);
    void detach(DataObserver observer);
    void notifyObservers(DataChange change);
}
