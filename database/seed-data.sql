-- =============================================================================
-- DỮ LIỆU MẪU KIỂM THỬ (SEED DATA) - warehouse_db (PostgreSQL 16)
-- Hệ thống Quản lý Kho hàng và Vật tư Nội bộ Tổ chức (IT3120 - Nhóm 8)
-- Đầy đủ 23 bảng chuẩn hóa 3NF — Đồng bộ kịch bản Snapshot §I.3.1 (7-Chain)
-- Lưu ý: Quản lý vật tư nội bộ tổ chức - KHÔNG CÓ MUA BÁN THƯƠNG MẠI
-- =============================================================================

-- 1. Phòng ban / Đơn vị nội bộ (han_muc_ky: hạn mức giá trị cấp phát trong kỳ, đơn vị VNĐ)
INSERT INTO phong_ban (ma_phong_ban, ten_phong_ban, dien_thoai, dia_diem, han_muc_ky, trang_thai) VALUES
('PB-KHOVAN', 'Phòng Kho vận', '024-3869-1001', 'Tầng 1, Khu Kho vận Trung tâm', 20000000.00, 'HOAT_DONG'),
('PB-KT', 'Phòng Kỹ thuật', '024-3869-1002', 'Tầng 4, Tòa nhà B1', 25000000.00, 'HOAT_DONG'),
('PB-HC', 'Phòng Hành chính', '024-3869-1003', 'Tầng 2, Tòa nhà A1', 18000000.00, 'HOAT_DONG'),
('PB-TC', 'Phòng Tài chính', '024-3869-1004', 'Tầng 3, Tòa nhà A1', 15000000.00, 'HOAT_DONG');

-- 2. Nhân viên cơ quan (Đầy đủ 07 thành viên Nhóm 8 - CCCD & Email duy nhất theo BR39)
INSERT INTO nhan_vien (ma_nv, ho_ten, cccd, email, dien_thoai, chuc_vu, ma_phong_ban, trang_thai) VALUES
('NV001', 'Vũ Hòa Bình', '001095000001', 'admin@organization.vn', '0911000001', 'Quản trị viên hệ thống (PM & Lead Architect)', 'PB-HC', 'DANG_LAM_VIEC'),
('NV002', 'Lý Công Hiếu', '001096000002', 'hieulc.kt@organization.vn', '0911000002', 'Đại diện Phòng Kỹ thuật', 'PB-KT', 'DANG_LAM_VIEC'),
('NV003', 'Phạm Duy Hiếu', '001094000003', 'hieupd.qlk@organization.vn', '0911000003', 'Quản lý kho', 'PB-KHOVAN', 'DANG_LAM_VIEC'),
('NV004', 'Nguyễn Trung Ngân', '001097000004', 'ngannt.dm@organization.vn', '0911000004', 'Chuyên viên Quản lý Danh mục', 'PB-KHOVAN', 'DANG_LAM_VIEC'),
('NV005', 'Hoàng Trọng Đức Anh', '001099000005', 'ducanh.kho@organization.vn', '0911000005', 'Thủ kho Chi nhánh Cầu Giấy', 'PB-KHOVAN', 'DANG_LAM_VIEC'),
('NV006', 'Đỗ Duy Đức', '001098000006', 'ducdd.kho@organization.vn', '0911000006', 'Thủ kho Trung tâm', 'PB-KHOVAN', 'DANG_LAM_VIEC'),
('NV007', 'Hồ Hà An Nam', '001098000007', 'namhha.qa@organization.vn', '0911000007', 'QA Lead & Kiểm toán kho', 'PB-TC', 'DANG_LAM_VIEC');

-- 3. Tài khoản đăng nhập (BCrypt Hash của mật khẩu demo Wms@2026; tài khoản ducanh.kho mới cấp bắt buộc đổi MK lần đầu)
INSERT INTO tai_khoan (ten_dang_nhap, mat_khau_hash, ma_nv, so_lan_sai, bat_buoc_doi_mk, trang_thai) VALUES
('admin', '$2a$10$Vet6mEJ6hRjANoLh9vrLbegKMJUOKIqU5Vk0gg8OVH8Huuj39tdja', 'NV001', 0, FALSE, 'HOAT_DONG'),
('hieulc.kt', '$2a$10$Vet6mEJ6hRjANoLh9vrLbegKMJUOKIqU5Vk0gg8OVH8Huuj39tdja', 'NV002', 0, FALSE, 'HOAT_DONG'),
('hieupd.qlk', '$2a$10$Vet6mEJ6hRjANoLh9vrLbegKMJUOKIqU5Vk0gg8OVH8Huuj39tdja', 'NV003', 0, FALSE, 'HOAT_DONG'),
('ngannt.dm', '$2a$10$Vet6mEJ6hRjANoLh9vrLbegKMJUOKIqU5Vk0gg8OVH8Huuj39tdja', 'NV004', 0, FALSE, 'HOAT_DONG'),
('ducanh.kho', '$2a$10$Vet6mEJ6hRjANoLh9vrLbegKMJUOKIqU5Vk0gg8OVH8Huuj39tdja', 'NV005', 0, TRUE, 'HOAT_DONG'),
('ducdd.kho', '$2a$10$Vet6mEJ6hRjANoLh9vrLbegKMJUOKIqU5Vk0gg8OVH8Huuj39tdja', 'NV006', 0, FALSE, 'HOAT_DONG'),
('namhha.qa', '$2a$10$Vet6mEJ6hRjANoLh9vrLbegKMJUOKIqU5Vk0gg8OVH8Huuj39tdja', 'NV007', 0, FALSE, 'HOAT_DONG');

-- 4. Vai trò RBAC chuẩn (04 vai trò)
INSERT INTO vai_tro (ma_vai_tro, ten_vai_tro, mo_ta) VALUES
('ROLE_ADMIN', 'Quản trị hệ thống', 'Quản trị nhân sự, tài khoản, phân quyền RBAC và tra cứu nhật ký kiểm toán'),
('ROLE_WAREHOUSE_MGR', 'Quản lý kho', 'Quản trị danh mục vật tư, thẩm định duyệt cấp phát, kiểm kê và xuất báo cáo'),
('ROLE_DEPT_STAFF', 'Đại diện Phòng ban', 'Lập phiếu yêu cầu cấp phát vật tư, theo dõi tiến độ và xác nhận bàn giao'),
('ROLE_WAREHOUSE_STAFF', 'Thủ kho / Nhân viên kho', 'Thực hiện nhập kho, điều chuyển, xuất kho, ký bàn giao và kiểm đếm hiện vật');

-- 5. Danh mục Quyền chi tiết (RBAC)
INSERT INTO quyen (ma_quyen, ten_quyen, phan_he) VALUES
('PERM_USER_MANAGE', 'Quản trị nhân sự & tài khoản', 'M1. Quản trị & Bảo mật'),
('PERM_RBAC_ASSIGN', 'Phân quyền vai trò hệ thống', 'M1. Quản trị & Bảo mật'),
('PERM_AUDIT_VIEW', 'Tra cứu nhật ký kiểm toán', 'M1. Quản trị & Bảo mật'),
('PERM_CATALOG_MANAGE', 'Quản trị cây danh mục vật tư', 'M2. Danh mục & Vật tư'),
('PERM_ITEM_MANAGE', 'Quản trị hồ sơ, vị trí & định mức tồn', 'M2. Danh mục & Vật tư'),
('PERM_REQUEST_CREATE', 'Lập & hủy yêu cầu cấp phát', 'M3. Yêu cầu & Cấp phát'),
('PERM_REQUEST_TRACK', 'Theo dõi tiến độ cấp phát', 'M3. Yêu cầu & Cấp phát'),
('PERM_REQUEST_APPROVE', 'Thẩm định & phê duyệt cấp phát', 'M3. Yêu cầu & Cấp phát'),
('PERM_NHAP_KHO', 'Lập phiếu nhập kho & điều chuyển đến', 'M4. Vận hành Kho vận'),
('PERM_XUAT_KHO', 'Lập phiếu xuất kho & biên bản bàn giao', 'M4. Vận hành Kho vận'),
('PERM_STOCK_AUDIT', 'Thực hiện kiểm kê & cân bằng kho', 'M5. Kiểm kê & Báo cáo'),
('PERM_REPORT_EXPORT', 'Kết xuất báo cáo XNT & thống kê', 'M5. Kiểm kê & Báo cáo');

-- 6. Liên kết Tài khoản - Vai trò
INSERT INTO tai_khoan_vai_tro (ten_dang_nhap, ma_vai_tro) VALUES
('admin', 'ROLE_ADMIN'),
('hieulc.kt', 'ROLE_DEPT_STAFF'),
('hieupd.qlk', 'ROLE_WAREHOUSE_MGR'),
('ngannt.dm', 'ROLE_WAREHOUSE_MGR'),
('ducanh.kho', 'ROLE_WAREHOUSE_STAFF'),
('ducdd.kho', 'ROLE_WAREHOUSE_STAFF'),
('namhha.qa', 'ROLE_WAREHOUSE_MGR');

-- 7. Liên kết Vai trò - Quyền
INSERT INTO vai_tro_quyen (ma_vai_tro, ma_quyen) VALUES
('ROLE_ADMIN', 'PERM_USER_MANAGE'),
('ROLE_ADMIN', 'PERM_RBAC_ASSIGN'),
('ROLE_ADMIN', 'PERM_AUDIT_VIEW'),
('ROLE_WAREHOUSE_MGR', 'PERM_CATALOG_MANAGE'),
('ROLE_WAREHOUSE_MGR', 'PERM_ITEM_MANAGE'),
('ROLE_WAREHOUSE_MGR', 'PERM_REQUEST_APPROVE'),
('ROLE_WAREHOUSE_MGR', 'PERM_STOCK_AUDIT'),
('ROLE_WAREHOUSE_MGR', 'PERM_REPORT_EXPORT'),
('ROLE_DEPT_STAFF', 'PERM_REQUEST_CREATE'),
('ROLE_DEPT_STAFF', 'PERM_REQUEST_TRACK'),
('ROLE_WAREHOUSE_STAFF', 'PERM_NHAP_KHO'),
('ROLE_WAREHOUSE_STAFF', 'PERM_XUAT_KHO'),
('ROLE_WAREHOUSE_STAFF', 'PERM_STOCK_AUDIT');

-- 8. Danh mục vật tư (Phân cấp đệ quy)
INSERT INTO danh_muc (ma_danh_muc, ten_danh_muc, mo_ta, ma_danh_muc_cha) VALUES
('DM-VPP', 'Văn phòng phẩm', 'Giấy in, mực in, sổ sách và vật tư văn phòng tiêu hao', NULL),
('DM-GIAY', 'Giấy in & Sổ sách', 'Các loại giấy in A4/A3, giấy photo, sổ ghi chép', 'DM-VPP'),
('DM-MUC', 'Mực in & Vật tư máy in', 'Hộp mực laser, mực phun, trống in thay thế', 'DM-VPP'),
('DM-TBTH', 'Thiết bị tin học & Văn phòng', 'Máy tính để bàn, máy in, phụ kiện ngoại vi', NULL);

-- 9. Vật tư / Thiết bị (Bảng vat_tu)
INSERT INTO vat_tu (ma_vt, ten_vt, don_vi_tinh, quy_cach, hinh_anh_url, ma_danh_muc, trang_thai) VALUES
('VT-GIAY-A4', 'Giấy in văn phòng Double A A4', 'Ram', 'Định lượng 70gsm, khổ A4, 500 tờ/ram', 'https://cdn.organization.vn/assets/giaya4.jpg', 'DM-GIAY', 'DANG_SU_DUNG'),
('VT-MUC-HP85A', 'Hộp mực in HP 85A', 'Hộp', 'Mực laser đen trắng chính hãng CE285A, dung lượng 1600 trang', 'https://cdn.organization.vn/assets/hp85a.jpg', 'DM-MUC', 'DANG_SU_DUNG'),
('VT-DELL-OPT', 'Máy tính để bàn Dell OptiPlex', 'Bộ', 'Core i5, 16GB RAM, 512GB SSD kèm màn hình 24 inch', 'https://cdn.organization.vn/assets/optiplex.jpg', 'DM-TBTH', 'DANG_SU_DUNG'),
('VT-CANON-2900', 'Máy in Laser Canon LBP 2900', 'Chiếc', 'Khổ A4, độ phân giải 2400x600 dpi, kết nối USB', 'https://cdn.organization.vn/assets/canon2900.jpg', 'DM-TBTH', 'DANG_SU_DUNG'),
('VT-LOGI-M331', 'Chuột quang không dây Logitech M331', 'Chiếc', 'Silent Wireless 2.4GHz, pin AA', 'https://cdn.organization.vn/assets/m331.jpg', 'DM-TBTH', 'DANG_SU_DUNG');

-- 10. Kho hàng nội bộ
INSERT INTO kho (ma_kho, ten_kho, dia_chi, so_dien_thoai, ma_quan_ly) VALUES
('KHO-TT-01', 'Kho Trung tâm', 'Số 1 Đại Cồ Việt, Hai Bà Trưng, Hà Nội', '024-3869-1234', 'NV003'),
('KHO-CN-01', 'Kho Chi nhánh Cầu Giấy', 'Số 18 Hoàng Quốc Việt, Cầu Giấy, Hà Nội', '024-3869-5678', 'NV003');

-- 11. Vị trí lưu kho 4 cấp (Dãy kệ - Kệ - Tầng - Ô kệ)
INSERT INTO vi_tri_kho (ma_vi_tri, ma_kho, day_ke, ke, tang, o_ke) VALUES
('A-01-2-03', 'KHO-TT-01', 'Dãy A', 'Kệ 01', 'Tầng 2', 'Ô 03'),
('B-02-1-01', 'KHO-TT-01', 'Dãy B', 'Kệ 02', 'Tầng 1', 'Ô 01'),
('C-02-1-01', 'KHO-TT-01', 'Dãy C', 'Kệ 02', 'Tầng 1', 'Ô 01'),
('CN-A-01-1-01', 'KHO-CN-01', 'Dãy A', 'Kệ 01', 'Tầng 1', 'Ô 01');

-- 12. Tồn kho & Định mức tồn (VT-MUC-HP85A tại KHO-TT-01 có tồn = 2 <= ngưỡng Min = 3 -> kích hoạt v_canh_bao_ton_kho)
INSERT INTO ton_kho (ma_kho, ma_vt, so_luong_thuc_te, so_luong_da_giu_cho, nguong_toi_thieu, nguong_toi_da, dang_khoa_kiem_ke, ngay_cap_nhat) VALUES
('KHO-TT-01', 'VT-GIAY-A4', 53, 0, 50, 500, FALSE, '2026-10-30 17:05:00'),
('KHO-TT-01', 'VT-MUC-HP85A', 2, 0, 3, 50, FALSE, '2026-10-18 15:40:00'),
('KHO-TT-01', 'VT-DELL-OPT', 25, 0, 5, 100, FALSE, '2026-10-01 09:00:00'),
('KHO-TT-01', 'VT-CANON-2900', 12, 0, 3, 40, FALSE, '2026-10-01 09:00:00'),
('KHO-TT-01', 'VT-LOGI-M331', 40, 0, 10, 200, FALSE, '2026-10-01 09:00:00'),
('KHO-CN-01', 'VT-GIAY-A4', 42, 0, 15, 300, FALSE, '2026-10-18 14:05:00'),
('KHO-CN-01', 'VT-DELL-OPT', 10, 0, 3, 50, FALSE, '2026-10-01 09:00:00');

-- 13. Yêu cầu cấp phát vật tư (Snapshot UC03/UC04/UC06)
INSERT INTO yeu_cau_cap_phat (ma_yeu_cau, ma_phong_ban, ma_nv_yeu_cau, ma_kho_duyet, ngay_yeu_cau, ngay_mong_muon_nhan, muc_dich_su_dung, ly_do_tu_choi, trang_thai) VALUES
('YC-20261018-015', 'PB-KT', 'NV002', 'KHO-TT-01', '2026-10-18 09:15:00', '2026-10-19', 'Cấp phát giấy in A4 và mực in HP 85A phục vụ công tác kỹ thuật quý IV/2026', NULL, 'HOAN_THANH'),
('YC-20261020-003', 'PB-HC', 'NV001', NULL, '2026-10-20 08:45:00', '2026-10-22', 'Trang bị máy in bổ sung cho bộ phận văn thư hành chính', NULL, 'CHO_DUYET');

-- 14. Chi tiết yêu cầu cấp phát
INSERT INTO chi_tiet_yeu_cau (ma_yeu_cau, ma_vt, so_luong_yeu_cau, so_luong_duyet, ghi_chu) VALUES
('YC-20261018-015', 'VT-GIAY-A4', 10, 10, 'CTYC01: Duyệt đủ 10 Ram giấy A4'),
('YC-20261018-015', 'VT-MUC-HP85A', 3, 2, 'CTYC02: Duyệt một phần 2/3 hộp mực theo tồn khả dụng'),
('YC-20261020-003', 'VT-CANON-2900', 2, 0, 'Chờ Quản lý kho thẩm định định mức');

-- 15. Lịch sử phê duyệt yêu cầu cấp phát
INSERT INTO lich_su_phe_duyet (ma_yeu_cau, ma_nv_duyet, quyet_dinh, ghi_chu, thoi_diem) VALUES
('YC-20261018-015', 'NV003', 'DUYET_MOT_PHAN', 'LS-20261018-015: Duyệt 10 Ram A4 và 2 hộp mực HP 85A theo tồn khả dụng', '2026-10-18 10:15:00');

-- 16. Phiên kiểm kê kho (Đã phê duyệt để tuân thủ chỉ mục duy nhất idx_pkk_kho_trang_thai)
INSERT INTO phien_kiem_ke (ma_phien, ma_kho, truong_ban_kk, thanh_vien_ban_kk, ngay_bat_dau, ngay_hoan_tat, pham_vi, trang_thai) VALUES
('PKK-20261030-001', 'KHO-TT-01', 'NV003', 'NV006 (Đỗ Duy Đức), NV007 (Hồ Hà An Nam)', '2026-10-30 08:00:00', '2026-10-30 17:00:00', 'Kiểm kê định kỳ cuối tháng 10/2026 toàn bộ Kho Trung tâm KHO-TT-01', 'DA_PHE_DUYET');

-- 17. Chi tiết mục kiểm kê (KHÔNG chèn cột chenh_lech vì đây là cột GENERATED ALWAYS AS STORED)
INSERT INTO muc_kiem_ke (ma_phien, ma_vt, so_luong_so_sach, so_luong_thuc_te, ly_do_chenh_lech) VALUES
('PKK-20261030-001', 'VT-GIAY-A4', 55, 53, 'Thiếu 02 Ram do rách bao bì ẩm mốc khi lưu kho, đã lập phiếu cân bằng PCB-20261030-001'),
('PKK-20261030-001', 'VT-MUC-HP85A', 2, 2, 'Khớp đúng số lượng thực tế tại vị trí C-02-1-01');

-- 18. Phiếu nhập kho nội bộ (Phân bổ cấp trên & Điều chuyển đến từ KHO-TT-01 về KHO-CN-01)
INSERT INTO phieu_nhap_kho (ma_phieu_nhap, ma_kho, ma_kho_nguon, ma_nv_nhap, ma_phien_kiem_ke, ly_do_nhap, ngay_nhap, ghi_chu, trang_thai) VALUES
('PNK-20261001-001', 'KHO-TT-01', NULL, 'NV006', NULL, 'PHAN_BO_CAP_TREN', '2026-10-01 09:00:00', 'Tiếp nhận phân bổ vật tư đầu kỳ tháng 10/2026 tại Kho Trung tâm', 'DA_XAC_NHAN'),
('PNK-20261018-042', 'KHO-CN-01', 'KHO-TT-01', 'NV005', NULL, 'CHUYEN_KHO_DEN', '2026-10-18 14:05:00', 'Tiếp nhận điều chuyển 30 Ram giấy A4 từ KHO-TT-01 về KHO-CN-01', 'DA_XAC_NHAN');

-- 19. Chi tiết mục nhập kho
INSERT INTO muc_nhap_kho (ma_phieu_nhap, ma_vt, ma_vi_tri, so_luong_giao, so_luong_thuc_nhan, ghi_chu) VALUES
('PNK-20261001-001', 'VT-GIAY-A4', 'A-01-2-03', 95, 95, 'Nhập đủ lô giấy in A4 chuẩn 70gsm'),
('PNK-20261001-001', 'VT-MUC-HP85A', 'C-02-1-01', 4, 4, 'Nhập đủ 04 hộp mực HP 85A nguyên niêm phong'),
('PNK-20261018-042', 'VT-GIAY-A4', 'CN-A-01-1-01', 30, 30, 'MNK01: Nhận đủ 30 Ram điều chuyển từ Kho Trung tâm');

-- 20. Phiếu xuất kho nội bộ (Điều chuyển đi, Cấp phát kèm BBBG 2 bên, và Phiếu cân bằng kiểm kê thiếu)
INSERT INTO phieu_xuat_kho (ma_phieu_xuat, ma_kho, ma_yeu_cau, ma_kho_nhan, ma_phong_ban_nhan, ma_nv_xuat, ma_phien_kiem_ke, ly_do_xuat, ngay_xuat, ma_bbbg, thoi_gian_ky_nhan, xac_nhan_hai_ben, ghi_chu, trang_thai) VALUES
('PXK-20261018-027', 'KHO-TT-01', NULL, 'KHO-CN-01', NULL, 'NV006', NULL, 'CHUYEN_KHO_DI', '2026-10-18 11:30:00', NULL, NULL, FALSE, 'Xuất điều chuyển 30 Ram giấy A4 sang Kho Chi nhánh Cầu Giấy', 'DA_XAC_NHAN'),
('PXK-20261018-028', 'KHO-TT-01', 'YC-20261018-015', NULL, 'PB-KT', 'NV006', NULL, 'CAP_PHAT_NOI_BO', '2026-10-18 15:40:00', 'BBBG-20261018-028', '2026-10-18 15:50:00', TRUE, 'Xuất 2 hộp mực HP 85A theo YC-20261018-015 kèm ký nhận BBBG 2 bên', 'DA_XAC_NHAN'),
('PCB-20261030-001', 'KHO-TT-01', NULL, NULL, NULL, 'NV003', 'PKK-20261030-001', 'KIEM_KE_THIEU', '2026-10-30 17:05:00', NULL, NULL, FALSE, 'Phiếu cân bằng kiểm kê giảm 02 Ram giấy A4 từ phiên PKK-20261030-001', 'DA_XAC_NHAN');

-- 21. Chi tiết mục xuất kho
INSERT INTO muc_xuat_kho (ma_phieu_xuat, ma_vt, ma_vi_tri, so_luong_duyet, so_luong_thuc_xuat, ghi_chu) VALUES
('PXK-20261018-027', 'VT-GIAY-A4', 'A-01-2-03', 30, 30, 'Xuất điều chuyển sang KHO-CN-01'),
('PXK-20261018-028', 'VT-GIAY-A4', 'A-01-2-03', 10, 10, 'Bàn giao 10 Ram giấy A4 cho đại diện Phòng Kỹ thuật'),
('PXK-20261018-028', 'VT-MUC-HP85A', 'C-02-1-01', 2, 2, 'Bàn giao 2 hộp mực HP 85A cho đại diện Phòng Kỹ thuật'),
('PCB-20261030-001', 'VT-GIAY-A4', 'A-01-2-03', 2, 2, 'Điều chỉnh giảm 2 Ram do kiểm kê thiếu');

-- 22. Thẻ kho - Sổ cái biến động tồn kho bất biến
INSERT INTO the_kho (ma_kho, ma_vt, loai_giao_dich, so_luong_phat_sinh, ton_sau_giao_dich, ma_chung_tu, thoi_diem) VALUES
('KHO-TT-01', 'VT-GIAY-A4', 'NHAP_KHO', 95, 95, 'PNK-20261001-001', '2026-10-01 09:00:00'),
('KHO-TT-01', 'VT-MUC-HP85A', 'NHAP_KHO', 4, 4, 'PNK-20261001-001', '2026-10-01 09:00:00'),
('KHO-TT-01', 'VT-GIAY-A4', 'XUAT_KHO', -30, 65, 'PXK-20261018-027', '2026-10-18 11:30:00'),
('KHO-CN-01', 'VT-GIAY-A4', 'NHAP_KHO', 30, 42, 'PNK-20261018-042', '2026-10-18 14:05:00'),
('KHO-TT-01', 'VT-GIAY-A4', 'XUAT_KHO', -10, 55, 'PXK-20261018-028', '2026-10-18 15:40:00'),
('KHO-TT-01', 'VT-MUC-HP85A', 'XUAT_KHO', -2, 2, 'PXK-20261018-028', '2026-10-18 15:40:00'),
('KHO-TT-01', 'VT-GIAY-A4', 'KIEM_KE_THIEU', -2, 53, 'PCB-20261030-001', '2026-10-30 17:05:00');

-- 23. Nhật ký kiểm toán an toàn (Audit Log)
INSERT INTO nhat_ky_kiem_toan (ma_tham_chieu, ten_dang_nhap, hanh_dong, doi_tuong, dia_chi_ip, thoi_diem) VALUES
('LOG-20261018-001', 'admin', 'CREATE_ACCOUNT_RBAC', 'tai_khoan:ducanh.kho (NV005) -> ROLE_WAREHOUSE_STAFF', '10.10.2.15', '2026-10-18 08:30:00'),
('LOG-20261018-002', 'hieupd.qlk', 'APPROVE_ALLOCATION', 'yeu_cau_cap_phat:YC-20261018-015 (DUYET_MOT_PHAN)', '10.10.2.21', '2026-10-18 10:15:00'),
('LOG-20261030-001', 'hieupd.qlk', 'APPROVE_STOCK_AUDIT', 'phien_kiem_ke:PKK-20261030-001 -> PCB-20261030-001', '10.10.2.21', '2026-10-30 17:05:00');
