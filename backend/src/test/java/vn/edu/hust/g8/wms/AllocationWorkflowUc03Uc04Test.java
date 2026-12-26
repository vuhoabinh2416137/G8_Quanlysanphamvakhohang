package vn.edu.hust.g8.wms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AllocationWorkflowUc03Uc04Test {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String login(String user) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("tenDangNhap", user, "matKhau", "Wms@2026"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    @Test
    void requestValidationInv01Br36AndCancelFlow() throws Exception {
        String deptToken = login("hieulc.kt");
        String today = LocalDate.now().toString();
        String yesterday = LocalDate.now().minusDays(1).toString();

        // INV-01: Empty items -> 400
        mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", today,
                                "mucDichSuDung", "Test empty",
                                "items", List.of()
                        ))))
                .andExpect(status().isBadRequest());

        // BR36: Past date -> 422
        mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", yesterday,
                                "mucDichSuDung", "Test past date",
                                "items", List.of(Map.of("maVt", "VT-LOGI-M331", "soLuongYeuCau", 2))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Create draft -> submit -> cancel
        MvcResult created = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", today,
                                "mucDichSuDung", "Chuột không dây dự phòng",
                                "guiNgay", false,
                                "items", List.of(Map.of("maVt", "VT-LOGI-M331", "soLuongYeuCau", 2))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("MOI_TAO"))
                .andReturn();
        String maYc = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("maYeuCau").asText();

        // UC03 Alt A1: Edit draft request MOI_TAO
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc)
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", today,
                                "mucDichSuDung", "Chuột không dây dự phòng (đã sửa)",
                                "guiNgay", false,
                                "items", List.of(Map.of("maVt", "VT-LOGI-M331", "soLuongYeuCau", 3))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.chiTiet[0].soLuongYeuCau").value(3));

        mockMvc.perform(post("/api/v1/allocations/requests/" + maYc + "/submit")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("CHO_DUYET"));

        mockMvc.perform(post("/api/v1/allocations/requests/" + maYc + "/cancel")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DA_HUY"));
    }

    @Test
    void partialApprovalReservationRejectBr37AndOverStockBr21() throws Exception {
        String deptToken = login("hieulc.kt");
        String mgrToken = login("hieupd.qlk");
        String tomorrow = LocalDate.now().plusDays(1).toString();

        // Check initial stock available for VT-LOGI-M331 at KHO-TT-01
        MvcResult stockBeforeRes = mockMvc.perform(get("/api/v1/catalog/stocks?maKho=KHO-TT-01&maVt=VT-LOGI-M331")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andReturn();
        int availBefore = objectMapper.readTree(stockBeforeRes.getResponse().getContentAsString())
                .path("data").get(0).path("soLuongKhaDung").asInt();

        // Create & submit request for 5 mice (VT-LOGI-M331)
        MvcResult req1 = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Cấp chuột phòng kỹ thuật",
                                "guiNgay", true,
                                "items", List.of(Map.of("maVt", "VT-LOGI-M331", "soLuongYeuCau", 5))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("CHO_DUYET"))
                .andReturn();
        String maYc1 = objectMapper.readTree(req1.getResponse().getContentAsString())
                .path("data").path("maYeuCau").asText();

        // Consistency check: DUYET_MOT_PHAN with full requested qty -> 422
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc1 + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "quyetDinh", "DUYET_MOT_PHAN",
                                "items", List.of(Map.of("maVt", "VT-LOGI-M331", "soLuongDuyet", 5))
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Partial approval of 3 units -> reserves 3 units and stores maKhoDuyet
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc1 + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "quyetDinh", "DUYET_MOT_PHAN",
                                "ghiChu", "Duyệt 3/5 chuột",
                                "items", List.of(Map.of("maVt", "VT-LOGI-M331", "soLuongDuyet", 3))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("DA_DUYET"))
                .andExpect(jsonPath("$.data.maKhoDuyet").value("KHO-TT-01"))
                .andExpect(jsonPath("$.data.chiTiet[0].soLuongDuyet").value(3))
                .andExpect(jsonPath("$.data.lichSuPheDuyet.length()").value(1));

        MvcResult stockAfterRes = mockMvc.perform(get("/api/v1/catalog/stocks?maKho=KHO-TT-01&maVt=VT-LOGI-M331")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andReturn();
        int availAfter = objectMapper.readTree(stockAfterRes.getResponse().getContentAsString())
                .path("data").get(0).path("soLuongKhaDung").asInt();
        assertEquals(availBefore - 3, availAfter);

        // Request 999 units -> reject without reason BR37 (422), over-stock approval BR21 (422), reject with reason -> TU_CHOI
        MvcResult req2 = mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + deptToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-KT",
                                "ngayMongMuonNhan", tomorrow,
                                "mucDichSuDung", "Yêu cầu vượt tồn",
                                "guiNgay", true,
                                "items", List.of(Map.of("maVt", "VT-LOGI-M331", "soLuongYeuCau", 999))
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String maYc2 = objectMapper.readTree(req2.getResponse().getContentAsString())
                .path("data").path("maYeuCau").asText();

        // BR21 over-stock approval rejected
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc2 + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "quyetDinh", "DUYET_TOAN_PHAN"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // BR37 reject without reason rejected
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc2 + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "quyetDinh", "TU_CHOI",
                                "lyDoTuChoi", "   "
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Valid reject with reason -> TU_CHOI
        mockMvc.perform(put("/api/v1/allocations/requests/" + maYc2 + "/decision")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "quyetDinh", "TU_CHOI",
                                "lyDoTuChoi", "Vượt định mức tồn kho khả dụng"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("TU_CHOI"));
    }
}
