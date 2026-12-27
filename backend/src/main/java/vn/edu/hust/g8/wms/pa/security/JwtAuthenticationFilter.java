package vn.edu.hust.g8.wms.pa.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.edu.hust.g8.wms.dm.dam.TaiKhoanDAM;
import vn.edu.hust.g8.wms.foundation.ApiResponse;
import vn.edu.hust.g8.wms.pd.common.TrangThaiTaiKhoan;
import vn.edu.hust.g8.wms.pd.quantri.TaiKhoan;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Set<String> ALLOWED_BEFORE_PASSWORD_CHANGE = Set.of(
            "/api/v1/auth/login",
            "/api/v1/auth/change-password",
            "/api/v1/auth/me",
            "/api/v1/health"
    );

    private final JwtService jwtService;
    private final TaiKhoanDAM taiKhoanDAM;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            TaiKhoanDAM taiKhoanDAM,
            ObjectMapper objectMapper
    ) {
        this.jwtService = jwtService;
        this.taiKhoanDAM = taiKhoanDAM;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            String token = authHeader.substring(BEARER_PREFIX.length()).trim();
            if (!token.isEmpty() && jwtService.isTokenValid(token)
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                WmsUserPrincipal tokenPrincipal = jwtService.extractPrincipal(token);
                Optional<TaiKhoan> tkOpt = taiKhoanDAM.getById(tokenPrincipal.getTenDangNhap());

                // Kiểm tra trạng thái tài khoản trực tiếp từ CSDL (tài khoản bị khóa không dùng tiếp JWT cũ)
                if (tkOpt.isEmpty() || tkOpt.get().getTrangThai() != TrangThaiTaiKhoan.HOAT_DONG) {
                    writeJsonError(
                            response,
                            HttpServletResponse.SC_UNAUTHORIZED,
                            "Tài khoản đã bị khóa hoặc ngừng hoạt động"
                    );
                    return;
                }

                TaiKhoan tk = tkOpt.get();
                String path = request.getServletPath();
                if (path == null || path.isEmpty()) {
                    path = request.getRequestURI();
                }

                // BR40: Bắt buộc đổi mật khẩu lần đầu trước khi truy cập các API nghiệp vụ
                if (tk.isBatBuocDoiMk()
                        && path.startsWith("/api/v1/")
                        && !ALLOWED_BEFORE_PASSWORD_CHANGE.contains(path)) {
                    writeJsonError(
                            response,
                            HttpServletResponse.SC_FORBIDDEN,
                            "Tài khoản bắt buộc đổi mật khẩu lần đầu trước khi sử dụng hệ thống (BR40)"
                    );
                    return;
                }

                // Nạp vai trò & quyền mới nhất từ CSDL để thu hồi quyền có hiệu lực ngay (BR02)
                var liveRoles = taiKhoanDAM.findRolesByUsername(tk.getTenDangNhap());
                var livePermissions = taiKhoanDAM.findPermissionsByUsername(tk.getTenDangNhap());

                WmsUserPrincipal principal = new WmsUserPrincipal(
                        tk.getTenDangNhap(),
                        "",
                        tokenPrincipal.getMaNv(),
                        tokenPrincipal.getHoTen(),
                        tokenPrincipal.getMaPhongBan(),
                        tk.isBatBuocDoiMk(),
                        true,
                        true,
                        liveRoles,
                        livePermissions
                );
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        principal.getAuthorities()
                );
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        filterChain.doFilter(request, response);
    }

    private void writeJsonError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(message));
    }
}
