package vn.edu.hust.g8.wms.pd.danhmuc;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.g8.wms.dm.dam.KhoDAM;
import vn.edu.hust.g8.wms.dm.dam.TheKhoDAM;
import vn.edu.hust.g8.wms.dm.dam.TonKhoDAM;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.foundation.InsufficientStockException;
import vn.edu.hust.g8.wms.foundation.InventoryLockedException;
import vn.edu.hust.g8.wms.foundation.ResourceNotFoundException;
import vn.edu.hust.g8.wms.pd.common.TonKhoEvent;
import vn.edu.hust.g8.wms.pd.common.TonKhoSubject;

@Service
public class TonKhoServiceImpl implements TonKhoService {

    private final TonKhoDAM tonKhoDAM;
    private final TheKhoDAM theKhoDAM;
    private final KhoDAM khoDAM;
    private final TonKhoSubject tonKhoSubject;

    public TonKhoServiceImpl(
            TonKhoDAM tonKhoDAM,
            TheKhoDAM theKhoDAM,
            KhoDAM khoDAM,
            TonKhoSubject tonKhoSubject
    ) {
        this.tonKhoDAM = tonKhoDAM;
        this.theKhoDAM = theKhoDAM;
        this.khoDAM = khoDAM;
        this.tonKhoSubject = tonKhoSubject;
    }

    @Override
    @Transactional(readOnly = true)
    public int layTonKhaDung(String maKho, String maVt) {
        if (maKho == null || maKho.isBlank() || maVt == null || maVt.isBlank()) {
            return 0;
        }
        return tonKhoDAM.findByKhoAndVt(maKho.trim(), maVt.trim())
                .map(TonKho::getSoLuongKhaDung)
                .orElse(0);
    }

    @Override
    @Transactional
    public void giuCho(String maKho, String maVt, int soLuong, String maChungTu, String nguoiThucHien) {
        validateKeyInputs(maKho, maVt);
        validatePositiveQty(soLuong);
        TonKho row = tonKhoDAM.findForUpdate(maKho, maVt)
                .orElseThrow(() -> new InsufficientStockException(
                        "Không có tồn kho cho vật tư " + maVt + " tại kho " + maKho));

        if (row.isDangKhoaKiemKe() || isKhoLocked(maKho)) {
            throw new InventoryLockedException("Kho " + maKho + " đang bị khóa kiểm kê (BR27)");
        }
        int khaDung = row.getSoLuongKhaDung();
        if (khaDung < soLuong) {
            throw new InsufficientStockException(
                    "Tồn khả dụng của " + maVt + " tại " + maKho + " chỉ còn " + khaDung + ", không đủ để giữ " + soLuong + " (BR21)");
        }

        int newReserved = row.getSoLuongDaGiuCho() + soLuong;
        tonKhoDAM.updateReserved(maKho, maVt, newReserved);
    }

    @Override
    @Transactional
    public void giaiPhongGiuCho(String maKho, String maVt, int soLuong, String maChungTu, String nguoiThucHien) {
        validateKeyInputs(maKho, maVt);
        validatePositiveQty(soLuong);
        TonKho row = tonKhoDAM.findForUpdate(maKho, maVt)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tồn kho " + maKho + "/" + maVt));

        if (row.isDangKhoaKiemKe() || isKhoLocked(maKho)) {
            throw new InventoryLockedException("Kho " + maKho + " đang bị khóa kiểm kê (BR27)");
        }
        int newReserved = Math.max(0, row.getSoLuongDaGiuCho() - soLuong);
        tonKhoDAM.updateReserved(maKho, maVt, newReserved);
    }

    @Override
    @Transactional
    public int congTonKho(
            String maKho,
            String maVt,
            int soLuong,
            String loaiGiaoDich,
            String maChungTu,
            String nguoiThucHien,
            boolean bypassLock
    ) {
        validateKeyInputs(maKho, maVt);
        validatePositiveQty(soLuong);
        if (!bypassLock && isKhoLocked(maKho)) {
            throw new InventoryLockedException("Kho " + maKho + " đang bị khóa kiểm kê, không thể nhập kho (BR27)");
        }

        TonKho row = tonKhoDAM.findForUpdate(maKho, maVt).orElse(null);
        if (row == null) {
            // Khóa dòng cha vat_tu trên cùng kết nối để tuần tự hóa khởi tạo dòng ton_kho đầu tiên, tránh deadlock pool kết nối
            tonKhoDAM.lockVatTuForStockInit(maVt);
            row = tonKhoDAM.findForUpdate(maKho, maVt).orElse(null);
            if (row == null) {
                TonKho created = new TonKho();
                created.setMaKho(maKho);
                created.setMaVt(maVt);
                created.setSoLuongThucTe(0);
                created.setSoLuongDaGiuCho(0);
                created.setNguongToiThieu(0);
                created.setNguongToiDa((int) Math.min(Integer.MAX_VALUE, Math.max(100L, (long) soLuong * 2L)));
                created.setDangKhoaKiemKe(false);
                tonKhoDAM.add(created);
                row = tonKhoDAM.findForUpdate(maKho, maVt)
                        .orElseThrow(() -> new IllegalStateException("Không thể khởi tạo bản ghi tồn kho"));
            }
        }

        if (!bypassLock && row.isDangKhoaKiemKe()) {
            throw new InventoryLockedException("Kho " + maKho + " đang bị khóa kiểm kê (BR27)");
        }

        long sumQty = (long) row.getSoLuongThucTe() + (long) soLuong;
        if (sumQty > Integer.MAX_VALUE) {
            throw new BusinessException("Số lượng tồn kho vượt quá giới hạn tối đa cho phép");
        }
        int newQty = (int) sumQty;
        tonKhoDAM.updateQuantities(maKho, maVt, newQty, row.getSoLuongDaGiuCho());

        recordLedger(maKho, maVt, loaiGiaoDich, soLuong, newQty, maChungTu);

        tonKhoSubject.notifyObservers(new TonKhoEvent(
                maKho,
                maVt,
                loaiGiaoDich,
                newQty,
                row.getSoLuongDaGiuCho(),
                row.getNguongToiThieu(),
                row.getNguongToiDa(),
                maChungTu,
                nguoiThucHien
        ));
        return newQty;
    }

    @Override
    @Transactional
    public int truTonKho(
            String maKho,
            String maVt,
            int soLuong,
            boolean giaiPhongGiuCho,
            String loaiGiaoDich,
            String maChungTu,
            String nguoiThucHien,
            boolean bypassLock
    ) {
        validateKeyInputs(maKho, maVt);
        validatePositiveQty(soLuong);
        if (!bypassLock && isKhoLocked(maKho)) {
            throw new InventoryLockedException("Kho " + maKho + " đang bị khóa kiểm kê, không thể xuất kho (BR27)");
        }

        TonKho row = tonKhoDAM.findForUpdate(maKho, maVt)
                .orElseThrow(() -> new InsufficientStockException(
                        "Không có tồn kho cho vật tư " + maVt + " tại kho " + maKho));

        if (!bypassLock && row.isDangKhoaKiemKe()) {
            throw new InventoryLockedException("Kho " + maKho + " đang bị khóa kiểm kê (BR27)");
        }

        int newQty = row.getSoLuongThucTe() - soLuong;
        int newReserved = giaiPhongGiuCho
                ? Math.max(0, row.getSoLuongDaGiuCho() - soLuong)
                : row.getSoLuongDaGiuCho();

        if (newQty < 0 || newQty < newReserved) {
            throw new InsufficientStockException(
                    "Tồn kho khả dụng không đủ cho vật tư " + maVt + " tại kho " + maKho + " (BR21/INV-05)");
        }

        tonKhoDAM.updateQuantities(maKho, maVt, newQty, newReserved);

        recordLedger(maKho, maVt, loaiGiaoDich, -soLuong, newQty, maChungTu);

        tonKhoSubject.notifyObservers(new TonKhoEvent(
                maKho,
                maVt,
                loaiGiaoDich,
                newQty,
                newReserved,
                row.getNguongToiThieu(),
                row.getNguongToiDa(),
                maChungTu,
                nguoiThucHien
        ));
        return newQty;
    }

    @Override
    @Transactional
    public void khoaKhoKiemKe(String maKho, boolean locked, String nguoiThucHien) {
        khoDAM.getById(maKho)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kho: " + maKho));
        tonKhoDAM.updateKhoaKiemKe(maKho, locked);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isKhoLocked(String maKho) {
        return tonKhoDAM.isKhoLocked(maKho);
    }

    private void recordLedger(String maKho, String maVt, String loaiGiaoDich, int soLuongPhatSinh, int tonSauGiaoDich, String maChungTu) {
        TheKho ledger = new TheKho();
        ledger.setMaKho(maKho);
        ledger.setMaVt(maVt);
        ledger.setLoaiGiaoDich(loaiGiaoDich);
        ledger.setSoLuongPhatSinh(soLuongPhatSinh);
        ledger.setTonSauGiaoDich(tonSauGiaoDich);
        ledger.setMaChungTu(maChungTu);
        theKhoDAM.add(ledger);
    }

    private void validateKeyInputs(String maKho, String maVt) {
        if (maKho == null || maKho.isBlank() || maVt == null || maVt.isBlank()) {
            throw new BusinessException("Mã kho và mã vật tư không được để trống");
        }
    }

    private void validatePositiveQty(int soLuong) {
        if (soLuong <= 0) {
            throw new BusinessException("Số lượng biến động tồn kho phải lớn hơn 0");
        }
    }
}
