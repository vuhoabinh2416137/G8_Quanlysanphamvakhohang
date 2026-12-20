# G8 Internal WMS — Hệ thống Quản lý Vật tư & Kho hàng Nội bộ

> **Học phần:** IT3120 — Phân tích và Thiết kế Hệ thống Thông tin (HUST — SoICT)  
> **Nhóm thực hiện:** Nhóm 8 (G8) — 07 thành viên  
> **Phạm vi:** Hệ thống quản lý vật tư, thiết bị và kho hàng **nội bộ tổ chức** (KHÔNG phải thương mại/bán hàng: không PO thương mại, không SO, không 3PL/OMS/RMA, không giá bán hay hóa đơn thương mại).

---

## 1. Cấu trúc Monorepo

```text
./
├── .gitignore
├── README.md
├── report/
│   └── 7-Chain-Quản lý kho.docx        # Báo cáo đồ án chuẩn (Single Source of Truth)
├── docs/
│   ├── ARCHITECTURE.md                 # Tài liệu kiến trúc tổng thể cho giai đoạn lập trình
│   ├── PHAN-CONG-NHIEM-VU.md           # Phân công 07 thành viên — 07 Ca sử dụng cốt lõi
│   ├── specs/                          # 21 tài liệu đặc tả phân tích & thiết kế (01..17, 19..22)
│   ├── plantuml/                       # 29 mã nguồn sơ đồ PlantUML
│   ├── diagrams/                       # Sơ đồ PNG & Draw.io đã xuất
│   └── scripts/
│       └── render-diagrams.bat         # Script render lại sơ đồ PlantUML
├── database/
│   ├── README.md                       # Hướng dẫn khởi tạo & kiểm tra PostgreSQL 16
│   ├── schema.sql                      # DDL chuẩn 3NF (23 bảng, 02 views, 10 indexes)
│   └── seed-data.sql                   # Dữ liệu mẫu thực nghiệm (7 thành viên & luồng nghiệp vụ)
├── prototype/
│   └── index.html                      # Interactive HTML5/CSS3/JS Prototype chạy offline
├── backend/
│   └── README.md                       # Blueprint Spring Boot 3 / Java 17 (5 tầng kiến trúc)
├── frontend/
│   └── README.md                       # Blueprint Web SPA & PDA Barcode/QR
└── infra/
    └── README.md                       # Blueprint triển khai Nginx TLS 1.3 + App + PostgreSQL 16
```

---

## 2. Quy ước Chuẩn hóa Toàn dự án

| Hạng mục | Quy ước chuẩn (Canonical) |
|:--|:--|
| **Thực thể & bảng vật tư** | `VatTu` / `vat_tu` / `ma_vt` / `ten_vt` |
| **Hệ quản trị CSDL** | **PostgreSQL 16** (Port `5432`) |
| **Quy mô CSDL** | **23 bảng** chuẩn 3NF + **02 SQL Views** (`v_canh_bao_ton_kho`, `v_bao_cao_xnt`) + **10 Indexes** (bao gồm `idx_pkk_kho_trang_thai`) |
| **4 vai trò RBAC** | `ROLE_ADMIN`, `ROLE_WAREHOUSE_MGR`, `ROLE_DEPT_STAFF`, `ROLE_WAREHOUSE_STAFF` |
| **Quy tắc mã chứng từ** | `YC-YYYYMMDD-XXX`, `PNK-YYYYMMDD-XXX`, `PXK-YYYYMMDD-XXX`, `BBBG-YYYYMMDD-XXX`, `PKK-YYYYMMDD-XXX`, `PCB-YYYYMMDD-XXX`, `LOG-YYYYMMDD-XXX` |
| **Kiến trúc phần mềm** | 5 tầng: `HCI` → `PD` → `DM` (`AbstractDAM<T, ID>`) → `PA` → `Foundation` |

---

## 3. Phân công 07 Thành viên & 07 Ca sử dụng Cốt lõi

| Mã NV | Thành viên | Vai trò dự án | Ca sử dụng phụ trách (Owner) |
|:--|:--|:--|:--|
| `NV001` | Vũ Hòa Bình | TV1 — PM & Lead Architect | **UC01:** Quản trị Người dùng & Phân quyền RBAC |
| `NV004` | Nguyễn Trung Ngân | TV4 — Database Architect | **UC02:** Quản lý Danh mục & Hồ sơ Vật tư, Thiết bị |
| `NV002` | Lý Công Hiếu | TV2 — Business Analyst 1 | **UC03:** Lập & Theo dõi Yêu cầu Cấp phát Vật tư |
| `NV003` | Phạm Duy Hiếu | TV3 — Business Analyst 2 | **UC04:** Thẩm định & Phê duyệt Yêu cầu Cấp phát |
| `NV005` | Hoàng Trọng Đức Anh | TV5 — System Architect | **UC05:** Quản lý Nhập kho & Điều chuyển Vật tư |
| `NV006` | Đỗ Duy Đức | TV6 — UI/UX Designer | **UC06:** Quản lý Xuất kho & Bàn giao Vật tư |
| `NV007` | Hồ Hà An Nam | TV7 — QA Lead & Auditor | **UC07:** Kiểm kê Định kỳ & Báo cáo Xuất-Nhập-Tồn |

---

## 4. Liên kết Tài liệu Chính

- **Báo cáo chuẩn:** [7-Chain-Quản lý kho.docx](report/7-Chain-Qu%E1%BA%A3n%20l%C3%BD%20kho.docx)
- **Kiến trúc tổng thể:** [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- **Phân công nhiệm vụ:** [docs/PHAN-CONG-NHIEM-VU.md](docs/PHAN-CONG-NHIEM-VU.md)
- **Cơ sở dữ liệu:** [database/README.md](database/README.md) · [schema.sql](database/schema.sql) · [seed-data.sql](database/seed-data.sql)
- **Nguyên mẫu giao diện:** [prototype/index.html](prototype/index.html)
- **Blueprint triển khai code:** [backend/README.md](backend/README.md) · [frontend/README.md](frontend/README.md) · [infra/README.md](infra/README.md)

---

## 5. Tài khoản Demo & Chạy nhanh

Mật khẩu mặc định cho tất cả 07 tài khoản mẫu trong `seed-data.sql` / `seed-h2.sql` là **`Wms@2026`** (BCrypt cost 10):

- `admin` (`ROLE_ADMIN`) — Quản trị hệ thống
- `hieupd.qlk` (`ROLE_WAREHOUSE_MGR`) — Quản lý kho
- `hieulc.kt` (`ROLE_DEPT_STAFF`) — Đại diện Phòng Kỹ thuật
- `ducdd.kho` (`ROLE_WAREHOUSE_STAFF`) — Thủ kho Trung tâm
- `ducanh.kho` (`ROLE_WAREHOUSE_STAFF`, `bat_buoc_doi_mk = TRUE`) — Kiểm thử luồng bắt buộc đổi mật khẩu lần đầu

Chạy chế độ Demo không cần PostgreSQL (H2 in-memory + Web SPA tại `http://localhost:8080`):
`mvn -B -o -f backend/pom.xml -Dmaven.repo.local=.m2 spring-boot:run -Dspring-boot.run.profiles=demo`

---

## 6. Lộ trình Chuyển tiếp sang Giai đoạn Lập trình (Coding Phase)

1. **Giai đoạn 1 — Khởi tạo Hạ tầng & CSDL:** Chạy PostgreSQL 16 (port `5432`) theo [database/README.md](database/README.md), nạp [database/schema.sql](database/schema.sql) và [database/seed-data.sql](database/seed-data.sql).
2. **Giai đoạn 2 — Khởi tạo Backend Core (`backend/`):** Dựng project Maven Spring Boot 3 / Java 17 theo kiến trúc 5 tầng trong [backend/README.md](backend/README.md), cấu hình Spring Security (JWT + BCrypt) và `AbstractDAM<T, ID>`.
3. **Giai đoạn 3 — Triển khai theo UC (`UC01` → `UC07`):** Cài đặt lần lượt 7 phân hệ nghiệp vụ, đảm bảo 41 Business Rules (`BR01`–`BR41`) và 7 Invariants (`INV-01`–`INV-07`).
4. **Giai đoạn 4 — Tích hợp Frontend & PDA (`frontend/`):** Xây dựng Web SPA + giao diện quét mã vạch/QR PDA dựa trên [frontend/README.md](frontend/README.md) và [prototype/index.html](prototype/index.html).
5. **Giai đoạn 5 — Đóng gói & Vận hành (`infra/`):** Thiết lập Docker Compose + Nginx Reverse Proxy TLS 1.3 theo [infra/README.md](infra/README.md) và kiểm thử tích hợp toàn luồng.
