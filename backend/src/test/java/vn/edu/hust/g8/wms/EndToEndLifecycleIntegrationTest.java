package vn.edu.hust.g8.wms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class EndToEndLifecycleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String login(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenDangNhap", username,
                                "matKhau", password
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    @Test
    void fullSevenChainWarehouseLifecycleFromLoginToXntReport() throws Exception {
        // 0. Health check
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UP"));

        // 1. Login 3 vai trò tham gia luồng nghiệp vụ
        String mgrToken = login("hieupd.qlk", "Wms@2026");
        String deptToken = login("hieulc.kt", "Wms@2026");
        String staffToken = login("ducdd.kho", "Wms@2026");

        // 2. Tạo vật tư mới ở danh mục lá DM-TBTH
        String maVt = "VT-E2E-001";
        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", maVt,
                                "tenVt", "Thiết bị kiểm thử tích hợp E2E",
                                "donViTinh", "Bộ",
                                "quyCach", "Chuẩn kiểm thử 7-Chain",
                                "maDanhMuc", "DM-TBTH",
                                "trangThai", "DANG_SU_DUNG"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maVt").value(maVt));

        // 3. Nhập kho 20 bộ vào KHO-TT-01 (PNK)
        MvcResult importRes = mockMvc.perform(post("/api/v1/warehouse/imports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "lyDoNhap", "PHAN_BO_CAP_TREN",
                                "ghiChu", "Nhập kho đầu kỳ cho luồng E2E",
                                "items", List.of(Map.of(
                                        "maVt", maVt,
                                        "maViTri", "B-02-1-01",
                                        "soLuongGiao", 20,
                                        "soLuongThucNhan", 20
                                ))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.maPhieuNhap").exists())
                .andReturn();
        String maPnk = objectMapper.readTree(importRes.getResponse().getContentAsString())
                .path("data").path("maPhieuNhap").asText();
        assertThat(maPnk).startsWith("PNK-");

        // 4. Phòng ban tạo & gửi yêu cầu cấp phát 10 bộ (YC)
        MvcResult ycRes = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", LocalDate.now().plusDays(1).toString(),
                                "mucDichSuDung", "Phục vụ vận hành kiểm thử E2E",
                                "guiNgay", false,
                                "items", List.of(Map.of(
                                        "maVt", maVt,
                                        "soLuongYeuCau", 10,
                                        "ghiChu", "Cần cấp đủ 10 bộ"
                                ))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("MOI_TAO"))
                .andReturn();
        String maYc = objectMapper.readTree(ycRes.getResponse().getContentAsString())
                .path("data").path("maYeuCau").asText();
        assertThat(maYc).startsWith("YC-");

        mockMvc.perform(post("/api/v1/allocations/requests/" + maYc + "/submit")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("CHO_DUYET"));

        // 5. Quản lý kho duyệt toàn phần 10 bộ -> giữ chỗ tồn kho
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "quyetDinh", "DUYET_TOAN_PHAN",
                                "ghiChu", "Duyệt cấp đủ 10 bộ",
                                "items", List.of(Map.of(
                                        "maVt", maVt,
                                        "soLuongDuyet", 10
                                ))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DA_DUYET"));

        // 6. Thủ kho xuất kho 10 bộ kèm BBBG -> giải phóng giữ chỗ & xác nhận bàn giao hai bên
        MvcResult exportRes = mockMvc.perform(post("/api/v1/warehouse/exports")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maYeuCau", maYc,
                                "lyDoXuat", "CAP_PHAT_NOI_BO",
                                "xacNhanHaiBen", false,
                                "ghiChu", "Xuất cấp phát E2E",
                                "items", List.of(Map.of(
                                        "maVt", maVt,
                                        "maViTri", "B-02-1-01",
                                        "soLuongThucXuat", 10
                                ))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.maBbbg").exists())
                .andReturn();
        String maPxk = objectMapper.readTree(exportRes.getResponse().getContentAsString())
                .path("data").path("maPhieuXuat").asText();
        assertThat(maPxk).startsWith("PXK-");

        mockMvc.perform(post("/api/v1/warehouse/exports/" + maPxk + "/handover")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.xacNhanHaiBen").value(true));

        mockMvc.perform(get("/api/v1/allocations/requests/" + maYc)
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("HOAN_THANH"));

        // 7. Mở kiểm kê PKK tại KHO-TT-01 -> kiểm đếm lệch -2 cho VT-E2E-001 -> duyệt sinh PCB -> kiểm tra XNT BR41
        MvcResult auditRes = mockMvc.perform(post("/api/v1/inventory/audits")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "thanhVienBanKk", "NV006, NV007",
                                "phamVi", "Kiểm kê cuối chu trình E2E"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String maPhien = objectMapper.readTree(auditRes.getResponse().getContentAsString())
                .path("data").path("maPhien").asText();
        assertThat(maPhien).startsWith("PKK-");

        mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/counts")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of(
                                        "maVt", maVt,
                                        "soLuongThucTe", 8,
                                        "lyDoChenhLech", "Hao hụt 02 bộ trong quá trình sử dụng mẫu E2E"
                                ))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("CHO_DUYET_KQ"));

        MvcResult approveAuditRes = mockMvc.perform(put("/api/v1/inventory/audits/" + maPhien + "/approve")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DA_PHE_DUYET"))
                .andReturn();
        JsonNode pcbArray = objectMapper.readTree(approveAuditRes.getResponse().getContentAsString())
                .path("data").path("phieuCanBangCodes");
        assertThat(pcbArray.size()).isEqualTo(1);
        assertThat(pcbArray.get(0).asText()).startsWith("PCB-");

        // Kiểm tra báo cáo XNT & bất biến BR41: Tồn cuối = Tồn đầu + Nhập - Xuất
        MvcResult xntRes = mockMvc.perform(get("/api/v1/reports/xnt?maKho=KHO-TT-01")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode xntRows = objectMapper.readTree(xntRes.getResponse().getContentAsString()).path("data");
        assertThat(xntRows.size()).isGreaterThan(0);

        boolean foundE2eItem = false;
        for (JsonNode row : xntRows) {
            int tonDau = row.path("tongTonDau").asInt();
            int nhap = row.path("tongNhap").asInt();
            int xuat = row.path("tongXuat").asInt();
            int tonCuoi = row.path("tongTonCuoi").asInt();
            assertThat(tonCuoi).isEqualTo(tonDau + nhap - xuat);
            if (maVt.equals(row.path("maVt").asText())) {
                foundE2eItem = true;
                assertThat(tonDau).isEqualTo(0);
                assertThat(nhap).isEqualTo(20);
                assertThat(xuat).isEqualTo(12);
                assertThat(tonCuoi).isEqualTo(8);
            }
        }
        assertThat(foundE2eItem).isTrue();
    }
}
