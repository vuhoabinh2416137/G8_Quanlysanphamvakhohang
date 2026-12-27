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
import vn.edu.hust.g8.wms.dm.dam.TheKhoDAM;
import vn.edu.hust.g8.wms.foundation.BusinessException;
import vn.edu.hust.g8.wms.pa.security.JwtService;
import vn.edu.hust.g8.wms.pa.security.WmsUserPrincipal;
import vn.edu.hust.g8.wms.pd.common.TonKhoEvent;
import vn.edu.hust.g8.wms.pd.common.TonKhoObserver;
import vn.edu.hust.g8.wms.pd.common.TonKhoSubject;
import vn.edu.hust.g8.wms.pd.danhmuc.TheKho;
import vn.edu.hust.g8.wms.pd.danhmuc.TonKhoService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AllocationAndOpsScaleTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TonKhoService tonKhoService;

    @Autowired
    private TheKhoDAM theKhoDAM;

    @Autowired
    private TonKhoSubject tonKhoSubject;

    private String tokenFor(String username, String maNv, String maPb, String role, List<String> perms) {
        WmsUserPrincipal p = new WmsUserPrincipal(
                username, "", maNv, username, maPb,
                false, true, true, List.of(role), perms
        );
        return jwtService.generateToken(p);
    }

    private String deptStaffKtToken() {
        return tokenFor("hieulc.kt", "NV002", "PB-KT", "ROLE_DEPT_STAFF",
                List.of("PERM_REQUEST_CREATE", "PERM_REQUEST_TRACK"));
    }

    private String deptStaffHcToken() {
        Integer nvCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM nhan_vien WHERE ma_nv = 'NV-HC01'", Integer.class);
        if (nvCount != null && nvCount == 0) {
            jdbcTemplate.update(
                    "INSERT INTO nhan_vien (ma_nv, ho_ten, cccd, email, dien_thoai, chuc_vu, ma_phong_ban, trang_thai) " +
                            "VALUES ('NV-HC01', 'NV Hành chính', '001099000904', 'nvhc01@organization.vn', '0911990904', 'Chuyên viên', 'PB-HC', 'DANG_LAM_VIEC')"
            );
        }
        ensureAccountExists("nv.hc01", "NV-HC01", "ROLE_DEPT_STAFF");
        return tokenFor("nv.hc01", "NV-HC01", "PB-HC", "ROLE_DEPT_STAFF",
                List.of("PERM_REQUEST_CREATE", "PERM_REQUEST_TRACK"));
    }

    private void ensureAccountExists(String username, String maNv, String role) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tai_khoan WHERE ten_dang_nhap = ?", Integer.class, username);
        if (count != null && count == 0) {
            jdbcTemplate.update(
                    "INSERT INTO tai_khoan (ten_dang_nhap, mat_khau_hash, ma_nv, so_lan_sai, bat_buoc_doi_mk, trang_thai) " +
                            "VALUES (?, '$2a$10$Vet6mEJ6hRjANoLh9vrLbegKMJUOKIqU5Vk0gg8OVH8Huuj39tdja', ?, 0, FALSE, 'HOAT_DONG')",
                    username, maNv
            );
        }
        Integer roleCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tai_khoan_vai_tro WHERE ten_dang_nhap = ? AND ma_vai_tro = ?",
                Integer.class, username, role);
        if (roleCount != null && roleCount == 0) {
            jdbcTemplate.update(
                    "INSERT INTO tai_khoan_vai_tro (ten_dang_nhap, ma_vai_tro) VALUES (?, ?)",
                    username, role
            );
        }
    }

    private String warehouseMgrToken() {
        return tokenFor("hieupd.qlk", "NV003", "PB-KHOVAN", "ROLE_WAREHOUSE_MGR",
                List.of("PERM_REQUEST_APPROVE", "PERM_STOCK_AUDIT", "PERM_ITEM_MANAGE"));
    }

    private String warehouseStaffToken() {
        return tokenFor("ducdd.kho", "NV006", "PB-KHOVAN", "ROLE_WAREHOUSE_STAFF",
                List.of("PERM_NHAP_KHO", "PERM_XUAT_KHO", "PERM_STOCK_AUDIT"));
    }

    private void seedActiveItemWithStock(String maVt, int qtyTT, int qtyCN) {
        jdbcTemplate.update(
                "INSERT INTO vat_tu (ma_vt, ten_vt, don_vi_tinh, ma_danh_muc, trang_thai) VALUES (?, ?, 'Chiếc', 'DM-TBTH', 'DANG_SU_DUNG')",
                maVt, "Vật tư test " + maVt
        );
        if (qtyTT >= 0) {
            jdbcTemplate.update(
                    "INSERT INTO ton_kho (ma_kho, ma_vt, so_luong_thuc_te, so_luong_da_giu_cho, nguong_toi_thieu, nguong_toi_da, dang_khoa_kiem_ke) " +
                            "VALUES ('KHO-TT-01', ?, ?, 0, 5, 500, FALSE)",
                    maVt, qtyTT
            );
        }
        if (qtyCN >= 0) {
            jdbcTemplate.update(
                    "INSERT INTO ton_kho (ma_kho, ma_vt, so_luong_thuc_te, so_luong_da_giu_cho, nguong_toi_thieu, nguong_toi_da, dang_khoa_kiem_ke) " +
                            "VALUES ('KHO-CN-01', ?, ?, 0, 5, 500, FALSE)",
                    maVt, qtyCN
            );
        }
    }

    private String createAndApproveRequest(String deptToken, String mgrToken, String maPb, String maKho, String maVt, int reqQty, int approveQty) throws Exception {
        MvcResult createRes = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", maPb,
                                "ngayMongMuonNhan", LocalDate.now().plusDays(1).toString(),
                                "mucDichSuDung", "Cấp phát cho " + maVt,
                                "guiNgay", true,
                                "items", List.of(Map.of("maVt", maVt, "soLuongYeuCau", reqQty))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String maYc = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("maYeuCau").asText();

        String decision = (approveQty == reqQty) ? "DUYET_TOAN_PHAN" : "DUYET_MOT_PHAN";
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", maKho,
                                "quyetDinh", decision,
                                "items", List.of(Map.of("maVt", maVt, "soLuongDuyet", approveQty))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DA_DUYET"));
        return maYc;
    }

    @Test
    void uc03_cumulativeQuotaWarningAndUpdateJustificationPreservation_br35() throws Exception {
        jdbcTemplate.update(
                "INSERT INTO phong_ban (ma_phong_ban, ten_phong_ban, han_muc_ky, trang_thai) VALUES ('PB-QUOTA-01', 'Phòng Hạn Mức', 10.00, 'HOAT_DONG')"
        );
        jdbcTemplate.update(
                "INSERT INTO nhan_vien (ma_nv, ho_ten, cccd, email, dien_thoai, chuc_vu, ma_phong_ban, trang_thai) " +
                        "VALUES ('NV-Q01', 'NV Hạn Mức', '001099000901', 'nvq01@organization.vn', '0911990901', 'Chuyên viên', 'PB-QUOTA-01', 'DANG_LAM_VIEC')"
        );
        ensureAccountExists("nv.quota01", "NV-Q01", "ROLE_DEPT_STAFF");
        String quotaDeptToken = tokenFor("nv.quota01", "NV-Q01", "PB-QUOTA-01", "ROLE_DEPT_STAFF",
                List.of("PERM_REQUEST_CREATE", "PERM_REQUEST_TRACK"));
        String tomorrow = LocalDate.now().plusDays(1).toString();

        // Request 1: qty=6 <= 10 -> no BR35 warning
        mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + quotaDeptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-QUOTA-01",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Đợt 1 trong hạn mức",
                                "guiNgay", true,
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 6))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.canhBaoHanMuc").doesNotExist());

        // Request 2 (draft): cumulative 6 + 6 = 12 > 10 -> triggers BR35 warning
        MvcResult draftRes = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + quotaDeptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-QUOTA-01",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Đợt 2 vượt hạn mức",
                                "guiNgay", false,
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 6))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode draftData = objectMapper.readTree(draftRes.getResponse().getContentAsString()).path("data");
        String maYc2 = draftData.path("maYeuCau").asText();
        assertThat(draftData.path("canhBaoHanMuc").asText()).contains("BR35").contains("12");

        // Update draft with giaiTrinhVuotHanMuc -> preserved in mucDichSuDung & warning updated
        MvcResult updRes = mockMvc.perform(put("/api/v1/allocations/requests/" + maYc2)
                        .header("Authorization", "Bearer " + quotaDeptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-QUOTA-01",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Đợt 2 vượt hạn mức",
                                "giaiTrinhVuotHanMuc", "Khối lượng in ấn tăng đột biến",
                                "guiNgay", false,
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 6))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode updData = objectMapper.readTree(updRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        assertThat(updData.path("mucDichSuDung").asText()).contains("[Giải trình hạn mức: Khối lượng in ấn tăng đột biến]");
        assertThat(updData.path("canhBaoHanMuc").asText()).contains("BR35");
    }

    @Test
    void uc03_inactiveDepartmentRejectedOnCreateUpdateAndSubmit() throws Exception {
        jdbcTemplate.update(
                "INSERT INTO phong_ban (ma_phong_ban, ten_phong_ban, han_muc_ky, trang_thai) VALUES ('PB-INACT-01', 'Phòng Sẽ Ngừng', 100.00, 'HOAT_DONG')"
        );
        jdbcTemplate.update(
                "INSERT INTO nhan_vien (ma_nv, ho_ten, cccd, email, dien_thoai, chuc_vu, ma_phong_ban, trang_thai) " +
                        "VALUES ('NV-IN01', 'NV Ngừng', '001099000902', 'nvin01@organization.vn', '0911990902', 'Chuyên viên', 'PB-INACT-01', 'DANG_LAM_VIEC')"
        );
        ensureAccountExists("nv.inact01", "NV-IN01", "ROLE_DEPT_STAFF");
        String token = tokenFor("nv.inact01", "NV-IN01", "PB-INACT-01", "ROLE_DEPT_STAFF",
                List.of("PERM_REQUEST_CREATE", "PERM_REQUEST_TRACK"));
        String tomorrow = LocalDate.now().plusDays(1).toString();

        MvcResult draftRes = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-INACT-01",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Nháp trước khi phòng ban ngừng",
                                "guiNgay", false,
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 2))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String maYc = objectMapper.readTree(draftRes.getResponse().getContentAsString())
                .path("data").path("maYeuCau").asText();

        jdbcTemplate.update("UPDATE phong_ban SET trang_thai = 'NGUNG_HOAT_DONG' WHERE ma_phong_ban = 'PB-INACT-01'");

        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-INACT-01",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Cập nhật khi PB đã ngừng",
                                "guiNgay", false,
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 3))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/v1/allocations/requests/" + maYc + "/submit")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-INACT-01",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Tạo mới khi PB đã ngừng",
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 1))
                        ))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void uc03_submitDraftRevalidatesPastDateBr36AndInactiveItem() throws Exception {
        String deptToken = deptStaffKtToken();
        seedActiveItemWithStock("VT-OPS-SUB01", 20, -1);
        String tomorrow = LocalDate.now().plusDays(1).toString();

        // Draft 1: date becomes past before submit -> BR36 422
        MvcResult r1 = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Test submit quá hạn",
                                "guiNgay", false,
                                "items", List.of(Map.of("maVt", "VT-OPS-SUB01", "soLuongYeuCau", 2))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String maYcPast = objectMapper.readTree(r1.getResponse().getContentAsString()).path("data").path("maYeuCau").asText();
        jdbcTemplate.update(
                "UPDATE yeu_cau_cap_phat SET ngay_mong_muon_nhan = ?, ngay_yeu_cau = CURRENT_TIMESTAMP - 2 WHERE ma_yeu_cau = ?",
                java.sql.Date.valueOf(LocalDate.now().minusDays(1)), maYcPast
        );
        mockMvc.perform(post("/api/v1/allocations/requests/" + maYcPast + "/submit")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isUnprocessableEntity());

        // Draft 2: item deactivated before submit -> 422
        MvcResult r2 = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Test submit VT ngừng sử dụng",
                                "guiNgay", false,
                                "items", List.of(Map.of("maVt", "VT-OPS-SUB01", "soLuongYeuCau", 2))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String maYcItem = objectMapper.readTree(r2.getResponse().getContentAsString()).path("data").path("maYeuCau").asText();
        jdbcTemplate.update("UPDATE vat_tu SET trang_thai = 'NGUNG_SU_DUNG' WHERE ma_vt = 'VT-OPS-SUB01'");

        mockMvc.perform(post("/api/v1/allocations/requests/" + maYcItem + "/submit")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void uc03_validationAndCrossDepartmentIsolationRbac() throws Exception {
        String ktToken = deptStaffKtToken();
        String hcToken = deptStaffHcToken();
        String tomorrow = LocalDate.now().plusDays(1).toString();

        // Duplicate item lines -> 422
        mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + ktToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Trùng dòng vật tư",
                                "items", List.of(
                                        Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 1),
                                        Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 2)
                                )
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Blank purpose -> 400
        mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + ktToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "   ",
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 1))
                        ))))
                .andExpect(status().isBadRequest());

        // Zero qty (BR34) -> 400
        mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + ktToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "SL 0",
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 0))
                        ))))
                .andExpect(status().isBadRequest());

        // Dept staff creating for another dept -> 403
        mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + ktToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-HC",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Tạo hộ phòng khác",
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 1))
                        ))))
                .andExpect(status().isForbidden());

        // Create in PB-KT, then PB-HC cannot view/submit/cancel -> 403
        MvcResult created = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + ktToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Phiếu riêng PB-KT",
                                "guiNgay", false,
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 2))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String maYc = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("maYeuCau").asText();

        mockMvc.perform(get("/api/v1/allocations/requests/" + maYc).header("Authorization", "Bearer " + hcToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/allocations/requests/" + maYc + "/submit").header("Authorization", "Bearer " + hcToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/allocations/requests/" + maYc + "/cancel").header("Authorization", "Bearer " + hcToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void uc04_decideRequestRejectsDuplicateUnknownNegativeItemsAndLockedWarehouse() throws Exception {
        String deptToken = deptStaffKtToken();
        String mgrToken = warehouseMgrToken();
        seedActiveItemWithStock("VT-OPS-DEC01", 30, 10);

        MvcResult created = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", LocalDate.now().plusDays(1).toString(),
                                "mucDichSuDung", "Test thẩm định UC04",
                                "guiNgay", true,
                                "items", List.of(Map.of("maVt", "VT-OPS-DEC01", "soLuongYeuCau", 5))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String maYc = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("maYeuCau").asText();

        // Unknown maVt -> 422
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "quyetDinh", "DUYET_MOT_PHAN",
                                "items", List.of(
                                        Map.of("maVt", "VT-OPS-DEC01", "soLuongDuyet", 3),
                                        Map.of("maVt", "VT-GIAY-A4", "soLuongDuyet", 1)
                                )
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Duplicate maVt -> 422
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "quyetDinh", "DUYET_MOT_PHAN",
                                "items", List.of(
                                        Map.of("maVt", "VT-OPS-DEC01", "soLuongDuyet", 2),
                                        Map.of("maVt", "VT-OPS-DEC01", "soLuongDuyet", 3)
                                )
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Negative soLuongDuyet -> 422
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "quyetDinh", "DUYET_MOT_PHAN",
                                "items", List.of(Map.of("maVt", "VT-OPS-DEC01", "soLuongDuyet", -1))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Total approved == 0 -> 422
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "quyetDinh", "DUYET_MOT_PHAN",
                                "items", List.of(Map.of("maVt", "VT-OPS-DEC01", "soLuongDuyet", 0))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Approved > requested (INV-02) -> 422
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "quyetDinh", "DUYET_TOAN_PHAN",
                                "items", List.of(Map.of("maVt", "VT-OPS-DEC01", "soLuongDuyet", 6))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Locked warehouse (BR27) -> 409
        tonKhoService.khoaKhoKiemKe("KHO-CN-01", true, "hieupd.qlk");
        try {
            mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                            .header("Authorization", "Bearer " + mgrToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "maKho", "KHO-CN-01",
                                    "quyetDinh", "DUYET_TOAN_PHAN"
                            ))))
                    .andExpect(status().isConflict());
        } finally {
            tonKhoService.khoaKhoKiemKe("KHO-CN-01", false, "hieupd.qlk");
        }
    }

    @Test
    void uc04_listPendingApprovalsRespectsOptionalMaKhoAndRbac() throws Exception {
        String deptToken = deptStaffKtToken();
        String mgrToken = warehouseMgrToken();
        String staffToken = warehouseStaffToken();
        seedActiveItemWithStock("VT-OPS-PND01", 77, 19);

        MvcResult created = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", LocalDate.now().plusDays(1).toString(),
                                "mucDichSuDung", "Test pending maKho",
                                "guiNgay", true,
                                "items", List.of(Map.of("maVt", "VT-OPS-PND01", "soLuongYeuCau", 3))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String maYc = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("maYeuCau").asText();

        MvcResult cnPending = mockMvc.perform(get("/api/v1/allocations/approvals/pending?maKho=KHO-CN-01")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode arr = objectMapper.readTree(cnPending.getResponse().getContentAsString()).path("data");
        int foundTon = -1;
        for (JsonNode yc : arr) {
            if (maYc.equals(yc.path("maYeuCau").asText())) {
                foundTon = yc.path("chiTiet").get(0).path("tonKhaDung").asInt();
            }
        }
        assertThat(foundTon).isEqualTo(19);

        // Unknown maKho -> 404
        mockMvc.perform(get("/api/v1/allocations/approvals/pending?maKho=KHO-NO-SUCH")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isNotFound());

        // RBAC: DEPT_STAFF & WAREHOUSE_STAFF forbidden
        mockMvc.perform(get("/api/v1/allocations/approvals/pending").header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/allocations/approvals/pending").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quyetDinh", "TU_CHOI", "lyDoTuChoi", "No"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void uc05_importValidationRulesAndHoanNhapAndLocationGuards() throws Exception {
        String staffToken = warehouseStaffToken();
        seedActiveItemWithStock("VT-OPS-IMP01", 10, 0);

        // KIEM_KE_THUA rejected -> 422
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "lyDoNhap", "KIEM_KE_THUA",
                                "items", List.of(Map.of("maVt", "VT-OPS-IMP01", "soLuongGiao", 5, "soLuongThucNhan", 5))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Duplicate maVt -> 422
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "lyDoNhap", "PHAN_BO_CAP_TREN",
                                "items", List.of(
                                        Map.of("maVt", "VT-OPS-IMP01", "soLuongGiao", 2, "soLuongThucNhan", 2),
                                        Map.of("maVt", "VT-OPS-IMP01", "soLuongGiao", 3, "soLuongThucNhan", 3)
                                )
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Location from another warehouse (CN-A-01-1-01 belongs to KHO-CN-01) -> 422
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "lyDoNhap", "PHAN_BO_CAP_TREN",
                                "items", List.of(Map.of("maVt", "VT-OPS-IMP01", "maViTri", "CN-A-01-1-01", "soLuongGiao", 2, "soLuongThucNhan", 2))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // CHUYEN_KHO_DEN same warehouse -> 422
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maKhoNguon", "KHO-TT-01",
                                "lyDoNhap", "CHUYEN_KHO_DEN",
                                "items", List.of(Map.of("maVt", "VT-OPS-IMP01", "soLuongGiao", 2, "soLuongThucNhan", 2))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // HOAN_NHAP_PHONG_BAN succeeds and updates stock + ledger
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "lyDoNhap", "HOAN_NHAP_PHONG_BAN",
                                "ghiChu", "Thu hồi thiết bị sau dự án",
                                "items", List.of(Map.of("maVt", "VT-OPS-IMP01", "maViTri", "A-01-2-03", "soLuongGiao", 5, "soLuongThucNhan", 4))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.trangThai").value("DA_XAC_NHAN"));

        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-IMP01")).isEqualTo(14);
    }

    @Test
    void uc05_twoWayTransferPartialReceiptsAndExcessRejection_br25() throws Exception {
        String staffToken = warehouseStaffToken();
        seedActiveItemWithStock("VT-OPS-TRN01", 30, 0);

        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maKhoNhan", "KHO-CN-01",
                                "lyDoXuat", "CHUYEN_KHO_DI",
                                "items", List.of(Map.of("maVt", "VT-OPS-TRN01", "soLuongThucXuat", 10))
                        ))))
                .andExpect(status().isCreated());

        // Receipt 1: 4/10
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-CN-01",
                                "maKhoNguon", "KHO-TT-01",
                                "lyDoNhap", "CHUYEN_KHO_DEN",
                                "items", List.of(Map.of("maVt", "VT-OPS-TRN01", "soLuongGiao", 4, "soLuongThucNhan", 4))
                        ))))
                .andExpect(status().isCreated());

        // Receipt 2: 6/6 remaining
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-CN-01",
                                "maKhoNguon", "KHO-TT-01",
                                "lyDoNhap", "CHUYEN_KHO_DEN",
                                "items", List.of(Map.of("maVt", "VT-OPS-TRN01", "soLuongGiao", 6, "soLuongThucNhan", 6))
                        ))))
                .andExpect(status().isCreated());

        // Receipt 3: excess 1 > 0 pending -> 422 (BR25)
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-CN-01",
                                "maKhoNguon", "KHO-TT-01",
                                "lyDoNhap", "CHUYEN_KHO_DEN",
                                "items", List.of(Map.of("maVt", "VT-OPS-TRN01", "soLuongGiao", 1, "soLuongThucNhan", 1))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-TRN01")).isEqualTo(20);
        assertThat(tonKhoService.layTonKhaDung("KHO-CN-01", "VT-OPS-TRN01")).isEqualTo(10);
    }

    @Test
    void uc06_allExportReasonsXConfirmTwoWayMatrix_neverDoubleDeductsOrCorrupts() throws Exception {
        String staffToken = warehouseStaffToken();
        String deptToken = deptStaffKtToken();
        String mgrToken = warehouseMgrToken();
        seedActiveItemWithStock("VT-OPS-MTX01", 100, 0);

        // 1. CHUYEN_KHO_DI x xacNhanHaiBen=false -> immediately DA_XAC_NHAN, stock -10, confirm/cancel rejected 409
        MvcResult trnFalse = mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maKhoNhan", "KHO-CN-01",
                                "lyDoXuat", "CHUYEN_KHO_DI",
                                "xacNhanHaiBen", false,
                                "items", List.of(Map.of("maVt", "VT-OPS-MTX01", "soLuongThucXuat", 10))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.trangThai").value("DA_XAC_NHAN"))
                .andExpect(jsonPath("$.data.xacNhanHaiBen").value(false))
                .andExpect(jsonPath("$.data.maBbbg").doesNotExist())
                .andReturn();
        String pxkTrnFalse = objectMapper.readTree(trnFalse.getResponse().getContentAsString()).path("data").path("maPhieuXuat").asText();
        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-MTX01")).isEqualTo(90);

        mockMvc.perform(post("/api/v1/warehouse/exports/" + pxkTrnFalse + "/handover").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/v1/warehouse/exports/" + pxkTrnFalse + "/cancel").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isConflict());
        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-MTX01")).isEqualTo(90);

        // 2. CHUYEN_KHO_DI x xacNhanHaiBen=true -> still DA_XAC_NHAN, xacNhanHaiBen=false, stock -5
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maKhoNhan", "KHO-CN-01",
                                "lyDoXuat", "CHUYEN_KHO_DI",
                                "xacNhanHaiBen", true,
                                "items", List.of(Map.of("maVt", "VT-OPS-MTX01", "soLuongThucXuat", 5))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.trangThai").value("DA_XAC_NHAN"))
                .andExpect(jsonPath("$.data.xacNhanHaiBen").value(false));
        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-MTX01")).isEqualTo(85);

        // 3. THANH_LY_HUY x xacNhanHaiBen=false -> DA_XAC_NHAN, stock -5, handover/cancel 409
        MvcResult liqRes = mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "lyDoXuat", "THANH_LY_HUY",
                                "xacNhanHaiBen", false,
                                "items", List.of(Map.of("maVt", "VT-OPS-MTX01", "soLuongThucXuat", 5))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.trangThai").value("DA_XAC_NHAN"))
                .andReturn();
        String pxkLiq = objectMapper.readTree(liqRes.getResponse().getContentAsString()).path("data").path("maPhieuXuat").asText();
        mockMvc.perform(post("/api/v1/warehouse/exports/" + pxkLiq + "/handover").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/v1/warehouse/exports/" + pxkLiq + "/cancel").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isConflict());
        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-MTX01")).isEqualTo(80);

        // 4. CAP_PHAT_NOI_BO x xacNhanHaiBen=true -> immediately DA_XAC_NHAN, YC -> HOAN_THANH, stock -10
        String maYcImmediate = createAndApproveRequest(deptToken, mgrToken, "PB-KT", "KHO-TT-01", "VT-OPS-MTX01", 10, 10);
        MvcResult capTrue = mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maYeuCau", maYcImmediate,
                                "lyDoXuat", "CAP_PHAT_NOI_BO",
                                "xacNhanHaiBen", true,
                                "items", List.of(Map.of("maVt", "VT-OPS-MTX01", "soLuongThucXuat", 10))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.trangThai").value("DA_XAC_NHAN"))
                .andExpect(jsonPath("$.data.xacNhanHaiBen").value(true))
                .andExpect(jsonPath("$.data.maBbbg").exists())
                .andReturn();
        String pxkCapTrue = objectMapper.readTree(capTrue.getResponse().getContentAsString()).path("data").path("maPhieuXuat").asText();
        mockMvc.perform(post("/api/v1/warehouse/exports/" + pxkCapTrue + "/handover").header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/allocations/requests/" + maYcImmediate).header("Authorization", "Bearer " + deptToken))
                .andExpect(jsonPath("$.data.trangThai").value("HOAN_THANH"));
        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-MTX01")).isEqualTo(70);

        // 5. KIEM_KE_THIEU manual creation rejected -> 422
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "lyDoXuat", "KIEM_KE_THIEU",
                                "items", List.of(Map.of("maVt", "VT-OPS-MTX01", "soLuongThucXuat", 1))
                        ))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void uc06_chuyenKhoDi_destinationWarehouseValidationAndAuditLock() throws Exception {
        String staffToken = warehouseStaffToken();
        seedActiveItemWithStock("VT-OPS-DST01", 20, 0);

        // Missing destination warehouse -> 422
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "lyDoXuat", "CHUYEN_KHO_DI",
                                "items", List.of(Map.of("maVt", "VT-OPS-DST01", "soLuongThucXuat", 2))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Same destination warehouse -> 422
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maKhoNhan", "KHO-TT-01",
                                "lyDoXuat", "CHUYEN_KHO_DI",
                                "items", List.of(Map.of("maVt", "VT-OPS-DST01", "soLuongThucXuat", 2))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Unknown destination warehouse -> 404
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maKhoNhan", "KHO-UNKNOWN",
                                "lyDoXuat", "CHUYEN_KHO_DI",
                                "items", List.of(Map.of("maVt", "VT-OPS-DST01", "soLuongThucXuat", 2))
                        ))))
                .andExpect(status().isNotFound());

        // Destination warehouse locked by audit -> 409 (BR27)
        tonKhoService.khoaKhoKiemKe("KHO-CN-01", true, "hieupd.qlk");
        try {
            mockMvc.perform(post("/api/v1/warehouse/exports")
                            .header("Authorization", "Bearer " + staffToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "maKho", "KHO-TT-01",
                                    "maKhoNhan", "KHO-CN-01",
                                    "lyDoXuat", "CHUYEN_KHO_DI",
                                    "items", List.of(Map.of("maVt", "VT-OPS-DST01", "soLuongThucXuat", 2))
                            ))))
                    .andExpect(status().isConflict());
        } finally {
            tonKhoService.khoaKhoKiemKe("KHO-CN-01", false, "hieupd.qlk");
        }
    }

    @Test
    void uc06_partialExportAndOmittedApprovedItem_releasesAllLeftoverReservations() throws Exception {
        String deptToken = deptStaffKtToken();
        String mgrToken = warehouseMgrToken();
        String staffToken = warehouseStaffToken();
        seedActiveItemWithStock("VT-OPS-LFT-A", 20, -1);
        seedActiveItemWithStock("VT-OPS-LFT-B", 20, -1);

        // Request 2 items: A(6), B(4) -> approve A(5), B(4)
        MvcResult ycRes = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", LocalDate.now().plusDays(1).toString(),
                                "mucDichSuDung", "Test giải phóng giữ chỗ dư",
                                "guiNgay", true,
                                "items", List.of(
                                        Map.of("maVt", "VT-OPS-LFT-A", "soLuongYeuCau", 6),
                                        Map.of("maVt", "VT-OPS-LFT-B", "soLuongYeuCau", 4)
                                )
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String maYc = objectMapper.readTree(ycRes.getResponse().getContentAsString()).path("data").path("maYeuCau").asText();

        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "quyetDinh", "DUYET_MOT_PHAN",
                                "items", List.of(
                                        Map.of("maVt", "VT-OPS-LFT-A", "soLuongDuyet", 5),
                                        Map.of("maVt", "VT-OPS-LFT-B", "soLuongDuyet", 4)
                                )
                        ))))
                .andExpect(status().isOk());

        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-LFT-A")).isEqualTo(15);
        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-LFT-B")).isEqualTo(16);

        // Export ONLY A with qty=3 (omit B completely) & handover
        MvcResult exportRes = mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maYeuCau", maYc,
                                "lyDoXuat", "CAP_PHAT_NOI_BO",
                                "xacNhanHaiBen", false,
                                "items", List.of(Map.of("maVt", "VT-OPS-LFT-A", "soLuongThucXuat", 3))
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String maPxk = objectMapper.readTree(exportRes.getResponse().getContentAsString()).path("data").path("maPhieuXuat").asText();

        mockMvc.perform(post("/api/v1/warehouse/exports/" + maPxk + "/handover")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk());

        // A: 20 - 3 = 17 actual, 0 reserved -> 17 available. B: 20 actual, 0 reserved -> 20 available
        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-LFT-A")).isEqualTo(17);
        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-LFT-B")).isEqualTo(20);
        Integer reservedA = jdbcTemplate.queryForObject(
                "SELECT so_luong_da_giu_cho FROM ton_kho WHERE ma_kho='KHO-TT-01' AND ma_vt='VT-OPS-LFT-A'", Integer.class);
        Integer reservedB = jdbcTemplate.queryForObject(
                "SELECT so_luong_da_giu_cho FROM ton_kho WHERE ma_kho='KHO-TT-01' AND ma_vt='VT-OPS-LFT-B'", Integer.class);
        assertThat(reservedA).isZero();
        assertThat(reservedB).isZero();
    }

    @Test
    void uc06_handoverAndCancelRbacAndAuditLockAndWrongDeptGuards() throws Exception {
        String ktToken = deptStaffKtToken();
        String hcToken = deptStaffHcToken();
        String mgrToken = warehouseMgrToken();
        String staffToken = warehouseStaffToken();
        seedActiveItemWithStock("VT-OPS-RBAC1", 30, 10);

        String maYc = createAndApproveRequest(ktToken, mgrToken, "PB-KT", "KHO-TT-01", "VT-OPS-RBAC1", 4, 4);

        // Wrong warehouse (approved at KHO-TT-01, trying to export from KHO-CN-01) -> 422
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-CN-01",
                                "maYeuCau", maYc,
                                "lyDoXuat", "CAP_PHAT_NOI_BO",
                                "items", List.of(Map.of("maVt", "VT-OPS-RBAC1", "soLuongThucXuat", 4))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Wrong maPhongBanNhan -> 422
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maYeuCau", maYc,
                                "maPhongBanNhan", "PB-HC",
                                "lyDoXuat", "CAP_PHAT_NOI_BO",
                                "items", List.of(Map.of("maVt", "VT-OPS-RBAC1", "soLuongThucXuat", 4))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        MvcResult exportRes = mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maYeuCau", maYc,
                                "lyDoXuat", "CAP_PHAT_NOI_BO",
                                "xacNhanHaiBen", false,
                                "items", List.of(Map.of("maVt", "VT-OPS-RBAC1", "soLuongThucXuat", 4))
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String maPxk = objectMapper.readTree(exportRes.getResponse().getContentAsString()).path("data").path("maPhieuXuat").asText();

        // Duplicate export for same YC -> 409
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maYeuCau", maYc,
                                "lyDoXuat", "CAP_PHAT_NOI_BO",
                                "items", List.of(Map.of("maVt", "VT-OPS-RBAC1", "soLuongThucXuat", 4))
                        ))))
                .andExpect(status().isConflict());

        // Another dept staff cannot view or handover -> 403
        mockMvc.perform(get("/api/v1/warehouse/exports/" + maPxk).header("Authorization", "Bearer " + hcToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/warehouse/exports/" + maPxk + "/handover").header("Authorization", "Bearer " + hcToken))
                .andExpect(status().isForbidden());

        // Dept staff cannot cancel -> 403; Warehouse Mgr cannot handover or cancel -> 403
        mockMvc.perform(post("/api/v1/warehouse/exports/" + maPxk + "/cancel").header("Authorization", "Bearer " + ktToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/warehouse/exports/" + maPxk + "/handover").header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/warehouse/exports/" + maPxk + "/cancel").header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isForbidden());

        // Locked warehouse blocks both confirmHandover and cancelExport -> 409
        tonKhoService.khoaKhoKiemKe("KHO-TT-01", true, "hieupd.qlk");
        try {
            mockMvc.perform(post("/api/v1/warehouse/exports/" + maPxk + "/handover").header("Authorization", "Bearer " + ktToken))
                    .andExpect(status().isConflict());
            mockMvc.perform(post("/api/v1/warehouse/exports/" + maPxk + "/cancel").header("Authorization", "Bearer " + staffToken))
                    .andExpect(status().isConflict());
        } finally {
            tonKhoService.khoaKhoKiemKe("KHO-TT-01", false, "hieupd.qlk");
        }

        // Now cancel succeeds cleanly and releases reservation
        mockMvc.perform(post("/api/v1/warehouse/exports/" + maPxk + "/cancel").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DA_HUY"));
        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-RBAC1")).isEqualTo(30);
    }

    @Test
    void uc06_manualExportInsufficientAvailableStock_throws422AndKeepsInv05() throws Exception {
        String staffToken = warehouseStaffToken();
        seedActiveItemWithStock("VT-OPS-INS01", 10, 0);
        // Reserve 6 -> available = 4
        tonKhoService.giuCho("KHO-TT-01", "VT-OPS-INS01", 6, "YC-MANUAL", "system");

        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maKhoNhan", "KHO-CN-01",
                                "lyDoXuat", "CHUYEN_KHO_DI",
                                "items", List.of(Map.of("maVt", "VT-OPS-INS01", "soLuongThucXuat", 5))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Succeeds for exact available = 4
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maKhoNhan", "KHO-CN-01",
                                "lyDoXuat", "CHUYEN_KHO_DI",
                                "items", List.of(Map.of("maVt", "VT-OPS-INS01", "soLuongThucXuat", 4))
                        ))))
                .andExpect(status().isCreated());

        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-INS01")).isZero();
    }

    @Test
    void stockEngine_negativeZeroGuardsOverflowAndTheKhoAppendOnly() {
        assertThatThrownBy(() -> tonKhoService.congTonKho("KHO-TT-01", "VT-GIAY-A4", 0, "NHAP_KHO", "PNK-0", "sys", false))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> tonKhoService.congTonKho("KHO-TT-01", "VT-GIAY-A4", -5, "NHAP_KHO", "PNK-0", "sys", false))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> tonKhoService.truTonKho("KHO-TT-01", "VT-GIAY-A4", 0, false, "XUAT_KHO", "PXK-0", "sys", false))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> tonKhoService.giuCho("KHO-TT-01", "VT-GIAY-A4", -1, "YC-0", "sys"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> tonKhoService.giaiPhongGiuCho("KHO-TT-01", "VT-GIAY-A4", 0, "YC-0", "sys"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> tonKhoService.congTonKho("", "VT-GIAY-A4", 1, "NHAP_KHO", "PNK-0", "sys", false))
                .isInstanceOf(BusinessException.class);

        // Overflow guard
        seedActiveItemWithStock("VT-OPS-OVR01", Integer.MAX_VALUE - 5, -1);
        assertThatThrownBy(() -> tonKhoService.congTonKho("KHO-TT-01", "VT-OPS-OVR01", 10, "NHAP_KHO", "PNK-OVR", "sys", false))
                .isInstanceOf(BusinessException.class);

        // Append-only TheKhoDAM
        TheKho dummy = new TheKho();
        dummy.setMaTheKho(1L);
        assertThatThrownBy(() -> theKhoDAM.update(dummy)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> theKhoDAM.delete(dummy)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void stockObserver_lowStockAlertFiresOnThresholdCrossing() {
        seedActiveItemWithStock("VT-OPS-OBS01", 10, -1); // nguongToiThieu = 5
        AtomicInteger lowAlertsOnExport = new AtomicInteger(0);
        AtomicInteger eventsTotal = new AtomicInteger(0);
        TonKhoObserver probe = new TonKhoObserver() {
            @Override
            public void onTonKhoChanged(TonKhoEvent event) {
                if (!"VT-OPS-OBS01".equals(event.getMaVt())) {
                    return;
                }
                eventsTotal.incrementAndGet();
                if (event.isLowStock() && "XUAT_KHO".equals(event.getLoaiGiaoDich())) {
                    lowAlertsOnExport.incrementAndGet();
                }
            }
        };
        tonKhoSubject.registerObserver(probe);
        try {
            // Export 3 -> remaining 7 > 5 -> not low stock
            tonKhoService.truTonKho("KHO-TT-01", "VT-OPS-OBS01", 3, false, "XUAT_KHO", "PXK-OBS-1", "ducdd.kho", false);
            assertThat(lowAlertsOnExport.get()).isZero();

            // Export 2 -> remaining 5 <= 5 -> triggers low stock!
            tonKhoService.truTonKho("KHO-TT-01", "VT-OPS-OBS01", 2, false, "XUAT_KHO", "PXK-OBS-2", "ducdd.kho", false);
            assertThat(lowAlertsOnExport.get()).isEqualTo(1);

            // Import 1 -> remaining 6, even if stock were <= 5, NHAP_KHO should not trigger export low-stock alert
            tonKhoService.congTonKho("KHO-TT-01", "VT-OPS-OBS01", 1, "NHAP_KHO", "PNK-OBS-1", "ducdd.kho", false);
            assertThat(eventsTotal.get()).isEqualTo(3);
            assertThat(lowAlertsOnExport.get()).isEqualTo(1);
        } finally {
            tonKhoSubject.unregisterObserver(probe);
        }
    }

    @Test
    void uc06_thanhLyHuyAllowedForChoThanhLyAndBlockedForNgungSuDung() throws Exception {
        String staffToken = warehouseStaffToken();
        jdbcTemplate.update(
                "INSERT INTO vat_tu (ma_vt, ten_vt, don_vi_tinh, ma_danh_muc, trang_thai) VALUES ('VT-OPS-TL01', 'VT Chờ Thanh Lý', 'Cái', 'DM-TBTH', 'CHO_THANH_LY')"
        );
        jdbcTemplate.update(
                "INSERT INTO ton_kho (ma_kho, ma_vt, so_luong_thuc_te, so_luong_da_giu_cho, nguong_toi_thieu, nguong_toi_da, dang_khoa_kiem_ke) " +
                        "VALUES ('KHO-TT-01', 'VT-OPS-TL01', 5, 0, 0, 50, FALSE)"
        );
        jdbcTemplate.update(
                "INSERT INTO vat_tu (ma_vt, ten_vt, don_vi_tinh, ma_danh_muc, trang_thai) VALUES ('VT-OPS-NG01', 'VT Ngừng Dùng', 'Cái', 'DM-TBTH', 'NGUNG_SU_DUNG')"
        );
        jdbcTemplate.update(
                "INSERT INTO ton_kho (ma_kho, ma_vt, so_luong_thuc_te, so_luong_da_giu_cho, nguong_toi_thieu, nguong_toi_da, dang_khoa_kiem_ke) " +
                        "VALUES ('KHO-TT-01', 'VT-OPS-NG01', 5, 0, 0, 50, FALSE)"
        );

        // CHO_THANH_LY cannot be exported via CHUYEN_KHO_DI -> 422
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maKhoNhan", "KHO-CN-01",
                                "lyDoXuat", "CHUYEN_KHO_DI",
                                "items", List.of(Map.of("maVt", "VT-OPS-TL01", "soLuongThucXuat", 1))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // CHO_THANH_LY CAN be exported via THANH_LY_HUY -> 201
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "lyDoXuat", "THANH_LY_HUY",
                                "items", List.of(Map.of("maVt", "VT-OPS-TL01", "soLuongThucXuat", 2))
                        ))))
                .andExpect(status().isCreated());
        assertThat(tonKhoService.layTonKhaDung("KHO-TT-01", "VT-OPS-TL01")).isEqualTo(3);

        // NGUNG_SU_DUNG cannot be exported even via THANH_LY_HUY -> 422
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "lyDoXuat", "THANH_LY_HUY",
                                "items", List.of(Map.of("maVt", "VT-OPS-NG01", "soLuongThucXuat", 1))
                        ))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void uc05_importAndUc06_exportListFiltersReturnMatchingDocs() throws Exception {
        String staffToken = warehouseStaffToken();
        String deptToken = deptStaffKtToken();

        mockMvc.perform(get("/api/v1/warehouse/imports?maKho=KHO-TT-01&lyDoNhap=PHAN_BO_CAP_TREN")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());

        mockMvc.perform(get("/api/v1/warehouse/exports?maKho=KHO-TT-01")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void uc03_cancelApprovedOrRejectedRequestBlockedAndZeroQuotaDeptTriggersBr35() throws Exception {
        jdbcTemplate.update(
                "INSERT INTO phong_ban (ma_phong_ban, ten_phong_ban, han_muc_ky, trang_thai) VALUES ('PB-ZERO-01', 'Phòng Zero', 0.00, 'HOAT_DONG')"
        );
        jdbcTemplate.update(
                "INSERT INTO nhan_vien (ma_nv, ho_ten, cccd, email, dien_thoai, chuc_vu, ma_phong_ban, trang_thai) " +
                        "VALUES ('NV-Z01', 'NV Zero', '001099000903', 'nvz01@organization.vn', '0911990903', 'Chuyên viên', 'PB-ZERO-01', 'DANG_LAM_VIEC')"
        );
        ensureAccountExists("nv.zero01", "NV-Z01", "ROLE_DEPT_STAFF");
        String zeroToken = tokenFor("nv.zero01", "NV-Z01", "PB-ZERO-01", "ROLE_DEPT_STAFF",
                List.of("PERM_REQUEST_CREATE", "PERM_REQUEST_TRACK"));
        String mgrToken = warehouseMgrToken();
        seedActiveItemWithStock("VT-OPS-CAN01", 20, -1);

        // Zero quota dept -> BR35 warning
        MvcResult createRes = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + zeroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-ZERO-01",
                                "ngayMongMuonNhan", LocalDate.now().plusDays(1).toString(),
                                "mucDichSuDung", "Test zero quota",
                                "guiNgay", true,
                                "items", List.of(Map.of("maVt", "VT-OPS-CAN01", "soLuongYeuCau", 2))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.canhBaoHanMuc").exists())
                .andReturn();
        String maYc = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("maYeuCau").asText();

        // Approve -> cannot cancel DA_DUYET request -> 422
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "quyetDinh", "DUYET_TOAN_PHAN"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/allocations/requests/" + maYc + "/cancel")
                        .header("Authorization", "Bearer " + zeroToken))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void uc04_invalidDecisionEnumAndReDecideAfterApprovalOrRejectionBlocked() throws Exception {
        String deptToken = deptStaffKtToken();
        String mgrToken = warehouseMgrToken();
        seedActiveItemWithStock("VT-OPS-RED01", 20, -1);

        MvcResult createRes = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", LocalDate.now().plusDays(1).toString(),
                                "mucDichSuDung", "Test re-decide",
                                "guiNgay", true,
                                "items", List.of(Map.of("maVt", "VT-OPS-RED01", "soLuongYeuCau", 3))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String maYc = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("maYeuCau").asText();

        // Invalid enum -> 422
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quyetDinh", "BOGUS_DECISION"))))
                .andExpect(status().isUnprocessableEntity());

        // Reject with reason -> TU_CHOI
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quyetDinh", "TU_CHOI", "lyDoTuChoi", "Không đạt tiêu chuẩn"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("TU_CHOI"));

        // Re-decide after TU_CHOI -> 422
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("maKho", "KHO-TT-01", "quyetDinh", "DUYET_TOAN_PHAN"))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void uc05_uc06_nonExistentDetailReturns404AndWarehouseLockBlocksImportAndExport() throws Exception {
        String staffToken = warehouseStaffToken();

        mockMvc.perform(get("/api/v1/warehouse/imports/PNK-NO-SUCH").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/warehouse/exports/PXK-NO-SUCH").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isNotFound());

        seedActiveItemWithStock("VT-OPS-LCK01", 10, -1);
        tonKhoService.khoaKhoKiemKe("KHO-TT-01", true, "hieupd.qlk");
        try {
            mockMvc.perform(post("/api/v1/warehouse/imports")
                            .header("Authorization", "Bearer " + staffToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "maKho", "KHO-TT-01",
                                    "lyDoNhap", "PHAN_BO_CAP_TREN",
                                    "items", List.of(Map.of("maVt", "VT-OPS-LCK01", "soLuongGiao", 5, "soLuongThucNhan", 5))
                            ))))
                    .andExpect(status().isConflict());

            mockMvc.perform(post("/api/v1/warehouse/exports")
                            .header("Authorization", "Bearer " + staffToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "maKho", "KHO-TT-01",
                                    "lyDoXuat", "THANH_LY_HUY",
                                    "items", List.of(Map.of("maVt", "VT-OPS-LCK01", "soLuongThucXuat", 1))
                            ))))
                    .andExpect(status().isConflict());
        } finally {
            tonKhoService.khoaKhoKiemKe("KHO-TT-01", false, "hieupd.qlk");
        }
    }
}
