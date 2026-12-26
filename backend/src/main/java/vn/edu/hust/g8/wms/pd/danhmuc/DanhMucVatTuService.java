package vn.edu.hust.g8.wms.pd.danhmuc;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.g8.wms.dm.dam.DanhMucDAM;
import vn.edu.hust.g8.wms.dm.dam.KhoDAM;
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
    private final AuditLogRecorder auditLogRecorder;

    public DanhMucVatTuService(
            DanhMucDAM danhMucDAM,
            VatTuDAM vatTuDAM,
            KhoDAM khoDAM,
            ViTriKhoDAM viTriKhoDAM,
            TonKhoDAM tonKhoDAM,
            PhongBanDAM phongBanDAM,
            AuditLogRecorder auditLogRecorder
    ) {
        this.danhMucDAM = danhMucDAM;
        this.vatTuDAM = vatTuDAM;
        this.khoDAM = khoDAM;
        this.viTriKhoDAM = viTriKhoDAM;
        this.tonKhoDAM = tonKhoDAM;
        this.phongBanDAM = phongBanDAM;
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
        if (req.getMaDanhMuc() == null || req.getMaDanhMuc().isBlank()) {
            throw new BusinessException("Mã danh mục không được để trống");
        }
        String maDm = req.getMaDanhMuc().trim();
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
        }

        if (danhMucDAM.existsByNameAndParent(req.getTenDanhMuc(), parentId, null)) {
            throw new ConflictException("Tên danh mục đã tồn tại trong cùng cấp phân loại (BR10)");
        }

        DanhMuc dm = new DanhMuc(maDm, req.getTenDanhMuc().trim(), req.getMoTa(), parentId);
        danhMucDAM.add(dm);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_CATEGORY", "danh_muc:" + maDm, SecurityUtils.getClientIp());
        return danhMucDAM.getById(maDm).orElse(dm);
    }

    @Transactional
    public DanhMuc updateCategory(String pathId, DanhMucDtos.CategoryRequest req) {
        String maDm = normalizeBlank(pathId) != null ? pathId.trim() : normalizeBlank(req.getMaDanhMuc());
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
        }

        if (danhMucDAM.existsByNameAndParent(req.getTenDanhMuc(), parentId, maDm)) {
            throw new ConflictException("Tên danh mục đã tồn tại trong cùng cấp phân loại (BR10)");
        }

        existing.setTenDanhMuc(req.getTenDanhMuc().trim());
        existing.setMoTa(req.getMoTa());
        existing.setMaDanhMucCha(parentId);
        danhMucDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_CATEGORY", "danh_muc:" + maDm, SecurityUtils.getClientIp());
        return danhMucDAM.getById(maDm).orElse(existing);
    }

    @Transactional
    public void deleteCategory(String maDanhMuc) {
        DanhMuc existing = danhMucDAM.getById(maDanhMuc)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục: " + maDanhMuc));
        if (danhMucDAM.hasChildCategories(maDanhMuc)) {
            throw new ConflictException("Không thể xóa danh mục đang chứa danh mục con (BR12)");
        }
        if (danhMucDAM.hasItems(maDanhMuc)) {
            throw new ConflictException("Không thể xóa danh mục đang có vật tư trực thuộc (BR12)");
        }
        danhMucDAM.delete(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "DELETE_CATEGORY", "danh_muc:" + maDanhMuc, SecurityUtils.getClientIp());
    }

    @Transactional(readOnly = true)
    public List<VatTu> listItems(String q, String maDanhMuc, String trangThai, String maKho) {
        return vatTuDAM.search(q, maDanhMuc, trangThai, maKho);
    }

    @Transactional(readOnly = true)
    public DanhMucDtos.ItemDetailResponse getItem(String maVt) {
        VatTu vt = vatTuDAM.getById(maVt)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + maVt));
        List<TonKho> stocks = tonKhoDAM.findStocks(null, maVt, false);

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
        if (req.getMaVt() == null || req.getMaVt().isBlank()) {
            throw new BusinessException("Mã vật tư không được để trống");
        }
        String maVt = req.getMaVt().trim();
        if (vatTuDAM.getById(maVt).isPresent()) {
            throw new ConflictException("Mã vật tư đã tồn tại: " + maVt + " (BR04)");
        }
        validateLeafCategory(req.getMaDanhMuc().trim());

        TrangThaiVT status = parseTrangThaiVt(req.getTrangThai(), TrangThaiVT.DANG_SU_DUNG);
        VatTu vt = new VatTu(
                maVt,
                req.getTenVt().trim(),
                req.getDonViTinh().trim(),
                req.getQuyCach(),
                req.getHinhAnhUrl(),
                req.getMaDanhMuc().trim(),
                status
        );
        vatTuDAM.add(vt);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_ITEM", "vat_tu:" + maVt, SecurityUtils.getClientIp());
        return vatTuDAM.getById(maVt).orElse(vt);
    }

    @Transactional
    public VatTu updateItem(String maVt, DanhMucDtos.ItemRequest req) {
        VatTu existing = vatTuDAM.getById(maVt)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + maVt));
        validateLeafCategory(req.getMaDanhMuc().trim());

        existing.setTenVt(req.getTenVt().trim());
        existing.setDonViTinh(req.getDonViTinh().trim());
        existing.setQuyCach(req.getQuyCach());
        existing.setHinhAnhUrl(req.getHinhAnhUrl());
        existing.setMaDanhMuc(req.getMaDanhMuc().trim());
        if (req.getTrangThai() != null && !req.getTrangThai().isBlank()) {
            existing.setTrangThai(parseTrangThaiVt(req.getTrangThai(), existing.getTrangThai()));
        }
        vatTuDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_ITEM", "vat_tu:" + maVt, SecurityUtils.getClientIp());
        return vatTuDAM.getById(maVt).orElse(existing);
    }

    @Transactional
    public VatTu updateItemStatus(String maVt, DanhMucDtos.ItemStatusRequest req) {
        VatTu existing = vatTuDAM.getById(maVt)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + maVt));
        TrangThaiVT nextStatus = parseTrangThaiVt(req.getTrangThai(), null);
        if (nextStatus == TrangThaiVT.TAM_KHOA_KIEM_KE) {
            throw new BusinessException("Không được đặt thủ công trạng thái TAM_KHOA_KIEM_KE; trạng thái này do phiên kiểm kê quản lý");
        }
        // BR09 / UC02 Alt A1: chỉ ngừng sử dụng khi tổng tồn kho = 0
        if (nextStatus == TrangThaiVT.NGUNG_SU_DUNG && existing.getTrangThai() != TrangThaiVT.NGUNG_SU_DUNG) {
            int totalStock = tonKhoDAM.sumTotalStockByVatTu(maVt);
            if (totalStock > 0) {
                throw new BusinessException(
                        "Chỉ được chuyển vật tư sang NGUNG_SU_DUNG khi tồn kho = 0 (hiện còn " + totalStock + ") (BR09)"
                );
            }
        }
        vatTuDAM.updateStatus(maVt, nextStatus);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_ITEM_STATUS", "vat_tu:" + maVt + " -> " + nextStatus.name() + " (BR09)", SecurityUtils.getClientIp());
        return vatTuDAM.getById(maVt).orElseThrow();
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
        Kho kho = new Kho(
                maKho,
                req.getTenKho().trim(),
                req.getDiaChi().trim(),
                normalizeBlank(req.getSoDienThoai()),
                normalizeBlank(req.getMaQuanLy())
        );
        khoDAM.add(kho);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_WAREHOUSE", "kho:" + maKho, SecurityUtils.getClientIp());
        kho.setLocations(List.of());
        return kho;
    }

    @Transactional
    public Kho updateWarehouse(String maKho, DanhMucDtos.WarehouseRequest req) {
        Kho existing = khoDAM.getById(maKho)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kho: " + maKho));
        existing.setTenKho(req.getTenKho().trim());
        existing.setDiaChi(req.getDiaChi().trim());
        existing.setSoDienThoai(normalizeBlank(req.getSoDienThoai()));
        existing.setMaQuanLy(normalizeBlank(req.getMaQuanLy()));
        khoDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_WAREHOUSE", "kho:" + maKho, SecurityUtils.getClientIp());
        existing.setLocations(viTriKhoDAM.findByKho(maKho));
        return existing;
    }

    @Transactional
    public void deleteWarehouse(String maKho) {
        Kho existing = khoDAM.getById(maKho)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kho: " + maKho));
        if (khoDAM.isReferenced(maKho)) {
            throw new ConflictException("Kho " + maKho + " đang có dữ liệu tồn kho, vị trí hoặc chứng từ tham chiếu, không thể xóa");
        }
        khoDAM.delete(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "DELETE_WAREHOUSE", "kho:" + maKho, SecurityUtils.getClientIp());
    }

    @Transactional
    public ViTriKho createLocation(String maKho, DanhMucDtos.LocationRequest req) {
        khoDAM.getById(maKho)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kho: " + maKho));
        String maViTri = req.getMaViTri().trim();
        if (viTriKhoDAM.getById(maViTri).isPresent()) {
            throw new ConflictException("Mã vị trí đã tồn tại: " + maViTri);
        }
        if (viTriKhoDAM.existsUnique4Cap(maKho, req.getDayKe().trim(), req.getKe().trim(), req.getTang().trim(), req.getOKe().trim())) {
            throw new ConflictException("Vị trí 4 cấp đã tồn tại trong kho " + maKho);
        }
        ViTriKho vtKho = new ViTriKho(
                maViTri,
                maKho,
                req.getDayKe().trim(),
                req.getKe().trim(),
                req.getTang().trim(),
                req.getOKe().trim()
        );
        viTriKhoDAM.add(vtKho);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "CREATE_LOCATION", "vi_tri_kho:" + maKho + "/" + maViTri, SecurityUtils.getClientIp());
        return vtKho;
    }

    @Transactional
    public ViTriKho updateLocation(String maKho, String maViTri, DanhMucDtos.LocationRequest req) {
        ViTriKho existing = viTriKhoDAM.getById(maViTri)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí: " + maViTri));
        if (!existing.getMaKho().equals(maKho)) {
            throw new BusinessException("Vị trí " + maViTri + " không thuộc kho " + maKho);
        }
        if (viTriKhoDAM.existsUnique4CapExcluding(maKho, req.getDayKe().trim(), req.getKe().trim(), req.getTang().trim(), req.getOKe().trim(), maViTri)) {
            throw new ConflictException("Vị trí 4 cấp đã tồn tại trong kho " + maKho);
        }
        existing.setDayKe(req.getDayKe().trim());
        existing.setKe(req.getKe().trim());
        existing.setTang(req.getTang().trim());
        existing.setOKe(req.getOKe().trim());
        viTriKhoDAM.update(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "UPDATE_LOCATION", "vi_tri_kho:" + maKho + "/" + maViTri, SecurityUtils.getClientIp());
        return existing;
    }

    @Transactional
    public void deleteLocation(String maKho, String maViTri) {
        ViTriKho existing = viTriKhoDAM.getById(maViTri)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vị trí: " + maViTri));
        if (!existing.getMaKho().equals(maKho)) {
            throw new BusinessException("Vị trí " + maViTri + " không thuộc kho " + maKho);
        }
        if (viTriKhoDAM.isReferenced(maViTri)) {
            throw new ConflictException("Vị trí " + maViTri + " đang được chứng từ nhập/xuất tham chiếu, không thể xóa");
        }
        viTriKhoDAM.delete(existing);
        auditLogRecorder.record(SecurityUtils.getCurrentUsername(), "DELETE_LOCATION", "vi_tri_kho:" + maKho + "/" + maViTri, SecurityUtils.getClientIp());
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
        khoDAM.getById(req.getMaKho())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kho: " + req.getMaKho()));
        vatTuDAM.getById(req.getMaVt())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vật tư: " + req.getMaVt()));

        if (tonKhoDAM.findByKhoAndVt(req.getMaKho(), req.getMaVt()).isPresent()) {
            tonKhoDAM.updateThresholds(req.getMaKho(), req.getMaVt(), min, max);
        } else {
            TonKho created = new TonKho();
            created.setMaKho(req.getMaKho());
            created.setMaVt(req.getMaVt());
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
                req.getMaKho() + "/" + req.getMaVt() + " [" + min + "," + max + "]",
                SecurityUtils.getClientIp()
        );
        return tonKhoDAM.findByKhoAndVt(req.getMaKho(), req.getMaVt()).orElseThrow();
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

    private void validateLeafCategory(String maDanhMuc) {
        danhMucDAM.getById(maDanhMuc)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục: " + maDanhMuc));
        if (danhMucDAM.hasChildCategories(maDanhMuc)) {
            throw new BusinessException("Vật tư chỉ được gắn vào danh mục lá không có danh mục con (BR05)");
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

    private String normalizeBlank(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
