package vn.edu.hust.g8.wms.pd.vanhanhkho;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.g8.wms.dm.dam.PhieuXuatKhoDAM;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.foundation.ConflictException;
import vn.edu.hust.g8.wms.foundation.InsufficientStockException;
import vn.edu.hust.g8.wms.foundation.InventoryLockedException;
import vn.edu.hust.g8.wms.foundation.ResourceNotFoundException;
import vn.edu.hust.g8.wms.pa.security.SecurityUtils;
import vn.edu.hust.g8.wms.pd.common.LyDoXuat;
import vn.edu.hust.g8.wms.pd.common.PhieuKhoFactory;
import vn.edu.hust.g8.wms.pd.common.TrangThaiVT;
import vn.edu.hust.g8.wms.pd.common.TrangThaiYeuCau;
import vn.edu.hust.g8.wms.pd.danhmuc.TonKhoService;
import vn.edu.hust.g8.wms.pd.quantri.AuditLogRecorder;
import vn.edu.hust.g8.wms.pd.vanhanhkho.dto.TaoPhieuXuatRequest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class XuatKhoService {

    private final PhieuXuatKhoDAM phieuXuatKhoDAM;
    private final TonKhoService tonKhoService;
    private final PhieuKhoFactory phieuKhoFactory;
    private final AuditLogRecorder auditLogRecorder;

    public XuatKhoService(
            PhieuXuatKhoDAM phieuXuatKhoDAM,
            TonKhoService tonKhoService,
            PhieuKhoFactory phieuKhoFactory,
            AuditLogRecorder auditLogRecorder
    ) {
        this.phieuXuatKhoDAM = phieuXuatKhoDAM;
        this.tonKhoService = tonKhoService;
        this.phieuKhoFactory = phieuKhoFactory;
        this.auditLogRecorder = auditLogRecorder;
    }

    public List<PhieuXuatKho> listExports(String maKho, String lyDoXuat, String maYeuCau) {
        String deptFilter = null;
        if (isDeptStaffOnly()) {
            deptFilter = SecurityUtils.getCurrentMaPhongBan();
            if (deptFilter == null || deptFilter.isBlank()) {
                return List.of();
            }
        }
        return phieuXuatKhoDAM.findFiltered(maKho, lyDoXuat, maYeuCau, deptFilter);
    }

    public PhieuXuatKho getExportDetail(String maPhieuXuat) {
        PhieuXuatKho phieu = phieuXuatKhoDAM.getById(maPhieuXuat)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu xuất kho: " + maPhieuXuat));
        enforceDeptOwnership(phieu);
        return phieu;
    }

    @Transactional
    public PhieuXuatKho createExport(TaoPhieuXuatRequest request) {
        if (request == null || request.getMaKho() == null || request.getMaKho().isBlank()) {
            throw new BusinessException("Mã kho xuất không được để trống");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("Phiếu xuất phải có ít nhất 1 dòng vật tư");
        }
        LyDoXuat lyDo = parseLyDoXuat(request.getLyDoXuat());
        if (lyDo == LyDoXuat.KIEM_KE_THIEU) {
            throw new BusinessException("Phiếu xuất cân bằng KIEM_KE_THIEU được hệ thống tự động sinh khi phê duyệt phiên kiểm kê (BR29)");
        }
        String maKho = request.getMaKho().trim();

        if (!phieuXuatKhoDAM.existsKho(maKho)) {
            throw new ResourceNotFoundException("Không tìm thấy kho: " + maKho);
        }

        // BR23: Kho đang khóa kiểm kê không được phép xuất kho
        if (tonKhoService.isKhoLocked(maKho)) {
            throw new InventoryLockedException("Kho " + maKho + " đang khóa kiểm kê, không thể lập phiếu xuất (BR23)");
        }

        boolean isCapPhatNoiBo = (lyDo == LyDoXuat.CAP_PHAT_NOI_BO);
        String maYeuCau = trimToNull(request.getMaYeuCau());
        String maKhoNhan = trimToNull(request.getMaKhoNhan());
        String maPhongBanNhan = trimToNull(request.getMaPhongBanNhan());

        if (isCapPhatNoiBo) {
            if (maYeuCau == null) {
                throw new BusinessException("Xuất cấp phát nội bộ bắt buộc phải liên kết mã yêu cầu cấp phát (BR22)");
            }
            PhieuXuatKhoDAM.YeuCauInfo yeuCau = phieuXuatKhoDAM.findYeuCauInfoForUpdate(maYeuCau)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu cấp phát: " + maYeuCau));
            if (phieuXuatKhoDAM.hasActiveExportForYeuCau(maYeuCau)) {
                throw new ConflictException("Yêu cầu " + maYeuCau + " đã có phiếu xuất kho đang xử lý hoặc đã hoàn tất");
            }
            if (!TrangThaiYeuCau.DA_DUYET.name().equals(yeuCau.trangThai())) {
                throw new BusinessException(
                        "Yêu cầu " + maYeuCau + " đang ở trạng thái " + yeuCau.trangThai()
                                + ", chỉ cho phép xuất kho khi đã DA_DUYET (BR22)"
                );
            }
            // Đảm bảo xuất đúng kho đã giữ chỗ khi phê duyệt UC04
            if (yeuCau.maKhoDuyet() != null && !yeuCau.maKhoDuyet().isBlank() && !yeuCau.maKhoDuyet().equals(maKho)) {
                throw new BusinessException(
                        "Yêu cầu " + maYeuCau + " đã được giữ chỗ tại kho " + yeuCau.maKhoDuyet()
                                + ", không thể xuất từ kho " + maKho
                );
            }
            if (maPhongBanNhan != null && !maPhongBanNhan.equals(yeuCau.maPhongBan())) {
                throw new BusinessException(
                        "Phòng ban nhận (" + maPhongBanNhan + ") không khớp phòng ban của yêu cầu "
                                + maYeuCau + " (" + yeuCau.maPhongBan() + ")"
                );
            }
            maPhongBanNhan = yeuCau.maPhongBan();
            maKhoNhan = null;
        } else if (lyDo == LyDoXuat.CHUYEN_KHO_DI) {
            if (maYeuCau != null) {
                throw new BusinessException("Xuất điều chuyển kho không liên kết mã yêu cầu cấp phát");
            }
            // BR14: Xuất điều chuyển bắt buộc khai báo kho nhận
            if (maKhoNhan == null) {
                throw new BusinessException("Xuất điều chuyển (CHUYEN_KHO_DI) bắt buộc phải chọn kho nhận (BR14)");
            }
            if (!phieuXuatKhoDAM.existsKho(maKhoNhan)) {
                throw new ResourceNotFoundException("Không tìm thấy kho nhận: " + maKhoNhan);
            }
            if (maKho.equals(maKhoNhan)) {
                throw new BusinessException("Kho xuất và kho nhận không được trùng nhau");
            }
            if (tonKhoService.isKhoLocked(maKhoNhan)) {
                throw new InventoryLockedException("Kho nhận " + maKhoNhan + " đang khóa kiểm kê, không thể xuất điều chuyển đến (BR27)");
            }
            maPhongBanNhan = null;
        } else {
            if (maYeuCau != null) {
                throw new BusinessException("Xuất thanh lý/hủy không liên kết mã yêu cầu cấp phát");
            }
            maKhoNhan = null;
            maPhongBanNhan = null;
        }

        List<MucXuatKho> items = new ArrayList<>();
        Set<String> seenItems = new HashSet<>();
        for (TaoPhieuXuatRequest.MucXuatRequest itemReq : request.getItems()) {
            if (itemReq.getSoLuongThucXuat() <= 0) {
                throw new BusinessException("Số lượng thực xuất phải lớn hơn 0");
            }
            if (itemReq.getMaVt() == null || itemReq.getMaVt().isBlank()) {
                throw new BusinessException("Mã vật tư không được để trống");
            }
            String maVt = itemReq.getMaVt().trim();
            // Ngăn lách BR38 bằng cách gửi trùng maVt nhiều dòng
            if (!seenItems.add(maVt)) {
                throw new BusinessException("Vật tư " + maVt + " bị trùng lặp trên nhiều dòng trong cùng phiếu xuất (BR38)");
            }
            String trangThaiVt = phieuXuatKhoDAM.findVatTuTrangThai(maVt)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + maVt));
            validateVatTuStatusForExport(maVt, trangThaiVt, lyDo);

            String maViTri = trimToNull(itemReq.getMaViTri());
            if (maViTri != null && !phieuXuatKhoDAM.existsViTriInKho(maViTri, maKho)) {
                throw new BusinessException("Vị trí " + maViTri + " không tồn tại trong kho " + maKho);
            }

            int soLuongDuyet;
            if (isCapPhatNoiBo) {
                soLuongDuyet = phieuXuatKhoDAM.findChiTietYeuCauDuyet(maYeuCau, maVt)
                        .orElseThrow(() -> new BusinessException(
                                "Vật tư " + maVt + " không nằm trong chi tiết yêu cầu " + maYeuCau
                        ));
                // BR38: Số lượng thực xuất không được vượt quá số lượng đã duyệt
                if (itemReq.getSoLuongThucXuat() > soLuongDuyet) {
                    throw new BusinessException(
                            "Số lượng thực xuất (" + itemReq.getSoLuongThucXuat()
                                    + ") vượt quá số lượng được duyệt (" + soLuongDuyet
                                    + ") cho vật tư " + maVt + " (BR38)"
                    );
                }
            } else {
                if (itemReq.getSoLuongDuyet() != null && itemReq.getSoLuongDuyet() < 0) {
                    throw new BusinessException("Số lượng duyệt không được âm");
                }
                soLuongDuyet = itemReq.getSoLuongDuyet() != null
                        ? itemReq.getSoLuongDuyet()
                        : itemReq.getSoLuongThucXuat();
                int khaDung = tonKhoService.layTonKhaDung(maKho, maVt);
                if (khaDung < itemReq.getSoLuongThucXuat()) {
                    throw new InsufficientStockException(
                            "Tồn khả dụng không đủ cho vật tư " + maVt + " tại kho " + maKho
                                    + " (khả dụng: " + khaDung + ", yêu cầu xuất: " + itemReq.getSoLuongThucXuat() + ")"
                    );
                }
            }

            MucXuatKho muc = new MucXuatKho();
            muc.setMaVt(maVt);
            muc.setMaViTri(maViTri);
            muc.setSoLuongDuyet(soLuongDuyet);
            muc.setSoLuongThucXuat(itemReq.getSoLuongThucXuat());
            muc.setGhiChu(itemReq.getGhiChu());
            items.add(muc);
        }

        String actorUsername = SecurityUtils.getCurrentUsername();
        String actorMaNv = resolveActorMaNv(actorUsername);
        boolean xacNhanHaiBen = isCapPhatNoiBo && Boolean.TRUE.equals(request.getXacNhanHaiBen());

        PhieuXuatKho phieu = phieuKhoFactory.createPhieuXuat(
                maKho, maYeuCau, maKhoNhan, maPhongBanNhan, lyDo, actorMaNv, null, xacNhanHaiBen, request.getGhiChu()
        );
        for (MucXuatKho muc : items) {
            muc.setMaPhieuXuat(phieu.getMaPhieuXuat());
        }
        phieu.setItems(items);

        phieuXuatKhoDAM.add(phieu);

        if (isCapPhatNoiBo && !xacNhanHaiBen) {
            // Chuẩn §I.2.7 & Hình 1.12/1.13: Chưa ký BBBG -> KHÔNG trừ tồn kho, giữ nguyên giữ chỗ, YC chuyển DANG_CAP_PHAT
            phieuXuatKhoDAM.updateYeuCauTrangThai(maYeuCau, TrangThaiYeuCau.DANG_CAP_PHAT.name());
        } else {
            deductStockAndReleaseLeftovers(phieu, items, isCapPhatNoiBo, actorUsername);
            if (isCapPhatNoiBo && maYeuCau != null) {
                phieuXuatKhoDAM.updateYeuCauTrangThai(maYeuCau, TrangThaiYeuCau.HOAN_THANH.name());
            }
        }

        auditLogRecorder.record(
                actorUsername,
                "CREATE_XUAT_KHO",
                "phieu_xuat_kho:" + phieu.getMaPhieuXuat()
                        + " (" + phieu.getTrangThai() + ")"
                        + (phieu.getMaBbbg() != null ? " / " + phieu.getMaBbbg() : ""),
                SecurityUtils.getClientIp()
        );

        return phieuXuatKhoDAM.getById(phieu.getMaPhieuXuat()).orElse(phieu);
    }

    @Transactional
    public PhieuXuatKho confirmHandover(String maPhieuXuat) {
        PhieuXuatKho phieu = phieuXuatKhoDAM.findForUpdate(maPhieuXuat)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu xuất kho: " + maPhieuXuat));
        enforceDeptOwnership(phieu);
        if ("DA_HUY".equals(phieu.getTrangThai())) {
            throw new ConflictException("Phiếu xuất " + maPhieuXuat + " đã bị hủy");
        }
        if (phieu.isXacNhanHaiBen() || "DA_XAC_NHAN".equals(phieu.getTrangThai())) {
            throw new ConflictException("Phiếu xuất " + maPhieuXuat + " đã được xác nhận bàn giao hai bên trước đó");
        }
        if (!LyDoXuat.CAP_PHAT_NOI_BO.name().equals(phieu.getLyDoXuat())) {
            throw new ConflictException("Chỉ phiếu xuất cấp phát nội bộ mới thực hiện xác nhận bàn giao hai bên");
        }
        // BR23: Không được trừ tồn nếu kho đang bị khóa kiểm kê
        if (tonKhoService.isKhoLocked(phieu.getMaKho())) {
            throw new InventoryLockedException("Kho " + phieu.getMaKho() + " đang khóa kiểm kê, không thể hoàn tất bàn giao (BR23)");
        }

        String actorUsername = SecurityUtils.getCurrentUsername();

        // Ký nhận BBBG hai bên -> Trừ tồn kho nguyên tử, ghi thẻ kho (-) & giải phóng phần giữ chỗ dư
        deductStockAndReleaseLeftovers(phieu, phieu.getItems(), true, actorUsername);

        LocalDateTime signedAt = LocalDateTime.now();
        phieuXuatKhoDAM.confirmHandover(maPhieuXuat, signedAt);

        if (phieu.getMaYeuCau() != null && !phieu.getMaYeuCau().isBlank()) {
            phieuXuatKhoDAM.updateYeuCauTrangThai(phieu.getMaYeuCau(), TrangThaiYeuCau.HOAN_THANH.name());
        }

        auditLogRecorder.record(
                actorUsername,
                "CONFIRM_HANDOVER",
                "phieu_xuat_kho:" + maPhieuXuat + (phieu.getMaBbbg() != null ? " / " + phieu.getMaBbbg() : ""),
                SecurityUtils.getClientIp()
        );

        return phieuXuatKhoDAM.getById(maPhieuXuat).orElseThrow();
    }

    /**
     * UC06 Exception Flow E4: Hủy phiếu xuất chưa ký bàn giao & giải phóng toàn bộ tồn giữ chỗ.
     */
    @Transactional
    public PhieuXuatKho cancelExport(String maPhieuXuat) {
        PhieuXuatKho phieu = phieuXuatKhoDAM.findForUpdate(maPhieuXuat)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu xuất kho: " + maPhieuXuat));
        if (!"MOI_TAO".equals(phieu.getTrangThai()) || phieu.isXacNhanHaiBen()) {
            throw new ConflictException("Chỉ có thể hủy phiếu xuất ở trạng thái chờ bàn giao (MOI_TAO)");
        }
        if (tonKhoService.isKhoLocked(phieu.getMaKho())) {
            throw new InventoryLockedException("Kho " + phieu.getMaKho() + " đang khóa kiểm kê, không thể hủy phiếu xuất (BR23/BR27)");
        }

        String actorUsername = SecurityUtils.getCurrentUsername();
        phieuXuatKhoDAM.cancelExport(maPhieuXuat);

        if (LyDoXuat.CAP_PHAT_NOI_BO.name().equals(phieu.getLyDoXuat())
                && phieu.getMaYeuCau() != null && !phieu.getMaYeuCau().isBlank()) {
            Map<String, Integer> approvedMap = phieuXuatKhoDAM.findAllChiTietYeuCauDuyet(phieu.getMaYeuCau());
            List<Map.Entry<String, Integer>> sortedEntries = new ArrayList<>(approvedMap.entrySet());
            sortedEntries.sort(Map.Entry.comparingByKey());
            for (Map.Entry<String, Integer> entry : sortedEntries) {
                if (entry.getValue() != null && entry.getValue() > 0) {
                    tonKhoService.giaiPhongGiuCho(
                            phieu.getMaKho(),
                            entry.getKey(),
                            entry.getValue(),
                            maPhieuXuat,
                            actorUsername
                    );
                }
            }
            phieuXuatKhoDAM.updateYeuCauTrangThai(phieu.getMaYeuCau(), TrangThaiYeuCau.DA_HUY.name());
        }

        auditLogRecorder.record(
                actorUsername,
                "CANCEL_XUAT_KHO",
                "phieu_xuat_kho:" + maPhieuXuat + " (UC06 E4)",
                SecurityUtils.getClientIp()
        );

        return phieuXuatKhoDAM.getById(maPhieuXuat).orElseThrow();
    }

    private void deductStockAndReleaseLeftovers(
            PhieuXuatKho phieu,
            List<MucXuatKho> items,
            boolean isCapPhatNoiBo,
            String actorUsername
    ) {
        List<MucXuatKho> orderedItems = new ArrayList<>(items);
        orderedItems.sort(Comparator.comparing(MucXuatKho::getMaVt));
        Map<String, Integer> exportedMap = new HashMap<>();
        for (MucXuatKho muc : orderedItems) {
            tonKhoService.truTonKho(
                    phieu.getMaKho(),
                    muc.getMaVt(),
                    muc.getSoLuongThucXuat(),
                    isCapPhatNoiBo,
                    "XUAT_KHO",
                    phieu.getMaPhieuXuat(),
                    actorUsername,
                    false
            );
            exportedMap.put(muc.getMaVt(), muc.getSoLuongThucXuat());
        }

        // Giải phóng phần giữ chỗ còn dư (cả trường hợp xuất ít hơn SL duyệt và vật tư được duyệt nhưng không xuất)
        if (isCapPhatNoiBo && phieu.getMaYeuCau() != null && !phieu.getMaYeuCau().isBlank()) {
            Map<String, Integer> approvedMap = phieuXuatKhoDAM.findAllChiTietYeuCauDuyet(phieu.getMaYeuCau());
            List<Map.Entry<String, Integer>> sortedEntries = new ArrayList<>(approvedMap.entrySet());
            sortedEntries.sort(Map.Entry.comparingByKey());
            for (Map.Entry<String, Integer> entry : sortedEntries) {
                int approvedQty = entry.getValue() != null ? entry.getValue() : 0;
                int exportedQty = exportedMap.getOrDefault(entry.getKey(), 0);
                int leftover = approvedQty - exportedQty;
                if (leftover > 0) {
                    tonKhoService.giaiPhongGiuCho(
                            phieu.getMaKho(),
                            entry.getKey(),
                            leftover,
                            phieu.getMaPhieuXuat(),
                            actorUsername
                    );
                }
            }
        }
    }

    private void validateVatTuStatusForExport(String maVt, String trangThaiVt, LyDoXuat lyDo) {
        if (lyDo == LyDoXuat.THANH_LY_HUY) {
            if (!TrangThaiVT.DANG_SU_DUNG.name().equals(trangThaiVt)
                    && !TrangThaiVT.CHO_THANH_LY.name().equals(trangThaiVt)) {
                throw new BusinessException(
                        "Vật tư " + maVt + " ở trạng thái " + trangThaiVt + ", không thể xuất thanh lý"
                );
            }
            return;
        }
        if (!TrangThaiVT.DANG_SU_DUNG.name().equals(trangThaiVt)) {
            throw new BusinessException(
                    "Vật tư " + maVt + " đang ở trạng thái " + trangThaiVt + ", chỉ được phép xuất vật tư DANG_SU_DUNG"
            );
        }
    }

    private void enforceDeptOwnership(PhieuXuatKho phieu) {
        if (isDeptStaffOnly()) {
            String currentDept = SecurityUtils.getCurrentMaPhongBan();
            if (currentDept == null || !currentDept.equals(phieu.getMaPhongBanNhan())) {
                throw new BusinessException("Bạn không có quyền truy cập phiếu xuất của phòng ban khác", HttpStatus.FORBIDDEN);
            }
        }
    }

    private boolean isDeptStaffOnly() {
        return SecurityUtils.hasRole("ROLE_DEPT_STAFF")
                && !SecurityUtils.hasRole("ROLE_WAREHOUSE_MGR")
                && !SecurityUtils.hasRole("ROLE_WAREHOUSE_STAFF");
    }

    private LyDoXuat parseLyDoXuat(String value) {
        try {
            return LyDoXuat.valueOf(value.trim());
        } catch (Exception ex) {
            throw new BusinessException("Lý do xuất kho không hợp lệ: " + value);
        }
    }

    private String resolveActorMaNv(String actorUsername) {
        String maNv = SecurityUtils.getCurrentMaNv();
        if (maNv != null && !maNv.isBlank()) {
            return maNv;
        }
        return phieuXuatKhoDAM.findMaNvByUsername(actorUsername)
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
