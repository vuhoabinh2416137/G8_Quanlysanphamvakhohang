package vn.edu.hust.g8.wms.pd.common;

/**
 * GoF Observer Pattern: Giao diện lắng nghe sự kiện biến động tồn kho.
 */
public interface TonKhoObserver {

    void onTonKhoChanged(TonKhoEvent event);
}
