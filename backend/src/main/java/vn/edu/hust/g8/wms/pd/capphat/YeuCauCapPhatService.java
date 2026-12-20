package vn.edu.hust.g8.wms.pd.capphat;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.g8.wms.dm.dam.ChiTietYeuCauDAM;
import vn.edu.hust.g8.wms.dm.dam.KhoDAM;
import vn.edu.hust.g8.wms.dm.dam.LichSuPheDuyetDAM;
import vn.edu.hust.g8.wms.dm.dam.NhanVienDAM;
import vn.edu.hust.g8.wms.dm.dam.PhongBanDAM;
import vn.edu.hust.g8.wms.dm.dam.VatTuDAM;
import vn.edu.hust.g8.wms.dm.dam.YeuCauCapPhatDAM;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.foundation.IdGenerator;
import vn.edu.hust.g8.wms.foundation.ResourceNotFoundException;
import vn.edu.hust.g8.wms.pa.mail.EmailNotificationService;
import vn.edu.hust.g8.wms.pa.security.SecurityUtils;
import vn.edu.hust.g8.wms.pd.common.LoaiQuyetDinh;
import vn.edu.hust.g8.wms.pd.common.TrangThaiVT;
import vn.edu.hust.g8.wms.pd.common.TrangThaiYeuCau;
import vn.edu.hust.g8.wms.pd.danhmuc.TonKhoService;
import vn.edu.hust.g8.wms.pd.danhmuc.VatTu;
import vn.edu.hust.g8.wms.pd.quantri.AuditLogRecorder;
import vn.edu.hust.g8.wms.pd.quantri.NhanVien;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class YeuCauCapPhatService {

    private static final String DEFAULT_WAREHOUSE = "KHO-TT-01";

    private final YeuCauCapPhatDAM yeuCauCapPhatDAM;
    private final ChiTietYeuCauDAM chiTietYeuCauDAM;
    private final LichSuPheDuyetDAM lichSuPheDuyetDAM;
    private final PhongBanDAM phongBanDAM;
    private final NhanVienDAM nhanVienDAM;
    private final VatTuDAM vatTuDAM;
    private final KhoDAM khoDAM;
    private final TonKhoService tonKhoService;
    private final IdGenerator idGenerator;
    private final EmailNotificationService emailNotificationService;
    private final AuditLogRecorder auditLogRecorder;

    public YeuCauCapPhatService(
            YeuCauCapPhatDAM yeuCauCapPhatDAM,
            ChiTietYeuCauDAM chiTietYeuCauDAM,
            LichSuPheDuyetDAM lichSuPheDuyetDAM,
            PhongBanDAM phongBanDAM,
            NhanVienDAM nhanVienDAM,
            VatTuDAM vatTuDAM,
            KhoDAM khoDAM,
            TonKhoService tonKhoService,
            IdGenerator idGenerator,
            EmailNotificationService emailNotificationService,
            AuditLogRecorder auditLogRecorder
    ) {
        this.yeuCauCapPhatDAM = yeuCauCapPhatDAM;
        this.chiTietYeuCauDAM = chiTietYeuCauDAM;
        this.lichSuPheDuyetDAM = lichSuPheDuyetDAM;
        this.phongBanDAM = phongBanDAM;
        this.nhanVienDAM = nhanVienDAM;
        this.vatTuDAM = vatTuDAM;
        this.khoDAM = khoDAM;
        this.tonKhoService = tonKhoService;
        this.idGenerator = idGenerator;
        this.emailNotificationService = emailNotificationService;
        this.auditLogRecorder = auditLogRecorder;
    }

    @Transactional(readOnly = true)
    public List<YeuCauCapPhat> listRequests(String trangThai, String maPhongBan) {
        return yeuCauCapPhatDAM.findByFilters(trangThai, maPhongBan);
    }

    @Transactional(readOnly = true)
    public List<YeuCauCapPhat> listPendingApprovals() {
        List<YeuCauCapPhat> list = yeuCauCapPhatDAM.findByFilters(TrangThaiYeuCau.CHO_DUYET.name(), null);
        for (YeuCauCapPhat yc : list) {
            enrichDetails(yc, DEFAULT_WAREHOUSE);
        }
        return list;
    }

    @Transactional(readOnly = true)
    public YeuCauCapPhat getRequestDetail(String maYeuCau, String maKho) {
        YeuCauCapPhat yc = yeuCauCapPhatDAM.getById(maYeuCau)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu cấp phát: " + maYeuCau));
        String warehouse = (maKho != null && !maKho.isBlank()) ? maKho.trim() : DEFAULT_WAREHOUSE;
        enrichDetails(yc, warehouse);
        yc.setLichSuPheDuyet(lichSuPheDuyetDAM.findByMaYeuCau(maYeuCau));
        return yc;
    }

    @Transactional
    public YeuCauCapPhat createRequest(CapPhatDtos.CreateRequestBody req) {
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new BusinessException("Yêu cầu cấp phát phải có ít nhất 1 dòng vật tư (INV-01)");
        }
        if (req.getNgayMongMuonNhan().isBefore(LocalDate.now())) {
            throw new BusinessException("Ngày mong muốn nhận phải từ hôm nay trở đi (BR36)");
        }

        String maPb = (req.getMaPhongBan() != null && !req.getMaPhongBan().isBlank())
                ? req.getMaPhongBan().trim()
                : SecurityUtils.getCurrentMaPhongBan();
        if (maPb == null || maPb.isBlank()) {
            throw new BusinessException("Mã phòng ban không được để trống");
        }
        phongBanDAM.getById(maPb)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng ban: " + maPb));

        String maNv = SecurityUtils.getCurrentMaNv();
        if (maNv == null || maNv.isBlank()) {
            throw new BusinessException("Không xác định được nhân viên lập phiếu");
        }

        for (CapPhatDtos.RequestItemLine line : req.getItems()) {
            if (line.getSoLuongYeuCau() == null || line.getSoLuongYeuCau() <= 0) {
                throw new BusinessException("Số lượng yêu cầu phải lớn hơn 0 (BR34)");
            }
            VatTu vt = vatTuDAM.getById(line.getMaVt().trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + line.getMaVt()));
            if (vt.getTrangThai() != TrangThaiVT.DANG_SU_DUNG) {
                throw new BusinessException("Vật tư " + vt.getMaVt() + " không ở trạng thái DANG_SU_DUNG");
            }
        }

        String maYeuCau = idGenerator.nextCode("YC", "yeu_cau_cap_phat", "ma_yeu_cau");
        TrangThaiYeuCau status = Boolean.TRUE.equals(req.getGuiNgay())
                ? TrangThaiYeuCau.CHO_DUYET
                : TrangThaiYeuCau.MOI_TAO;

        YeuCauCapPhat yc = new YeuCauCapPhat();
        yc.setMaYeuCau(maYeuCau);
        yc.setMaPhongBan(maPb);
        yc.setMaNvYeuCau(maNv);
        yc.setNgayMongMuonNhan(req.getNgayMongMuonNhan());
        yc.setMucDichSuDung(req.getMucDichSuDung().trim());
        yc.setTrangThai(status);
        yeuCauCapPhatDAM.add(yc);

        for (CapPhatDtos.RequestItemLine line : req.getItems()) {
            ChiTietYeuCau ct = new ChiTietYeuCau();
            ct.setMaYeuCau(maYeuCau);
            ct.setMaVt(line.getMaVt().trim());
            ct.setSoLuongYeuCau(line.getSoLuongYeuCau());
            ct.setSoLuongDuyet(0);
            ct.setGhiChu(line.getGhiChu());
            chiTietYeuCauDAM.add(ct);
        }

        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "CREATE_ALLOCATION_REQUEST",
                "yeu_cau_cap_phat:" + maYeuCau + " (" + status.name() + ")",
                SecurityUtils.getClientIp()
        );
        return getRequestDetail(maYeuCau, DEFAULT_WAREHOUSE);
    }

    @Transactional
    public YeuCauCapPhat submitRequest(String maYeuCau) {
        YeuCauCapPhat yc = yeuCauCapPhatDAM.getById(maYeuCau)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu cấp phát: " + maYeuCau));
        if (yc.getTrangThai() != TrangThaiYeuCau.MOI_TAO) {
            throw new BusinessException("Chỉ có thể gửi duyệt phiếu ở trạng thái MOI_TAO");
        }
        yeuCauCapPhatDAM.updateStatus(maYeuCau, TrangThaiYeuCau.CHO_DUYET, null);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "SUBMIT_ALLOCATION", "yeu_cau_cap_phat:" + maYeuCau, SecurityUtils.getClientIp());
        return getRequestDetail(maYeuCau, DEFAULT_WAREHOUSE);
    }

    @Transactional
    public YeuCauCapPhat cancelRequest(String maYeuCau) {
        YeuCauCapPhat yc = yeuCauCapPhatDAM.getById(maYeuCau)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu cấp phát: " + maYeuCau));
        if (yc.getTrangThai() != TrangThaiYeuCau.MOI_TAO && yc.getTrangThai() != TrangThaiYeuCau.CHO_DUYET) {
            throw new BusinessException("Chỉ có thể hủy yêu cầu ở trạng thái MOI_TAO hoặc CHO_DUYET");
        }
        yeuCauCapPhatDAM.updateStatus(maYeuCau, TrangThaiYeuCau.DA_HUY, yc.getLyDoTuChoi());
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CANCEL_ALLOCATION", "yeu_cau_cap_phat:" + maYeuCau, SecurityUtils.getClientIp());
        return getRequestDetail(maYeuCau, DEFAULT_WAREHOUSE);
    }

    @Transactional
    public YeuCauCapPhat decideRequest(String maYeuCau, CapPhatDtos.DecisionBody body) {
        YeuCauCapPhat yc = yeuCauCapPhatDAM.getById(maYeuCau)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu cấp phát: " + maYeuCau));
        if (yc.getTrangThai() != TrangThaiYeuCau.CHO_DUYET) {
            throw new BusinessException("Chỉ có thể thẩm định yêu cầu ở trạng thái CHO_DUYET");
        }

        LoaiQuyetDinh decision;
        try {
            decision = LoaiQuyetDinh.valueOf(body.getQuyetDinh().trim());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Quyết định phê duyệt không hợp lệ: " + body.getQuyetDinh());
        }

        String actor = SecurityUtils.getCurrentUsername();
        String maNvDuyet = SecurityUtils.getCurrentMaNv();
        String maKho = (body.getMaKho() != null && !body.getMaKho().isBlank())
                ? body.getMaKho().trim()
                : DEFAULT_WAREHOUSE;
        khoDAM.getById(maKho)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kho: " + maKho));

        if (decision == LoaiQuyetDinh.TU_CHOI) {
            if (body.getLyDoTuChoi() == null || body.getLyDoTuChoi().isBlank()) {
                throw new BusinessException("Từ chối yêu cầu bắt buộc phải nhập lý do từ chối (BR37)");
            }
            String reason = body.getLyDoTuChoi().trim();
            yeuCauCapPhatDAM.updateStatus(maYeuCau, TrangThaiYeuCau.TU_CHOI, reason);
            recordDecisionHistory(maYeuCau, maNvDuyet, decision, body.getGhiChu() != null ? body.getGhiChu() : reason);
            notifyRequester(yc, decision.name(), reason);
            auditLogRecorder.record(actor, "REJECT_ALLOCATION", "yeu_cau_cap_phat:" + maYeuCau, SecurityUtils.getClientIp());
            return getRequestDetail(maYeuCau, maKho);
        }

        List<ChiTietYeuCau> lines = chiTietYeuCauDAM.findByMaYeuCau(maYeuCau);
        Map<String, Integer> requestedApprovalMap = new HashMap<>();
        if (body.getItems() != null) {
            for (CapPhatDtos.DecisionItemLine item : body.getItems()) {
                if (item.getMaVt() != null) {
                    requestedApprovalMap.put(item.getMaVt().trim(), item.getSoLuongDuyet() != null ? item.getSoLuongDuyet() : 0);
                }
            }
        }

        int totalApproved = 0;
        for (ChiTietYeuCau line : lines) {
            int approvedQty;
            if (decision == LoaiQuyetDinh.DUYET_TOAN_PHAN && requestedApprovalMap.isEmpty()) {
                approvedQty = line.getSoLuongYeuCau();
            } else {
                approvedQty = requestedApprovalMap.getOrDefault(line.getMaVt(), 0);
            }

            if (approvedQty < 0 || approvedQty > line.getSoLuongYeuCau()) {
                throw new BusinessException("Số lượng duyệt của " + line.getMaVt() + " phải nằm trong khoảng [0, " + line.getSoLuongYeuCau() + "] (INV-02)");
            }
            totalApproved += approvedQty;
        }

        if (totalApproved == 0) {
            throw new BusinessException("Phê duyệt yêu cầu phải có ít nhất 1 vật tư có số lượng duyệt > 0");
        }

        for (ChiTietYeuCau line : lines) {
            int approvedQty = (decision == LoaiQuyetDinh.DUYET_TOAN_PHAN && requestedApprovalMap.isEmpty())
                    ? line.getSoLuongYeuCau()
                    : requestedApprovalMap.getOrDefault(line.getMaVt(), 0);
            if (approvedQty > 0) {
                tonKhoService.giuCho(maKho, line.getMaVt(), approvedQty, maYeuCau, actor);
            }
            chiTietYeuCauDAM.updateApprovedQty(line.getId(), approvedQty);
        }

        yeuCauCapPhatDAM.updateStatus(maYeuCau, TrangThaiYeuCau.DA_DUYET, null);
        recordDecisionHistory(maYeuCau, maNvDuyet, decision, body.getGhiChu());
        notifyRequester(yc, decision.name(), body.getGhiChu());
        auditLogRecorder.record(
                actor,
                "APPROVE_ALLOCATION",
                "yeu_cau_cap_phat:" + maYeuCau + " (" + decision.name() + ")",
                SecurityUtils.getClientIp()
        );
        return getRequestDetail(maYeuCau, maKho);
    }

    private void enrichDetails(YeuCauCapPhat yc, String maKho) {
        List<ChiTietYeuCau> lines = chiTietYeuCauDAM.findByMaYeuCau(yc.getMaYeuCau());
        for (ChiTietYeuCau line : lines) {
            line.setTonKhaDung(tonKhoService.layTonKhaDung(maKho, line.getMaVt()));
        }
        yc.setChiTiet(lines);
    }

    private void recordDecisionHistory(String maYeuCau, String maNvDuyet, LoaiQuyetDinh decision, String ghiChu) {
        LichSuPheDuyet ls = new LichSuPheDuyet();
        ls.setMaYeuCau(maYeuCau);
        ls.setMaNvDuyet(maNvDuyet);
        ls.setQuyetDinh(decision);
        ls.setGhiChu(ghiChu);
        lichSuPheDuyetDAM.add(ls);
    }

    private void notifyRequester(YeuCauCapPhat yc, String decision, String note) {
        nhanVienDAM.getById(yc.getMaNvYeuCau())
                .map(NhanVien::getEmail)
                .ifPresent(email -> emailNotificationService.sendAllocationDecisionEmail(email, yc.getMaYeuCau(), decision, note));
    }
}
