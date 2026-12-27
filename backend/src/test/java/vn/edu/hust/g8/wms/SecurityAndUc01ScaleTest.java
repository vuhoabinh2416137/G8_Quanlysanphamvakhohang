package vn.edu.hust.g8.wms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.edu.hust.g8.wms.dm.dam.NhatKyKiemToanDAM;
import vn.edu.hust.g8.wms.pa.config.WmsProperties;
import vn.edu.hust.g8.wms.pa.security.JwtService;
import vn.edu.hust.g8.wms.pd.quantri.NhatKyKiemToan;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class SecurityAndUc01ScaleTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private WmsProperties wmsProperties;

    @Autowired
    private NhatKyKiemToanDAM nhatKyKiemToanDAM;

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenDangNhap", username,
                                "matKhau", password
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    private SecretKey signingKey() throws Exception {
        byte[] keyBytes = wmsProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            keyBytes = MessageDigest.getInstance("SHA-256").digest(keyBytes);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    @Test
    void unauthenticatedRequestsReturn401JsonWithoutStackLeak() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UP"));

        for (String endpoint : List.of(
                "/api/v1/auth/me",
                "/api/v1/admin/users",
                "/api/v1/catalog/items",
                "/api/v1/dashboard/summary"
        )) {
            mockMvc.perform(get(endpoint))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.success").value(false));
        }
    }

    @Test
    void tamperedExpiredAndAlgNoneJwtTokensAreRejected() throws Exception {
        String validToken = loginAndGetToken("admin", "Wms@2026");
        String[] parts = validToken.split("\\.");
        assertEquals(3, parts.length);

        // 1. Tampered signature
        String tamperedSig = parts[0] + "." + parts[1] + ".invalidsignatureXYZ";
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + tamperedSig))
                .andExpect(status().isUnauthorized());

        // 2. Tampered payload (privilege escalation attempt)
        String forgedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"admin\",\"roles\":[\"ROLE_ADMIN\"]}".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + parts[0] + "." + forgedPayload + "." + parts[2]))
                .andExpect(status().isUnauthorized());

        // 3. Unsigned alg=none JWT
        String noneHeader = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String noneJwt = noneHeader + "." + parts[1] + ".";
        assertFalse(jwtService.isTokenValid(noneJwt));
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + noneJwt))
                .andExpect(status().isUnauthorized());

        // 4. Expired JWT
        String expiredJwt = Jwts.builder()
                .subject("admin")
                .claim("roles", List.of("ROLE_ADMIN"))
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(signingKey())
                .compact();
        assertFalse(jwtService.isTokenValid(expiredJwt));
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + expiredJwt))
                .andExpect(status().isUnauthorized());

        // 5. Blank subject JWT rejected
        String blankSubJwt = Jwts.builder()
                .subject("   ")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(signingKey())
                .compact();
        assertFalse(jwtService.isTokenValid(blankSubJwt));
    }

    @Test
    void revokedRoleAndLockedAccountImmediatelyTakeEffectOnExistingJwt() throws Exception {
        String adminToken = loginAndGetToken("admin", "Wms@2026");

        // Create temporary admin user
        mockMvc.perform(post("/api/v1/admin/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maNv", "NV-SEC-REVOKE",
                                "hoTen", "Nhân viên Thu hồi Quyền",
                                "cccd", "001088776601",
                                "email", "sec.revoke@organization.vn",
                                "dienThoai", "0900112201",
                                "maPhongBan", "PB-HC"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenDangNhap", "sec.revoke",
                                "matKhau", "Init@2026",
                                "maNv", "NV-SEC-REVOKE",
                                "roles", List.of("ROLE_ADMIN")
                        ))))
                .andExpect(status().isOk());

        // Complete BR40 first-login password change
        String initToken = loginAndGetToken("sec.revoke", "Init@2026");
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + initToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "matKhauCu", "Init@2026",
                                "matKhauMoi", "SecRevoke@2026"
                        ))))
                .andExpect(status().isOk());

        String oldJwtWithAdmin = loginAndGetToken("sec.revoke", "SecRevoke@2026");
        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + oldJwtWithAdmin))
                .andExpect(status().isOk());

        // Primary admin downgrades sec.revoke from ROLE_ADMIN -> ROLE_DEPT_STAFF
        mockMvc.perform(put("/api/v1/admin/users/sec.revoke/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("roles", List.of("ROLE_DEPT_STAFF")))))
                .andExpect(status().isOk());

        // Existing JWT must immediately fail with 403 on admin endpoints (live RBAC check)
        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + oldJwtWithAdmin))
                .andExpect(status().isForbidden());

        // Lock account -> existing JWT immediately returns 401
        mockMvc.perform(patch("/api/v1/admin/users/sec.revoke/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("trangThai", "BI_KHOA"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + oldJwtWithAdmin))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void br03LockoutAtFiveFailuresAndResetOnSuccessfulAttempt() throws Exception {
        String adminToken = loginAndGetToken("admin", "Wms@2026");

        mockMvc.perform(post("/api/v1/admin/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maNv", "NV-SEC-BR03",
                                "hoTen", "Nhân viên BR03",
                                "cccd", "001088776602",
                                "email", "sec.br03@organization.vn",
                                "dienThoai", "0900112202",
                                "maPhongBan", "PB-KT"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenDangNhap", "sec.br03",
                                "matKhau", "Pass@2026",
                                "maNv", "NV-SEC-BR03",
                                "roles", List.of("ROLE_DEPT_STAFF")
                        ))))
                .andExpect(status().isOk());

        // 4 failed attempts -> still unlocked, 5th succeeds and resets counter to 0
        for (int i = 1; i <= 4; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "tenDangNhap", "sec.br03",
                                    "matKhau", "WrongPwd!"
                            ))))
                    .andExpect(status().isUnauthorized());
        }
        loginAndGetToken("sec.br03", "Pass@2026");

        // Verify counter was reset to 0
        MvcResult usersRes = mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode users = objectMapper.readTree(usersRes.getResponse().getContentAsString()).path("data");
        boolean foundReset = false;
        for (JsonNode u : users) {
            if ("sec.br03".equals(u.path("tenDangNhap").asText())) {
                assertEquals(0, u.path("soLanSai").asInt());
                assertEquals("HOAT_DONG", u.path("trangThai").asText());
                foundReset = true;
            }
        }
        assertTrue(foundReset);

        // Now 5 consecutive failures -> locked (BR03)
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "tenDangNhap", "sec.br03",
                                    "matKhau", "WrongAgain!"
                            ))))
                    .andExpect(status().isUnauthorized());
        }

        // Subsequent attempt with valid password -> 403 Forbidden
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenDangNhap", "sec.br03",
                                "matKhau", "Pass@2026"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("khóa")));
    }

    @Test
    void br40ForcedPasswordChangeBlocksBusinessApisAndValidatesRules() throws Exception {
        // Seeded ducanh.kho has bat_buoc_doi_mk = true: verify blocked on business APIs & allowed on /auth/me, /auth/login
        String ducAnhToken = loginAndGetToken("ducanh.kho", "Wms@2026");

        mockMvc.perform(get("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + ducAnhToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("BR40")));

        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + ducAnhToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("BR40")));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + ducAnhToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batBuocDoiMk").value(true));

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("Authorization", "Bearer " + ducAnhToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenDangNhap", "ducanh.kho",
                                "matKhau", "Wms@2026"
                        ))))
                .andExpect(status().isOk());

        // Create dedicated user to test full BR40 password change & unlock without mutating seeded ducanh.kho
        String adminToken = loginAndGetToken("admin", "Wms@2026");
        mockMvc.perform(post("/api/v1/admin/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maNv", "NV-SEC-BR40",
                                "hoTen", "Nhân viên BR40",
                                "cccd", "001088776603",
                                "email", "sec.br40@organization.vn",
                                "dienThoai", "0900112203",
                                "maPhongBan", "PB-KT"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenDangNhap", "sec.br40",
                                "matKhau", "Wms@2026",
                                "maNv", "NV-SEC-BR40",
                                "roles", List.of("ROLE_DEPT_STAFF")
                        ))))
                .andExpect(status().isOk());

        String tempToken = loginAndGetToken("sec.br40", "Wms@2026");

        // Validation errors on change-password
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + tempToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "matKhauCu", "WrongOld@1",
                                "matKhauMoi", "NewPass@2026"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + tempToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "matKhauCu", "Wms@2026",
                                "matKhauMoi", "Wms@2026"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + tempToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "matKhauCu", "Wms@2026",
                                "matKhauMoi", "123"
                        ))))
                .andExpect(status().isBadRequest());

        // Valid change password -> unlocks business APIs
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + tempToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "matKhauCu", "Wms@2026",
                                "matKhauMoi", "SecBr40@2026"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/catalog/items")
                        .header("Authorization", "Bearer " + tempToken))
                .andExpect(status().isOk());
    }

    @Test
    void globalExceptionHandlerReturnsProperHttpCodesWithoutLeaks() throws Exception {
        String adminToken = loginAndGetToken("admin", "Wms@2026");

        // Unknown path -> 404 (not 500)
        mockMvc.perform(get("/api/v1/admin/nonexistent-route-check")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message", not(containsString("java."))));

        // Unsupported HTTP method -> 405 (not 500)
        mockMvc.perform(delete("/api/v1/health"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.success").value(false));

        // Malformed JSON -> 400
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void rbacMatrixAcrossAllFourRolesStrictLeastPrivilege() throws Exception {
        String adminToken = loginAndGetToken("admin", "Wms@2026");
        String mgrToken = loginAndGetToken("hieupd.qlk", "Wms@2026");
        String deptToken = loginAndGetToken("hieulc.kt", "Wms@2026");
        String staffToken = loginAndGetToken("ducdd.kho", "Wms@2026");

        // Non-admins blocked from /api/v1/admin/**
        for (String token : List.of(mgrToken, deptToken, staffToken)) {
            mockMvc.perform(get("/api/v1/admin/departments").header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/admin/audit-logs").header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }

        // Dashboard RBAC: only ROLE_ADMIN sees hoatDongGanDay
        for (String token : List.of(mgrToken, deptToken, staffToken)) {
            mockMvc.perform(get("/api/v1/dashboard/summary").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.hoatDongGanDay.length()").value(0));
        }
        mockMvc.perform(get("/api/v1/dashboard/summary").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hoatDongGanDay.length()").value(greaterThanOrEqualTo(1)));

        // Non-managers blocked from catalog write APIs
        String catBody = objectMapper.writeValueAsString(Map.of("maDanhMuc", "DM-NOPE", "tenDanhMuc", "Nope"));
        for (String token : List.of(adminToken, deptToken, staffToken)) {
            mockMvc.perform(post("/api/v1/catalog/categories")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(catBody))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void preventSelfLockoutAndRemovingLastAdminRole() throws Exception {
        String adminToken = loginAndGetToken("admin", "Wms@2026");

        // Cannot lock or deactivate self
        mockMvc.perform(patch("/api/v1/admin/users/admin/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("trangThai", "BI_KHOA"))))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(patch("/api/v1/admin/users/admin/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("trangThai", "NGUNG_HOAT_DONG"))))
                .andExpect(status().isUnprocessableEntity());

        // Cannot remove ROLE_ADMIN from self / last active admin
        mockMvc.perform(put("/api/v1/admin/users/admin/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("roles", List.of("ROLE_WAREHOUSE_MGR")))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void departmentValidationAndBr30Br31Enforcement() throws Exception {
        String adminToken = loginAndGetToken("admin", "Wms@2026");

        // Blank code -> 422
        mockMvc.perform(post("/api/v1/admin/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "   ",
                                "tenPhongBan", "Phòng trống mã"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Negative hanMucKy -> 400
        mockMvc.perform(post("/api/v1/admin/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-NEG",
                                "tenPhongBan", "Phòng âm hạn mức",
                                "hanMucKy", -100
                        ))))
                .andExpect(status().isBadRequest());

        // Invalid status -> 422 (not SQL check 409)
        mockMvc.perform(post("/api/v1/admin/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-BADST",
                                "tenPhongBan", "Phòng sai trạng thái",
                                "trangThai", "INVALID_STATE"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Create, duplicate (BR30), update, delete unreferenced
        mockMvc.perform(post("/api/v1/admin/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-SCALE-01",
                                "tenPhongBan", "Phòng Scale 01",
                                "hanMucKy", 5000000
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/admin/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maPhongBan", "PB-SCALE-01",
                                "tenPhongBan", "Trùng mã PB"
                        ))))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/v1/admin/departments/PB-SCALE-01")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenPhongBan", "Phòng Scale 01 Updated",
                                "hanMucKy", 7500000,
                                "trangThai", "NGUNG_HOAT_DONG"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai").value("NGUNG_HOAT_DONG"));

        mockMvc.perform(delete("/api/v1/admin/departments/PB-SCALE-01")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Referenced department blocked (BR31)
        mockMvc.perform(delete("/api/v1/admin/departments/PB-KT")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());
    }

    @Test
    void employeeValidationCaseInsensitiveEmailBr39AndBlankDeptFk() throws Exception {
        String adminToken = loginAndGetToken("admin", "Wms@2026");

        // Blank maPhongBan normalized to null (no FK violation)
        mockMvc.perform(post("/api/v1/admin/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maNv", "NV-NODEPT-01",
                                "hoTen", "Nhân viên Không Phòng",
                                "cccd", "001077665501",
                                "email", "Nodept.Test@organization.vn",
                                "dienThoai", "0901234567",
                                "maPhongBan", "   "
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maNv").value("NV-NODEPT-01"));

        // Case-insensitive duplicate email rejected (BR39)
        mockMvc.perform(post("/api/v1/admin/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maNv", "NV-NODEPT-02",
                                "hoTen", "Trùng Email Hoa Thường",
                                "cccd", "001077665502",
                                "email", "nodept.test@ORGANIZATION.VN",
                                "dienThoai", "0901234568"
                        ))))
                .andExpect(status().isConflict());

        // Duplicate CCCD rejected (BR39)
        mockMvc.perform(post("/api/v1/admin/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maNv", "NV-NODEPT-03",
                                "hoTen", "Trùng CCCD",
                                "cccd", " 001077665501 ",
                                "email", "unique.emp03@organization.vn",
                                "dienThoai", "0901234569"
                        ))))
                .andExpect(status().isConflict());

        // Invalid status -> 422
        mockMvc.perform(post("/api/v1/admin/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maNv", "NV-BADST-01",
                                "hoTen", "Sai trạng thái",
                                "cccd", "001077665599",
                                "email", "badst@organization.vn",
                                "dienThoai", "0901234599",
                                "trangThai", "UNKNOWN_STATUS"
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Update own employee keeping same email works; changing to another's email (different case) -> 409
        mockMvc.perform(put("/api/v1/admin/employees/NV-NODEPT-01")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "hoTen", "Nhân viên Đã Sửa",
                                "cccd", "001077665501",
                                "email", "Nodept.Test@organization.vn",
                                "dienThoai", "0901234567",
                                "maPhongBan", "PB-HC"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maPhongBan").value("PB-HC"));

        mockMvc.perform(put("/api/v1/admin/employees/NV-NODEPT-01")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "hoTen", "Nhân viên Đụng Email",
                                "cccd", "001077665501",
                                "email", "HIEULC.KT@ORGANIZATION.VN",
                                "dienThoai", "0901234567",
                                "maPhongBan", "PB-HC"
                        ))))
                .andExpect(status().isConflict());
    }

    @Test
    void userCreationRoleDeduplicationAndWeakPasswordRejection() throws Exception {
        String adminToken = loginAndGetToken("admin", "Wms@2026");

        mockMvc.perform(post("/api/v1/admin/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "maNv", "NV-DEDUP-01",
                                "hoTen", "Nhân viên Dedup Role",
                                "cccd", "001066554401",
                                "email", "dedup.role@organization.vn",
                                "dienThoai", "0912000111",
                                "maPhongBan", "PB-TC"
                        ))))
                .andExpect(status().isOk());

        // Weak password < 6 chars rejected -> 422
        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenDangNhap", "dedup.user",
                                "matKhau", "123",
                                "maNv", "NV-DEDUP-01",
                                "roles", List.of("ROLE_DEPT_STAFF")
                        ))))
                .andExpect(status().isUnprocessableEntity());

        // Duplicate roles in list deduplicated cleanly (no SQL PK crash)
        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tenDangNhap", "dedup.user",
                                "matKhau", "Valid@2026",
                                "maNv", "NV-DEDUP-01",
                                "roles", List.of("ROLE_DEPT_STAFF", "ROLE_DEPT_STAFF")
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles.length()").value(1));

        // Reset password with short custom password rejected -> 422
        mockMvc.perform(post("/api/v1/admin/users/dedup.user/reset-password")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("matKhauMoi", "abc"))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rolePermissionsAndAuditLogAppendOnlyBr08() throws Exception {
        String adminToken = loginAndGetToken("admin", "Wms@2026");

        // Unknown permission -> 404
        mockMvc.perform(put("/api/v1/admin/roles/ROLE_DEPT_STAFF/permissions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "permissions", List.of("PERM_NONEXISTENT")
                        ))))
                .andExpect(status().isNotFound());

        // Filtered audit logs
        mockMvc.perform(get("/api/v1/admin/audit-logs?tenDangNhap=admin&limit=5")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(greaterThanOrEqualTo(1)));

        // BR08: Audit log DAM forbids update/delete
        NhatKyKiemToan dummy = new NhatKyKiemToan();
        dummy.setMaLog(1L);
        assertThrows(UnsupportedOperationException.class, () -> nhatKyKiemToanDAM.update(dummy));
        assertThrows(UnsupportedOperationException.class, () -> nhatKyKiemToanDAM.delete(dummy));
    }

    @Test
    void corsAllowsConfiguredOriginAndExposesContentDisposition() throws Exception {
        mockMvc.perform(options("/api/v1/reports/xnt/export")
                        .header("Origin", "http://localhost:8080")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8080"))
                .andExpect(header().string("Access-Control-Expose-Headers", containsString("Content-Disposition")));
    }
}
