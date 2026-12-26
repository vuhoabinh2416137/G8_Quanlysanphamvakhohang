package vn.edu.hust.g8.wms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.edu.hust.g8.wms.pa.security.JwtService;
import vn.edu.hust.g8.wms.pa.security.WmsUserPrincipal;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class WarehouseOpsUc05Uc06Test {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String warehouseStaffToken() {
        WmsUserPrincipal p = new WmsUserPrincipal(
                "ducdd.kho", "", "NV006", "Đỗ Duy Đức", "PB-KHOVAN",
                false, true, true, List.of("ROLE_WAREHOUSE_STAFF"), List.of("PERM_NHAP_KHO", "PERM_XUAT_KHO")
        );
        return jwtService.generateToken(p);
    }

    private String warehouseMgrToken() {
        WmsUserPrincipal p = new WmsUserPrincipal(
                "hieupd.qlk", "", "NV003", "Phạm Duy Hiếu", "PB-KHOVAN",
                false, true, true, List.of("ROLE_WAREHOUSE_MGR"), List.of("PERM_STOCK_AUDIT")
        );
        return jwtService.generateToken(p);
    }

    private String deptStaffToken() {
        WmsUserPrincipal p = new WmsUserPrincipal(
                "hieulc.kt", "", "NV002", "Lý Công Hiếu", "PB-KT",
                false, true, true, List.of("ROLE_DEPT_STAFF"), List.of("PERM_REQUEST_CREATE")
        );
        return jwtService.generateToken(p);
    }

    @Test
    void importPnkUpdatesStockAndLedgerAndRejectsInvalidItems() throws Exception {
        String staffToken = warehouseStaffToken();

        Integer beforeStock = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho = 'KHO-TT-01' AND ma_vt = 'VT-GIAY-A4'",
                Integer.class
        );
        assertThat(beforeStock).isNotNull();

        // 1. Tạo phiếu nhập kho hợp lệ
        Map<String, Object> validImport = Map.of(
                "maKho", "KHO-TT-01",
                "lyDoNhap", "PHAN_BO_CAP_TREN",
                "ghiChu", "Test nhập lô giấy A4",
                "items", List.of(Map.of(
                        "maVt", "VT-GIAY-A4",
                        "maViTri", "A-01-2-03",
                        "soLuongGiao", 15,
                        "soLuongThucNhan", 15,
                        "ghiChu", "Đủ số lượng"
                ))
        );

        MvcResult res = mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validImport)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.maPhieuNhap").exists())
                .andExpect(jsonPath("$.data.items[0].maVt").value("VT-GIAY-A4"))
                .andReturn();

        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        String maPhieuNhap = root.path("data").path("maPhieuNhap").asText();
        assertThat(maPhieuNhap).startsWith("PNK-");

        Integer afterStock = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho = 'KHO-TT-01' AND ma_vt = 'VT-GIAY-A4'",
                Integer.class
        );
        assertThat(afterStock).isEqualTo(beforeStock + 15);

        Integer ledgerCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM the_kho WHERE ma_chung_tu = ? AND loai_giao_dich = 'NHAP_KHO' AND so_luong_phat_sinh = 15",
                Integer.class,
                maPhieuNhap
        );
        assertThat(ledgerCount).isEqualTo(1);

        mockMvc.perform(get("/api/v1/warehouse/imports/" + maPhieuNhap)
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].soLuongThucNhan").value(15));

        // 2. Từ chối vật tư không ở trạng thái DANG_SU_DUNG (BR16)
        jdbcTemplate.update(
                "INSERT INTO vat_tu (ma_vt, ten_vt, don_vi_tinh, ma_danh_muc, trang_thai) VALUES (?, ?, ?, ?, ?)",
                "VT-DRAFT-01", "Vật tư dự thảo", "Cái", "DM-VPP", "DU_THAO"
        );
        Map<String, Object> badStatusImport = Map.of(
                "maKho", "KHO-TT-01",
                "lyDoNhap", "PHAN_BO_CAP_TREN",
                "items", List.of(Map.of(
                        "maVt", "VT-DRAFT-01",
                        "soLuongGiao", 5,
                        "soLuongThucNhan", 5
                ))
        );
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badStatusImport)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false));

        // 3. Từ chối số lượng <= 0 (BR15)
        Map<String, Object> zeroQtyImport = Map.of(
                "maKho", "KHO-TT-01",
                "lyDoNhap", "PHAN_BO_CAP_TREN",
                "items", List.of(Map.of(
                        "maVt", "VT-GIAY-A4",
                        "soLuongGiao", 0,
                        "soLuongThucNhan", 5
                ))
        );
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(zeroQtyImport)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false));

        // 4. BR02 strict RBAC: WAREHOUSE_MGR cannot create import receipts directly -> 403
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + warehouseMgrToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validImport)))
                .andExpect(status().isForbidden());

        // 5. BR14 & BR25: CHUYEN_KHO_DEN requires maKhoNguon and matching CHUYEN_KHO_DI export
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-CN-01",
                                "lyDoNhap", "CHUYEN_KHO_DEN",
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongGiao", 5, "soLuongThucNhan", 5))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Transfer excess above pending (pending=0 for VT-GIAY-A4 KHO-TT-01 -> KHO-CN-01) -> 422
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-CN-01",
                                "maKhoNguon", "KHO-TT-01",
                                "lyDoNhap", "CHUYEN_KHO_DEN",
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongGiao", 5, "soLuongThucNhan", 5))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Valid 2-way transfer: export 5 from KHO-TT-01 -> KHO-CN-01, then import 5 at KHO-CN-01
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maKhoNhan", "KHO-CN-01",
                                "lyDoXuat", "CHUYEN_KHO_DI",
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongThucXuat", 5))
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-CN-01",
                                "maKhoNguon", "KHO-TT-01",
                                "lyDoNhap", "CHUYEN_KHO_DEN",
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongGiao", 5, "soLuongThucNhan", 5))
                        ))))
                .andExpect(status().isCreated());
    }

    @Test
    void exportPxkLinkedToApprovedYcReleasesReservationAndConfirmsHandover() throws Exception {
        String staffToken = warehouseStaffToken();
        String deptToken = deptStaffToken();

        // Chuẩn bị yêu cầu ở trạng thái DA_DUYET kèm ma_kho_duyet và giữ chỗ trên ton_kho
        String maYc = "YC-TEST-001";
        jdbcTemplate.update(
                "INSERT INTO yeu_cau_cap_phat (ma_yeu_cau, ma_phong_ban, ma_nv_yeu_cau, ma_kho_duyet, ngay_mong_muon_nhan, muc_dich_su_dung, trang_thai) "
                        + "VALUES (?, 'PB-KT', 'NV002', 'KHO-TT-01', ?, 'Test xuất cấp phát', 'DA_DUYET')",
                maYc, java.sql.Date.valueOf(LocalDate.now().plusDays(1))
        );
        jdbcTemplate.update(
                "INSERT INTO chi_tiet_yeu_cau (ma_yeu_cau, ma_vt, so_luong_yeu_cau, so_luong_duyet) VALUES (?, 'VT-DELL-OPT', 5, 4)",
                maYc
        );
        jdbcTemplate.update(
                "UPDATE ton_kho SET so_luong_da_giu_cho = so_luong_da_giu_cho + 4 WHERE ma_kho = 'KHO-TT-01' AND ma_vt = 'VT-DELL-OPT'"
        );

        Integer stockBefore = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho = 'KHO-TT-01' AND ma_vt = 'VT-DELL-OPT'",
                Integer.class
        );
        Integer reservedBefore = jdbcTemplate.queryForObject(
                "SELECT so_luong_da_giu_cho FROM ton_kho WHERE ma_kho = 'KHO-TT-01' AND ma_vt = 'VT-DELL-OPT'",
                Integer.class
        );

        // 1. Chặn xuất khi yêu cầu chưa DA_DUYET (YC-20261020-003 đang CHO_DUYET) - BR22
        Map<String, Object> notApprovedExport = Map.of(
                "maKho", "KHO-TT-01",
                "maYeuCau", "YC-20261020-003",
                "lyDoXuat", "CAP_PHAT_NOI_BO",
                "items", List.of(Map.of(
                        "maVt", "VT-CANON-2900",
                        "soLuongThucXuat", 1
                ))
        );
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(notApprovedExport)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false));

        // 2. Chặn xuất vượt quá số lượng duyệt (BR38)
        Map<String, Object> overExport = Map.of(
                "maKho", "KHO-TT-01",
                "maYeuCau", maYc,
                "lyDoXuat", "CAP_PHAT_NOI_BO",
                "items", List.of(Map.of(
                        "maVt", "VT-DELL-OPT",
                        "soLuongThucXuat", 5
                ))
        );
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overExport)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false));

        // 2b. Chặn lách BR38 bằng dòng trùng maVt
        Map<String, Object> dupLineExport = Map.of(
                "maKho", "KHO-TT-01",
                "maYeuCau", maYc,
                "lyDoXuat", "CAP_PHAT_NOI_BO",
                "items", List.of(
                        Map.of("maVt", "VT-DELL-OPT", "soLuongThucXuat", 2),
                        Map.of("maVt", "VT-DELL-OPT", "soLuongThucXuat", 3)
                )
        );
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dupLineExport)))
                .andExpect(status().isUnprocessableEntity());

        // 2c. BR02 strict RBAC: WAREHOUSE_MGR cannot create export receipts -> 403
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + warehouseMgrToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maYeuCau", maYc,
                                "lyDoXuat", "CAP_PHAT_NOI_BO",
                                "items", List.of(Map.of("maVt", "VT-DELL-OPT", "soLuongThucXuat", 4))
                        ))))
                .andExpect(status().isForbidden());

        // 3. Xuất hợp lệ (xacNhanHaiBen=false -> PXK MOI_TAO, YC DANG_CAP_PHAT, CHƯA trừ tồn kho!)
        Map<String, Object> validExport = Map.of(
                "maKho", "KHO-TT-01",
                "maYeuCau", maYc,
                "lyDoXuat", "CAP_PHAT_NOI_BO",
                "xacNhanHaiBen", false,
                "ghiChu", "Xuất máy tính theo yêu cầu test",
                "items", List.of(Map.of(
                        "maVt", "VT-DELL-OPT",
                        "soLuongThucXuat", 4
                ))
        );
        MvcResult exportRes = mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validExport)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.maBbbg").exists())
                .andExpect(jsonPath("$.data.trangThai").value("MOI_TAO"))
                .andExpect(jsonPath("$.data.xacNhanHaiBen").value(false))
                .andReturn();

        JsonNode exportRoot = objectMapper.readTree(exportRes.getResponse().getContentAsString());
        String maPhieuXuat = exportRoot.path("data").path("maPhieuXuat").asText();
        String maBbbg = exportRoot.path("data").path("maBbbg").asText();
        assertThat(maPhieuXuat).startsWith("PXK-");
        assertThat(maBbbg).startsWith("BBBG-");

        // Trước khi ký BBBG: tồn kho thực tế & giữ chỗ CHƯA bị trừ
        Integer stockMid = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho = 'KHO-TT-01' AND ma_vt = 'VT-DELL-OPT'",
                Integer.class
        );
        Integer reservedMid = jdbcTemplate.queryForObject(
                "SELECT so_luong_da_giu_cho FROM ton_kho WHERE ma_kho = 'KHO-TT-01' AND ma_vt = 'VT-DELL-OPT'",
                Integer.class
        );
        assertThat(stockMid).isEqualTo(stockBefore);
        assertThat(reservedMid).isEqualTo(reservedBefore);

        String ycStatusMid = jdbcTemplate.queryForObject(
                "SELECT trang_thai FROM yeu_cau_cap_phat WHERE ma_yeu_cau = ?",
                String.class,
                maYc
        );
        assertThat(ycStatusMid).isEqualTo("DANG_CAP_PHAT");

        // 4. Xác nhận bàn giao hai bên -> DA_XAC_NHAN, TRỪ tồn kho, giải phóng giữ chỗ & YC HOAN_THANH
        mockMvc.perform(post("/api/v1/warehouse/exports/" + maPhieuXuat + "/handover")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DA_XAC_NHAN"))
                .andExpect(jsonPath("$.data.xacNhanHaiBen").value(true))
                .andExpect(jsonPath("$.data.thoiGianKyNhan").exists());

        Integer stockAfter = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho = 'KHO-TT-01' AND ma_vt = 'VT-DELL-OPT'",
                Integer.class
        );
        Integer reservedAfter = jdbcTemplate.queryForObject(
                "SELECT so_luong_da_giu_cho FROM ton_kho WHERE ma_kho = 'KHO-TT-01' AND ma_vt = 'VT-DELL-OPT'",
                Integer.class
        );
        assertThat(stockAfter).isEqualTo(stockBefore - 4);
        assertThat(reservedAfter).isEqualTo(reservedBefore - 4);

        String ycStatusEnd = jdbcTemplate.queryForObject(
                "SELECT trang_thai FROM yeu_cau_cap_phat WHERE ma_yeu_cau = ?",
                String.class,
                maYc
        );
        assertThat(ycStatusEnd).isEqualTo("HOAN_THANH");

        // 5. UC06 Exception Flow E4: Hủy giao nhận chưa ký -> hủy PXK & giải phóng giữ chỗ
        String maYcCancel = "YC-TEST-CANCEL";
        jdbcTemplate.update(
                "INSERT INTO yeu_cau_cap_phat (ma_yeu_cau, ma_phong_ban, ma_nv_yeu_cau, ma_kho_duyet, ngay_mong_muon_nhan, muc_dich_su_dung, trang_thai) "
                        + "VALUES (?, 'PB-KT', 'NV002', 'KHO-TT-01', ?, 'Test hủy giao nhận', 'DA_DUYET')",
                maYcCancel, java.sql.Date.valueOf(LocalDate.now().plusDays(1))
        );
        jdbcTemplate.update(
                "INSERT INTO chi_tiet_yeu_cau (ma_yeu_cau, ma_vt, so_luong_yeu_cau, so_luong_duyet) VALUES (?, 'VT-DELL-OPT', 2, 2)",
                maYcCancel
        );
        jdbcTemplate.update(
                "UPDATE ton_kho SET so_luong_da_giu_cho = so_luong_da_giu_cho + 2 WHERE ma_kho = 'KHO-TT-01' AND ma_vt = 'VT-DELL-OPT'"
        );
        MvcResult cancelExportRes = mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maYeuCau", maYcCancel,
                                "lyDoXuat", "CAP_PHAT_NOI_BO",
                                "xacNhanHaiBen", false,
                                "items", List.of(Map.of("maVt", "VT-DELL-OPT", "soLuongThucXuat", 2))
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String maPxkCancel = objectMapper.readTree(cancelExportRes.getResponse().getContentAsString())
                .path("data").path("maPhieuXuat").asText();

        mockMvc.perform(post("/api/v1/warehouse/exports/" + maPxkCancel + "/cancel")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DA_HUY"));

        Integer reservedAfterCancel = jdbcTemplate.queryForObject(
                "SELECT so_luong_da_giu_cho FROM ton_kho WHERE ma_kho = 'KHO-TT-01' AND ma_vt = 'VT-DELL-OPT'",
                Integer.class
        );
        assertThat(reservedAfterCancel).isEqualTo(reservedAfter);
    }
}
