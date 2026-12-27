package vn.edu.hust.g8.wms.pd.capphat;

import org.springframework.http.HttpStatus;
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
import vn.edu.hust.g8.wms.pd.quantri.PhongBan;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
        String effectiveDept = maPhongBan;
        if (isDeptStaffOnly()) {
            effectiveDept = SecurityUtils.getCurrentMaPhongBan();
            if (effectiveDept == null || effectiveDept.isBlank()) {
                return List.of();
            }
        }
        return yeuCauCapPhatDAM.findByFilters(trangThai, effectiveDept);
    }

    @Transactional(readOnly = true)
    public List<YeuCauCapPhat> listPendingApprovals() {
        return listPendingApprovals(null);
    }

    @Transactional(readOnly = true)
    public List<YeuCauCapPhat> listPendingApprovals(String maKho) {
        String warehouse = (maKho != null && !maKho.isBlank()) ? maKho.trim() : DEFAULT_WAREHOUSE;
        if (maKho != null && !maKho.isBlank()) {
            khoDAM.getById(warehouse)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kho: " + warehouse));
        }
        List<YeuCauCapPhat> list = yeuCauCapPhatDAM.findByFilters(TrangThaiYeuCau.CHO_DUYET.name(), null);
        for (YeuCauCapPhat yc : list) {
            enrichDetails(yc, warehouse);
        }
        return list;
    }

    @Transactional(readOnly = true)
    public YeuCauCapPhat getRequestDetail(String maYeuCau, String maKho) {
        YeuCauCapPhat yc = yeuCauCapPhatDAM.getById(maYeuCau)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu cấp phát: " + maYeuCau));
        enforceDeptOwnership(yc);
        String warehouse = (maKho != null && !maKho.isBlank())
                ? maKho.trim()
                : (yc.getMaKhoDuyet() != null && !yc.getMaKhoDuyet().isBlank() ? yc.getMaKhoDuyet() : DEFAULT_WAREHOUSE);
        enrichDetails(yc, warehouse);
        yc.setLichSuPheDuyet(lichSuPheDuyetDAM.findByMaYeuCau(maYeuCau));
        return yc;
    }

    @Transactional
    public YeuCauCapPhat createRequest(CapPhatDtos.CreateRequestBody req) {
        validateRequestBody(req);

        String maPb = resolveDepartmentForWrite(req.getMaPhongBan());
        PhongBan pb = phongBanDAM.getById(maPb)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng ban: " + maPb));
        if (!"HOAT_DONG".equals(pb.getTrangThai())) {
            throw new BusinessException("Phòng ban " + maPb + " đang ngừng hoạt động, không thể lập yêu cầu cấp phát");
        }

        String maNv = SecurityUtils.getCurrentMaNv();
        if (maNv == null || maNv.isBlank()) {
            throw new BusinessException("Không xác định được nhân viên lập phiếu");
        }

        int currentRequestQty = req.getItems().stream()
                .mapToInt(CapPhatDtos.RequestItemLine::getSoLuongYeuCau)
                .sum();
        String quotaWarning = evaluateQuotaWarning(pb, currentRequestQty, req.getGiaiTrinhVuotHanMuc(), null);

        String maYeuCau = idGenerator.nextCode("YC", "yeu_cau_cap_phat", "ma_yeu_cau");
        TrangThaiYeuCau status = Boolean.TRUE.equals(req.getGuiNgay())
                ? TrangThaiYeuCau.CHO_DUYET
                : TrangThaiYeuCau.MOI_TAO;

        String mucDich = appendQuotaJustification(req.getMucDichSuDung().trim(), quotaWarning, req.getGiaiTrinhVuotHanMuc());

        YeuCauCapPhat yc = new YeuCauCapPhat();
        yc.setMaYeuCau(maYeuCau);
        yc.setMaPhongBan(maPb);
        yc.setMaNvYeuCau(maNv);
        yc.setNgayMongMuonNhan(req.getNgayMongMuonNhan());
        yc.setMucDichSuDung(mucDich);
        yc.setTrangThai(status);
        yeuCauCapPhatDAM.add(yc);

        saveLines(maYeuCau, req.getItems());

        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "CREATE_ALLOCATION_REQUEST",
                "yeu_cau_cap_phat:" + maYeuCau + " (" + status.name() + ")",
                SecurityUtils.getClientIp()
        );

        if (status == TrangThaiYeuCau.CHO_DUYET) {
            notifyWarehouseManagers(maYeuCau, maPb, mucDich);
        }

        YeuCauCapPhat detail = getRequestDetail(maYeuCau, DEFAULT_WAREHOUSE);
        detail.setCanhBaoHanMuc(quotaWarning);
        return detail;
    }

    @Transactional
    public YeuCauCapPhat updateRequest(String maYeuCau, CapPhatDtos.CreateRequestBody req) {
        YeuCauCapPhat existing = yeuCauCapPhatDAM.findForUpdate(maYeuCau)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu cấp phát: " + maYeuCau));
        enforceDeptOwnership(existing);
        if (existing.getTrangThai() != TrangThaiYeuCau.MOI_TAO) {
            throw new BusinessException("Chỉ có thể chỉnh sửa phiếu yêu cầu ở trạng thái nháp MOI_TAO");
        }
        validateRequestBody(req);

        PhongBan pb = phongBanDAM.getById(existing.getMaPhongBan())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng ban: " + existing.getMaPhongBan()));
        if (!"HOAT_DONG".equals(pb.getTrangThai())) {
            throw new BusinessException("Phòng ban " + existing.getMaPhongBan() + " đang ngừng hoạt động, không thể cập nhật yêu cầu");
        }

        int currentRequestQty = req.getItems().stream()
                .mapToInt(CapPhatDtos.RequestItemLine::getSoLuongYeuCau)
                .sum();
        String quotaWarning = evaluateQuotaWarning(pb, currentRequestQty, req.getGiaiTrinhVuotHanMuc(), maYeuCau);

        existing.setNgayMongMuonNhan(req.getNgayMongMuonNhan());
        existing.setMucDichSuDung(appendQuotaJustification(req.getMucDichSuDung().trim(), quotaWarning, req.getGiaiTrinhVuotHanMuc()));
        if (Boolean.TRUE.equals(req.getGuiNgay())) {
            existing.setTrangThai(TrangThaiYeuCau.CHO_DUYET);
        }
        yeuCauCapPhatDAM.update(existing);

        chiTietYeuCauDAM.deleteByMaYeuCau(maYeuCau);
        saveLines(maYeuCau, req.getItems());

        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "UPDATE_ALLOCATION_REQUEST",
                "yeu_cau_cap_phat:" + maYeuCau,
                SecurityUtils.getClientIp()
        );

        if (existing.getTrangThai() == TrangThaiYeuCau.CHO_DUYET) {
            notifyWarehouseManagers(maYeuCau, existing.getMaPhongBan(), existing.getMucDichSuDung());
        }

        YeuCauCapPhat detail = getRequestDetail(maYeuCau, DEFAULT_WAREHOUSE);
        detail.setCanhBaoHanMuc(quotaWarning);
        return detail;
    }

    @Transactional
    public YeuCauCapPhat submitRequest(String maYeuCau) {
        YeuCauCapPhat yc = yeuCauCapPhatDAM.findForUpdate(maYeuCau)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu cấp phát: " + maYeuCau));
        enforceDeptOwnership(yc);
        if (yc.getTrangThai() != TrangThaiYeuCau.MOI_TAO) {
            throw new BusinessException("Chỉ có thể gửi duyệt phiếu ở trạng thái MOI_TAO");
        }

        PhongBan pb = phongBanDAM.getById(yc.getMaPhongBan())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng ban: " + yc.getMaPhongBan()));
        if (!"HOAT_DONG".equals(pb.getTrangThai())) {
            throw new BusinessException("Phòng ban " + yc.getMaPhongBan() + " đang ngừng hoạt động, không thể gửi duyệt");
        }
        if (yc.getNgayMongMuonNhan() == null || yc.getNgayMongMuonNhan().isBefore(LocalDate.now())) {
            throw new BusinessException("Ngày mong muốn nhận phải từ hôm nay trở đi (BR36)");
        }
        List<ChiTietYeuCau> lines = chiTietYeuCauDAM.findByMaYeuCau(maYeuCau);
        if (lines.isEmpty()) {
            throw new BusinessException("Yêu cầu cấp phát phải có ít nhất 1 dòng vật tư (INV-01)");
        }
        int totalQty = 0;
        for (ChiTietYeuCau line : lines) {
            if (line.getSoLuongYeuCau() <= 0) {
                throw new BusinessException("Số lượng yêu cầu phải lớn hơn 0 (BR34)");
            }
            VatTu vt = vatTuDAM.getById(line.getMaVt())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + line.getMaVt()));
            if (vt.getTrangThai() != TrangThaiVT.DANG_SU_DUNG) {
                throw new BusinessException("Vật tư " + vt.getMaVt() + " không ở trạng thái DANG_SU_DUNG");
            }
            totalQty += line.getSoLuongYeuCau();
        }
        String quotaWarning = evaluateQuotaWarning(pb, totalQty, null, maYeuCau);

        yeuCauCapPhatDAM.updateStatus(maYeuCau, TrangThaiYeuCau.CHO_DUYET, null);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "SUBMIT_ALLOCATION", "yeu_cau_cap_phat:" + maYeuCau, SecurityUtils.getClientIp());
        notifyWarehouseManagers(maYeuCau, yc.getMaPhongBan(), yc.getMucDichSuDung());
        YeuCauCapPhat detail = getRequestDetail(maYeuCau, DEFAULT_WAREHOUSE);
        detail.setCanhBaoHanMuc(quotaWarning);
        return detail;
    }

    @Transactional
    public YeuCauCapPhat cancelRequest(String maYeuCau) {
        YeuCauCapPhat yc = yeuCauCapPhatDAM.findForUpdate(maYeuCau)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu cấp phát: " + maYeuCau));
        enforceDeptOwnership(yc);
        if (yc.getTrangThai() != TrangThaiYeuCau.MOI_TAO && yc.getTrangThai() != TrangThaiYeuCau.CHO_DUYET) {
            throw new BusinessException("Chỉ có thể hủy yêu cầu ở trạng thái MOI_TAO hoặc CHO_DUYET");
        }
        yeuCauCapPhatDAM.updateStatus(maYeuCau, TrangThaiYeuCau.DA_HUY, yc.getLyDoTuChoi());
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CANCEL_ALLOCATION", "yeu_cau_cap_phat:" + maYeuCau, SecurityUtils.getClientIp());
        return getRequestDetail(maYeuCau, DEFAULT_WAREHOUSE);
    }

    @Transactional
    public YeuCauCapPhat decideRequest(String maYeuCau, CapPhatDtos.DecisionBody body) {
        YeuCauCapPhat yc = yeuCauCapPhatDAM.findForUpdate(maYeuCau)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu cấp phát: " + maYeuCau));
        if (yc.getTrangThai() != TrangThaiYeuCau.CHO_DUYET) {
            throw new BusinessException("Chỉ có thể thẩm định yêu cầu ở trạng thái CHO_DUYET");
        }

        LoaiQuyetDinh decision;
        try {
            decision = LoaiQuyetDinh.valueOf(body.getQuyetDinh().trim());
        } catch (Exception ex) {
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
        Set<String> validMaVt = new HashSet<>();
        for (ChiTietYeuCau line : lines) {
            validMaVt.add(line.getMaVt());
        }

        Map<String, Integer> requestedApprovalMap = new HashMap<>();
        if (body.getItems() != null) {
            for (CapPhatDtos.DecisionItemLine item : body.getItems()) {
                if (item.getMaVt() == null || item.getMaVt().isBlank()) {
                    throw new BusinessException("Mã vật tư trong quyết định phê duyệt không được để trống");
                }
                String maVt = item.getMaVt().trim();
                if (!validMaVt.contains(maVt)) {
                    throw new BusinessException("Vật tư " + maVt + " không thuộc yêu cầu cấp phát " + maYeuCau);
                }
                if (requestedApprovalMap.containsKey(maVt)) {
                    throw new BusinessException("Vật tư " + maVt + " bị trùng lặp trong quyết định phê duyệt");
                }
                int qty = item.getSoLuongDuyet() != null ? item.getSoLuongDuyet() : 0;
                if (qty < 0) {
                    throw new BusinessException("Số lượng duyệt của " + maVt + " không được âm (INV-02)");
                }
                requestedApprovalMap.put(maVt, qty);
            }
        }

        int totalApproved = 0;
        boolean allEqualRequested = true;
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
            if (approvedQty != line.getSoLuongYeuCau()) {
                allEqualRequested = false;
            }
            totalApproved += approvedQty;
        }

        if (totalApproved == 0) {
            throw new BusinessException("Phê duyệt yêu cầu phải có ít nhất 1 vật tư có số lượng duyệt > 0");
        }
        if (decision == LoaiQuyetDinh.DUYET_TOAN_PHAN && !allEqualRequested) {
            throw new BusinessException("Quyết định DUYET_TOAN_PHAN yêu cầu số lượng duyệt bằng đúng số lượng yêu cầu trên mọi dòng");
        }
        if (decision == LoaiQuyetDinh.DUYET_MOT_PHAN && allEqualRequested) {
            throw new BusinessException("Quyết định DUYET_MOT_PHAN yêu cầu ít nhất 1 dòng có số lượng duyệt nhỏ hơn số lượng yêu cầu");
        }

        // Khóa dòng tồn kho theo thứ tự mã vật tư tăng dần để tránh deadlock khi duyệt đồng thời
        lines.sort(Comparator.comparing(ChiTietYeuCau::getMaVt));
        for (ChiTietYeuCau line : lines) {
            int approvedQty = (decision == LoaiQuyetDinh.DUYET_TOAN_PHAN && requestedApprovalMap.isEmpty())
                    ? line.getSoLuongYeuCau()
                    : requestedApprovalMap.getOrDefault(line.getMaVt(), 0);
            if (approvedQty > 0) {
                tonKhoService.giuCho(maKho, line.getMaVt(), approvedQty, maYeuCau, actor);
            }
            chiTietYeuCauDAM.updateApprovedQty(line.getId(), approvedQty);
        }

        // Lưu rõ kho giữ chỗ để UC06 bắt buộc xuất đúng kho và giải phóng giữ chỗ chính xác
        yeuCauCapPhatDAM.updateApproval(maYeuCau, TrangThaiYeuCau.DA_DUYET, maKho);
        recordDecisionHistory(maYeuCau, maNvDuyet, decision, body.getGhiChu());
        notifyRequester(yc, decision.name(), body.getGhiChu());
        auditLogRecorder.record(
                actor,
                "APPROVE_ALLOCATION",
                "yeu_cau_cap_phat:" + maYeuCau + " (" + decision.name() + ", kho=" + maKho + ")",
                SecurityUtils.getClientIp()
        );
        return getRequestDetail(maYeuCau, maKho);
    }

    private void validateRequestBody(CapPhatDtos.CreateRequestBody req) {
        if (req == null || req.getItems() == null || req.getItems().isEmpty()) {
            throw new BusinessException("Yêu cầu cấp phát phải có ít nhất 1 dòng vật tư (INV-01)");
        }
        if (req.getMucDichSuDung() == null || req.getMucDichSuDung().isBlank()) {
            throw new BusinessException("Mục đích sử dụng không được để trống (BR33)");
        }
        if (req.getNgayMongMuonNhan() == null || req.getNgayMongMuonNhan().isBefore(LocalDate.now())) {
            throw new BusinessException("Ngày mong muốn nhận phải từ hôm nay trở đi (BR36)");
        }
        Set<String> seenItems = new HashSet<>();
        for (CapPhatDtos.RequestItemLine line : req.getItems()) {
            if (line.getMaVt() == null || line.getMaVt().isBlank()) {
                throw new BusinessException("Mã vật tư không được để trống");
            }
            if (line.getSoLuongYeuCau() == null || line.getSoLuongYeuCau() <= 0) {
                throw new BusinessException("Số lượng yêu cầu phải lớn hơn 0 (BR34)");
            }
            String maVt = line.getMaVt().trim();
            if (!seenItems.add(maVt)) {
                throw new BusinessException("Vật tư " + maVt + " bị trùng lặp trên nhiều dòng trong cùng yêu cầu");
            }
            VatTu vt = vatTuDAM.getById(maVt)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + maVt));
            if (vt.getTrangThai() != TrangThaiVT.DANG_SU_DUNG) {
                throw new BusinessException("Vật tư " + vt.getMaVt() + " không ở trạng thái DANG_SU_DUNG");
            }
        }
    }

    private void saveLines(String maYeuCau, List<CapPhatDtos.RequestItemLine> items) {
        for (CapPhatDtos.RequestItemLine line : items) {
            ChiTietYeuCau ct = new ChiTietYeuCau();
            ct.setMaYeuCau(maYeuCau);
            ct.setMaVt(line.getMaVt().trim());
            ct.setSoLuongYeuCau(line.getSoLuongYeuCau());
            ct.setSoLuongDuyet(0);
            ct.setGhiChu(line.getGhiChu());
            chiTietYeuCauDAM.add(ct);
        }
    }

    private String evaluateQuotaWarning(PhongBan pb, int currentRequestQty, String giaiTrinh, String excludeMaYeuCau) {
        BigDecimal hanMuc = pb.getHanMucKy() != null ? pb.getHanMucKy() : BigDecimal.ZERO;
        boolean hasJustification = giaiTrinh != null && !giaiTrinh.isBlank();
        if (hanMuc.compareTo(BigDecimal.ZERO) <= 0) {
            if (!hasJustification) {
                return "Phòng ban " + pb.getMaPhongBan() + " chưa có hạn mức kỳ khả dụng (BR35) — cần Quản lý kho rà soát trước khi duyệt.";
            }
            return "Đã ghi nhận giải trình vượt hạn mức cho phòng ban " + pb.getMaPhongBan() + " (BR35).";
        }
        int existingMonthlyQty = yeuCauCapPhatDAM.sumRequestedQtyThisMonthByDept(pb.getMaPhongBan(), excludeMaYeuCau);
        long projectedTotal = (long) existingMonthlyQty + (long) currentRequestQty;
        if (BigDecimal.valueOf(projectedTotal).compareTo(hanMuc) > 0) {
            if (!hasJustification) {
                return String.format(
                        "Tổng số lượng yêu cầu trong kỳ (%d = lũy kế %d + phiếu này %d) vượt hạn mức kỳ %s của phòng ban %s (BR35).",
                        projectedTotal, existingMonthlyQty, currentRequestQty, hanMuc.stripTrailingZeros().toPlainString(), pb.getMaPhongBan()
                );
            }
            return "Đã ghi nhận giải trình vượt hạn mức kỳ cho phòng ban " + pb.getMaPhongBan() + " (BR35).";
        }
        return null;
    }

    private String appendQuotaJustification(String mucDich, String quotaWarning, String giaiTrinh) {
        if (quotaWarning == null || giaiTrinh == null || giaiTrinh.isBlank()) {
            return mucDich;
        }
        String trimmedReason = giaiTrinh.trim();
        String suffix = "[Giải trình hạn mức: " + trimmedReason + "]";
        if (mucDich.contains(suffix)) {
            return mucDich;
        }
        return mucDich + " " + suffix;
    }

    private String resolveDepartmentForWrite(String requestedDept) {
        String currentDept = SecurityUtils.getCurrentMaPhongBan();
        if (isDeptStaffOnly()) {
            if (currentDept == null || currentDept.isBlank()) {
                throw new BusinessException("Không xác định được phòng ban của người dùng");
            }
            if (requestedDept != null && !requestedDept.isBlank() && !currentDept.equals(requestedDept.trim())) {
                throw new BusinessException("Đại diện phòng ban chỉ được lập yêu cầu cho phòng ban của mình", HttpStatus.FORBIDDEN);
            }
            return currentDept;
        }
        String maPb = (requestedDept != null && !requestedDept.isBlank()) ? requestedDept.trim() : currentDept;
        if (maPb == null || maPb.isBlank()) {
            throw new BusinessException("Mã phòng ban không được để trống");
        }
        return maPb;
    }

    private void enforceDeptOwnership(YeuCauCapPhat yc) {
        if (isDeptStaffOnly()) {
            String currentDept = SecurityUtils.getCurrentMaPhongBan();
            if (currentDept == null || !currentDept.equals(yc.getMaPhongBan())) {
                throw new BusinessException("Bạn không có quyền truy cập yêu cầu cấp phát của phòng ban khác", HttpStatus.FORBIDDEN);
            }
        }
    }

    private boolean isDeptStaffOnly() {
        return SecurityUtils.hasRole("ROLE_DEPT_STAFF")
                && !SecurityUtils.hasRole("ROLE_WAREHOUSE_MGR")
                && !SecurityUtils.hasRole("ROLE_WAREHOUSE_STAFF");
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

    private void notifyWarehouseManagers(String maYeuCau, String maPhongBan, String mucDich) {
        for (String email : nhanVienDAM.findEmailsByRole("ROLE_WAREHOUSE_MGR")) {
            emailNotificationService.sendNewAllocationRequestEmail(email, maYeuCau, maPhongBan, mucDich);
        }
    }
}
