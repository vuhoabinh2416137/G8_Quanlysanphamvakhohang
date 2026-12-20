package vn.edu.hust.g8.wms.pa.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class WmsUserPrincipal implements UserDetails {

    private final String tenDangNhap;
    private final String matKhauHash;
    private final String maNv;
    private final String hoTen;
    private final String maPhongBan;
    private final boolean batBuocDoiMk;
    private final boolean enabled;
    private final boolean accountNonLocked;
    private final List<String> roles;
    private final List<String> permissions;
    private final List<GrantedAuthority> authorities;

    public WmsUserPrincipal(
            String tenDangNhap,
            String matKhauHash,
            String maNv,
            String hoTen,
            String maPhongBan,
            boolean batBuocDoiMk,
            boolean enabled,
            boolean accountNonLocked,
            List<String> roles,
            List<String> permissions
    ) {
        this.tenDangNhap = tenDangNhap;
        this.matKhauHash = matKhauHash;
        this.maNv = maNv;
        this.hoTen = hoTen;
        this.maPhongBan = maPhongBan;
        this.batBuocDoiMk = batBuocDoiMk;
        this.enabled = enabled;
        this.accountNonLocked = accountNonLocked;
        this.roles = roles != null ? List.copyOf(roles) : List.of();
        this.permissions = permissions != null ? List.copyOf(permissions) : List.of();

        List<GrantedAuthority> auths = new ArrayList<>();
        for (String role : this.roles) {
            auths.add(new SimpleGrantedAuthority(role));
        }
        for (String perm : this.permissions) {
            auths.add(new SimpleGrantedAuthority(perm));
        }
        this.authorities = Collections.unmodifiableList(auths);
    }

    public String getTenDangNhap() {
        return tenDangNhap;
    }

    public String getMaNv() {
        return maNv;
    }

    public String getHoTen() {
        return hoTen;
    }

    public String getMaPhongBan() {
        return maPhongBan;
    }

    public boolean isBatBuocDoiMk() {
        return batBuocDoiMk;
    }

    public List<String> getRoles() {
        return roles;
    }

    public List<String> getPermissions() {
        return permissions;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return matKhauHash;
    }

    @Override
    public String getUsername() {
        return tenDangNhap;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
