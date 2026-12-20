package vn.edu.hust.g8.wms.foundation;

import org.springframework.http.HttpStatus;

public class InventoryLockedException extends BusinessException {

    public InventoryLockedException(String message) {
        super(message, HttpStatus.CONFLICT, "INVENTORY_LOCKED");
    }
}
