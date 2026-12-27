package vn.edu.hust.g8.wms.pa.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;
import vn.edu.hust.g8.wms.pa.config.WmsProperties;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.Date;
import java.util.List;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(WmsProperties properties) {
        String rawSecret = properties.getJwt().getSecret();
        if (rawSecret == null || rawSecret.isBlank()) {
            throw new IllegalStateException("Khóa ký JWT không được để trống");
        }
        byte[] keyBytes = rawSecret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            try {
                keyBytes = MessageDigest.getInstance("SHA-256").digest(keyBytes);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("Không thể khởi tạo khóa ký JWT", e);
            }
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = properties.getJwt().getExpirationMs();
    }

    public String generateToken(WmsUserPrincipal principal) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(principal.getTenDangNhap())
                .claim("maNv", principal.getMaNv())
                .claim("hoTen", principal.getHoTen())
                .claim("maPhongBan", principal.getMaPhongBan())
                .claim("batBuocDoiMk", principal.isBatBuocDoiMk())
                .claim("roles", principal.getRoles())
                .claim("permissions", principal.getPermissions())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isTokenValid(String token) {
        try {
            Claims claims = parseClaims(token);
            String subject = claims.getSubject();
            return subject != null && !subject.isBlank()
                    && claims.getExpiration() != null
                    && claims.getExpiration().after(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public WmsUserPrincipal extractPrincipal(String token) {
        Claims claims = parseClaims(token);
        String username = claims.getSubject();
        String maNv = claims.get("maNv", String.class);
        String hoTen = claims.get("hoTen", String.class);
        String maPhongBan = claims.get("maPhongBan", String.class);
        Boolean batBuocDoiMk = claims.get("batBuocDoiMk", Boolean.class);
        List<String> roles = extractStringList(claims.get("roles"));
        List<String> permissions = extractStringList(claims.get("permissions"));

        return new WmsUserPrincipal(
                username,
                "",
                maNv,
                hoTen,
                maPhongBan,
                Boolean.TRUE.equals(batBuocDoiMk),
                true,
                true,
                roles,
                permissions
        );
    }

    @SuppressWarnings("unchecked")
    private List<String> extractStringList(Object raw) {
        if (raw instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return Collections.emptyList();
    }
}
