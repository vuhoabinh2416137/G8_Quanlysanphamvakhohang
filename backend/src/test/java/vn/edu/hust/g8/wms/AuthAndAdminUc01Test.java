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

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
class AuthAndAdminUc01Test {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "tenDangNhap", username,
                "matKhau", password
        ));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").value(notNullValue()))
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("token").asText();
    }

    @Test
    void healthAndDashboardSummaryWork() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.db").value("connected"));

        String mgrToken = loginAndGetToken("hieupd.qlk", "Wms@2026");
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tongVatTu").value(greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$.data.tongKho").value(greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.data.canhBaoTonKho[*].maVt", hasItem("VT-MUC-HP85A")));
    }

    @Test
    void loginAllFourRolesAndCheckRbacGuard() throws Exception {
        String adminToken = loginAndGetToken("admin", "Wms@2026");
        String mgrToken = loginAndGetToken("hieupd.qlk", "Wms@2026");
        String deptToken = loginAndGetToken("hieulc.kt", "Wms@2026");
        String staffToken = loginAndGetToken("ducdd.kho", "Wms@2026");

        assertFalse(adminToken.isBlank());
        assertFalse(mgrToken.isBlank());
        assertFalse(staffToken.isBlank());

        // /auth/me works
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenDangNhap").value("hieulc.kt"))
                .andExpect(jsonPath("$.data.roles", hasItem("ROLE_DEPT_STAFF")));

        // RBAC: DEPT_STAFF cannot access /api/v1/admin/users -> 403
        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + deptToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        // ADMIN can access /api/v1/admin/roles (4 roles) & /api/v1/admin/permissions
        mockMvc.perform(get("/api/v1/admin/roles")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(4));

        mockMvc.perform(get("/api/v1/admin/permissions")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(greaterThanOrEqualTo(10)));

        // BR02 strict RBAC: ADMIN cannot create allocation requests or view XNT reports
        mockMvc.perform(post("/api/v1/allocations/requests")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "ngayMongMuonNhan", java.time.LocalDate.now().plusDays(1).toString(),
                                "mucDichSuDung", "Admin test",
                                "items", List.of(Map.of("maVt", "VT-GIAY-A4", "soLuongYeuCau", 1))
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/reports/xnt")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // BR02 / PERM_AUDIT_VIEW: non-Admin dashboard summary must NOT expose audit logs
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hoatDongGanDay.length()").value(0));

        // ADMIN dashboard summary DOES show audit logs
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hoatDongGanDay.length()").value(greaterThanOrEqualTo(1)));

        // Role permissions update works
        mockMvc.perform(put("/api/v1/admin/roles/ROLE_DEPT_STAFF/permissions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "permissions", List.of("PERM_REQUEST_CREATE", "PERM_REQUEST_TRACK")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions.length()").value(2));
    }

    @Test
    void adminCreateDeptEmployeeUserDuplicateCccdBr39AndLockoutBr03AndChangePasswordBr40() throws Exception {
        String adminToken = loginAndGetToken("admin", "Wms@2026");

        // 1. Create Department (BR30)
        String deptBody = objectMapper.writeValueAsString(Map.of(
                "maPhongBan", "PB-TEST-UC01",
                "tenPhongBan", "Phòng Kiểm thử UC01",
                "dienThoai", "024-9999-0001",
                "diaDiem", "Tầng 5",
                "hanMucKy", 10000000
        ));
        mockMvc.perform(post("/api/v1/admin/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(deptBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maPhongBan").value("PB-TEST-UC01"));

        // Duplicate dept code -> 409
        mockMvc.perform(post("/api/v1/admin/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(deptBody))
                .andExpect(status().isConflict());

        // Delete referenced dept PB-KT -> 409 (BR31)
        mockMvc.perform(delete("/api/v1/admin/departments/PB-KT")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // 2. Create Employee + duplicate CCCD check (BR39)
        String empBody = objectMapper.writeValueAsString(Map.of(
                "maNv", "NV-UC01-01",
                "hoTen", "Trần Văn Kiểm Thử",
                "cccd", "001099887766",
                "email", "uc01.test@organization.vn",
                "dienThoai", "0988776655",
                "chucVu", "Chuyên viên",
                "maPhongBan", "PB-TEST-UC01"
        ));
        mockMvc.perform(post("/api/v1/admin/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maNv").value("NV-UC01-01"));

        String dupCccdBody = objectMapper.writeValueAsString(Map.of(
                "maNv", "NV-UC01-02",
                "hoTen", "Trần Trùng CCCD",
                "cccd", "001099887766",
                "email", "uc01.other@organization.vn",
                "dienThoai", "0988776656",
                "maPhongBan", "PB-TEST-UC01"
        ));
        mockMvc.perform(post("/api/v1/admin/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dupCccdBody))
                .andExpect(status().isConflict());

        // 3. Create User -> batBuocDoiMk = true
        String userBody = objectMapper.writeValueAsString(Map.of(
                "tenDangNhap", "uc01.tester",
                "matKhau", "Init@2026",
                "maNv", "NV-UC01-01",
                "roles", List.of("ROLE_DEPT_STAFF")
        ));
        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batBuocDoiMk").value(true));

        // 4. 5 consecutive failed logins -> BR03 lockout
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "tenDangNhap", "uc01.tester",
                                    "matKhau", "WrongPwd!"
                            ))))
                    .andExpect(status().isUnauthorized());
        }

        // 6th attempt even with right password -> 403 Forbidden
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenDangNhap", "uc01.tester",
                                "matKhau", "Init@2026"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("khóa")));

        // 5. Unlock account -> resets soLanSai
        mockMvc.perform(patch("/api/v1/admin/users/uc01.tester/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("trangThai", "HOAT_DONG"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("HOAT_DONG"))
                .andExpect(jsonPath("$.data.soLanSai").value(0));

        // 6. Login & BR40 backend enforcement: cannot access business API before changing password
        String testerToken = loginAndGetToken("uc01.tester", "Init@2026");
        mockMvc.perform(get("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + testerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("BR40")));

        // Change password (BR40) -> batBuocDoiMk = false
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + testerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "matKhauCu", "Init@2026",
                                "matKhauMoi", "NewPass@2026"
                        ))))
                .andExpect(status().isOk());

        // Now business API succeeds
        String newTesterToken = loginAndGetToken("uc01.tester", "NewPass@2026");
        mockMvc.perform(get("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + newTesterToken))
                .andExpect(status().isOk());

        MvcResult meAfter = mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + newTesterToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode meJson = objectMapper.readTree(meAfter.getResponse().getContentAsString());
        assertEquals(false, meJson.path("data").path("batBuocDoiMk").asBoolean());

        // 7. Reset password sets batBuocDoiMk back to true, and update roles
        mockMvc.perform(put("/api/v1/admin/users/uc01.tester/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("roles", List.of("ROLE_DEPT_STAFF", "ROLE_WAREHOUSE_STAFF")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles.length()").value(2));

        mockMvc.perform(post("/api/v1/admin/users/uc01.tester/reset-password")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        MvcResult auditLogs = mockMvc.perform(get("/api/v1/admin/audit-logs?limit=20")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(objectMapper.readTree(auditLogs.getResponse().getContentAsString()).path("data").size() > 0);
    }
}
