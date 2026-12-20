package vn.edu.hust.g8.wms.pd.vanhanhkho;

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
import vn.edu.hust.g8.wms.pd.common.TrangThaiYeuCau;
import vn.edu.hust.g8.wms.pd.danhmuc.TonKhoService;
import vn.edu.hust.g8.wms.pd.quantri.AuditLogRecorder;
import vn.edu.hust.g8.wms.pd.vanhanhkho.dto.TaoPhieuXuatRequest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
        return phieuXuatKhoDAM.findFiltered(maKho, lyDoXuat, maYeuCau);
    }

    public PhieuXuatKho getExportDetail(String maPhieuXuat) {
        return phieuXuatKhoDAM.getById(maPhieuXuat)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu xuất kho: " + maPhieuXuat));
    }

    @Transactional
    public PhieuXuatKho createExport(TaoPhieuXuatRequest request) {
        LyDoXuat lyDo = parseLyDoXuat(request.getLyDoXuat());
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
            PhieuXuatKhoDAM.YeuCauInfo yeuCau = phieuXuatKhoDAM.findYeuCauInfo(maYeuCau)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu cấp phát: " + maYeuCau));
            if (!TrangThaiYeuCau.DA_DUYET.name().equals(yeuCau.trangThai())) {
                throw new BusinessException(
                        "Yêu cầu " + maYeuCau + " đang ở trạng thái " + yeuCau.trangThai()
                                + ", chỉ cho phép xuất kho khi đã DA_DUYET (BR22)"
                );
            }
            if (maPhongBanNhan == null) {
                maPhongBanNhan = yeuCau.maPhongBan();
            }
        } else if (maKhoNhan != null) {
            if (!phieuXuatKhoDAM.existsKho(maKhoNhan)) {
                throw new ResourceNotFoundException("Không tìm thấy kho nhận: " + maKhoNhan);
            }
            if (maKho.equals(maKhoNhan)) {
                throw new BusinessException("Kho xuất và kho nhận không được trùng nhau");
            }
        }

        List<MucXuatKho> items = new ArrayList<>();
        for (TaoPhieuXuatRequest.MucXuatRequest itemReq : request.getItems()) {
            if (itemReq.getSoLuongThucXuat() <= 0) {
                throw new BusinessException("Số lượng thực xuất phải lớn hơn 0");
            }
            String maVt = itemReq.getMaVt().trim();
            if (!phieuXuatKhoDAM.existsVatTu(maVt)) {
                throw new ResourceNotFoundException("Không tìm thấy vật tư: " + maVt);
            }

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
        boolean xacNhanHaiBen = Boolean.TRUE.equals(request.getXacNhanHaiBen());

        PhieuKhoFactory.PhieuHeader header = phieuKhoFactory.createPhieuXuatHeader(maKho, lyDo, actorMaNv, null);
        PhieuXuatKho phieu = new PhieuXuatKho();
        phieu.setMaPhieuXuat(header.maPhieu());
        phieu.setMaKho(maKho);
        phieu.setMaYeuCau(maYeuCau);
        phieu.setMaKhoNhan(maKhoNhan);
        phieu.setMaPhongBanNhan(maPhongBanNhan);
        phieu.setMaNvXuat(actorMaNv);
        phieu.setMaPhienKiemKe(null);
        phieu.setLyDoXuat(header.lyDo());
        phieu.setNgayXuat(header.ngayLap());
        phieu.setMaBbbg(header.maBbbg());
        phieu.setXacNhanHaiBen(xacNhanHaiBen);
        phieu.setThoiGianKyNhan(xacNhanHaiBen ? header.ngayLap() : null);
        phieu.setGhiChu(request.getGhiChu());
        phieu.setTrangThai(header.trangThai());
        for (MucXuatKho muc : items) {
            muc.setMaPhieuXuat(phieu.getMaPhieuXuat());
        }
        phieu.setItems(items);

        phieuXuatKhoDAM.add(phieu);

        for (MucXuatKho muc : items) {
            tonKhoService.truTonKho(
                    maKho,
                    muc.getMaVt(),
                    muc.getSoLuongThucXuat(),
                    isCapPhatNoiBo,
                    "XUAT_KHO",
                    phieu.getMaPhieuXuat(),
                    actorUsername,
                    false
            );
            if (isCapPhatNoiBo && muc.getSoLuongThucXuat() < muc.getSoLuongDuyet()) {
                tonKhoService.giaiPhongGiuCho(
                        maKho,
                        muc.getMaVt(),
                        muc.getSoLuongDuyet() - muc.getSoLuongThucXuat(),
                        phieu.getMaPhieuXuat(),
                        actorUsername
                );
            }
        }

        if (isCapPhatNoiBo && maYeuCau != null) {
            String nextStatus = xacNhanHaiBen
                    ? TrangThaiYeuCau.HOAN_THANH.name()
                    : TrangThaiYeuCau.DANG_CAP_PHAT.name();
            phieuXuatKhoDAM.updateYeuCauTrangThai(maYeuCau, nextStatus);
        }

        auditLogRecorder.record(
                actorUsername,
                "CREATE_XUAT_KHO",
                "phieu_xuat_kho:" + phieu.getMaPhieuXuat() + (phieu.getMaBbbg() != null ? " (" + phieu.getMaBbbg() + ")" : ""),
                SecurityUtils.getClientIp()
        );

        return phieuXuatKhoDAM.getById(phieu.getMaPhieuXuat()).orElse(phieu);
    }

    @Transactional
    public PhieuXuatKho confirmHandover(String maPhieuXuat) {
        PhieuXuatKho phieu = getExportDetail(maPhieuXuat);
        if (phieu.isXacNhanHaiBen()) {
            throw new ConflictException("Phiếu xuất " + maPhieuXuat + " đã được xác nhận bàn giao hai bên trước đó");
        }

        LocalDateTime signedAt = LocalDateTime.now();
        phieuXuatKhoDAM.confirmHandover(maPhieuXuat, signedAt);

        if (phieu.getMaYeuCau() != null && !phieu.getMaYeuCau().isBlank()) {
            phieuXuatKhoDAM.updateYeuCauTrangThai(phieu.getMaYeuCau(), TrangThaiYeuCau.HOAN_THANH.name());
        }

        String actorUsername = SecurityUtils.getCurrentUsername();
        auditLogRecorder.record(
                actorUsername,
                "CONFIRM_HANDOVER",
                "phieu_xuat_kho:" + maPhieuXuat + (phieu.getMaBbbg() != null ? " / " + phieu.getMaBbbg() : ""),
                SecurityUtils.getClientIp()
        );

        return phieuXuatKhoDAM.getById(maPhieuXuat).orElseThrow();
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
