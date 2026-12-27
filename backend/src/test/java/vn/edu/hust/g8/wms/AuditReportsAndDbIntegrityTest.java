package vn.edu.hust.g8.wms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import vn.edu.hust.g8.wms.dm.dam.PhienKiemKeDAM;
import vn.edu.hust.g8.wms.foundation.XlsxExportHelper;
import vn.edu.hust.g8.wms.pa.security.JwtService;
import vn.edu.hust.g8.wms.pa.security.WmsUserPrincipal;
import vn.edu.hust.g8.wms.pd.danhmuc.TonKhoService;
import vn.edu.hust.g8.wms.pd.kiemkebaocao.PhienKiemKe;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuditReportsAndDbIntegrityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PhienKiemKeDAM phienKiemKeDAM;

    @Autowired
    private TonKhoService tonKhoService;

    private String warehouseMgrToken() {
        WmsUserPrincipal p = new WmsUserPrincipal(
                "hieupd.qlk", "", "NV003", "Phạm Duy Hiếu", "PB-KHOVAN",
                false, true, true,
                List.of("ROLE_WAREHOUSE_MGR"),
                List.of("PERM_CATALOG_MANAGE", "PERM_ITEM_MANAGE", "PERM_REQUEST_APPROVE", "PERM_STOCK_AUDIT", "PERM_REPORT_EXPORT")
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

    private String deptStaffToken() {
        WmsUserPrincipal p = new WmsUserPrincipal(
                "hieulc.kt", "", "NV002", "Lý Công Hiếu", "PB-KT",
                false, true, true,
                List.of("ROLE_DEPT_STAFF"),
                List.of("PERM_REQUEST_CREATE", "PERM_REQUEST_TRACK")
        );
        return jwtService.generateToken(p);
    }

    private Map<String, Document> parseAndValidateXlsx(byte[] xlsxBytes) throws Exception {
        assertThat(xlsxBytes).isNotNull();
        assertThat(xlsxBytes.length).isGreaterThan(100);
        assertThat(xlsxBytes[0]).isEqualTo((byte) 0x50);
        assertThat(xlsxBytes[1]).isEqualTo((byte) 0x4B);

        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

        Map<String, Document> entries = new LinkedHashMap<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(xlsxBytes), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                byte[] entryBytes = zis.readAllBytes();
                DocumentBuilder builder = dbf.newDocumentBuilder();
                Document doc = builder.parse(new ByteArrayInputStream(entryBytes));
                entries.put(entry.getName(), doc);
            }
        }
        assertThat(entries.keySet()).containsExactlyInAnyOrder(
                "[Content_Types].xml",
                "_rels/.rels",
                "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels",
                "xl/styles.xml",
                "xl/worksheets/sheet1.xml"
        );
        return entries;
    }

    private String openAudit(String maKho, boolean batDauNgay) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/inventory/audits")
                        .header("Authorization", "Bearer " + warehouseMgrToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", maKho,
                                "thanhVienBanKk", "NV006, NV007",
                                "phamVi", "Kiểm thử UC07 trên " + maKho,
                                "batDauNgay", batDauNgay
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("maPhien").asText();
    }

    private void cancelAuditIfActive(String maPhien) {
        if (maPhien == null) {
            return;
        }
        try {
            String status = jdbcTemplate.queryForObject(
                    "SELECT trang_thai FROM phien_kiem_ke WHERE ma_phien = ?",
                    String.class, maPhien
            );
            if ("CHO_DUYET_KQ".equals(status)) {
                mockMvc.perform(post("/api/v1/inventory/audits/" + maPhien + "/recount")
                        .header("Authorization", "Bearer " + warehouseMgrToken()));
                status = "DANG_KIEM_DEM";
            }
            if ("MOI_TAO".equals(status) || "DANG_KIEM_DEM".equals(status)) {
                mockMvc.perform(post("/api/v1/inventory/audits/" + maPhien + "/cancel")
                        .header("Authorization", "Bearer " + warehouseMgrToken()));
            }
        } catch (Exception ignored) {
        }
    }

    @Test
    @Order(1)
    void dbSchemaParity_all23Tables2Views10IndexesAndPostgresMatch() throws Exception {
        List<String> expectedTables = List.of(
                "phong_ban", "nhan_vien", "tai_khoan", "vai_tro", "quyen",
                "tai_khoan_vai_tro", "vai_tro_quyen", "nhat_ky_kiem_toan",
                "danh_muc", "vat_tu", "kho", "vi_tri_kho", "ton_kho", "the_kho",
                "yeu_cau_cap_phat", "chi_tiet_yeu_cau", "lich_su_phe_duyet",
                "phien_kiem_ke", "muc_kiem_ke",
                "phieu_nhap_kho", "muc_nhap_kho", "phieu_xuat_kho", "muc_xuat_kho"
        );
        List<String> actualTables = jdbcTemplate.queryForList(
                "SELECT LOWER(table_name) FROM information_schema.tables WHERE LOWER(table_schema) = 'public' AND UPPER(table_type) = 'BASE TABLE'",
                String.class
        );
        assertThat(actualTables).containsExactlyInAnyOrderElementsOf(expectedTables);

        List<String> actualViews = jdbcTemplate.queryForList(
                "SELECT LOWER(table_name) FROM information_schema.tables WHERE LOWER(table_schema) = 'public' AND UPPER(table_type) = 'VIEW'",
                String.class
        );
        assertThat(actualViews).containsExactlyInAnyOrder("v_canh_bao_ton_kho", "v_bao_cao_xnt");

        List<String> expectedIndexes = List.of(
                "idx_vat_tu_danh_muc", "idx_vat_tu_trang_thai", "idx_ton_kho_thuc_te",
                "idx_yeu_cau_trang_thai", "idx_yeu_cau_phong_ban", "idx_the_kho_thoi_diem",
                "idx_pnk_ngay_nhap", "idx_pxk_ngay_xuat", "idx_audit_log_thoi_diem",
                "idx_pkk_kho_trang_thai"
        );
        List<String> actualIndexes = jdbcTemplate.queryForList(
                "SELECT LOWER(index_name) FROM information_schema.indexes WHERE LOWER(table_schema) = 'public'",
                String.class
        );
        assertThat(actualIndexes).containsAll(expectedIndexes);

        // Kiểm tra cột quan trọng ma_kho_duyet và cột tính tự động chenh_lech
        Integer maKhoDuyetCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE LOWER(table_schema) = 'public' AND LOWER(table_name) = 'yeu_cau_cap_phat' AND LOWER(column_name) = 'ma_kho_duyet'",
                Integer.class
        );
        assertThat(maKhoDuyetCount).isEqualTo(1);

        // Kiểm tra đồng bộ nội dung file PostgreSQL schema.sql / seed-data.sql với bản H2
        Path repoRoot = Path.of("..").toAbsolutePath().normalize();
        String pgSchema = Files.readString(repoRoot.resolve("database/schema.sql"), StandardCharsets.UTF_8);
        String h2Schema = Files.readString(repoRoot.resolve("backend/src/main/resources/db/schema-h2.sql"), StandardCharsets.UTF_8);
        for (String tbl : expectedTables) {
            assertThat(pgSchema).contains("CREATE TABLE " + tbl);
            assertThat(h2Schema).contains("CREATE TABLE " + tbl);
        }
        for (String idx : expectedIndexes) {
            assertThat(pgSchema).contains(idx);
            assertThat(h2Schema).contains(idx);
        }
        assertThat(pgSchema).contains("v_canh_bao_ton_kho").contains("v_bao_cao_xnt").contains("ma_kho_duyet");
        assertThat(h2Schema).contains("v_canh_bao_ton_kho").contains("v_bao_cao_xnt").contains("ma_kho_duyet");

        // Kiểm tra tất cả câu lệnh INSERT giữa database/seed-data.sql và seed-h2.sql đồng nhất 100%
        List<String> pgInserts = Files.readAllLines(repoRoot.resolve("database/seed-data.sql"), StandardCharsets.UTF_8)
                .stream().filter(l -> !l.isBlank() && !l.stripLeading().startsWith("--")).toList();
        List<String> h2Inserts = Files.readAllLines(repoRoot.resolve("backend/src/main/resources/db/seed-h2.sql"), StandardCharsets.UTF_8)
                .stream().filter(l -> !l.isBlank() && !l.stripLeading().startsWith("--")).toList();
        assertThat(h2Inserts).isEqualTo(pgInserts);
    }

    @Test
    @Order(2)
    void dbSeedInvariants_stockMatchesLedgerReservationsXntAndAuditItems() {
        // 1. INV-04 & INV-05 trên mọi dòng ton_kho
        Integer invalidThreshold = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ton_kho WHERE nguong_toi_thieu < 0 OR nguong_toi_thieu >= nguong_toi_da",
                Integer.class
        );
        Integer invalidReserved = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ton_kho WHERE so_luong_thuc_te < 0 OR so_luong_da_giu_cho < 0 OR so_luong_thuc_te < so_luong_da_giu_cho",
                Integer.class
        );
        assertThat(invalidThreshold).isZero();
        assertThat(invalidReserved).isZero();

        // 2. Tồn kho thực tế khớp bản ghi thẻ kho mới nhất cho các cặp có sổ cái
        List<Map<String, Object>> ledgerCheck = jdbcTemplate.queryForList("""
                SELECT tk.ma_kho, tk.ma_vt, tk.so_luong_thuc_te,
                       (SELECT l.ton_sau_giao_dich FROM the_kho l
                        WHERE l.ma_kho = tk.ma_kho AND l.ma_vt = tk.ma_vt
                        ORDER BY l.thoi_diem DESC, l.ma_the_kho DESC LIMIT 1) AS latest_ledger
                FROM ton_kho tk
                WHERE EXISTS (SELECT 1 FROM the_kho l WHERE l.ma_kho = tk.ma_kho AND l.ma_vt = tk.ma_vt)
                """);
        assertThat(ledgerCheck).hasSize(3);
        for (Map<String, Object> row : ledgerCheck) {
            assertThat(((Number) row.get("so_luong_thuc_te")).intValue())
                    .isEqualTo(((Number) row.get("latest_ledger")).intValue());
        }

        // 3. INV-06: muc_kiem_ke.chenh_lech = so_luong_thuc_te - so_luong_so_sach
        Integer badDelta = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM muc_kiem_ke WHERE chenh_lech <> (so_luong_thuc_te - so_luong_so_sach)",
                Integer.class
        );
        assertThat(badDelta).isZero();

        // 4. INV-07 / BR41: v_bao_cao_xnt cân đối
        Integer badXnt = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM v_bao_cao_xnt WHERE tong_ton_cuoi <> (tong_ton_dau + tong_nhap - tong_xuat)",
                Integer.class
        );
        assertThat(badXnt).isZero();

        // 5. v_canh_bao_ton_kho khớp đúng VT-MUC-HP85A tại KHO-TT-01 (2 <= 3)
        List<Map<String, Object>> alerts = jdbcTemplate.queryForList("SELECT ma_kho, ma_vt FROM v_canh_bao_ton_kho");
        assertThat(alerts).hasSize(1);
        assertThat(alerts.get(0)).containsEntry("MA_KHO", "KHO-TT-01").containsEntry("MA_VT", "VT-MUC-HP85A");
    }

    @Test
    void abstractDam_sqlConstraintViolationTranslatesToDataIntegrityViolationAndNoLeak() {
        // Thử chèn bản ghi vi phạm FK (ma_kho không tồn tại) qua PhienKiemKeDAM -> phải ném DataIntegrityViolationException (409) thay vì 500
        PhienKiemKe invalid = new PhienKiemKe();
        invalid.setMaPhien("PKK-INVALID-FK-01");
        invalid.setMaKho("KHO-KHONG-TON-TAI");
        invalid.setTruongBanKk("NV003");
        invalid.setNgayBatDau(LocalDateTime.now());
        invalid.setTrangThai("MOI_TAO");

        assertThatThrownBy(() -> phienKiemKeDAM.add(invalid))
                .isInstanceOf(DataIntegrityViolationException.class);

        // Lặp lại nhiều lần truy vấn để chắc chắn không rò rỉ JDBC connection từ pool
        for (int i = 0; i < 30; i++) {
            assertThat(phienKiemKeDAM.existsKho("KHO-TT-01")).isTrue();
        }
    }

    @Test
    void blindCountEnforcement_warehouseStaffCannotBypassWithBlindFalse() throws Exception {
        String maPhien = openAudit("KHO-CN-01", true);
        try {
            // ROLE_WAREHOUSE_STAFF truyền ?blind=false hoặc bỏ trống -> vẫn bị cưỡng chế ẩn sổ sách
            for (String query : List.of("", "?blind=false", "?blind=true")) {
                MvcResult staffRes = mockMvc.perform(get("/api/v1/inventory/audits/" + maPhien + query)
                                .header("Authorization", "Bearer " + warehouseStaffToken()))
                        .andExpect(status().isOk())
                        .andReturn();
                JsonNode items = objectMapper.readTree(staffRes.getResponse().getContentAsString())
                        .path("data").path("items");
                assertThat(items.size()).isGreaterThanOrEqualTo(2);
                for (JsonNode item : items) {
                    assertThat(item.path("soLuongSoSach").isNull()).isTrue();
                    assertThat(item.path("chenhLech").isNull()).isTrue();
                    assertThat(item.path("loaiChenhLech").isNull()).isTrue();
                }
            }

            // ROLE_WAREHOUSE_MGR với ?blind=false vẫn xem được sổ sách; với ?blind=true thì ẩn
            MvcResult mgrVisible = mockMvc.perform(get("/api/v1/inventory/audits/" + maPhien + "?blind=false")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode mgrItems = objectMapper.readTree(mgrVisible.getResponse().getContentAsString())
                    .path("data").path("items");
            assertThat(mgrItems.get(0).path("soLuongSoSach").isNull()).isFalse();

            MvcResult mgrBlind = mockMvc.perform(get("/api/v1/inventory/audits/" + maPhien + "?blind=true")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isOk())
                    .andReturn();
            assertThat(objectMapper.readTree(mgrBlind.getResponse().getContentAsString())
                    .path("data").path("items").get(0).path("soLuongSoSach").isNull()).isTrue();
        } finally {
            cancelAuditIfActive(maPhien);
        }
    }

    @Test
    void createAuditDeferredStart_moiTaoDoesNotLockWarehouseUntilStartAudit() throws Exception {
        String maPhien = openAudit("KHO-CN-01", false);
        try {
            mockMvc.perform(get("/api/v1/inventory/audits/" + maPhien)
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.trangThai").value("MOI_TAO"))
                    .andExpect(jsonPath("$.data.items").isEmpty());

            // Ở MOI_TAO kho chưa bị khóa (BR27 chỉ khóa khi bắt đầu kiểm đếm)
            assertThat(tonKhoService.isKhoLocked("KHO-CN-01")).isFalse();

            // Nhập thêm 3 Ram giấy vào KHO-CN-01 khi phiên vẫn ở MOI_TAO -> thành công 201
            Integer beforeQty = jdbcTemplate.queryForObject(
                    "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho = 'KHO-CN-01' AND ma_vt = 'VT-GIAY-A4'",
                    Integer.class
            );
            mockMvc.perform(post("/api/v1/warehouse/imports")
                            .header("Authorization", "Bearer " + warehouseStaffToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "maKho", "KHO-CN-01",
                                    "lyDoNhap", "PHAN_BO_CAP_TREN",
                                    "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongGiao", 3, "soLuongThucNhan", 3))
                            ))))
                    .andExpect(status().isCreated());

            // Khi gọi /start -> snapshot chụp đúng số lượng mới (beforeQty + 3) và khóa kho
            mockMvc.perform(post("/api/v1/inventory/audits/" + maPhien + "/start")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.trangThai").value("DANG_KIEM_DEM"));

            assertThat(tonKhoService.isKhoLocked("KHO-CN-01")).isTrue();
            Integer snapQty = jdbcTemplate.queryForObject(
                    "SELECT so_luong_so_sach FROM muc_kiem_ke WHERE ma_phien = ? AND ma_vt = 'VT-GIAY-A4'",
                    Integer.class, maPhien
            );
            assertThat(snapQty).isEqualTo(beforeQty + 3);

            // Sau khi start -> giao dịch kho bị chặn 409
            mockMvc.perform(post("/api/v1/warehouse/imports")
                            .header("Authorization", "Bearer " + warehouseStaffToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "maKho", "KHO-CN-01",
                                    "lyDoNhap", "PHAN_BO_CAP_TREN",
                                    "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongGiao", 1, "soLuongThucNhan", 1))
                            ))))
                    .andExpect(status().isConflict());
        } finally {
            cancelAuditIfActive(maPhien);
        }
    }

    @Test
    void createAuditOnEmptyWarehouse_locksViaSessionAndBlocksImportsUntilCancelled() throws Exception {
        String emptyKho = "KHO-EMPTY-01";
        jdbcTemplate.update(
                "INSERT INTO kho (ma_kho, ten_kho, dia_chi, so_dien_thoai, ma_quan_ly) VALUES (?, 'Kho Rỗng Test', 'Hà Nội', '024-0000', 'NV003')",
                emptyKho
        );
        String maPhien = openAudit(emptyKho, true);
        try {
            assertThat(tonKhoService.isKhoLocked(emptyKho)).isTrue();
            mockMvc.perform(post("/api/v1/warehouse/imports")
                            .header("Authorization", "Bearer " + warehouseStaffToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "maKho", emptyKho,
                                    "lyDoNhap", "PHAN_BO_CAP_TREN",
                                    "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongGiao", 5, "soLuongThucNhan", 5))
                            ))))
                    .andExpect(status().isConflict());
        } finally {
            cancelAuditIfActive(maPhien);
        }
        assertThat(tonKhoService.isKhoLocked(emptyKho)).isFalse();
        jdbcTemplate.update("DELETE FROM phien_kiem_ke WHERE ma_kho = ?", emptyKho);
        jdbcTemplate.update("DELETE FROM kho WHERE ma_kho = ?", emptyKho);
    }

    @Test
    void submitCountsAndExplanations_rejectsDuplicatesInvalidInputsAndWhitespaceReasons() throws Exception {
        String maPhien = openAudit("KHO-CN-01", true);
        try {
            // Trùng mã vật tư -> 400
            mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/counts")
                            .header("Authorization", "Bearer " + warehouseStaffToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "items", List.of(
                                            Map.of("maVt", "VT-GIAY-A4", "soLuongThucTe", 40),
                                            Map.of("maVt", "VT-GIAY-A4", "soLuongThucTe", 41)
                                    )
                            ))))
                    .andExpect(status().isBadRequest());

            // Số lượng âm -> 400
            mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/counts")
                            .header("Authorization", "Bearer " + warehouseStaffToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongThucTe", -1))
                            ))))
                    .andExpect(status().isBadRequest());

            // Mã VT không nằm trong phiên -> 400
            mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/counts")
                            .header("Authorization", "Bearer " + warehouseStaffToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "items", List.of(Map.of("maVt", "VT-MUC-HP85A", "soLuongThucTe", 5))
                            ))))
                    .andExpect(status().isBadRequest());

            // Gửi chênh lệch kèm lý do toàn khoảng trắng -> approve phải từ chối 422 (BR28)
            mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/counts")
                            .header("Authorization", "Bearer " + warehouseStaffToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongThucTe", 40, "lyDoChenhLech", "    "))
                            ))))
                    .andExpect(status().isOk());

            mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/approve")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isUnprocessableEntity());

            // updateExplanations trùng maVt -> 400
            mockMvc.perform(patch("/api/v1/inventory/audits/" + maPhien + "/explanations")
                            .header("Authorization", "Bearer " + warehouseMgrToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "items", List.of(
                                            Map.of("maVt", "VT-GIAY-A4", "lyDoChenhLech", "Lý do 1"),
                                            Map.of("maVt", "VT-GIAY-A4", "lyDoChenhLech", "Lý do 2")
                                    )
                            ))))
                    .andExpect(status().isBadRequest());

            // Đếm lại rồi hủy để dọn dẹp sạch
            mockMvc.perform(post("/api/v1/inventory/audits/" + maPhien + "/recount")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isOk());
        } finally {
            cancelAuditIfActive(maPhien);
        }
    }

    @Test
    @Order(8)
    void approveAudit_shortageBelowReservedQtyRollsBackAndPreservesInv05() throws Exception {
        Integer beforeQty = jdbcTemplate.queryForObject(
                "SELECT so_luong_thuc_te FROM ton_kho WHERE ma_kho = 'KHO-CN-01' AND ma_vt = 'VT-DELL-OPT'",
                Integer.class
        );
        // Giữ chỗ 6 bộ VT-DELL-OPT tại KHO-CN-01
        tonKhoService.giuCho("KHO-CN-01", "VT-DELL-OPT", 6, "YC-TEST-RES", "hieupd.qlk");
        String maPhien = openAudit("KHO-CN-01", true);
        try {
            // Kiểm đếm thực tế chỉ còn 4 (< giữ chỗ 6)
            mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/counts")
                            .header("Authorization", "Bearer " + warehouseStaffToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "items", List.of(Map.of(
                                            "maVt", "VT-DELL-OPT",
                                            "soLuongThucTe", 4,
                                            "lyDoChenhLech", "Thiếu hàng vượt quá lượng giữ chỗ"
                                    ))
                            ))))
                    .andExpect(status().isOk());

            // Duyệt phải báo 422 và rollback toàn bộ transaction
            mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/approve")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isUnprocessableEntity());

            String statusAfter = jdbcTemplate.queryForObject(
                    "SELECT trang_thai FROM phien_kiem_ke WHERE ma_phien = ?",
                    String.class, maPhien
            );
            assertThat(statusAfter).isEqualTo("CHO_DUYET_KQ");
            Integer pcbCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM phieu_xuat_kho WHERE ma_phien_kiem_ke = ?",
                    Integer.class, maPhien
            );
            assertThat(pcbCount).isZero();

            Map<String, Object> tk = jdbcTemplate.queryForMap(
                    "SELECT so_luong_thuc_te, so_luong_da_giu_cho FROM ton_kho WHERE ma_kho = 'KHO-CN-01' AND ma_vt = 'VT-DELL-OPT'"
            );
            assertThat(((Number) tk.get("so_luong_thuc_te")).intValue()).isEqualTo(beforeQty);
            assertThat(((Number) tk.get("so_luong_da_giu_cho")).intValue()).isEqualTo(6);
        } finally {
            cancelAuditIfActive(maPhien);
            tonKhoService.giaiPhongGiuCho("KHO-CN-01", "VT-DELL-OPT", 6, "YC-TEST-RES", "hieupd.qlk");
        }
    }

    @Test
    void approveAudit_exactMatchGeneratesZeroPcbAndUnlocksWarehouse() throws Exception {
        String maPhien = openAudit("KHO-CN-01", true);
        try {
            Integer giayBook = jdbcTemplate.queryForObject(
                    "SELECT so_luong_so_sach FROM muc_kiem_ke WHERE ma_phien = ? AND ma_vt = 'VT-GIAY-A4'",
                    Integer.class, maPhien
            );
            Integer dellBook = jdbcTemplate.queryForObject(
                    "SELECT so_luong_so_sach FROM muc_kiem_ke WHERE ma_phien = ? AND ma_vt = 'VT-DELL-OPT'",
                    Integer.class, maPhien
            );

            mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/counts")
                            .header("Authorization", "Bearer " + warehouseStaffToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "items", List.of(
                                            Map.of("maVt", "VT-GIAY-A4", "soLuongThucTe", giayBook),
                                            Map.of("maVt", "VT-DELL-OPT", "soLuongThucTe", dellBook)
                                    )
                            ))))
                    .andExpect(status().isOk());

            mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/approve")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.trangThai").value("DA_PHE_DUYET"))
                    .andExpect(jsonPath("$.data.phieuCanBangCodes").isEmpty());

            assertThat(tonKhoService.isKhoLocked("KHO-CN-01")).isFalse();
        } finally {
            cancelAuditIfActive(maPhien);
        }
    }

    @Test
    void approveAudit_dualSurplusAndShortageGeneratesTwoDistinctPcbCodes() throws Exception {
        String maPhien = openAudit("KHO-CN-01", true);
        Integer giayBook = jdbcTemplate.queryForObject(
                "SELECT so_luong_so_sach FROM muc_kiem_ke WHERE ma_phien = ? AND ma_vt = 'VT-GIAY-A4'",
                Integer.class, maPhien
        );
        Integer dellBook = jdbcTemplate.queryForObject(
                "SELECT so_luong_so_sach FROM muc_kiem_ke WHERE ma_phien = ? AND ma_vt = 'VT-DELL-OPT'",
                Integer.class, maPhien
        );

        mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/counts")
                        .header("Authorization", "Bearer " + warehouseStaffToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(
                                        Map.of("maVt", "VT-GIAY-A4", "soLuongThucTe", giayBook + 1, "lyDoChenhLech", "Thừa 1 Ram"),
                                        Map.of("maVt", "VT-DELL-OPT", "soLuongThucTe", dellBook - 1, "lyDoChenhLech", "Thiếu 1 Bộ")
                                )
                        ))))
                .andExpect(status().isOk());

        MvcResult approveRes = mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/approve")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DA_PHE_DUYET"))
                .andReturn();

        JsonNode codes = objectMapper.readTree(approveRes.getResponse().getContentAsString())
                .path("data").path("phieuCanBangCodes");
        assertThat(codes.size()).isEqualTo(2);
        assertThat(codes.get(0).asText()).startsWith("PCB-").isNotEqualTo(codes.get(1).asText());
        assertThat(codes.get(1).asText()).startsWith("PCB-");
        assertThat(tonKhoService.isKhoLocked("KHO-CN-01")).isFalse();
    }

    @Test
    void auditAndReportRbac_enforcesRoleAccessMatrix() throws Exception {
        String dept = deptStaffToken();
        String staff = warehouseStaffToken();

        // ROLE_DEPT_STAFF bị chặn toàn bộ UC07 kiểm kê & báo cáo (403)
        mockMvc.perform(get("/api/v1/inventory/audits").header("Authorization", "Bearer " + dept))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/inventory/audits").header("Authorization", "Bearer " + dept)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"maKho\":\"KHO-TT-01\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/xnt").header("Authorization", "Bearer " + dept))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/stock-cards").header("Authorization", "Bearer " + dept))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/low-stock").header("Authorization", "Bearer " + dept))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/allocations-by-dept").header("Authorization", "Bearer " + dept))
                .andExpect(status().isForbidden());

        // ROLE_WAREHOUSE_STAFF bị chặn các API chỉ dành cho WAREHOUSE_MGR (403)
        mockMvc.perform(post("/api/v1/inventory/audits").header("Authorization", "Bearer " + staff)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"maKho\":\"KHO-TT-01\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/inventory/audits/PKK-20261030-001/cancel").header("Authorization", "Bearer " + staff))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/inventory/audits/PKK-20261030-001/approve").header("Authorization", "Bearer " + staff))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/inventory/audits/PKK-20261030-001/export").header("Authorization", "Bearer " + staff))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/xnt").header("Authorization", "Bearer " + staff))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/allocations-by-dept").header("Authorization", "Bearer " + staff))
                .andExpect(status().isForbidden());

        // ROLE_WAREHOUSE_STAFF được phép xem stock-cards và low-stock
        mockMvc.perform(get("/api/v1/reports/stock-cards").header("Authorization", "Bearer " + staff))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/reports/low-stock").header("Authorization", "Bearer " + staff))
                .andExpect(status().isOk());
    }

    @Test
    void xntReport_zeroActivityPeriodCarriesForwardOpeningToClosing() throws Exception {
        // Thêm phát sinh tháng 2026-12 cho VT-LOGI-M331 để tạo kỳ 2026-12 trên v_bao_cao_xnt
        jdbcTemplate.update("""
                INSERT INTO the_kho (ma_kho, ma_vt, loai_giao_dich, so_luong_phat_sinh, ton_sau_giao_dich, ma_chung_tu, thoi_diem)
                VALUES ('KHO-TT-01', 'VT-LOGI-M331', 'NHAP_KHO', 5, 45, 'PNK-TEST-DEC', '2026-12-05 10:00:00')
                """);
        try {
            MvcResult res = mockMvc.perform(get("/api/v1/reports/xnt?kyBaoCao=2026-12")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode rows = objectMapper.readTree(res.getResponse().getContentAsString()).path("data");
            assertThat(rows.size()).isGreaterThanOrEqualTo(3);

            boolean foundCarryForwardMuc = false;
            for (JsonNode row : rows) {
                int dau = row.path("tongTonDau").asInt();
                int nhap = row.path("tongNhap").asInt();
                int xuat = row.path("tongXuat").asInt();
                int cuoi = row.path("tongTonCuoi").asInt();
                assertThat(cuoi).isEqualTo(dau + nhap - xuat);
                if ("KHO-TT-01".equals(row.path("maKho").asText())
                        && "VT-MUC-HP85A".equals(row.path("maVt").asText())) {
                    foundCarryForwardMuc = true;
                    assertThat(nhap).isZero();
                    assertThat(xuat).isZero();
                    assertThat(dau).isEqualTo(2);
                    assertThat(cuoi).isEqualTo(2);
                }
            }
            assertThat(foundCarryForwardMuc).isTrue();
        } finally {
            jdbcTemplate.update("DELETE FROM the_kho WHERE ma_chung_tu = 'PNK-TEST-DEC'");
        }
    }

    @Test
    @Order(3)
    void xntReport_dateRangeFilterAndSingleVsAllWarehouses() throws Exception {
        // Khoảng ngày 2026-10-01 -> 2026-10-18 (trước PCB-20261030-001)
        MvcResult allRes = mockMvc.perform(get("/api/v1/reports/xnt?tuNgay=2026-10-01&denNgay=2026-10-18")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode allRows = objectMapper.readTree(allRes.getResponse().getContentAsString()).path("data");
        assertThat(allRows.size()).isGreaterThanOrEqualTo(3);

        boolean foundTtGiay = false;
        boolean foundCnGiay = false;
        for (JsonNode row : allRows) {
            int dau = row.path("tongTonDau").asInt();
            int nhap = row.path("tongNhap").asInt();
            int xuat = row.path("tongXuat").asInt();
            int cuoi = row.path("tongTonCuoi").asInt();
            assertThat(cuoi).isEqualTo(dau + nhap - xuat);
            if ("KHO-TT-01".equals(row.path("maKho").asText()) && "VT-GIAY-A4".equals(row.path("maVt").asText())) {
                foundTtGiay = true;
                assertThat(dau).isZero();
                assertThat(nhap).isEqualTo(95);
                assertThat(xuat).isEqualTo(40);
                assertThat(cuoi).isEqualTo(55);
            }
            if ("KHO-CN-01".equals(row.path("maKho").asText()) && "VT-GIAY-A4".equals(row.path("maVt").asText())) {
                foundCnGiay = true;
                assertThat(dau).isEqualTo(12);
                assertThat(nhap).isEqualTo(30);
                assertThat(xuat).isZero();
                assertThat(cuoi).isEqualTo(42);
            }
        }
        assertThat(foundTtGiay).isTrue();
        assertThat(foundCnGiay).isTrue();

        // Lọc 1 kho duy nhất KHO-CN-01 trong khoảng ngày không có phát sinh (2026-11-01 -> 2026-11-30)
        MvcResult singleRes = mockMvc.perform(get("/api/v1/reports/xnt?maKho=KHO-CN-01&tuNgay=2026-11-01&denNgay=2026-11-30")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode singleRows = objectMapper.readTree(singleRes.getResponse().getContentAsString()).path("data");
        assertThat(singleRows.size()).isGreaterThanOrEqualTo(1);
        for (JsonNode row : singleRows) {
            assertThat(row.path("maKho").asText()).isEqualTo("KHO-CN-01");
            assertThat(row.path("tongTonCuoi").asInt())
                    .isEqualTo(row.path("tongTonDau").asInt() + row.path("tongNhap").asInt() - row.path("tongXuat").asInt());
        }
    }

    @Test
    void xntReport_invertedDateRangeAndInvalidInputsReturn400() throws Exception {
        mockMvc.perform(get("/api/v1/reports/xnt?tuNgay=2026-10-31&denNgay=2026-10-01")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/reports/xnt/export?tuNgay=2026-10-31&denNgay=2026-10-01&format=xlsx")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/reports/xnt?kyBaoCao=2026-13")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/reports/xnt?tuNgay=khong-hop-le")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/reports/xnt/export?format=pdf")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void xlsxHelper_validatesZipEntriesXmlWellFormednessAndVietnameseUnicode() throws Exception {
        List<String> headers = List.of("Mã VT", "Tên vật tư (Tiếng Việt)", "Số lượng");
        List<List<Object>> rows = List.of(
                List.of("VT-01", "Giấy in văn phòng Đống Đa — Khổ A4", 125),
                List.of("VT-02", "Thiết bị đo kiểm chuyên dụng", -3)
        );
        byte[] bytes = XlsxExportHelper.buildWorkbook("Báo cáo Tồn kho", headers, rows);
        Map<String, Document> xmlEntries = parseAndValidateXlsx(bytes);

        Document sheet = xmlEntries.get("xl/worksheets/sheet1.xml");
        NodeList rowNodes = sheet.getElementsByTagNameNS("http://schemas.openxmlformats.org/spreadsheetml/2006/main", "row");
        assertThat(rowNodes.getLength()).isEqualTo(3);

        String sheetText = sheet.getDocumentElement().getTextContent();
        assertThat(sheetText).contains("Giấy in văn phòng Đống Đa — Khổ A4");
    }

    @Test
    void xlsxHelper_stripsControlCharsEscapesXmlSupportsWideColumnsAndLargeDatasets() throws Exception {
        List<String> headers = new ArrayList<>();
        List<Object> rowValues = new ArrayList<>();
        for (int c = 0; c < 30; c++) {
            headers.add("Cột_" + (c + 1));
            rowValues.add(c == 0 ? "Ký tự đặc biệt & < > \" ' \u0000\u0007\u001F" : c);
        }
        List<List<Object>> rows = new ArrayList<>();
        rows.add(rowValues);
        rows.add(null); // kiểm tra chống NPE khi có dòng null
        rows.add(List.of("NaN_test", Double.NaN, Double.POSITIVE_INFINITY));
        for (int r = 0; r < 550; r++) {
            rows.add(List.of("ROW-" + r, "Vật tư số " + r, r * 2));
        }

        byte[] bytes = XlsxExportHelper.buildWorkbook("'Tên:Sheet/Có?[KýTự]*Cấm\\DàiQuá31KýTự'", headers, rows);
        Map<String, Document> xmlEntries = parseAndValidateXlsx(bytes);

        // Kiểm tra sheet name được làm sạch và cắt <= 31 ký tự, không có dấu nháy đầu/cuối
        Document workbook = xmlEntries.get("xl/workbook.xml");
        String sheetName = workbook.getElementsByTagNameNS("http://schemas.openxmlformats.org/spreadsheetml/2006/main", "sheet")
                .item(0).getAttributes().getNamedItem("name").getNodeValue();
        assertThat(sheetName.length()).isLessThanOrEqualTo(31);
        assertThat(sheetName).doesNotStartWith("'").doesNotEndWith("'");
        assertThat(sheetName).doesNotContain("/", "\\", "?", "*", "[", "]", ":");

        // Kiểm tra cột AA..AD (>26 cột) và số lượng dòng
        Document sheet = xmlEntries.get("xl/worksheets/sheet1.xml");
        NodeList cells = sheet.getElementsByTagNameNS("http://schemas.openxmlformats.org/spreadsheetml/2006/main", "c");
        List<String> cellRefs = new ArrayList<>();
        for (int i = 0; i < cells.getLength(); i++) {
            cellRefs.add(cells.item(i).getAttributes().getNamedItem("r").getNodeValue());
        }
        assertThat(cellRefs).contains("AA1", "AB1", "AC1", "AD1");
        assertThat(sheet.getElementsByTagNameNS("http://schemas.openxmlformats.org/spreadsheetml/2006/main", "row").getLength())
                .isEqualTo(553); // 1 header + 1 special + 1 NaN + 550 rows (dòng null bị bỏ qua)
    }

    @Test
    void csvExport_neutralizesFormulaInjectionAcrossAuditXntAndDeptReports() throws Exception {
        // 1. Tạo phòng ban và vật tư có tên chứa payload CSV Injection
        String injPb = "PB-CSV-INJ";
        String injVt = "VT-CSV-INJ";
        jdbcTemplate.update("INSERT INTO phong_ban (ma_phong_ban, ten_phong_ban, han_muc_ky, trang_thai) VALUES (?, ?, 1000000, 'HOAT_DONG')",
                injPb, "=CMD|'/C calc'!A0");
        jdbcTemplate.update("INSERT INTO vat_tu (ma_vt, ten_vt, don_vi_tinh, ma_danh_muc, trang_thai) VALUES (?, ?, 'Cái', 'DM-TBTH', 'DANG_SU_DUNG')",
                injVt, "+SUM(1,2)");
        jdbcTemplate.update("INSERT INTO ton_kho (ma_kho, ma_vt, so_luong_thuc_te, so_luong_da_giu_cho, nguong_toi_thieu, nguong_toi_da) VALUES ('KHO-TT-01', ?, 10, 0, 1, 50)",
                injVt);
        jdbcTemplate.update("INSERT INTO the_kho (ma_kho, ma_vt, loai_giao_dich, so_luong_phat_sinh, ton_sau_giao_dich, ma_chung_tu, thoi_diem) VALUES ('KHO-TT-01', ?, 'NHAP_KHO', 10, 10, 'PNK-CSV-INJ', '2026-10-15 09:00:00')",
                injVt);

        String maPhien = openAudit("KHO-TT-01", true);
        try {
            mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/counts")
                            .header("Authorization", "Bearer " + warehouseStaffToken())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "items", List.of(Map.of(
                                            "maVt", injVt,
                                            "soLuongThucTe", 9,
                                            "lyDoChenhLech", "@SUM(A1:A2)"
                                    ))
                            ))))
                    .andExpect(status().isOk());

            // Kiểm kê CSV: chuỗi nguy hiểm được thêm dấu ' đứng trước, trong khi số âm -1 vẫn giữ nguyên số
            byte[] auditCsvBytes = mockMvc.perform(get("/api/v1/inventory/audits/" + maPhien + "/export?format=csv")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsByteArray();
            String auditCsv = new String(auditCsvBytes, StandardCharsets.UTF_8);
            assertThat(auditCsv).contains("'+SUM(1,2)");
            assertThat(auditCsv).contains("'@SUM(A1:A2)");
            assertThat(auditCsv).contains(",-1,THIEU,");

            // XNT CSV
            byte[] xntCsvBytes = mockMvc.perform(get("/api/v1/reports/xnt/export?maKho=KHO-TT-01&format=csv")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsByteArray();
            String xntCsv = new String(xntCsvBytes, StandardCharsets.UTF_8);
            assertThat(xntCsv).contains("'+SUM(1,2)");

            // Phòng ban CSV
            byte[] deptCsvBytes = mockMvc.perform(get("/api/v1/reports/allocations-by-dept/export?format=csv")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsByteArray();
            String deptCsv = new String(deptCsvBytes, StandardCharsets.UTF_8);
            assertThat(deptCsv).contains("'=CMD|'/C calc'!A0");

            mockMvc.perform(post("/api/v1/inventory/audits/" + maPhien + "/recount")
                            .header("Authorization", "Bearer " + warehouseMgrToken()))
                    .andExpect(status().isOk());
        } finally {
            cancelAuditIfActive(maPhien);
            jdbcTemplate.update("DELETE FROM muc_kiem_ke WHERE ma_vt = ?", injVt);
            jdbcTemplate.update("DELETE FROM the_kho WHERE ma_chung_tu = 'PNK-CSV-INJ'");
            jdbcTemplate.update("DELETE FROM ton_kho WHERE ma_vt = ?", injVt);
            jdbcTemplate.update("DELETE FROM vat_tu WHERE ma_vt = ?", injVt);
            jdbcTemplate.update("DELETE FROM phong_ban WHERE ma_phong_ban = ?", injPb);
        }
    }

    @Test
    void auditAndReportXlsxEndpoints_returnValidOoxmlWorkbooks() throws Exception {
        byte[] auditXlsx = mockMvc.perform(get("/api/v1/inventory/audits/PKK-20261030-001/export?format=xlsx")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        Map<String, Document> auditDocs = parseAndValidateXlsx(auditXlsx);
        assertThat(auditDocs.get("xl/worksheets/sheet1.xml").getDocumentElement().getTextContent())
                .contains("PKK-20261030-001").contains("VT-GIAY-A4");

        byte[] xntXlsx = mockMvc.perform(get("/api/v1/reports/xnt/export?format=xlsx")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        parseAndValidateXlsx(xntXlsx);

        byte[] deptXlsx = mockMvc.perform(get("/api/v1/reports/allocations-by-dept/export?format=xlsx")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        Map<String, Document> deptDocs = parseAndValidateXlsx(deptXlsx);
        assertThat(deptDocs.get("xl/worksheets/sheet1.xml").getDocumentElement().getTextContent())
                .contains("PB-KT");
    }

    @Test
    void reports_stockCardsLowStockAndAllocationsByDeptMatchDbState() throws Exception {
        MvcResult cardsRes = mockMvc.perform(get("/api/v1/reports/stock-cards?maKho=KHO-TT-01&maVt=VT-GIAY-A4")
                        .header("Authorization", "Bearer " + warehouseStaffToken()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode cards = objectMapper.readTree(cardsRes.getResponse().getContentAsString()).path("data");
        assertThat(cards.size()).isGreaterThanOrEqualTo(4);
        for (JsonNode c : cards) {
            assertThat(c.path("maKho").asText()).isEqualTo("KHO-TT-01");
            assertThat(c.path("maVt").asText()).isEqualTo("VT-GIAY-A4");
        }

        MvcResult lowRes = mockMvc.perform(get("/api/v1/reports/low-stock?maKho=KHO-TT-01")
                        .header("Authorization", "Bearer " + warehouseStaffToken()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode lows = objectMapper.readTree(lowRes.getResponse().getContentAsString()).path("data");
        assertThat(lows.size()).isGreaterThanOrEqualTo(1);
        assertThat(Set.of(lows.get(0).path("maVt").asText())).contains("VT-MUC-HP85A");

        MvcResult deptRes = mockMvc.perform(get("/api/v1/reports/allocations-by-dept?maPhongBan=PB-KT")
                        .header("Authorization", "Bearer " + warehouseMgrToken()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode depts = objectMapper.readTree(deptRes.getResponse().getContentAsString()).path("data");
        assertThat(depts.size()).isEqualTo(1);
        assertThat(depts.get(0).path("maPhongBan").asText()).isEqualTo("PB-KT");
        assertThat(depts.get(0).path("soYeuCau").asInt()).isGreaterThanOrEqualTo(1);
        assertThat(depts.get(0).path("tongSoLuongDaXuat").asInt()).isGreaterThanOrEqualTo(12);
    }
}
