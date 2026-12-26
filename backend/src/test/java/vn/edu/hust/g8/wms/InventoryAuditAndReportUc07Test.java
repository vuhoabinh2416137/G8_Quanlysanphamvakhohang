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

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class InventoryAuditAndReportUc07Test {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String warehouseMgrToken() {
        WmsUserPrincipal p = new WmsUserPrincipal(
                "hieupd.qlk", "", "NV003", "Phạm Duy Hiếu", "PB-KHOVAN",
                false, true, true,
                List.of("ROLE_WAREHOUSE_MGR"),
                List.of("PERM_STOCK_AUDIT", "PERM_REPORT_EXPORT")
        );
        return jwtService.generateToken(p);
    }

    private String warehouseStaffToken() {
        WmsUserPrincipal p = new WmsUserPrincipal(
                "ducdd.kho", "", "NV006", "Đỗ Duy Đức", "PB-KHOVAN",
                false, true, true,
                List.of("ROLE_WAREHOUSE_STAFF"),
                List.of("PERM_NHAP_KHO", "PERM_XUAT_KHO", "PERM_STOCK_AUDIT")
        );
        return jwtService.generateToken(p);
    }

    @Test
    void fullInventoryAuditLifecycleAndReports() throws Exception {
        String mgrToken = warehouseMgrToken();
        String staffToken = warehouseStaffToken();

        // 1. Mở phiên kiểm kê kho KHO-CN-01 (BR26, BR27)
        Map<String, Object> openReq = Map.of(
                "maKho", "KHO-CN-01",
                "thanhVienBanKk", "NV005, NV007",
                "phamVi", "Kiểm kê toàn bộ Kho Chi nhánh Cầu Giấy"
        );

        MvcResult createRes = mockMvc.perform(post("/api/v1/inventory/audits")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(openReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.trangThai").value("DANG_KIEM_DEM"))
                .andReturn();

        JsonNode createRoot = objectMapper.readTree(createRes.getResponse().getContentAsString());
        String maPhien = createRoot.path("data").path("maPhien").asText();
        assertThat(maPhien).startsWith("PKK-");

        // 2. Chặn mở phiên kiểm kê thứ 2 trên cùng kho (BR26 -> 409)
        mockMvc.perform(post("/api/v1/inventory/audits")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(openReq)))
                .andExpect(status().isConflict());

        // 3. Chặn PNK và PXK khi kho đang khóa kiểm kê (BR27 -> 409)
        Map<String, Object> blockedImport = Map.of(
                "maKho", "KHO-CN-01",
                "lyDoNhap", "PHAN_BO_CAP_TREN",
                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongGiao", 5, "soLuongThucNhan", 5))
        );
        mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(blockedImport)))
                .andExpect(status().isConflict());

        Map<String, Object> blockedExport = Map.of(
                "maKho", "KHO-CN-01",
                "lyDoXuat", "THANH_LY_HUY",
                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongThucXuat", 1))
        );
        mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(blockedExport)))
                .andExpect(status().isConflict());

        // 4. Phiếu kiểm đếm mù (blind=true) ẩn số lượng sổ sách & chênh lệch
        MvcResult blindRes = mockMvc.perform(get("/api/v1/inventory/audits/" + maPhien + "?blind=true")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode blindItems = objectMapper.readTree(blindRes.getResponse().getContentAsString())
                .path("data").path("items");
        assertThat(blindItems.size()).isGreaterThanOrEqualTo(2);
        for (JsonNode item : blindItems) {
            assertThat(item.get("soLuongSoSach").isNull()).isTrue();
            assertThat(item.get("chenhLech").isNull()).isTrue();
        }

        // 5. Gửi số liệu có chênh lệch nhưng thiếu lý do -> duyệt phải báo 422 (BR28)
        Map<String, Object> noReasonCounts = Map.of(
                "items", List.of(
                        Map.of("maVt", "VT-GIAY-A4", "soLuongThucTe", 44),
                        Map.of("maVt", "VT-DELL-OPT", "soLuongThucTe", 9)
                )
        );
        mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/counts")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(noReasonCounts)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("CHO_DUYET_KQ"));

        mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/approve")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isUnprocessableEntity());

        // 5b. BR28: Quản lý kho có thể nhập giải trình ngay tại CHO_DUYET_KQ
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/v1/inventory/audits/" + maPhien + "/explanations")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(
                                        Map.of("maVt", "VT-GIAY-A4", "lyDoChenhLech", "Giải trình tạm thời"),
                                        Map.of("maVt", "VT-DELL-OPT", "lyDoChenhLech", "Giải trình tạm thời")
                                )
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].lyDoChenhLech").value("Giải trình tạm thời"));

        // 6. Alt Flow A1: Yêu cầu kiểm đếm lại -> quay về DANG_KIEM_DEM
        mockMvc.perform(post("/api/v1/inventory/audits/" + maPhien + "/recount")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DANG_KIEM_DEM"));

        // 7. Gửi lại số liệu đầy đủ lý do (1 thừa +2, 1 thiếu -1) và phê duyệt -> tự sinh PCB & mở khóa kho
        Map<String, Object> reasonedCounts = Map.of(
                "items", List.of(
                        Map.of("maVt", "VT-GIAY-A4", "soLuongThucTe", 44, "lyDoChenhLech", "Tìm thấy thêm 02 Ram để sót góc kho"),
                        Map.of("maVt", "VT-DELL-OPT", "soLuongThucTe", 9, "lyDoChenhLech", "Thiếu 01 bộ chuyển sang bảo hành chưa ghi sổ")
                )
        );
        mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/counts")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reasonedCounts)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("CHO_DUYET_KQ"));

        MvcResult approveRes = mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/approve")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DA_PHE_DUYET"))
                .andReturn();

        JsonNode approveData = objectMapper.readTree(approveRes.getResponse().getContentAsString()).path("data");
        List<String> pcbCodes = new ArrayList<>();
        approveData.path("phieuCanBangCodes").forEach(n -> pcbCodes.add(n.asText()));
        assertThat(pcbCodes).hasSize(2);
        assertThat(pcbCodes).allMatch(code -> code.startsWith("PCB-"));

        // Kiểm tra tồn kho sau cân bằng & mở khóa kho
        Integer giayQty = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho = 'KHO-CN-01' AND ma_vt = 'VT-GIAY-A4'",
                Integer.class
        );
        Integer dellQty = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho = 'KHO-CN-01' AND ma_vt = 'VT-DELL-OPT'",
                Integer.class
        );
        Boolean lockedAfter = jdbcTemplate.queryForObject(
                "SELECT BOOL_OR(dang_khoa_kiem_ke) FROM ton_kho WHERE ma_kho = 'KHO-CN-01'",
                Boolean.class
        );
        assertThat(giayQty).isEqualTo(44);
        assertThat(dellQty).isEqualTo(9);
        assertThat(lockedAfter).isFalse();

        // 8. Kiểm tra báo cáo XNT bất biến BR41
        MvcResult xntRes = mockMvc.perform(get("/api/v1/reports/xnt")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode xntRows = objectMapper.readTree(xntRes.getResponse().getContentAsString()).path("data");
        assertThat(xntRows.size()).isGreaterThan(0);
        for (JsonNode row : xntRows) {
            int tonDau = row.path("tongTonDau").asInt();
            int nhap = row.path("tongNhap").asInt();
            int xuat = row.path("tongXuat").asInt();
            int tonCuoi = row.path("tongTonCuoi").asInt();
            assertThat(tonCuoi).isEqualTo(tonDau + nhap - xuat);
        }

        // 9. Kiểm tra export CSV có UTF-8 BOM
        MvcResult csvRes = mockMvc.perform(get("/api/v1/reports/xnt/export?format=csv")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("bao-cao-xnt.csv")))
                .andReturn();
        byte[] csvBytes = csvRes.getResponse().getContentAsByteArray();
        assertThat(csvBytes.length).isGreaterThan(10);
        assertThat(csvBytes[0]).isEqualTo((byte) 0xEF);
        assertThat(csvBytes[1]).isEqualTo((byte) 0xBB);
        assertThat(csvBytes[2]).isEqualTo((byte) 0xBF);
        String csvText = new String(csvBytes, StandardCharsets.UTF_8);
        assertThat(csvText).contains("Mã kho,Tên kho,Mã vật tư");

        // 10. Kiểm tra các báo cáo phụ
        mockMvc.perform(get("/api/v1/reports/stock-cards?maKho=KHO-CN-01")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());

        mockMvc.perform(get("/api/v1/reports/low-stock")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());

        mockMvc.perform(get("/api/v1/reports/allocations-by-dept")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());

        // 11. Kiểm tra export XLSX (header ZIP PK 0x50 0x4B) cho XNT, Phòng ban và Kiểm kê
        MvcResult xntXlsx = mockMvc.perform(get("/api/v1/reports/xnt/export?format=xlsx")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xlsx")))
                .andReturn();
        byte[] xntBytes = xntXlsx.getResponse().getContentAsByteArray();
        assertThat(xntBytes.length).isGreaterThan(100);
        assertThat(xntBytes[0]).isEqualTo((byte) 0x50);
        assertThat(xntBytes[1]).isEqualTo((byte) 0x4B);

        MvcResult deptXlsx = mockMvc.perform(get("/api/v1/reports/allocations-by-dept/export?format=xlsx")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(deptXlsx.getResponse().getContentAsByteArray()[0]).isEqualTo((byte) 0x50);

        // 12. Alt Flow A2: Mở phiên kiểm kê rồi hủy (DA_HUY) -> mở khóa kho
        MvcResult cancelAuditRes = mockMvc.perform(post("/api/v1/inventory/audits")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-CN-01",
                                "phamVi", "Phiên kiểm kê thử nghiệm để hủy"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String maPhienCancel = objectMapper.readTree(cancelAuditRes.getResponse().getContentAsString())
                .path("data").path("maPhien").asText();

        mockMvc.perform(post("/api/v1/inventory/audits/" + maPhienCancel + "/cancel")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DA_HUY"));

        Boolean unlockedAfterCancel = jdbcTemplate.queryForObject(
                "SELECT BOOL_OR(dang_khoa_kiem_ke) FROM ton_kho WHERE ma_kho = 'KHO-CN-01'",
                Boolean.class
        );
        assertThat(unlockedAfterCancel).isFalse();
    }
}
