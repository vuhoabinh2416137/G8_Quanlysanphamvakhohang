package vn.edu.hust.g8.wms.pd.vanhanhkho;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.g8.wms.dm.dam.PhieuNhapKhoDAM;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.foundation.InventoryLockedException;
import vn.edu.hust.g8.wms.foundation.ResourceNotFoundException;
import vn.edu.hust.g8.wms.pa.security.SecurityUtils;
import vn.edu.hust.g8.wms.pd.common.LyDoNhap;
import vn.edu.hust.g8.wms.pd.common.PhieuKhoFactory;
import vn.edu.hust.g8.wms.pd.common.TrangThaiVT;
import vn.edu.hust.g8.wms.pd.danhmuc.TonKhoService;
import vn.edu.hust.g8.wms.pd.quantri.AuditLogRecorder;
import vn.edu.hust.g8.wms.pd.vanhanhkho.dto.TaoPhieuNhapRequest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class NhapKhoService {

    private final PhieuNhapKhoDAM phieuNhapKhoDAM;
    private final TonKhoService tonKhoService;
    private final PhieuKhoFactory phieuKhoFactory;
    private final AuditLogRecorder auditLogRecorder;

    public NhapKhoService(
            PhieuNhapKhoDAM phieuNhapKhoDAM,
            TonKhoService tonKhoService,
            PhieuKhoFactory phieuKhoFactory,
            AuditLogRecorder auditLogRecorder
    ) {
        this.phieuNhapKhoDAM = phieuNhapKhoDAM;
        this.tonKhoService = tonKhoService;
        this.phieuKhoFactory = phieuKhoFactory;
        this.auditLogRecorder = auditLogRecorder;
    }

    public List<PhieuNhapKho> listImports(String maKho, String lyDoNhap) {
        return phieuNhapKhoDAM.findFiltered(maKho, lyDoNhap);
    }

    public PhieuNhapKho getImportDetail(String maPhieuNhap) {
        return phieuNhapKhoDAM.getById(maPhieuNhap)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu nhập kho: " + maPhieuNhap));
    }

    @Transactional
    public PhieuNhapKho createImport(TaoPhieuNhapRequest request) {
        if (request == null || request.getMaKho() == null || request.getMaKho().isBlank()) {
            throw new BusinessException("Mã kho nhập không được để trống");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("Phiếu nhập phải có ít nhất 1 dòng vật tư");
        }
        LyDoNhap lyDo = parseLyDoNhap(request.getLyDoNhap());
        if (lyDo == LyDoNhap.KIEM_KE_THUA) {
            throw new BusinessException("Phiếu nhập cân bằng KIEM_KE_THUA được hệ thống tự động sinh khi phê duyệt phiên kiểm kê (BR29)");
        }
        String maKho = request.getMaKho().trim();

        if (!phieuNhapKhoDAM.existsKho(maKho)) {
            throw new ResourceNotFoundException("Không tìm thấy kho: " + maKho);
        }

        String maKhoNguon = trimToNull(request.getMaKhoNguon());
        // BR14: Nhập điều chuyển bắt buộc khai báo kho nguồn
        if (lyDo == LyDoNhap.CHUYEN_KHO_DEN && maKhoNguon == null) {
            throw new BusinessException("Nhập kho điều chuyển (CHUYEN_KHO_DEN) bắt buộc phải chọn kho nguồn (BR14)");
        }
        if (maKhoNguon != null) {
            if (!phieuNhapKhoDAM.existsKho(maKhoNguon)) {
                throw new ResourceNotFoundException("Không tìm thấy kho nguồn: " + maKhoNguon);
            }
            if (maKho.equals(maKhoNguon)) {
                throw new BusinessException("Kho nhập và kho nguồn không được trùng nhau");
            }
        }

        // BR27: Kho đang khóa kiểm kê không được phép nhập kho
        if (tonKhoService.isKhoLocked(maKho)) {
            throw new InventoryLockedException("Kho " + maKho + " đang khóa kiểm kê, không thể lập phiếu nhập (BR27)");
        }

        if (lyDo == LyDoNhap.CHUYEN_KHO_DEN) {
            // Khóa các phiếu xuất CHUYEN_KHO_DI liên quan để chống race condition vượt hạn mức điều chuyển (BR25)
            phieuNhapKhoDAM.lockTransferExportsForUpdate(maKhoNguon, maKho);
        }

        List<MucNhapKho> items = new ArrayList<>();
        Set<String> seenItems = new HashSet<>();
        for (TaoPhieuNhapRequest.MucNhapRequest itemReq : request.getItems()) {
            // BR15: Số lượng giao & thực nhận phải > 0
            if (itemReq.getSoLuongGiao() <= 0 || itemReq.getSoLuongThucNhan() <= 0) {
                throw new BusinessException("Số lượng giao và số lượng thực nhận phải lớn hơn 0 (BR15)");
            }
            if (itemReq.getMaVt() == null || itemReq.getMaVt().isBlank()) {
                throw new BusinessException("Mã vật tư không được để trống");
            }
            String maVt = itemReq.getMaVt().trim();
            if (!seenItems.add(maVt)) {
                throw new BusinessException("Vật tư " + maVt + " bị trùng lặp trên nhiều dòng trong cùng phiếu nhập");
            }
            // BR16: Chỉ nhập vật tư đang ở trạng thái DANG_SU_DUNG
            String trangThaiVt = phieuNhapKhoDAM.findVatTuTrangThai(maVt)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + maVt));
            if (!TrangThaiVT.DANG_SU_DUNG.name().equals(trangThaiVt)) {
                throw new BusinessException(
                        "Vật tư " + maVt + " đang ở trạng thái " + trangThaiVt
                                + ", chỉ được phép nhập vật tư DANG_SU_DUNG (BR16)"
                );
            }

            // BR25: Điều chuyển kho đến không được vượt quá số lượng đã xuất CHUYEN_KHO_DI từ kho nguồn chưa nhập
            if (lyDo == LyDoNhap.CHUYEN_KHO_DEN) {
                int pendingQty = phieuNhapKhoDAM.findPendingTransferQuantity(maKhoNguon, maKho, maVt);
                if (itemReq.getSoLuongThucNhan() > pendingQty) {
                    throw new BusinessException(
                            "Số lượng nhập điều chuyển (" + itemReq.getSoLuongThucNhan()
                                    + ") vượt quá số lượng đang chờ nhập từ kho " + maKhoNguon
                                    + " (" + pendingQty + ") cho vật tư " + maVt + " (BR25)"
                    );
                }
            }

            String maViTri = trimToNull(itemReq.getMaViTri());
            if (maViTri != null && !phieuNhapKhoDAM.existsViTriInKho(maViTri, maKho)) {
                throw new BusinessException("Vị trí " + maViTri + " không tồn tại trong kho " + maKho);
            }

            MucNhapKho muc = new MucNhapKho();
            muc.setMaVt(maVt);
            muc.setMaViTri(maViTri);
            muc.setSoLuongGiao(itemReq.getSoLuongGiao());
            muc.setSoLuongThucNhan(itemReq.getSoLuongThucNhan());
            muc.setGhiChu(itemReq.getGhiChu());
            items.add(muc);
        }

        String actorUsername = SecurityUtils.getCurrentUsername();
        String actorMaNv = resolveActorMaNv(actorUsername);

        PhieuNhapKho phieu = phieuKhoFactory.createPhieuNhap(
                maKho, maKhoNguon, lyDo, actorMaNv, null, request.getGhiChu()
        );
        for (MucNhapKho muc : items) {
            muc.setMaPhieuNhap(phieu.getMaPhieuNhap());
        }
        phieu.setItems(items);

        phieuNhapKhoDAM.add(phieu);

        List<MucNhapKho> orderedForLocking = new ArrayList<>(items);
        orderedForLocking.sort(Comparator.comparing(MucNhapKho::getMaVt));
        for (MucNhapKho muc : orderedForLocking) {
            tonKhoService.congTonKho(
                    maKho,
                    muc.getMaVt(),
                    muc.getSoLuongThucNhan(),
                    "NHAP_KHO",
                    phieu.getMaPhieuNhap(),
                    actorUsername,
                    false
            );
        }

        auditLogRecorder.record(
                actorUsername,
                "CREATE_NHAP_KHO",
                "phieu_nhap_kho:" + phieu.getMaPhieuNhap() + " (" + maKho + ")",
                SecurityUtils.getClientIp()
        );

        return phieuNhapKhoDAM.getById(phieu.getMaPhieuNhap()).orElse(phieu);
    }

    private LyDoNhap parseLyDoNhap(String value) {
        try {
            return LyDoNhap.valueOf(value.trim());
        } catch (Exception ex) {
            throw new BusinessException("Lý do nhập kho không hợp lệ: " + value);
        }
    }

    private String resolveActorMaNv(String actorUsername) {
        String maNv = SecurityUtils.getCurrentMaNv();
        if (maNv != null && !maNv.isBlank()) {
            return maNv;
        }
        return phieuNhapKhoDAM.findMaNvByUsername(actorUsername)
                .orElseThrow(() -> new BusinessException("Không xác định được mã nhân viên thực hiện giao dịch"));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
