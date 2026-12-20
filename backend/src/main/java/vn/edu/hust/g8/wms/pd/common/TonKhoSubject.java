package vn.edu.hust.g8.wms.pd.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * GoF Observer Pattern: Subject quản lý danh sách TonKhoObserver được Spring tự động nạp.
 */
@Component
public class TonKhoSubject {

    private static final Logger log = LoggerFactory.getLogger(TonKhoSubject.class);

    private final List<TonKhoObserver> observers = new CopyOnWriteArrayList<>();

    public TonKhoSubject(List<TonKhoObserver> observers) {
        if (observers != null) {
            this.observers.addAll(observers);
        }
    }

    public void registerObserver(TonKhoObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void unregisterObserver(TonKhoObserver observer) {
        observers.remove(observer);
    }

    public void notifyObservers(TonKhoEvent event) {
        for (TonKhoObserver observer : observers) {
            try {
                observer.onTonKhoChanged(event);
            } catch (Exception ex) {
                log.error("Observer {} gặp lỗi khi xử lý sự kiện tồn kho ({}/{}): {}",
                        observer.getClass().getSimpleName(),
                        event.getMaKho(),
                        event.getMaVt(),
                        ex.getMessage(),
                        ex);
            }
        }
    }
}
