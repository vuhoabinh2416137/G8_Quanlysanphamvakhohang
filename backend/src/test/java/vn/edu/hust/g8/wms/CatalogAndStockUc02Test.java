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

import java.util.Map;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogAndStockUc02Test {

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
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.path("data").path("token").asText();
    }

    @Test
    void categoryCycleCheckBr11AndDeleteNonEmptyBr12() throws Exception {
        String mgrToken = login("hieupd.qlk");

        // Create parent and child test categories
        mockMvc.perform(post("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-UC02-ROOT",
                                "tenDanhMuc", "Danh mục gốc UC02",
                                "moTa", "Test root"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-UC02-CHILD",
                                "tenDanhMuc", "Danh mục con UC02",
                                "maDanhMucCha", "DM-UC02-ROOT"
                        ))))
                .andExpect(status().isOk());

        // BR10: Duplicate category name under same parent -> 409
        mockMvc.perform(post("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-UC02-DUP-NAME",
                                "tenDanhMuc", "danh mục con uc02",
                                "maDanhMucCha", "DM-UC02-ROOT"
                        ))))
                .andExpect(status().isConflict());

        // BR11/INV-03: Cycle detection -> set DM-UC02-ROOT parent to DM-UC02-CHILD
        mockMvc.perform(put("/api/v1/catalog/categories/DM-UC02-ROOT")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-UC02-ROOT",
                                "tenDanhMuc", "Danh mục gốc UC02",
                                "maDanhMucCha", "DM-UC02-CHILD"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // BR12: Delete non-empty category (DM-UC02-ROOT has child, DM-GIAY has items) -> 409
        mockMvc.perform(delete("/api/v1/catalog/categories/DM-UC02-ROOT")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/catalog/categories/DM-GIAY")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isConflict());
    }

    @Test
    void createItemBr04Br05AndThresholdsBr06AndLowStockView() throws Exception {
        String mgrToken = login("hieupd.qlk");

        // BR05: Non-leaf category DM-VPP rejected -> 422
        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-UC02-FAIL",
                                "tenVt", "Vật tư lỗi danh mục cha",
                                "donViTinh", "Cái",
                                "maDanhMuc", "DM-VPP"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Create valid item under leaf category DM-GIAY
        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-UC02-001",
                                "tenVt", "Giấy note văn phòng UC02",
                                "donViTinh", "Xấp",
                                "quyCach", "100 tờ/xấp",
                                "maDanhMuc", "DM-GIAY"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maVt").value("VT-UC02-001"));

        // BR04: Duplicate maVt -> 409
        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-UC02-001",
                                "tenVt", "Trùng mã",
                                "donViTinh", "Xấp",
                                "maDanhMuc", "DM-GIAY"
                        ))))
                .andExpect(status().isConflict());

        // BR09: Cannot deactivate item that still has stock > 0 -> 422
        mockMvc.perform(patch("/api/v1/catalog/items/VT-GIAY-A4/status")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("trangThai", "NGUNG_SU_DUNG"))))
                .andExpect(status().isUnprocessableEntity());

        // BR09: Soft status change succeeds when stock = 0
        mockMvc.perform(patch("/api/v1/catalog/items/VT-UC02-001/status")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("trangThai", "NGUNG_SU_DUNG"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("NGUNG_SU_DUNG"));

        // Warehouse & Location CRUD
        mockMvc.perform(post("/api/v1/catalog/warehouses")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TEST-02",
                                "tenKho", "Kho Test 02",
                                "diaChi", "Số 2 Test",
                                "maQuanLy", "NV003"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/catalog/warehouses/KHO-TEST-02")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenKho", "Kho Test 02 Updated",
                                "diaChi", "Số 22 Test"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenKho").value("Kho Test 02 Updated"));

        // Delete referenced warehouse KHO-TT-01 -> 409
        mockMvc.perform(delete("/api/v1/catalog/warehouses/KHO-TT-01")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isConflict());

        // Delete unreferenced warehouse KHO-TEST-02 -> 200
        mockMvc.perform(delete("/api/v1/catalog/warehouses/KHO-TEST-02")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk());

        // 4-level location creation, update, delete
        mockMvc.perform(post("/api/v1/catalog/warehouses/KHO-TT-01/locations")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maViTri", "D-01-1-01",
                                "dayKe", "Dãy D",
                                "ke", "Kệ 01",
                                "tang", "Tầng 1",
                                "oKe", "Ô 01"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/catalog/warehouses/KHO-TT-01/locations/D-01-1-01")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maViTri", "D-01-1-01",
                                "dayKe", "Dãy D",
                                "ke", "Kệ 02",
                                "tang", "Tầng 1",
                                "oKe", "Ô 01"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ke").value("Kệ 02"));

        // Delete referenced location A-01-2-03 -> 409
        mockMvc.perform(delete("/api/v1/catalog/warehouses/KHO-TT-01/locations/A-01-2-03")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isConflict());

        // Delete unreferenced location D-01-1-01 -> 200
        mockMvc.perform(delete("/api/v1/catalog/warehouses/KHO-TT-01/locations/D-01-1-01")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk());

        // BR06/INV-04: invalid thresholds (min >= max) -> 422
        mockMvc.perform(put("/api/v1/catalog/stocks/thresholds")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maVt", "VT-UC02-001",
                                "nguongToiThieu", 50,
                                "nguongToiDa", 50
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Valid thresholds -> 200
        mockMvc.perform(put("/api/v1/catalog/stocks/thresholds")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maVt", "VT-UC02-001",
                                "nguongToiThieu", 5,
                                "nguongToiDa", 50
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nguongToiThieu").value(5));

        // Low-stock view includes seeded VT-MUC-HP85A
        mockMvc.perform(get("/api/v1/catalog/stocks?lowOnly=true")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].maVt", hasItem("VT-MUC-HP85A")));
    }
}
