package vn.edu.hust.g8.wms.pd.kiemkebaocao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.g8.wms.dm.dam.PhienKiemKeDAM;
import vn.edu.hust.g8.wms.dm.dam.PhieuNhapKhoDAM;
import vn.edu.hust.g8.wms.dm.dam.PhieuXuatKhoDAM;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.foundation.ConflictException;
import vn.edu.hust.g8.wms.foundation.IdGenerator;
import vn.edu.hust.g8.wms.foundation.ResourceNotFoundException;
import vn.edu.hust.g8.wms.pa.security.SecurityUtils;
import vn.edu.hust.g8.wms.pd.common.LyDoNhap;
import vn.edu.hust.g8.wms.pd.common.LyDoXuat;
import vn.edu.hust.g8.wms.pd.common.PhieuKhoFactory;
import vn.edu.hust.g8.wms.pd.common.TrangThaiKiemKe;
import vn.edu.hust.g8.wms.pd.danhmuc.TonKhoService;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.CapNhatKiemDemRequest;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.dto.TaoPhienKiemKeRequest;
import vn.edu.hust.g8.wms.pd.quantri.AuditLogRecorder;
import vn.edu.hust.g8.wms.pd.vanhanhkho.MucNhapKho;
import vn.edu.hust.g8.wms.pd.vanhanhkho.MucXuatKho;
import vn.edu.hust.g8.wms.pd.vanhanhkho.PhieuNhapKho;
import vn.edu.hust.g8.wms.pd.vanhanhkho.PhieuXuatKho;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class KiemKeService {

    private final PhienKiemKeDAM phienKiemKeDAM;
    private final PhieuNhapKhoDAM phieuNhapKhoDAM;
    private final PhieuXuatKhoDAM phieuXuatKhoDAM;
    private final TonKhoService tonKhoService;
    private final PhieuKhoFactory phieuKhoFactory;
    private final IdGenerator idGenerator;
    private final AuditLogRecorder auditLogRecorder;

    public KiemKeService(
            PhienKiemKeDAM phienKiemKeDAM,
            PhieuNhapKhoDAM phieuNhapKhoDAM,
            PhieuXuatKhoDAM phieuXuatKhoDAM,
            TonKhoService tonKhoService,
            PhieuKhoFactory phieuKhoFactory,
            IdGenerator idGenerator,
            AuditLogRecorder auditLogRecorder
    ) {
        this.phienKiemKeDAM = phienKiemKeDAM;
        this.phieuNhapKhoDAM = phieuNhapKhoDAM;
        this.phieuXuatKhoDAM = phieuXuatKhoDAM;
        this.tonKhoService = tonKhoService;
        this.phieuKhoFactory = phieuKhoFactory;
        this.idGenerator = idGenerator;
        this.auditLogRecorder = auditLogRecorder;
    }

    public List<PhienKiemKe> listAudits(String maKho, String trangThai) {
        return phienKiemKeDAM.findFiltered(maKho, trangThai);
    }

    public PhienKiemKe getAuditDetail(String maPhien, boolean blind) {
        PhienKiemKe phien = phienKiemKeDAM.getById(maPhien)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên kiểm kê: " + maPhien));
        if (blind && TrangThaiKiemKe.DANG_KIEM_DEM.name().equals(phien.getTrangThai())) {
            for (MucKiemKe item : phien.getItems()) {
                item.setSoLuongSoSach(null);
                item.setChenhLech(null);
                item.setLoaiChenhLech(null);
            }
        }
        return phien;
    }

    @Transactional
    public PhienKiemKe createAudit(TaoPhienKiemKeRequest request) {
        String maKho = request.getMaKho().trim();
        if (!phienKiemKeDAM.existsKho(maKho)) {
            throw new ResourceNotFoundException("Không tìm thấy kho: " + maKho);
        }

        // BR26: Mỗi kho chỉ có tối đa 1 phiên kiểm kê đang mở
        if (phienKiemKeDAM.hasActiveSessionForKho(maKho)) {
            throw new ConflictException(
                    "Kho " + maKho + " đang có phiên kiểm kê chưa hoàn tất, không thể mở phiên mới (BR26)"
            );
        }

        String actorUsername = SecurityUtils.getCurrentUsername();
        String actorMaNv = resolveActorMaNv(actorUsername);
        String maPhien = idGenerator.nextCode("PKK", "phien_kiem_ke", "ma_phien");

        PhienKiemKe phien = new PhienKiemKe();
        phien.setMaPhien(maPhien);
        phien.setMaKho(maKho);
        phien.setTruongBanKk(actorMaNv);
        phien.setThanhVienBanKk(request.getThanhVienBanKk());
        phien.setNgayBatDau(LocalDateTime.now());
        phien.setPhamVi(request.getPhamVi());
        phien.setTrangThai(TrangThaiKiemKe.DANG_KIEM_DEM.name());

        phienKiemKeDAM.add(phien);
        phienKiemKeDAM.snapshotTonKhoToMucKiemKe(maPhien, maKho);

        // BR27: Khóa xuất/nhập kho trong suốt phiên kiểm kê
        tonKhoService.khoaKhoKiemKe(maKho, true, actorUsername);

        auditLogRecorder.record(
                actorUsername,
                "CREATE_STOCK_AUDIT",
                "phien_kiem_ke:" + maPhien + " (" + maKho + ")",
                SecurityUtils.getClientIp()
        );

        return phienKiemKeDAM.getById(maPhien).orElse(phien);
    }

    @Transactional
    public PhienKiemKe submitCounts(String maPhien, CapNhatKiemDemRequest request) {
        PhienKiemKe phien = phienKiemKeDAM.getById(maPhien)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên kiểm kê: " + maPhien));

        if (!TrangThaiKiemKe.DANG_KIEM_DEM.name().equals(phien.getTrangThai())) {
            throw new BusinessException(
                    "Chỉ được phép ghi nhận số liệu kiểm đếm khi phiên ở trạng thái DANG_KIEM_DEM"
            );
        }

        Set<String> validMaVt = phien.getItems().stream()
                .map(MucKiemKe::getMaVt)
                .collect(Collectors.toSet());

        for (CapNhatKiemDemRequest.MucKiemDemInput input : request.getItems()) {
            String maVt = input.getMaVt().trim();
            if (!validMaVt.contains(maVt)) {
                throw new BusinessException("Vật tư " + maVt + " không nằm trong danh sách kiểm kê của phiên " + maPhien);
            }
            if (input.getSoLuongThucTe() == null || input.getSoLuongThucTe() < 0) {
                throw new BusinessException("Số lượng thực tế kiểm đếm của " + maVt + " phải >= 0");
            }
            phienKiemKeDAM.updateMucKiemKeCount(maPhien, maVt, input.getSoLuongThucTe(), input.getLyDoChenhLech());
        }

        phienKiemKeDAM.updateTrangThai(maPhien, TrangThaiKiemKe.CHO_DUYET_KQ.name(), null);

        String actorUsername = SecurityUtils.getCurrentUsername();
        auditLogRecorder.record(
                actorUsername,
                "SUBMIT_AUDIT_COUNTS",
                "phien_kiem_ke:" + maPhien,
                SecurityUtils.getClientIp()
        );

        return phienKiemKeDAM.getById(maPhien).orElseThrow();
    }

    @Transactional
    public PhienKiemKe requestRecount(String maPhien) {
        PhienKiemKe phien = phienKiemKeDAM.getById(maPhien)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên kiểm kê: " + maPhien));

        if (!TrangThaiKiemKe.CHO_DUYET_KQ.name().equals(phien.getTrangThai())) {
            throw new BusinessException(
                    "Chỉ có thể yêu cầu kiểm đếm lại khi phiên đang ở trạng thái CHO_DUYET_KQ"
            );
        }

        phienKiemKeDAM.updateTrangThai(maPhien, TrangThaiKiemKe.DANG_KIEM_DEM.name(), null);

        String actorUsername = SecurityUtils.getCurrentUsername();
        auditLogRecorder.record(
                actorUsername,
                "RECOUNT_STOCK_AUDIT",
                "phien_kiem_ke:" + maPhien,
                SecurityUtils.getClientIp()
        );

        return phienKiemKeDAM.getById(maPhien).orElseThrow();
    }

    @Transactional
    public PhienKiemKe approveAudit(String maPhien) {
        PhienKiemKe phien = phienKiemKeDAM.getById(maPhien)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên kiểm kê: " + maPhien));

        if (!TrangThaiKiemKe.CHO_DUYET_KQ.name().equals(phien.getTrangThai())) {
            throw new BusinessException(
                    "Chỉ được phép phê duyệt kết quả kiểm kê khi phiên ở trạng thái CHO_DUYET_KQ"
            );
        }

        List<MucKiemKe> thuaItems = new ArrayList<>();
        List<MucKiemKe> thieuItems = new ArrayList<>();

        for (MucKiemKe item : phien.getItems()) {
            int soSach = item.getSoLuongSoSach() != null ? item.getSoLuongSoSach() : 0;
            int thucTe = item.getSoLuongThucTe() != null ? item.getSoLuongThucTe() : 0;
            int delta = thucTe - soSach;
            if (delta != 0) {
                // BR28: Mọi chênh lệch đều bắt buộc phải có lý do giải trình hợp lệ
                if (item.getLyDoChenhLech() == null || item.getLyDoChenhLech().isBlank()) {
                    throw new BusinessException(
                            "Vật tư " + item.getMaVt() + " có chênh lệch (" + delta
                                    + ") nhưng chưa có lý do giải trình (BR28)"
                    );
                }
                if (delta > 0) {
                    thuaItems.add(item);
                } else {
                    thieuItems.add(item);
                }
            }
        }

        String actorUsername = SecurityUtils.getCurrentUsername();
        String actorMaNv = resolveActorMaNv(actorUsername);
        List<String> generatedDocs = new ArrayList<>();

        // BR29: Tự động sinh phiếu cân bằng PCB-YYYYMMDD-XXX cho dòng thừa (nhập) và dòng thiếu (xuất)
        if (!thuaItems.isEmpty()) {
            PhieuKhoFactory.PhieuHeader headerNhap = phieuKhoFactory.createPhieuNhapHeader(
                    phien.getMaKho(), LyDoNhap.KIEM_KE_THUA, actorMaNv, maPhien
            );
            PhieuNhapKho pcbNhap = new PhieuNhapKho();
            pcbNhap.setMaPhieuNhap(headerNhap.maPhieu());
            pcbNhap.setMaKho(phien.getMaKho());
            pcbNhap.setMaNvNhap(actorMaNv);
            pcbNhap.setMaPhienKiemKe(maPhien);
            pcbNhap.setLyDoNhap(LyDoNhap.KIEM_KE_THUA.name());
            pcbNhap.setNgayNhap(headerNhap.ngayLap());
            pcbNhap.setGhiChu("Phiếu cân bằng kiểm kê tăng từ phiên " + maPhien);
            pcbNhap.setTrangThai(headerNhap.trangThai());

            List<MucNhapKho> mucNhaps = new ArrayList<>();
            for (MucKiemKe item : thuaItems) {
                int delta = item.getSoLuongThucTe() - item.getSoLuongSoSach();
                MucNhapKho muc = new MucNhapKho();
                muc.setMaPhieuNhap(pcbNhap.getMaPhieuNhap());
                muc.setMaVt(item.getMaVt());
                muc.setSoLuongGiao(delta);
                muc.setSoLuongThucNhan(delta);
                muc.setGhiChu(item.getLyDoChenhLech());
                mucNhaps.add(muc);
            }
            pcbNhap.setItems(mucNhaps);
            phieuNhapKhoDAM.add(pcbNhap);
            generatedDocs.add(pcbNhap.getMaPhieuNhap());

            for (MucNhapKho muc : mucNhaps) {
                tonKhoService.congTonKho(
                        phien.getMaKho(),
                        muc.getMaVt(),
                        muc.getSoLuongThucNhan(),
                        "KIEM_KE_THUA",
                        pcbNhap.getMaPhieuNhap(),
                        actorUsername,
                        true
                );
            }
        }

        if (!thieuItems.isEmpty()) {
            PhieuKhoFactory.PhieuHeader headerXuat = phieuKhoFactory.createPhieuXuatHeader(
                    phien.getMaKho(), LyDoXuat.KIEM_KE_THIEU, actorMaNv, maPhien
            );
            PhieuXuatKho pcbXuat = new PhieuXuatKho();
            pcbXuat.setMaPhieuXuat(headerXuat.maPhieu());
            pcbXuat.setMaKho(phien.getMaKho());
            pcbXuat.setMaNvXuat(actorMaNv);
            pcbXuat.setMaPhienKiemKe(maPhien);
            pcbXuat.setLyDoXuat(LyDoXuat.KIEM_KE_THIEU.name());
            pcbXuat.setNgayXuat(headerXuat.ngayLap());
            pcbXuat.setXacNhanHaiBen(false);
            pcbXuat.setGhiChu("Phiếu cân bằng kiểm kê giảm từ phiên " + maPhien);
            pcbXuat.setTrangThai(headerXuat.trangThai());

            List<MucXuatKho> mucXuats = new ArrayList<>();
            for (MucKiemKe item : thieuItems) {
                int absDelta = item.getSoLuongSoSach() - item.getSoLuongThucTe();
                MucXuatKho muc = new MucXuatKho();
                muc.setMaPhieuXuat(pcbXuat.getMaPhieuXuat());
                muc.setMaVt(item.getMaVt());
                muc.setSoLuongDuyet(absDelta);
                muc.setSoLuongThucXuat(absDelta);
                muc.setGhiChu(item.getLyDoChenhLech());
                mucXuats.add(muc);
            }
            pcbXuat.setItems(mucXuats);
            phieuXuatKhoDAM.add(pcbXuat);
            generatedDocs.add(pcbXuat.getMaPhieuXuat());

            for (MucXuatKho muc : mucXuats) {
                tonKhoService.truTonKho(
                        phien.getMaKho(),
                        muc.getMaVt(),
                        muc.getSoLuongThucXuat(),
                        false,
                        "KIEM_KE_THIEU",
                        pcbXuat.getMaPhieuXuat(),
                        actorUsername,
                        true
                );
            }
        }

        phienKiemKeDAM.updateTrangThai(maPhien, TrangThaiKiemKe.DA_PHE_DUYET.name(), LocalDateTime.now());
        tonKhoService.khoaKhoKiemKe(phien.getMaKho(), false, actorUsername);

        String docSuffix = generatedDocs.isEmpty() ? "" : " -> " + String.join(", ", generatedDocs);
        auditLogRecorder.record(
                actorUsername,
                "APPROVE_STOCK_AUDIT",
                "phien_kiem_ke:" + maPhien + docSuffix,
                SecurityUtils.getClientIp()
        );

        return phienKiemKeDAM.getById(maPhien).orElseThrow();
    }

    private String resolveActorMaNv(String actorUsername) {
        String maNv = SecurityUtils.getCurrentMaNv();
        if (maNv != null && !maNv.isBlank()) {
            return maNv;
        }
        return phienKiemKeDAM.findMaNvByUsername(actorUsername)
                .orElseThrow(() -> new BusinessException("Không xác định được mã nhân viên thực hiện kiểm kê"));
    }
}
