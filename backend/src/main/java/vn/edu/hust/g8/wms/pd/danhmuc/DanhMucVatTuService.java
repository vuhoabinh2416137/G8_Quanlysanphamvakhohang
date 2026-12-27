package vn.edu.hust.g8.wms.pd.danhmuc;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.g8.wms.dm.dam.DanhMucDAM;
import vn.edu.hust.g8.wms.dm.dam.KhoDAM;
import vn.edu.hust.g8.wms.dm.dam.NhanVienDAM;
import vn.edu.hust.g8.wms.dm.dam.PhongBanDAM;
import vn.edu.hust.g8.wms.dm.dam.TonKhoDAM;
import vn.edu.hust.g8.wms.dm.dam.VatTuDAM;
import vn.edu.hust.g8.wms.dm.dam.ViTriKhoDAM;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.foundation.ConflictException;
import vn.edu.hust.g8.wms.foundation.ResourceNotFoundException;
import vn.edu.hust.g8.wms.pa.security.SecurityUtils;
import vn.edu.hust.g8.wms.pd.common.TrangThaiVT;
import vn.edu.hust.g8.wms.pd.quantri.AuditLogRecorder;
import vn.edu.hust.g8.wms.pd.quantri.PhongBan;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DanhMucVatTuService {

    private final DanhMucDAM danhMucDAM;
    private final VatTuDAM vatTuDAM;
    private final KhoDAM khoDAM;
    private final ViTriKhoDAM viTriKhoDAM;
    private final TonKhoDAM tonKhoDAM;
    private final PhongBanDAM phongBanDAM;
    private final NhanVienDAM nhanVienDAM;
    private final AuditLogRecorder auditLogRecorder;

    public DanhMucVatTuService(
            DanhMucDAM danhMucDAM,
            VatTuDAM vatTuDAM,
            KhoDAM khoDAM,
            ViTriKhoDAM viTriKhoDAM,
            TonKhoDAM tonKhoDAM,
            PhongBanDAM phongBanDAM,
            NhanVienDAM nhanVienDAM,
            AuditLogRecorder auditLogRecorder
    ) {
        this.danhMucDAM = danhMucDAM;
        this.vatTuDAM = vatTuDAM;
        this.khoDAM = khoDAM;
        this.viTriKhoDAM = viTriKhoDAM;
        this.tonKhoDAM = tonKhoDAM;
        this.phongBanDAM = phongBanDAM;
        this.nhanVienDAM = nhanVienDAM;
        this.auditLogRecorder = auditLogRecorder;
    }

    @Transactional(readOnly = true)
    public List<PhongBan> listLookupDepartments() {
        return phongBanDAM.getAll();
    }

    @Transactional(readOnly = true)
    public List<DanhMuc> listCategories() {
        return danhMucDAM.getAll();
    }

    @Transactional
    public DanhMuc createCategory(DanhMucDtos.CategoryRequest req) {
        String maDm = normalizeBlank(req.getMaDanhMuc());
        if (maDm == null) {
            throw new BusinessException("Mã danh mục không được để trống");
        }
        if (danhMucDAM.getById(maDm).isPresent()) {
            throw new ConflictException("Mã danh mục đã tồn tại: " + maDm);
        }
        String parentId = normalizeBlank(req.getMaDanhMucCha());
        if (parentId != null) {
            if (parentId.equals(maDm)) {
                throw new BusinessException("Danh mục không thể tự làm danh mục cha của chính nó (BR11/INV-03)");
            }
            danhMucDAM.getById(parentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục cha: " + parentId));
            validateParentHasNoItems(parentId);
        }

        if (danhMucDAM.existsByNameAndParent(req.getTenDanhMuc(), parentId, null)) {
            throw new ConflictException("Tên danh mục đã tồn tại trong cùng cấp phân loại (BR10)");
        }

        DanhMuc dm = new DanhMuc(maDm, req.getTenDanhMuc().trim(), normalizeBlank(req.getMoTa()), parentId);
        danhMucDAM.add(dm);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_CATEGORY", "danh_muc:" + maDm, SecurityUtils.getClientIp());
        return danhMucDAM.getById(maDm).orElse(dm);
    }

    @Transactional
    public DanhMuc updateCategory(String pathId, DanhMucDtos.CategoryRequest req) {
        String normalizedPath = normalizeBlank(pathId);
        String normalizedBodyId = normalizeBlank(req.getMaDanhMuc());
        if (normalizedPath != null && normalizedBodyId != null && !normalizedPath.equals(normalizedBodyId)) {
            throw new BusinessException("Mã danh mục trong đường dẫn và nội dung yêu cầu không khớp");
        }
        String maDm = normalizedPath != null ? normalizedPath : normalizedBodyId;
        if (maDm == null) {
            throw new BusinessException("Mã danh mục không được để trống");
        }
        DanhMuc existing = danhMucDAM.getById(maDm)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục: " + maDm));

        String parentId = normalizeBlank(req.getMaDanhMucCha());
        if (parentId != null) {
            if (parentId.equals(maDm)) {
                throw new BusinessException("Phát hiện vòng lặp danh mục: danh mục không thể làm cha của chính nó (BR11/INV-03)");
            }
            danhMucDAM.getById(parentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục cha: " + parentId));
            validateNoCategoryCycle(maDm, parentId);
            validateParentHasNoItems(parentId);
        }

        if (danhMucDAM.existsByNameAndParent(req.getTenDanhMuc(), parentId, maDm)) {
            throw new ConflictException("Tên danh mục đã tồn tại trong cùng cấp phân loại (BR10)");
        }

        existing.setTenDanhMuc(req.getTenDanhMuc().trim());
        existing.setMoTa(normalizeBlank(req.getMoTa()));
        existing.setMaDanhMucCha(parentId);
        danhMucDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_CATEGORY", "danh_muc:" + maDm, SecurityUtils.getClientIp());
        return danhMucDAM.getById(maDm).orElse(existing);
    }

    @Transactional
    public void deleteCategory(String maDanhMuc) {
        String maDm = requireNonBlank(maDanhMuc, "Mã danh mục không được để trống");
        DanhMuc existing = danhMucDAM.getById(maDm)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục: " + maDm));
        if (danhMucDAM.hasChildCategories(maDm)) {
            throw new ConflictException("Không thể xóa danh mục đang chứa danh mục con (BR12)");
        }
        if (danhMucDAM.hasItems(maDm)) {
            throw new ConflictException("Không thể xóa danh mục đang có vật tư trực thuộc (BR12)");
        }
        danhMucDAM.delete(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "DELETE_CATEGORY", "danh_muc:" + maDm, SecurityUtils.getClientIp());
    }

    @Transactional(readOnly = true)
    public List<VatTu> listItems(String q, String maDanhMuc, String trangThai, String maKho) {
        return vatTuDAM.search(q, maDanhMuc, trangThai, maKho);
    }

    @Transactional(readOnly = true)
    public DanhMucDtos.ItemDetailResponse getItem(String maVt) {
        String itemCode = requireNonBlank(maVt, "Mã vật tư không được để trống");
        VatTu vt = vatTuDAM.getById(itemCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + itemCode));
        List<TonKho> stocks = tonKhoDAM.findStocks(null, itemCode, false);

        DanhMucDtos.ItemDetailResponse resp = new DanhMucDtos.ItemDetailResponse();
        resp.setMaVt(vt.getMaVt());
        resp.setTenVt(vt.getTenVt());
        resp.setDonViTinh(vt.getDonViTinh());
        resp.setQuyCach(vt.getQuyCach());
        resp.setHinhAnhUrl(vt.getHinhAnhUrl());
        resp.setMaDanhMuc(vt.getMaDanhMuc());
        resp.setTenDanhMuc(vt.getTenDanhMuc());
        resp.setTrangThai(vt.getTrangThai());
        resp.setStocks(stocks);
        return resp;
    }

    @Transactional
    public VatTu createItem(DanhMucDtos.ItemRequest req) {
        String maVt = normalizeBlank(req.getMaVt());
        if (maVt == null) {
            throw new BusinessException("Mã vật tư không được để trống");
        }
        if (vatTuDAM.getById(maVt).isPresent()) {
            throw new ConflictException("Mã vật tư đã tồn tại: " + maVt + " (BR04)");
        }
        String maDanhMuc = req.getMaDanhMuc().trim();
        validateLeafCategory(maDanhMuc);

        TrangThaiVT status = parseTrangThaiVt(req.getTrangThai(), TrangThaiVT.DANG_SU_DUNG);
        if (status == TrangThaiVT.TAM_KHOA_KIEM_KE) {
            throw new BusinessException("Không được tạo mới vật tư ở trạng thái TAM_KHOA_KIEM_KE");
        }
        VatTu vt = new VatTu(
                maVt,
                req.getTenVt().trim(),
                req.getDonViTinh().trim(),
                normalizeBlank(req.getQuyCach()),
                normalizeBlank(req.getHinhAnhUrl()),
                maDanhMuc,
                status
        );
        vatTuDAM.add(vt);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_ITEM", "vat_tu:" + maVt, SecurityUtils.getClientIp());
        return vatTuDAM.getById(maVt).orElse(vt);
    }

    @Transactional
    public VatTu updateItem(String maVt, DanhMucDtos.ItemRequest req) {
        String itemCode = requireNonBlank(maVt, "Mã vật tư không được để trống");
        String bodyCode = normalizeBlank(req.getMaVt());
        if (bodyCode != null && !bodyCode.equals(itemCode)) {
            throw new BusinessException("Không được phép thay đổi mã vật tư sau khi đã tạo (BR07)");
        }
        VatTu existing = vatTuDAM.getById(itemCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + itemCode));
        String maDanhMuc = req.getMaDanhMuc().trim();
        validateLeafCategory(maDanhMuc);

        existing.setTenVt(req.getTenVt().trim());
        existing.setDonViTinh(req.getDonViTinh().trim());
        existing.setQuyCach(normalizeBlank(req.getQuyCach()));
        existing.setHinhAnhUrl(normalizeBlank(req.getHinhAnhUrl()));
        existing.setMaDanhMuc(maDanhMuc);
        if (req.getTrangThai() != null && !req.getTrangThai().isBlank()) {
            TrangThaiVT nextStatus = parseTrangThaiVt(req.getTrangThai(), existing.getTrangThai());
            validateItemStatusTransition(itemCode, existing.getTrangThai(), nextStatus);
            existing.setTrangThai(nextStatus);
        }
        vatTuDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_ITEM", "vat_tu:" + itemCode, SecurityUtils.getClientIp());
        return vatTuDAM.getById(itemCode).orElse(existing);
    }

    @Transactional
    public VatTu updateItemStatus(String maVt, DanhMucDtos.ItemStatusRequest req) {
        String itemCode = requireNonBlank(maVt, "Mã vật tư không được để trống");
        VatTu existing = vatTuDAM.getById(itemCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + itemCode));
        TrangThaiVT nextStatus = parseTrangThaiVt(req.getTrangThai(), null);
        validateItemStatusTransition(itemCode, existing.getTrangThai(), nextStatus);
        vatTuDAM.updateStatus(itemCode, nextStatus);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_ITEM_STATUS", "vat_tu:" + itemCode + " -> " + nextStatus.name() + " (BR09)", SecurityUtils.getClientIp());
        return vatTuDAM.getById(itemCode).orElseThrow();
    }

    @Transactional(readOnly = true)
    public List<Kho> listWarehouses() {
        List<Kho> warehouses = khoDAM.getAll();
        for (Kho kho : warehouses) {
            kho.setLocations(viTriKhoDAM.findByKho(kho.getMaKho()));
        }
        return warehouses;
    }

    @Transactional
    public Kho createWarehouse(DanhMucDtos.WarehouseRequest req) {
        String maKho = normalizeBlank(req.getMaKho());
        if (maKho == null) {
            throw new BusinessException("Mã kho không được để trống");
        }
        if (khoDAM.getById(maKho).isPresent()) {
            throw new ConflictException("Mã kho đã tồn tại: " + maKho);
        }
        String maQuanLy = normalizeBlank(req.getMaQuanLy());
        validateManagerIfPresent(maQuanLy);
        Kho kho = new Kho(
                maKho,
                req.getTenKho().trim(),
                req.getDiaChi().trim(),
                normalizeBlank(req.getSoDienThoai()),
                maQuanLy
        );
        khoDAM.add(kho);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_WAREHOUSE", "kho:" + maKho, SecurityUtils.getClientIp());
        kho.setLocations(List.of());
        return kho;
    }

    @Transactional
    public Kho updateWarehouse(String maKho, DanhMucDtos.WarehouseRequest req) {
        String warehouseCode = requireNonBlank(maKho, "Mã kho không được để trống");
        Kho existing = khoDAM.getById(warehouseCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kho: " + warehouseCode));
        String maQuanLy = normalizeBlank(req.getMaQuanLy());
        validateManagerIfPresent(maQuanLy);
        existing.setTenKho(req.getTenKho().trim());
        existing.setDiaChi(req.getDiaChi().trim());
        existing.setSoDienThoai(normalizeBlank(req.getSoDienThoai()));
        existing.setMaQuanLy(maQuanLy);
        khoDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_WAREHOUSE", "kho:" + warehouseCode, SecurityUtils.getClientIp());
        existing.setLocations(viTriKhoDAM.findByKho(warehouseCode));
        return existing;
    }

    @Transactional
    public void deleteWarehouse(String maKho) {
        String warehouseCode = requireNonBlank(maKho, "Mã kho không được để trống");
        Kho existing = khoDAM.getById(warehouseCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kho: " + warehouseCode));
        if (khoDAM.isReferenced(warehouseCode)) {
            throw new ConflictException("Kho " + warehouseCode + " đang có dữ liệu tồn kho, vị trí hoặc chứng từ tham chiếu, không thể xóa");
        }
        khoDAM.delete(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "DELETE_WAREHOUSE", "kho:" + warehouseCode, SecurityUtils.getClientIp());
    }

    @Transactional
    public ViTriKho createLocation(String maKho, DanhMucDtos.LocationRequest req) {
        String warehouseCode = requireNonBlank(maKho, "Mã kho không được để trống");
        khoDAM.getById(warehouseCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kho: " + warehouseCode));
        String maViTri = req.getMaViTri().trim();
        if (viTriKhoDAM.getById(maViTri).isPresent()) {
            throw new ConflictException("Mã vị trí đã tồn tại: " + maViTri);
        }
        if (viTriKhoDAM.existsUnique4Cap(warehouseCode, req.getDayKe().trim(), req.getKe().trim(), req.getTang().trim(), req.getOKe().trim())) {
            throw new ConflictException("Vị trí 4 cấp đã tồn tại trong kho " + warehouseCode);
        }
        ViTriKho vtKho = new ViTriKho(
                maViTri,
                warehouseCode,
                req.getDayKe().trim(),
                req.getKe().trim(),
                req.getTang().trim(),
                req.getOKe().trim()
        );
        viTriKhoDAM.add(vtKho);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_LOCATION", "vi_tri_kho:" + warehouseCode + "/" + maViTri, SecurityUtils.getClientIp());
        return vtKho;
    }

    @Transactional
    public ViTriKho updateLocation(String maKho, String maViTri, DanhMucDtos.LocationRequest req) {
        String warehouseCode = requireNonBlank(maKho, "Mã kho không được để trống");
        String locCode = requireNonBlank(maViTri, "Mã vị trí không được để trống");
        String bodyLocCode = normalizeBlank(req.getMaViTri());
        if (bodyLocCode != null && !bodyLocCode.equals(locCode)) {
            throw new BusinessException("Mã vị trí trong đường dẫn và nội dung yêu cầu không khớp");
        }
        ViTriKho existing = viTriKhoDAM.getById(locCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí: " + locCode));
        if (!existing.getMaKho().equals(warehouseCode)) {
            throw new BusinessException("Vị trí " + locCode + " không thuộc kho " + warehouseCode);
        }
        if (viTriKhoDAM.existsUnique4CapExcluding(warehouseCode, req.getDayKe().trim(), req.getKe().trim(), req.getTang().trim(), req.getOKe().trim(), locCode)) {
            throw new ConflictException("Vị trí 4 cấp đã tồn tại trong kho " + warehouseCode);
        }
        existing.setDayKe(req.getDayKe().trim());
        existing.setKe(req.getKe().trim());
        existing.setTang(req.getTang().trim());
        existing.setOKe(req.getOKe().trim());
        viTriKhoDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_LOCATION", "vi_tri_kho:" + warehouseCode + "/" + locCode, SecurityUtils.getClientIp());
        return existing;
    }

    @Transactional
    public void deleteLocation(String maKho, String maViTri) {
        String warehouseCode = requireNonBlank(maKho, "Mã kho không được để trống");
        String locCode = requireNonBlank(maViTri, "Mã vị trí không được để trống");
        ViTriKho existing = viTriKhoDAM.getById(locCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí: " + locCode));
        if (!existing.getMaKho().equals(warehouseCode)) {
            throw new BusinessException("Vị trí " + locCode + " không thuộc kho " + warehouseCode);
        }
        if (viTriKhoDAM.isReferenced(locCode)) {
            throw new ConflictException("Vị trí " + locCode + " đang được chứng từ nhập/xuất tham chiếu, không thể xóa");
        }
        viTriKhoDAM.delete(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "DELETE_LOCATION", "vi_tri_kho:" + warehouseCode + "/" + locCode, SecurityUtils.getClientIp());
    }

    @Transactional(readOnly = true)
    public List<TonKho> listStocks(String maKho, String maVt, Boolean lowOnly) {
        return tonKhoDAM.findStocks(maKho, maVt, Boolean.TRUE.equals(lowOnly));
    }

    @Transactional
    public TonKho updateThresholds(DanhMucDtos.ThresholdRequest req) {
        int min = req.getNguongToiThieu();
        int max = req.getNguongToiDa();
        if (min < 0 || min >= max) {
            throw new BusinessException("Ngưỡng tồn kho phải thỏa mãn 0 <= ngưỡng tối thiểu < ngưỡng tối đa (BR06/INV-04)");
        }
        String maKho = req.getMaKho().trim();
        String maVt = req.getMaVt().trim();
        khoDAM.getById(maKho)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kho: " + maKho));
        vatTuDAM.getById(maVt)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + maVt));

        if (tonKhoDAM.findByKhoAndVt(maKho, maVt).isPresent()) {
            tonKhoDAM.updateThresholds(maKho, maVt, min, max);
        } else {
            TonKho created = new TonKho();
            created.setMaKho(maKho);
            created.setMaVt(maVt);
            created.setSoLuongThucTe(0);
            created.setSoLuongDaGiuCho(0);
            created.setNguongToiThieu(min);
            created.setNguongToiDa(max);
            created.setDangKhoaKiemKe(false);
            tonKhoDAM.add(created);
        }
        auditLogRecorder.record(
                SecurityUtils.getCurrentUsername(),
                "UPDATE_STOCK_THRESHOLDS",
                maKho + "/" + maVt + " [" + min + "," + max + "]",
                SecurityUtils.getClientIp()
        );
        return tonKhoDAM.findByKhoAndVt(maKho, maVt).orElseThrow();
    }

    private void validateNoCategoryCycle(String targetId, String candidateParentId) {
        Map<String, String> parentMap = new HashMap<>();
        for (DanhMuc dm : danhMucDAM.getAll()) {
            parentMap.put(dm.getMaDanhMuc(), dm.getMaDanhMucCha());
        }
        Set<String> visited = new HashSet<>();
        String cursor = candidateParentId;
        while (cursor != null) {
            if (cursor.equals(targetId)) {
                throw new BusinessException("Phát hiện vòng lặp phân cấp trong cây danh mục (BR11/INV-03)");
            }
            if (!visited.add(cursor)) {
                break;
            }
            cursor = parentMap.get(cursor);
        }
    }

    private void validateParentHasNoItems(String parentId) {
        if (danhMucDAM.hasItems(parentId)) {
            throw new ConflictException("Không thể tạo hoặc chuyển danh mục con vào danh mục đang có vật tư trực thuộc (BR05)");
        }
    }

    private void validateLeafCategory(String maDanhMuc) {
        danhMucDAM.getById(maDanhMuc)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục: " + maDanhMuc));
        if (danhMucDAM.hasChildCategories(maDanhMuc)) {
            throw new BusinessException("Vật tư chỉ được gắn vào danh mục lá không có danh mục con (BR05)");
        }
    }

    private void validateItemStatusTransition(String maVt, TrangThaiVT currentStatus, TrangThaiVT nextStatus) {
        if (nextStatus == TrangThaiVT.TAM_KHOA_KIEM_KE && currentStatus != TrangThaiVT.TAM_KHOA_KIEM_KE) {
            throw new BusinessException("Không được đặt thủ công trạng thái TAM_KHOA_KIEM_KE; trạng thái này do phiên kiểm kê quản lý");
        }
        // BR09 / UC02 Alt A1: chỉ ngừng sử dụng khi tổng tồn kho = 0
        if (nextStatus == TrangThaiVT.NGUNG_SU_DUNG && currentStatus != TrangThaiVT.NGUNG_SU_DUNG) {
            int totalStock = tonKhoDAM.sumTotalStockByVatTu(maVt);
            if (totalStock > 0) {
                throw new BusinessException(
                        "Chỉ được chuyển vật tư sang NGUNG_SU_DUNG khi tồn kho = 0 (hiện còn " + totalStock + ") (BR09)"
                );
            }
        }
    }

    private void validateManagerIfPresent(String maQuanLy) {
        if (maQuanLy != null && nhanVienDAM.getById(maQuanLy).isEmpty()) {
            throw new ResourceNotFoundException("Không tìm thấy nhân viên quản lý kho: " + maQuanLy);
        }
    }

    private TrangThaiVT parseTrangThaiVt(String raw, TrangThaiVT fallback) {
        if (raw == null || raw.isBlank()) {
            if (fallback != null) {
                return fallback;
            }
            throw new BusinessException("Trạng thái vật tư không hợp lệ");
        }
        try {
            return TrangThaiVT.valueOf(raw.trim());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Trạng thái vật tư không hợp lệ: " + raw);
        }
    }

    private String requireNonBlank(String value, String message) {
        String normalized = normalizeBlank(value);
        if (normalized == null) {
            throw new BusinessException(message);
        }
        return normalized;
    }

    private String normalizeBlank(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
