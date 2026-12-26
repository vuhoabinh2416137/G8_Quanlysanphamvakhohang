-- =============================================================================
-- SCHEMA CSDL (DDL) - warehouse_db (PostgreSQL 16 - TCP Port 5432)
-- Hệ thống Quản lý Kho hàng và Vật tư Nội bộ Tổ chức (IT3120 - Nhóm 8)
-- Kiến trúc chuẩn hóa 3NF: 23 Bảng + 02 SQL Views + 10 Chỉ mục (Indexes)
-- Đồng bộ tuyệt đối với tài liệu đặc tả 7-Chain-Quản lý kho.docx (§II.3.3)
-- Lưu ý nghiệp vụ: Quản lý tài sản & kho nội bộ - KHÔNG CÓ MUA BÁN THƯƠNG MẠI
-- =============================================================================

-- Xóa các View và Bảng cũ theo thứ tự phụ thuộc ngược (Idempotent)
DROP VIEW IF EXISTS v_bao_cao_xnt CASCADE;
DROP VIEW IF EXISTS v_canh_bao_ton_kho CASCADE;

DROP TABLE IF EXISTS muc_xuat_kho CASCADE;
DROP TABLE IF EXISTS phieu_xuat_kho CASCADE;
DROP TABLE IF EXISTS muc_nhap_kho CASCADE;
DROP TABLE IF EXISTS phieu_nhap_kho CASCADE;
DROP TABLE IF EXISTS muc_kiem_ke CASCADE;
DROP TABLE IF EXISTS phien_kiem_ke CASCADE;
DROP TABLE IF EXISTS lich_su_phe_duyet CASCADE;
DROP TABLE IF EXISTS chi_tiet_yeu_cau CASCADE;
DROP TABLE IF EXISTS yeu_cau_cap_phat CASCADE;
DROP TABLE IF EXISTS the_kho CASCADE;
DROP TABLE IF EXISTS ton_kho CASCADE;
DROP TABLE IF EXISTS vi_tri_kho CASCADE;
DROP TABLE IF EXISTS kho CASCADE;
DROP TABLE IF EXISTS vat_tu CASCADE;
DROP TABLE IF EXISTS danh_muc CASCADE;
DROP TABLE IF EXISTS nhat_ky_kiem_toan CASCADE;
DROP TABLE IF EXISTS vai_tro_quyen CASCADE;
DROP TABLE IF EXISTS tai_khoan_vai_tro CASCADE;
DROP TABLE IF EXISTS quyen CASCADE;
DROP TABLE IF EXISTS vai_tro CASCADE;
DROP TABLE IF EXISTS tai_khoan CASCADE;
DROP TABLE IF EXISTS nhan_vien CASCADE;
DROP TABLE IF EXISTS phong_ban CASCADE;

-- =============================================================================
-- NHÓM 1: TỔ CHỨC, NHÂN SỰ, BẢO MẬT RBAC & KIỂM TOÁN (BẢNG 1 - 8)
-- =============================================================================

-- 1. Bảng Phòng ban / Đơn vị nội bộ (han_muc_ky: hạn mức giá trị cấp phát trong kỳ)
CREATE TABLE phong_ban (
    ma_phong_ban VARCHAR(30) PRIMARY KEY,
    ten_phong_ban VARCHAR(150) NOT NULL,
    dien_thoai VARCHAR(20),
    dia_diem VARCHAR(255),
    han_muc_ky NUMERIC(15,2) NOT NULL DEFAULT 0 CHECK (han_muc_ky >= 0),
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'HOAT_DONG'
        CHECK (trang_thai IN ('HOAT_DONG', 'NGUNG_HOAT_DONG'))
);

-- 2. Bảng Nhân viên cơ quan (BR39: CCCD và Email là duy nhất)
CREATE TABLE nhan_vien (
    ma_nv VARCHAR(30) PRIMARY KEY,
    ho_ten VARCHAR(100) NOT NULL,
    cccd VARCHAR(20) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    dien_thoai VARCHAR(20) NOT NULL,
    chuc_vu VARCHAR(100),
    ma_phong_ban VARCHAR(30),
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'DANG_LAM_VIEC'
        CHECK (trang_thai IN ('DANG_LAM_VIEC', 'TAM_NGHI', 'NGHI_VIEC')),
    CONSTRAINT fk_nv_phongban FOREIGN KEY (ma_phong_ban) REFERENCES phong_ban(ma_phong_ban)
);

-- 3. Bảng Tài khoản hệ thống (BCrypt Hash, khóa khi sai quá ngưỡng, bắt buộc đổi MK lần đầu)
CREATE TABLE tai_khoan (
    ten_dang_nhap VARCHAR(50) PRIMARY KEY,
    mat_khau_hash VARCHAR(255) NOT NULL,
    ma_nv VARCHAR(30) UNIQUE NOT NULL,
    so_lan_sai INT NOT NULL DEFAULT 0 CHECK (so_lan_sai >= 0),
    bat_buoc_doi_mk BOOLEAN NOT NULL DEFAULT TRUE,
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'HOAT_DONG'
        CHECK (trang_thai IN ('HOAT_DONG', 'BI_KHOA', 'NGUNG_HOAT_DONG')),
    CONSTRAINT fk_tk_nv FOREIGN KEY (ma_nv) REFERENCES nhan_vien(ma_nv)
);

-- 4. Bảng Vai trò RBAC
CREATE TABLE vai_tro (
    ma_vai_tro VARCHAR(30) PRIMARY KEY,
    ten_vai_tro VARCHAR(100) NOT NULL,
    mo_ta TEXT
);

-- 5. Bảng Quyền chi tiết hệ thống
CREATE TABLE quyen (
    ma_quyen VARCHAR(50) PRIMARY KEY,
    ten_quyen VARCHAR(100) NOT NULL,
    phan_he VARCHAR(100) NOT NULL
);

-- 6. Bảng Liên kết Tài khoản - Vai trò (N-N)
CREATE TABLE tai_khoan_vai_tro (
    ten_dang_nhap VARCHAR(50) NOT NULL,
    ma_vai_tro VARCHAR(30) NOT NULL,
    PRIMARY KEY (ten_dang_nhap, ma_vai_tro),
    CONSTRAINT fk_tkvt_tk FOREIGN KEY (ten_dang_nhap) REFERENCES tai_khoan(ten_dang_nhap) ON DELETE CASCADE,
    CONSTRAINT fk_tkvt_vt FOREIGN KEY (ma_vai_tro) REFERENCES vai_tro(ma_vai_tro) ON DELETE CASCADE
);

-- 7. Bảng Liên kết Vai trò - Quyền (N-N)
CREATE TABLE vai_tro_quyen (
    ma_vai_tro VARCHAR(30) NOT NULL,
    ma_quyen VARCHAR(50) NOT NULL,
    PRIMARY KEY (ma_vai_tro, ma_quyen),
    CONSTRAINT fk_vtq_vt FOREIGN KEY (ma_vai_tro) REFERENCES vai_tro(ma_vai_tro) ON DELETE CASCADE,
    CONSTRAINT fk_vtq_q FOREIGN KEY (ma_quyen) REFERENCES quyen(ma_quyen) ON DELETE CASCADE
);

-- 8. Bảng Nhật ký kiểm toán an toàn (Audit Log)
CREATE TABLE nhat_ky_kiem_toan (
    ma_log BIGSERIAL PRIMARY KEY,
    ma_tham_chieu VARCHAR(30) UNIQUE,
    ten_dang_nhap VARCHAR(50),
    hanh_dong VARCHAR(100) NOT NULL,
    doi_tuong VARCHAR(150),
    dia_chi_ip VARCHAR(45),
    thoi_diem TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_nkkt_tk FOREIGN KEY (ten_dang_nhap) REFERENCES tai_khoan(ten_dang_nhap)
);

-- =============================================================================
-- NHÓM 2: DANH MỤC, VẬT TƯ, KHO BÃI, TỒN KHO & THẺ KHO (BẢNG 9 - 14)
-- =============================================================================

-- 9. Bảng Danh mục vật tư (Phân cấp đệ quy cây đa tầng)
CREATE TABLE danh_muc (
    ma_danh_muc VARCHAR(30) PRIMARY KEY,
    ten_danh_muc VARCHAR(150) NOT NULL,
    mo_ta TEXT,
    ma_danh_muc_cha VARCHAR(30),
    CONSTRAINT fk_danhmuc_cha FOREIGN KEY (ma_danh_muc_cha) REFERENCES danh_muc(ma_danh_muc),
    CONSTRAINT chk_danhmuc_khong_tu_tham_chieu CHECK (ma_danh_muc_cha IS NULL OR ma_danh_muc_cha <> ma_danh_muc)
);

-- 10. Bảng Vật tư / Thiết bị (ORM Mapping: Entity VatTu <-> Table vat_tu)
CREATE TABLE vat_tu (
    ma_vt VARCHAR(30) PRIMARY KEY,
    ten_vt VARCHAR(255) NOT NULL,
    don_vi_tinh VARCHAR(50) NOT NULL,
    quy_cach TEXT,
    hinh_anh_url VARCHAR(500),
    ma_danh_muc VARCHAR(30),
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'DANG_SU_DUNG'
        CHECK (trang_thai IN ('DU_THAO', 'DANG_SU_DUNG', 'TAM_KHOA_KIEM_KE', 'NGUNG_SU_DUNG', 'CHO_THANH_LY')),
    CONSTRAINT fk_vt_danhmuc FOREIGN KEY (ma_danh_muc) REFERENCES danh_muc(ma_danh_muc)
);

-- 11. Bảng Kho nội bộ
CREATE TABLE kho (
    ma_kho VARCHAR(30) PRIMARY KEY,
    ten_kho VARCHAR(150) NOT NULL,
    dia_chi VARCHAR(255) NOT NULL,
    so_dien_thoai VARCHAR(20),
    ma_quan_ly VARCHAR(30),
    CONSTRAINT fk_kho_quanly FOREIGN KEY (ma_quan_ly) REFERENCES nhan_vien(ma_nv)
);

-- 12. Bảng Vị trí lưu kho 4 cấp (Dãy kệ - Kệ - Tầng - Ô kệ)
CREATE TABLE vi_tri_kho (
    ma_vi_tri VARCHAR(30) PRIMARY KEY,
    ma_kho VARCHAR(30) NOT NULL,
    day_ke VARCHAR(30) NOT NULL,
    ke VARCHAR(30) NOT NULL,
    tang VARCHAR(30) NOT NULL,
    o_ke VARCHAR(30) NOT NULL,
    CONSTRAINT uq_vitri_kho_4cap UNIQUE (ma_kho, day_ke, ke, tang, o_ke),
    CONSTRAINT fk_vitri_kho FOREIGN KEY (ma_kho) REFERENCES kho(ma_kho) ON DELETE CASCADE
);

-- 13. Bảng Tồn kho & Định mức tồn theo từng kho và vật tư (Association Class Kho <-> VatTu)
CREATE TABLE ton_kho (
    ma_kho VARCHAR(30) NOT NULL,
    ma_vt VARCHAR(30) NOT NULL,
    so_luong_thuc_te INT NOT NULL DEFAULT 0 CHECK (so_luong_thuc_te >= 0),
    so_luong_da_giu_cho INT NOT NULL DEFAULT 0 CHECK (so_luong_da_giu_cho >= 0),
    nguong_toi_thieu INT NOT NULL DEFAULT 0 CHECK (nguong_toi_thieu >= 0),
    nguong_toi_da INT NOT NULL,
    dang_khoa_kiem_ke BOOLEAN NOT NULL DEFAULT FALSE,
    ngay_cap_nhat TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (ma_kho, ma_vt),
    CONSTRAINT chk_tonkho_giucho CHECK (so_luong_thuc_te >= so_luong_da_giu_cho),
    CONSTRAINT chk_tonkho_nguong CHECK (nguong_toi_thieu < nguong_toi_da),
    CONSTRAINT fk_tonkho_kho FOREIGN KEY (ma_kho) REFERENCES kho(ma_kho),
    CONSTRAINT fk_tonkho_vattu FOREIGN KEY (ma_vt) REFERENCES vat_tu(ma_vt)
);

-- 14. Bảng Thẻ kho - Sổ cái biến động tồn kho bất biến (Append-only Ledger)
CREATE TABLE the_kho (
    ma_the_kho BIGSERIAL PRIMARY KEY,
    ma_kho VARCHAR(30) NOT NULL,
    ma_vt VARCHAR(30) NOT NULL,
    loai_giao_dich VARCHAR(30) NOT NULL
        CHECK (loai_giao_dich IN ('NHAP_KHO', 'XUAT_KHO', 'KIEM_KE_THUA', 'KIEM_KE_THIEU')),
    so_luong_phat_sinh INT NOT NULL CHECK (so_luong_phat_sinh <> 0),
    ton_sau_giao_dich INT NOT NULL CHECK (ton_sau_giao_dich >= 0),
    ma_chung_tu VARCHAR(50) NOT NULL,
    thoi_diem TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_thekho_kho FOREIGN KEY (ma_kho) REFERENCES kho(ma_kho),
    CONSTRAINT fk_thekho_vattu FOREIGN KEY (ma_vt) REFERENCES vat_tu(ma_vt)
);

-- =============================================================================
-- NHÓM 3: YÊU CẦU & PHÊ DUYỆT CẤP PHÁT VẬT TƯ (BẢNG 15 - 17)
-- =============================================================================

-- 15. Bảng Yêu cầu cấp phát vật tư nội bộ
CREATE TABLE yeu_cau_cap_phat (
    ma_yeu_cau VARCHAR(30) PRIMARY KEY,
    ma_phong_ban VARCHAR(30) NOT NULL,
    ma_nv_yeu_cau VARCHAR(30) NOT NULL,
    ma_kho_duyet VARCHAR(30),
    ngay_yeu_cau TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ngay_mong_muon_nhan DATE NOT NULL,
    muc_dich_su_dung TEXT NOT NULL,
    ly_do_tu_choi TEXT,
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'MOI_TAO'
        CHECK (trang_thai IN ('MOI_TAO', 'CHO_DUYET', 'DA_DUYET', 'TU_CHOI', 'DANG_CAP_PHAT', 'HOAN_THANH', 'DA_HUY')),
    CONSTRAINT chk_yccp_ngay_nhan CHECK (ngay_mong_muon_nhan >= ngay_yeu_cau::date),
    CONSTRAINT chk_yccp_ly_do_tu_choi CHECK (
        trang_thai <> 'TU_CHOI' OR (ly_do_tu_choi IS NOT NULL AND length(trim(ly_do_tu_choi)) > 0)
    ),
    CONSTRAINT fk_yccp_phongban FOREIGN KEY (ma_phong_ban) REFERENCES phong_ban(ma_phong_ban),
    CONSTRAINT fk_yccp_nvyeucau FOREIGN KEY (ma_nv_yeu_cau) REFERENCES nhan_vien(ma_nv),
    CONSTRAINT fk_yccp_khoduyet FOREIGN KEY (ma_kho_duyet) REFERENCES kho(ma_kho)
);

-- 16. Bảng Chi tiết yêu cầu cấp phát
CREATE TABLE chi_tiet_yeu_cau (
    id BIGSERIAL PRIMARY KEY,
    ma_yeu_cau VARCHAR(30) NOT NULL,
    ma_vt VARCHAR(30) NOT NULL,
    so_luong_yeu_cau INT NOT NULL CHECK (so_luong_yeu_cau > 0),
    so_luong_duyet INT NOT NULL DEFAULT 0,
    ghi_chu TEXT,
    CONSTRAINT chk_ctyc_duyet CHECK (so_luong_duyet >= 0 AND so_luong_duyet <= so_luong_yeu_cau),
    CONSTRAINT fk_ctyc_yeucau FOREIGN KEY (ma_yeu_cau) REFERENCES yeu_cau_cap_phat(ma_yeu_cau) ON DELETE CASCADE,
    CONSTRAINT fk_ctyc_vattu FOREIGN KEY (ma_vt) REFERENCES vat_tu(ma_vt)
);

-- 17. Bảng Lịch sử phê duyệt yêu cầu cấp phát
CREATE TABLE lich_su_phe_duyet (
    ma_lich_su BIGSERIAL PRIMARY KEY,
    ma_yeu_cau VARCHAR(30) NOT NULL,
    ma_nv_duyet VARCHAR(30) NOT NULL,
    quyet_dinh VARCHAR(30) NOT NULL
        CHECK (quyet_dinh IN ('DUYET_TOAN_PHAN', 'DUYET_MOT_PHAN', 'TU_CHOI')),
    ghi_chu TEXT,
    thoi_diem TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_lspd_yeucau FOREIGN KEY (ma_yeu_cau) REFERENCES yeu_cau_cap_phat(ma_yeu_cau) ON DELETE CASCADE,
    CONSTRAINT fk_lspd_nvduyet FOREIGN KEY (ma_nv_duyet) REFERENCES nhan_vien(ma_nv)
);

-- =============================================================================
-- NHÓM 4: KIỂM KÊ KHO & VẬN HÀNH NHẬP / XUẤT KHO (BẢNG 18 - 23)
-- Lưu ý thứ tự FK: phien_kiem_ke PHẢI tạo trước phieu_nhap_kho & phieu_xuat_kho
-- =============================================================================

-- 18. Bảng Phiên kiểm kê kho (Gộp Ban kiểm kê)
CREATE TABLE phien_kiem_ke (
    ma_phien VARCHAR(30) PRIMARY KEY,
    ma_kho VARCHAR(30) NOT NULL,
    truong_ban_kk VARCHAR(30) NOT NULL,
    thanh_vien_ban_kk TEXT,
    ngay_bat_dau TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ngay_hoan_tat TIMESTAMP,
    pham_vi VARCHAR(255),
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'MOI_TAO'
        CHECK (trang_thai IN ('MOI_TAO', 'DANG_KIEM_DEM', 'CHO_DUYET_KQ', 'DA_PHE_DUYET', 'DA_HUY')),
    CONSTRAINT fk_pkk_kho FOREIGN KEY (ma_kho) REFERENCES kho(ma_kho),
    CONSTRAINT fk_pkk_truongban FOREIGN KEY (truong_ban_kk) REFERENCES nhan_vien(ma_nv)
);

-- 19. Bảng Chi tiết mục kiểm kê (chenh_lech là cột tính toán tự động STORED)
CREATE TABLE muc_kiem_ke (
    id BIGSERIAL PRIMARY KEY,
    ma_phien VARCHAR(30) NOT NULL,
    ma_vt VARCHAR(30) NOT NULL,
    so_luong_so_sach INT NOT NULL CHECK (so_luong_so_sach >= 0),
    so_luong_thuc_te INT NOT NULL CHECK (so_luong_thuc_te >= 0),
    chenh_lech INT GENERATED ALWAYS AS (so_luong_thuc_te - so_luong_so_sach) STORED,
    ly_do_chenh_lech TEXT,
    CONSTRAINT fk_muckk_phien FOREIGN KEY (ma_phien) REFERENCES phien_kiem_ke(ma_phien) ON DELETE CASCADE,
    CONSTRAINT fk_muckk_vattu FOREIGN KEY (ma_vt) REFERENCES vat_tu(ma_vt)
);

-- 20. Bảng Phiếu nhập kho nội bộ (Phân bổ cấp trên, Hoàn nhập, Chuyển kho đến, Kiểm kê thừa)
CREATE TABLE phieu_nhap_kho (
    ma_phieu_nhap VARCHAR(30) PRIMARY KEY,
    ma_kho VARCHAR(30) NOT NULL,
    ma_kho_nguon VARCHAR(30),
    ma_nv_nhap VARCHAR(30) NOT NULL,
    ma_phien_kiem_ke VARCHAR(30),
    ly_do_nhap VARCHAR(50) NOT NULL
        CHECK (ly_do_nhap IN ('PHAN_BO_CAP_TREN', 'HOAN_NHAP_PHONG_BAN', 'CHUYEN_KHO_DEN', 'KIEM_KE_THUA')),
    ngay_nhap TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ghi_chu TEXT,
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'DA_XAC_NHAN'
        CHECK (trang_thai IN ('MOI_TAO', 'DA_XAC_NHAN', 'DA_HUY')),
    CONSTRAINT fk_pnk_kho FOREIGN KEY (ma_kho) REFERENCES kho(ma_kho),
    CONSTRAINT fk_pnk_khonguon FOREIGN KEY (ma_kho_nguon) REFERENCES kho(ma_kho),
    CONSTRAINT fk_pnk_nv FOREIGN KEY (ma_nv_nhap) REFERENCES nhan_vien(ma_nv),
    CONSTRAINT fk_pnk_phienkk FOREIGN KEY (ma_phien_kiem_ke) REFERENCES phien_kiem_ke(ma_phien)
);

-- 21. Bảng Chi tiết mục nhập kho
CREATE TABLE muc_nhap_kho (
    id BIGSERIAL PRIMARY KEY,
    ma_phieu_nhap VARCHAR(30) NOT NULL,
    ma_vt VARCHAR(30) NOT NULL,
    ma_vi_tri VARCHAR(30),
    so_luong_giao INT NOT NULL CHECK (so_luong_giao > 0),
    so_luong_thuc_nhan INT NOT NULL CHECK (so_luong_thuc_nhan > 0),
    ghi_chu TEXT,
    CONSTRAINT fk_muc_pnk_phieu FOREIGN KEY (ma_phieu_nhap) REFERENCES phieu_nhap_kho(ma_phieu_nhap) ON DELETE CASCADE,
    CONSTRAINT fk_muc_pnk_vattu FOREIGN KEY (ma_vt) REFERENCES vat_tu(ma_vt),
    CONSTRAINT fk_muc_pnk_vitri FOREIGN KEY (ma_vi_tri) REFERENCES vi_tri_kho(ma_vi_tri)
);

-- 22. Bảng Phiếu xuất kho nội bộ (Gộp Biên bản bàn giao 2 bên)
CREATE TABLE phieu_xuat_kho (
    ma_phieu_xuat VARCHAR(30) PRIMARY KEY,
    ma_kho VARCHAR(30) NOT NULL,
    ma_yeu_cau VARCHAR(30),
    ma_kho_nhan VARCHAR(30),
    ma_phong_ban_nhan VARCHAR(30),
    ma_nv_xuat VARCHAR(30) NOT NULL,
    ma_phien_kiem_ke VARCHAR(30),
    ly_do_xuat VARCHAR(50) NOT NULL
        CHECK (ly_do_xuat IN ('CAP_PHAT_NOI_BO', 'CHUYEN_KHO_DI', 'THANH_LY_HUY', 'KIEM_KE_THIEU')),
    ngay_xuat TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ma_bbbg VARCHAR(30),
    thoi_gian_ky_nhan TIMESTAMP,
    xac_nhan_hai_ben BOOLEAN NOT NULL DEFAULT FALSE,
    ghi_chu TEXT,
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'DA_XAC_NHAN'
        CHECK (trang_thai IN ('MOI_TAO', 'DA_XAC_NHAN', 'DA_HUY')),
    CONSTRAINT fk_pxk_kho FOREIGN KEY (ma_kho) REFERENCES kho(ma_kho),
    CONSTRAINT fk_pxk_yeucau FOREIGN KEY (ma_yeu_cau) REFERENCES yeu_cau_cap_phat(ma_yeu_cau),
    CONSTRAINT fk_pxk_khonhan FOREIGN KEY (ma_kho_nhan) REFERENCES kho(ma_kho),
    CONSTRAINT fk_pxk_pbnhan FOREIGN KEY (ma_phong_ban_nhan) REFERENCES phong_ban(ma_phong_ban),
    CONSTRAINT fk_pxk_nv FOREIGN KEY (ma_nv_xuat) REFERENCES nhan_vien(ma_nv),
    CONSTRAINT fk_pxk_phienkk FOREIGN KEY (ma_phien_kiem_ke) REFERENCES phien_kiem_ke(ma_phien)
);

-- 23. Bảng Chi tiết mục xuất kho
CREATE TABLE muc_xuat_kho (
    id BIGSERIAL PRIMARY KEY,
    ma_phieu_xuat VARCHAR(30) NOT NULL,
    ma_vt VARCHAR(30) NOT NULL,
    ma_vi_tri VARCHAR(30),
    so_luong_duyet INT NOT NULL DEFAULT 0 CHECK (so_luong_duyet >= 0),
    so_luong_thuc_xuat INT NOT NULL CHECK (so_luong_thuc_xuat > 0),
    ghi_chu TEXT,
    CONSTRAINT fk_muc_pxk_phieu FOREIGN KEY (ma_phieu_xuat) REFERENCES phieu_xuat_kho(ma_phieu_xuat) ON DELETE CASCADE,
    CONSTRAINT fk_muc_pxk_vattu FOREIGN KEY (ma_vt) REFERENCES vat_tu(ma_vt),
    CONSTRAINT fk_muc_pxk_vitri FOREIGN KEY (ma_vi_tri) REFERENCES vi_tri_kho(ma_vi_tri)
);

-- =============================================================================
-- 02 SQL VIEWS CHUẨN 3NF (SUY DIỄN TỪ TỒN KHO & THẺ KHO)
-- =============================================================================

-- View 1: Cảnh báo tồn kho thấp (Kích hoạt khi so_luong_thuc_te <= nguong_toi_thieu)
CREATE OR REPLACE VIEW v_canh_bao_ton_kho AS
SELECT
    tk.ma_kho,
    k.ten_kho,
    tk.ma_vt,
    vt.ten_vt,
    vt.don_vi_tinh,
    tk.so_luong_thuc_te,
    tk.so_luong_da_giu_cho,
    (tk.so_luong_thuc_te - tk.so_luong_da_giu_cho) AS so_luong_kha_dung,
    tk.nguong_toi_thieu,
    tk.nguong_toi_da,
    tk.ngay_cap_nhat
FROM ton_kho tk
JOIN kho k ON k.ma_kho = tk.ma_kho
JOIN vat_tu vt ON vt.ma_vt = tk.ma_vt
WHERE tk.so_luong_thuc_te <= tk.nguong_toi_thieu;

-- View 2: Báo cáo Xuất - Nhập - Tồn tổng hợp từ sổ cái the_kho theo kỳ (tháng)
-- Bao gồm cả vật tư không phát sinh giao dịch trong kỳ báo cáo (kế thừa tồn đầu kỳ)
-- Đảm bảo bất biến: tong_ton_cuoi = tong_ton_dau + tong_nhap - tong_xuat (BR41)
CREATE OR REPLACE VIEW v_bao_cao_xnt AS
WITH cac_ky AS (
    SELECT DISTINCT DATE_TRUNC('month', thoi_diem)::DATE AS ky_bao_cao
    FROM the_kho
),
cap_kho_vt AS (
    SELECT
        ma_kho,
        ma_vt,
        MIN(DATE_TRUNC('month', thoi_diem)::DATE) AS ky_dau
    FROM the_kho
    GROUP BY ma_kho, ma_vt
),
luoi_ky AS (
    SELECT
        c.ma_kho,
        c.ma_vt,
        ky.ky_bao_cao
    FROM cap_kho_vt c
    JOIN cac_ky ky ON ky.ky_bao_cao >= c.ky_dau
),
the_kho_theo_ky AS (
    SELECT
        tk.ma_kho,
        tk.ma_vt,
        DATE_TRUNC('month', tk.thoi_diem)::DATE AS ky_bao_cao,
        tk.so_luong_phat_sinh,
        tk.ton_sau_giao_dich,
        ROW_NUMBER() OVER (
            PARTITION BY tk.ma_kho, tk.ma_vt, DATE_TRUNC('month', tk.thoi_diem)
            ORDER BY tk.thoi_diem ASC, tk.ma_the_kho ASC
        ) AS rn_dau
    FROM the_kho tk
),
phat_sinh_ky AS (
    SELECT
        ma_kho,
        ma_vt,
        ky_bao_cao,
        MAX(CASE WHEN rn_dau = 1 THEN ton_sau_giao_dich - so_luong_phat_sinh END) AS ton_dau_co_ps,
        COALESCE(SUM(CASE WHEN so_luong_phat_sinh > 0 THEN so_luong_phat_sinh ELSE 0 END), 0) AS tong_nhap,
        COALESCE(SUM(CASE WHEN so_luong_phat_sinh < 0 THEN -so_luong_phat_sinh ELSE 0 END), 0) AS tong_xuat
    FROM the_kho_theo_ky
    GROUP BY ma_kho, ma_vt, ky_bao_cao
),
tong_hop_ky AS (
    SELECT
        l.ma_kho,
        l.ma_vt,
        l.ky_bao_cao,
        COALESCE(
            ps.ton_dau_co_ps,
            (
                SELECT prev.ton_sau_giao_dich
                FROM the_kho prev
                WHERE prev.ma_kho = l.ma_kho
                  AND prev.ma_vt = l.ma_vt
                  AND DATE_TRUNC('month', prev.thoi_diem)::DATE < l.ky_bao_cao
                ORDER BY prev.thoi_diem DESC, prev.ma_the_kho DESC
                LIMIT 1
            ),
            0
        ) AS tong_ton_dau,
        COALESCE(ps.tong_nhap, 0) AS tong_nhap,
        COALESCE(ps.tong_xuat, 0) AS tong_xuat
    FROM luoi_ky l
    LEFT JOIN phat_sinh_ky ps
      ON ps.ma_kho = l.ma_kho
     AND ps.ma_vt = l.ma_vt
     AND ps.ky_bao_cao = l.ky_bao_cao
)
SELECT
    th.ma_kho,
    k.ten_kho,
    th.ma_vt,
    vt.ten_vt,
    vt.don_vi_tinh,
    th.ky_bao_cao,
    th.tong_ton_dau,
    th.tong_nhap,
    th.tong_xuat,
    (th.tong_ton_dau + th.tong_nhap - th.tong_xuat) AS tong_ton_cuoi
FROM tong_hop_ky th
JOIN kho k ON k.ma_kho = th.ma_kho
JOIN vat_tu vt ON vt.ma_vt = th.ma_vt;

-- =============================================================================
-- 10 CHỈ MỤC TỐI ƯU HÓA TRUY VẤN (INDEXES)
-- =============================================================================

CREATE INDEX idx_vat_tu_danh_muc ON vat_tu(ma_danh_muc);
CREATE INDEX idx_vat_tu_trang_thai ON vat_tu(trang_thai);
CREATE INDEX idx_ton_kho_thuc_te ON ton_kho(so_luong_thuc_te);
CREATE INDEX idx_yeu_cau_trang_thai ON yeu_cau_cap_phat(trang_thai);
CREATE INDEX idx_yeu_cau_phong_ban ON yeu_cau_cap_phat(ma_phong_ban);
CREATE INDEX idx_the_kho_thoi_diem ON the_kho(ma_kho, ma_vt, thoi_diem);
CREATE INDEX idx_pnk_ngay_nhap ON phieu_nhap_kho(ngay_nhap);
CREATE INDEX idx_pxk_ngay_xuat ON phieu_xuat_kho(ngay_xuat);
CREATE INDEX idx_audit_log_thoi_diem ON nhat_ky_kiem_toan(ten_dang_nhap, thoi_diem);

-- Chỉ mục duy nhất từng phần bảo đảm BR26: mỗi kho tối đa 01 phiên kiểm kê đang mở
CREATE UNIQUE INDEX idx_pkk_kho_trang_thai
    ON phien_kiem_ke(ma_kho)
    WHERE trang_thai IN ('MOI_TAO', 'DANG_KIEM_DEM', 'CHO_DUYET_KQ');
