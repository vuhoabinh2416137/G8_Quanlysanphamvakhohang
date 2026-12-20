# Cơ sở dữ liệu PostgreSQL 16 — `warehouse_db` (G8 Internal WMS)

Thư mục này chứa lược đồ DDL chuẩn hóa 3NF và dữ liệu mẫu kịch bản nghiệp vụ cho **Hệ thống Quản lý Kho hàng và Vật tư Nội bộ Tổ chức** (IT3120 — Nhóm 8), đồng bộ tuyệt đối với tài liệu đặc tả [7-Chain-Quản lý kho.docx](../report/7-Chain-Qu%E1%BA%A3n%20l%C3%BD%20kho.docx) (§II.3.3 & §I.3.1).

> **Hệ quản trị CSDL chuẩn**: **PostgreSQL 16** (TCP Port `5432`)  
> **Quy mô lược đồ**: **23 bảng 3NF** + **02 SQL Views** (`v_canh_bao_ton_kho`, `v_bao_cao_xnt`) + **10 Chỉ mục (Indexes)** (bao gồm chỉ mục duy nhất từng phần `idx_pkk_kho_trang_thai` bảo đảm BR26).

---

## 1. Cấu trúc tệp

- [schema.sql](./schema.sql): Script DDL khởi tạo idempotent (`DROP VIEW IF EXISTS ... CASCADE` và `DROP TABLE IF EXISTS ... CASCADE`), tạo đúng thứ tự phụ thuộc khóa ngoại (`phien_kiem_ke` được tạo trước `phieu_nhap_kho` và `phieu_xuat_kho`), kèm 23 bảng, 02 views và 10 indexes.
- [seed-data.sql](./seed-data.sql): Dữ liệu mẫu kiểm thử đầy đủ cho cả 23 bảng, đồng bộ các kịch bản Snapshot UC01–UC07 (07 thành viên Nhóm 8, 04 vai trò RBAC, 02 kho `KHO-TT-01` / `KHO-CN-01`, tồn kho thấp `VT-MUC-HP85A` kích hoạt `v_canh_bao_ton_kho`, phiếu `YC-20261018-015`, `PNK-20261018-042`, `PXK-20261018-028`, `PKK-20261030-001`, `PCB-20261030-001`, `LOG-20261018-001`).

---

## 2. Hướng dẫn khởi tạo PostgreSQL 16 (Port 5432)

### Cách 1: Chạy nhanh bằng Docker

```bash
docker run -d \
  --name g8-wms-postgres \
  -e POSTGRES_DB=warehouse_db \
  -e POSTGRES_USER=wms_admin \
  -e POSTGRES_PASSWORD=wms_secret \
  -p 5432:5432 \
  postgres:16-alpine
```

Nạp lược đồ và dữ liệu mẫu từ thư mục gốc của repository:

```bash
psql -h localhost -p 5432 -U wms_admin -d warehouse_db -f database/schema.sql
psql -h localhost -p 5432 -U wms_admin -d warehouse_db -f database/seed-data.sql
```

Hoặc nạp trực tiếp qua `docker exec` (không cần cài `psql` trên máy chủ):

```bash
docker exec -i g8-wms-postgres psql -U wms_admin -d warehouse_db < database/schema.sql
docker exec -i g8-wms-postgres psql -U wms_admin -d warehouse_db < database/seed-data.sql
```

### Cách 2: Cài đặt PostgreSQL 16 cục bộ (`psql`)

```bash
createdb -h localhost -p 5432 -U postgres warehouse_db
psql -h localhost -p 5432 -U postgres -d warehouse_db -f database/schema.sql
psql -h localhost -p 5432 -U postgres -d warehouse_db -f database/seed-data.sql
```

---

## 3. Truy vấn SQL kiểm chứng sau khi nạp dữ liệu

Kết nối vào `warehouse_db` và chạy các truy vấn dưới đây để xác minh số lượng đối tượng và kịch bản cảnh báo tồn kho:

```sql
-- 1. Kiểm tra đủ 23 bảng trong schema public
SELECT COUNT(*) AS so_bang
FROM information_schema.tables
WHERE table_schema = 'public' AND table_type = 'BASE TABLE';
-- Kỳ vọng: 23

-- 2. Kiểm tra đủ 02 SQL Views
SELECT table_name AS ten_view
FROM information_schema.views
WHERE table_schema = 'public'
ORDER BY table_name;
-- Kỳ vọng: v_bao_cao_xnt, v_canh_bao_ton_kho

-- 3. Kiểm tra 10 chỉ mục (Indexes) tự định nghĩa
SELECT indexname, tablename
FROM pg_indexes
WHERE schemaname = 'public' AND indexname LIKE 'idx_%'
ORDER BY indexname;
-- Kỳ vọng: 10 dòng (bao gồm idx_pkk_kho_trang_thai)

-- 4. Kiểm chứng View cảnh báo tồn kho thấp (VT-MUC-HP85A tại KHO-TT-01: 2 <= 3)
SELECT ma_kho, ma_vt, ten_vt, so_luong_thuc_te, nguong_toi_thieu
FROM v_canh_bao_ton_kho;
-- Kỳ vọng: KHO-TT-01 | VT-MUC-HP85A | Hộp mực in HP 85A | 2 | 3

-- 5. Kiểm chứng View báo cáo Xuất - Nhập - Tồn (tong_ton_cuoi = tong_ton_dau + tong_nhap - tong_xuat)
SELECT ma_kho, ma_vt, ky_bao_cao, tong_ton_dau, tong_nhap, tong_xuat, tong_ton_cuoi
FROM v_bao_cao_xnt
ORDER BY ma_kho, ma_vt, ky_bao_cao;
```

---

## 4. Thông tin đăng nhập Demo (`seed-data.sql`)

Tất cả 07 tài khoản mẫu (`admin`, `hieulc.kt`, `hieupd.qlk`, `ngannt.dm`, `ducanh.kho`, `ducdd.kho`, `namhha.qa`) đều sử dụng mật khẩu mẫu **`Wms@2026`** (đã băm BCrypt cost 10). Riêng tài khoản `ducanh.kho` có `bat_buoc_doi_mk = TRUE` để kiểm thử kịch bản bắt buộc đổi mật khẩu khi đăng nhập lần đầu.
