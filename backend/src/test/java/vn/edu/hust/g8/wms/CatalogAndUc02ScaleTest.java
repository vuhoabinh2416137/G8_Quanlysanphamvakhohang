package vn.edu.hust.g8.wms;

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

import java.util.List;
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
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class CatalogAndUc02ScaleTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String login(String user) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenDangNhap", user,
                                "matKhau", "Wms@2026"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    @Test
    void categoryMultiLevelCycleDetectionInv03AndSelfParent() throws Exception {
        String mgrToken = login("hieupd.qlk");

        // Self-parent on create -> 422
        mockMvc.perform(post("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-SELF-01",
                                "tenDanhMuc", "Tự tham chiếu",
                                "maDanhMucCha", "DM-SELF-01"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Create 3-level chain: A -> B -> C
        for (List<String> cat : List.of(
                List.of("DM-CYC-A", "Chu trình A", ""),
                List.of("DM-CYC-B", "Chu trình B", "DM-CYC-A"),
                List.of("DM-CYC-C", "Chu trình C", "DM-CYC-B")
        )) {
            mockMvc.perform(post("/api/v1/catalog/categories")
                            .header("Authorization", "Bearer " + mgrToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "maDanhMuc", cat.get(0),
                                    "tenDanhMuc", cat.get(1),
                                    "maDanhMucCha", cat.get(2)
                            ))))
                    .andExpect(status().isOk());
        }

        // 3-level cycle: set A's parent to C -> 422 (BR11/INV-03)
        mockMvc.perform(put("/api/v1/catalog/categories/DM-CYC-A")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-CYC-A",
                                "tenDanhMuc", "Chu trình A",
                                "maDanhMucCha", "DM-CYC-C"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Path vs body code mismatch -> 422
        mockMvc.perform(put("/api/v1/catalog/categories/DM-CYC-A")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-CYC-B",
                                "tenDanhMuc", "Sai mã"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Valid reparenting: move C directly under A -> 200
        mockMvc.perform(put("/api/v1/catalog/categories/DM-CYC-C")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-CYC-C",
                                "tenDanhMuc", "Chu trình C",
                                "maDanhMucCha", "DM-CYC-A"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maDanhMucCha").value("DM-CYC-A"));
    }

    @Test
    void categoryLeafInvariantBr05PreventsSubcategoryUnderCategoryWithItems() throws Exception {
        String mgrToken = login("hieupd.qlk");

        mockMvc.perform(post("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-S-LEAF",
                                "tenDanhMuc", "Danh mục lá có vật tư"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-S-LEAF-01",
                                "tenVt", "Vật tư gắn DM-S-LEAF",
                                "donViTinh", "Cái",
                                "maDanhMuc", "DM-S-LEAF"
                        ))))
                .andExpect(status().isOk());

        // Creating subcategory under DM-S-LEAF must fail (BR05)
        mockMvc.perform(post("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-S-SUBFAIL",
                                "tenDanhMuc", "Con bất hợp pháp",
                                "maDanhMucCha", "DM-S-LEAF"
                        ))))
                .andExpect(status().isConflict());

        // Moving an existing empty category under DM-S-LEAF must also fail (BR05)
        mockMvc.perform(post("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-S-OTHER",
                                "tenDanhMuc", "Danh mục độc lập"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-S-OTHER",
                                "tenDanhMuc", "Danh mục độc lập",
                                "maDanhMucCha", "DM-S-LEAF"
                        ))))
                .andExpect(status().isConflict());
    }

    @Test
    void categoryNameUniquenessBr10AndDeleteRulesBr12() throws Exception {
        String mgrToken = login("hieupd.qlk");

        mockMvc.perform(post("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-BR10-P1",
                                "tenDanhMuc", "Nhóm Thiết Bị Mạng"
                        ))))
                .andExpect(status().isOk());

        // Same name (different case + extra spaces) at root level -> 409 (BR10)
        mockMvc.perform(post("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-BR10-P2",
                                "tenDanhMuc", "  nhóm thiết bị mạng  "
                        ))))
                .andExpect(status().isConflict());

        // Same name under a parent -> allowed (different level)
        mockMvc.perform(post("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", "DM-BR10-C1",
                                "tenDanhMuc", "Nhóm Thiết Bị Mạng",
                                "maDanhMucCha", "DM-BR10-P1"
                        ))))
                .andExpect(status().isOk());

        // Cannot delete parent with child (BR12) -> 409, delete child first -> 200, then parent -> 200
        mockMvc.perform(delete("/api/v1/catalog/categories/DM-BR10-P1")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/catalog/categories/DM-BR10-C1")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/catalog/categories/DM-BR10-P1")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk());
    }

    @Test
    void itemCreationValidationBr04Br05AndTamKhoaGuard() throws Exception {
        String mgrToken = login("hieupd.qlk");

        // Blank code -> 422
        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "  ",
                                "tenVt", "Thiếu mã",
                                "donViTinh", "Cái",
                                "maDanhMuc", "DM-GIAY"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // TAM_KHOA_KIEM_KE disallowed on create -> 422
        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-LOCKED-NEW",
                                "tenVt", "Trạng thái khóa kiểm kê",
                                "donViTinh", "Cái",
                                "maDanhMuc", "DM-GIAY",
                                "trangThai", "TAM_KHOA_KIEM_KE"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Non-leaf DM-VPP rejected (BR05)
        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-NONLEAF-01",
                                "tenVt", "Vào danh mục cha",
                                "donViTinh", "Cái",
                                "maDanhMuc", "DM-VPP"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Valid create + duplicate code (BR04) + get detail
        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-SCALE-001",
                                "tenVt", "Bút ký cao cấp Scale",
                                "donViTinh", "Cây",
                                "maDanhMuc", "DM-GIAY"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-SCALE-001",
                                "tenVt", "Trùng mã",
                                "donViTinh", "Cây",
                                "maDanhMuc", "DM-GIAY"
                        ))))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/catalog/items/VT-SCALE-001")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenDanhMuc").value("Giấy in & Sổ sách"));
    }

    @Test
    void itemUpdateEnforcesBr07ImmutableCodeAndBr09StockCheck() throws Exception {
        String mgrToken = login("hieupd.qlk");

        // BR07: Mismatched maVt in body on PUT -> 422
        mockMvc.perform(put("/api/v1/catalog/items/VT-GIAY-A4")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-GIAY-RENAMED",
                                "tenVt", "Giấy in văn phòng Double A A4",
                                "donViTinh", "Ram",
                                "maDanhMuc", "DM-GIAY"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // BR09 bypass attempt via PUT with NGUNG_SU_DUNG when stock > 0 -> 422
        mockMvc.perform(put("/api/v1/catalog/items/VT-GIAY-A4")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-GIAY-A4",
                                "tenVt", "Giấy in văn phòng Double A A4",
                                "donViTinh", "Ram",
                                "maDanhMuc", "DM-GIAY",
                                "trangThai", "NGUNG_SU_DUNG"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Manual TAM_KHOA_KIEM_KE via PUT -> 422
        mockMvc.perform(put("/api/v1/catalog/items/VT-GIAY-A4")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-GIAY-A4",
                                "tenVt", "Giấy in văn phòng Double A A4",
                                "donViTinh", "Ram",
                                "maDanhMuc", "DM-GIAY",
                                "trangThai", "TAM_KHOA_KIEM_KE"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Create zero-stock item, deactivate via PATCH -> 200, then PUT keeping NGUNG_SU_DUNG -> 200
        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-ZERO-01",
                                "tenVt", "Vật tư tồn 0",
                                "donViTinh", "Cái",
                                "maDanhMuc", "DM-TBTH"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/catalog/items/VT-ZERO-01/status")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("trangThai", "NGUNG_SU_DUNG"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("NGUNG_SU_DUNG"));

        mockMvc.perform(put("/api/v1/catalog/items/VT-ZERO-01")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", "VT-ZERO-01",
                                "tenVt", "Vật tư tồn 0 (đã sửa tên)",
                                "donViTinh", "Cái",
                                "maDanhMuc", "DM-TBTH",
                                "trangThai", "NGUNG_SU_DUNG"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenVt").value("Vật tư tồn 0 (đã sửa tên)"));
    }

    @Test
    void itemSearchFilteringAndSqlLikeWildcardEscaping() throws Exception {
        String deptToken = login("hieulc.kt");

        // '%' and '_' must be treated literally, NOT match every row
        mockMvc.perform(get("/api/v1/catalog/items?q=%25")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(get("/api/v1/catalog/items?q=_")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // Substring + category + warehouse filter works
        mockMvc.perform(get("/api/v1/catalog/items?q=double&maDanhMuc=DM-GIAY&maKho=KHO-TT-01")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].maVt", hasItem("VT-GIAY-A4")));
    }

    @Test
    void warehouseCrudManagerFkValidationAndDeleteGuards() throws Exception {
        String mgrToken = login("hieupd.qlk");

        // Non-existent manager -> 404 (not raw SQL FK 409)
        mockMvc.perform(post("/api/v1/catalog/warehouses")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-BADMGR",
                                "tenKho", "Kho sai quản lý",
                                "diaChi", "Hà Nội",
                                "maQuanLy", "NV-NOPE-999"
                        ))))
                .andExpect(status().isNotFound());

        // Create, duplicate -> 409, update, delete
        mockMvc.perform(post("/api/v1/catalog/warehouses")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-SCALE-01",
                                "tenKho", "Kho Scale 01",
                                "diaChi", "Số 10 Giải Phóng",
                                "maQuanLy", "NV003"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/catalog/warehouses")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-SCALE-01",
                                "tenKho", "Trùng mã kho",
                                "diaChi", "Hà Nội"
                        ))))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/catalog/warehouses/KHO-SCALE-01")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk());

        // Referenced warehouse KHO-TT-01 -> 409
        mockMvc.perform(delete("/api/v1/catalog/warehouses/KHO-TT-01")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isConflict());
    }

    @Test
    void warehouseFourLevelLocationCrudAndUniqueness() throws Exception {
        String mgrToken = login("hieupd.qlk");

        mockMvc.perform(post("/api/v1/catalog/warehouses/KHO-TT-01/locations")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maViTri", "SC-Z-01-1-01",
                                "dayKe", "Dãy Z",
                                "ke", "Kệ 01",
                                "tang", "Tầng 1",
                                "oKe", "Ô 01"
                        ))))
                .andExpect(status().isOk());

        // Duplicate 4-level coordinates in same warehouse -> 409
        mockMvc.perform(post("/api/v1/catalog/warehouses/KHO-TT-01/locations")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maViTri", "SC-Z-01-1-02",
                                "dayKe", "Dãy Z",
                                "ke", "Kệ 01",
                                "tang", "Tầng 1",
                                "oKe", "Ô 01"
                        ))))
                .andExpect(status().isConflict());

        // Same 4-level coordinates in KHO-CN-01 -> 200
        mockMvc.perform(post("/api/v1/catalog/warehouses/KHO-CN-01/locations")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maViTri", "CN-Z-01-1-01",
                                "dayKe", "Dãy Z",
                                "ke", "Kệ 01",
                                "tang", "Tầng 1",
                                "oKe", "Ô 01"
                        ))))
                .andExpect(status().isOk());

        // Wrong warehouse on update/delete -> 422
        mockMvc.perform(delete("/api/v1/catalog/warehouses/KHO-CN-01/locations/SC-Z-01-1-01")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isUnprocessableEntity());

        // Body maViTri mismatch on update -> 422
        mockMvc.perform(put("/api/v1/catalog/warehouses/KHO-TT-01/locations/SC-Z-01-1-01")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maViTri", "OTHER-LOC",
                                "dayKe", "Dãy Z",
                                "ke", "Kệ 01",
                                "tang", "Tầng 1",
                                "oKe", "Ô 01"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Clean up unreferenced test locations
        mockMvc.perform(delete("/api/v1/catalog/warehouses/KHO-TT-01/locations/SC-Z-01-1-01")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/catalog/warehouses/KHO-CN-01/locations/CN-Z-01-1-01")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk());
    }

    @Test
    void stockThresholdsInv04AndBr06BoundaryCases() throws Exception {
        String mgrToken = login("hieupd.qlk");

        // Negative min -> 400
        mockMvc.perform(put("/api/v1/catalog/stocks/thresholds")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maVt", "VT-GIAY-A4",
                                "nguongToiThieu", -1,
                                "nguongToiDa", 100
                        ))))
                .andExpect(status().isBadRequest());

        // min == max -> 422 (INV-04)
        mockMvc.perform(put("/api/v1/catalog/stocks/thresholds")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maVt", "VT-GIAY-A4",
                                "nguongToiThieu", 100,
                                "nguongToiDa", 100
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // min > max -> 422 (INV-04)
        mockMvc.perform(put("/api/v1/catalog/stocks/thresholds")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", "KHO-TT-01",
                                "maVt", "VT-GIAY-A4",
                                "nguongToiThieu", 120,
                                "nguongToiDa", 100
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Boundary 0 <= min < max -> (0, 1) on new kho-vt pair succeeds & shows as low stock (0 <= 0)
        mockMvc.perform(put("/api/v1/catalog/stocks/thresholds")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maKho", " KHO-CN-01 ",
                                "maVt", " VT-MUC-HP85A ",
                                "nguongToiThieu", 0,
                                "nguongToiDa", 1
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nguongToiThieu").value(0))
                .andExpect(jsonPath("$.data.nguongToiDa").value(1));

        mockMvc.perform(get("/api/v1/catalog/stocks?maKho=KHO-CN-01&lowOnly=true")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].maVt", hasItem("VT-MUC-HP85A")));
    }

    @Test
    void catalogRbacGuardsForNonManagerRoles() throws Exception {
        String adminToken = login("admin");
        String deptToken = login("hieulc.kt");
        String staffToken = login("ducdd.kho");

        for (String token : List.of(adminToken, deptToken, staffToken)) {
            // Read endpoints permitted for all authenticated internal roles
            mockMvc.perform(get("/api/v1/catalog/categories").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/catalog/items").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/catalog/warehouses").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/catalog/stocks").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());

            // Write endpoints forbidden (403)
            mockMvc.perform(put("/api/v1/catalog/stocks/thresholds")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "maKho", "KHO-TT-01",
                                    "maVt", "VT-GIAY-A4",
                                    "nguongToiThieu", 5,
                                    "nguongToiDa", 500
                            ))))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void catalogLookupDepartmentsReturnsSeededDepartments() throws Exception {
        String deptToken = login("hieulc.kt");
        mockMvc.perform(get("/api/v1/catalog/departments")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].maPhongBan", hasItem("PB-KT")))
                .andExpect(jsonPath("$.data[*].maPhongBan", hasItem("PB-KHOVAN")));
    }

    @Test
    void categoryAndItemWhitespaceTrimmingConsistency() throws Exception {
        String mgrToken = login("hieupd.qlk");

        mockMvc.perform(post("/api/v1/catalog/categories")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maDanhMuc", " DM-TRIM-01 ",
                                "tenDanhMuc", " Danh mục Trim "
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maDanhMuc").value("DM-TRIM-01"));

        mockMvc.perform(post("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maVt", " VT-TRIM-01 ",
                                "tenVt", " Vật tư Trim ",
                                "donViTinh", " Hộp ",
                                "maDanhMuc", " DM-TRIM-01 "
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maVt").value("VT-TRIM-01"));

        mockMvc.perform(get("/api/v1/catalog/items/VT-TRIM-01")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenVt").value("Vật tư Trim"));
    }
}
