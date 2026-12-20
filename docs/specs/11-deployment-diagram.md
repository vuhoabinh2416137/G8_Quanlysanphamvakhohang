# 11 - Thiết kế Triển khai Hệ thống & Sơ đồ Triển khai (Deployment Architecture & Diagram)

> **Học phần**: IT3120 - Phân tích và Thiết kế Hệ thống Thông tin — Đại học Bách Khoa Hà Nội (HUST)  
> **Đề tài**: Hệ thống Quản lý Vật tư và Kho hàng Nội bộ Tổ chức (Internal WMS — Nhóm 8)  
> **Tài liệu chuẩn tham chiếu**: `20222-KienTrucHeThong.pdf` (Slides 9–27, 57–65)  
> **Cấu hình CSDL chuẩn hóa**: PostgreSQL 16 RDBMS (`warehouse_db`, TCP Port `5432`, **23 bảng chuẩn 3NF + 02 SQL Views + 10 Indexes**).

---

## 1. Mục tiêu Kiến trúc và Truy vết Yêu cầu Phi chức năng (`NFR01`–`NFR10`)

Thiết kế kiến trúc triển khai vật lý ánh xạ trực tiếp toàn bộ **10 yêu cầu phi chức năng** từ [01-system-request.md](./01-system-request.md) thành các quyết định hạ tầng cụ thể:

| Mã NFR | Yêu cầu từ System Request | Quyết định Kiến trúc & Triển khai Đáp ứng | Tham số Kỹ thuật / Kiểm chứng |
|:--|:--|:--|:--|
| **`NFR01`** | Web chạy trên mọi trình duyệt hiện đại (Chrome, Edge, Firefox) | Triển khai giao diện chuẩn HTML5/CSS3/ES6 (`warehouse-spa.zip`) phục vụ qua Nginx với nén Gzip và TLS 1.3. | Zero-install Client, tương thích Chromium & Gecko. |
| **`NFR02`** | Hỗ trợ quản lý đa kho nội bộ và vị trí ô/kệ lưu kho | Tập trung dữ liệu đa kho trong schema thống nhất `warehouse_db` (bảng `kho`, `vi_tri_kho`, `ton_kho`) kèm cụm ứng dụng Web/PDA truy cập đồng thời từ nhiều kho chi nhánh qua LAN/VPN. | Khóa ngoại `ma_kho` & khóa chính phức hợp `(ma_kho, ma_vt)`. |
| **`NFR03`** | Tích hợp cổng SMTP gửi email thông báo tự động | Tách riêng nút `SMTP Mail Server` (`SMTP Relay Service`) giao tiếp với thành phần `ThongBaoEmail` qua giao thức bảo mật. | `SMTP / STARTTLS (TCP Port 587)` gửi bất đồng bộ không chặn luồng chính. |
| **`NFR04`** | Thời gian phản hồi tra cứu, nhập liệu `< 3` giây | Đặt toàn bộ hệ thống trong mạng nội bộ/VPN độ trễ thấp, bật Gzip tại Nginx, duy trì pool kết nối sẵn sàng HikariCP và đánh chỉ mục PostgreSQL 16 trên các khóa tìm kiếm. | Nginx `gzip = on`; HikariCP pool giữ sẵn kết nối; chỉ mục B-Tree. |
| **`NFR05`** | Phục vụ tối thiểu `50` người dùng thao tác đồng thời | Cấu hình thực thi đa luồng (`execution = thread-pool`), bể kết nối `maxConnections = 50` trên `AppConfig`, cơ chế Stateless JWT cho phép nhân bản ngang (Horizontal Scaling). | Chịu tải $\ge 50$ concurrent users không nghẽn cổ chai; hỗ trợ cụm 2+ App Server Nodes. |
| **`NFR06`** | Kiểm soát truy cập chặt chẽ theo vai trò (RBAC) | Bộ lọc bảo mật `RbacSecurityFilter` trong `warehouse-app.jar` kiểm tra 4 vai trò & bảng `quyen`, `vai_tro_quyen` trước khi thực thi Service; phân tách vùng mạng DMZ/App/DB bằng Firewall. | Chặn truy cập trái phép tại lớp API và lớp mạng (PostgreSQL chỉ mở cho IP App Server). |
| **`NFR07`** | Mã hóa mật khẩu bcrypt, xác thực phiên bằng JWT | Tích hợp `BaoMatJWT` (`BCryptPasswordEncoder` cost 10–12 + `JwtTokenProvider` HS256); mọi kênh truyền Client $\leftrightarrow$ DMZ đều bắt buộc HTTPS TLS 1.3. | Không lưu mật khẩu plaintext; không lưu Session trên RAM máy chủ. |
| **`NFR08`** | Ghi nhật ký Audit Log cho mọi giao dịch xuất/nhập/kiểm kê | Component `Security & Audit` kết hợp `the_kho` (Append-only Stock Card) và bảng `nhat_ky_kiem_toan` ghi vết giao dịch, IP, user, thời điểm trong cùng Transaction ACID. | Toàn vẹn dữ liệu kiểm toán 100%, không bị mất log khi rollback. |
| **`NFR09`** | Tự động sao lưu dữ liệu toàn diện hàng ngày lúc `02:00` sáng | Bố trí nút `Hệ thống Lưu trữ Sao lưu (Backup NAS)` tách biệt vật lý với Database Server; Cron Job chạy `pg_dump` nén gzip và đẩy qua SSH/SFTP lúc 02:00 AM. | Tệp `backup-YYYYMMDD.sql.gz` lưu trên NAS riêng (chu kỳ lưu giữ 30 ngày + copy ngoại tuyến). |
| **`NFR10`** | Giao diện chuẩn hóa bảng biểu, hỗ trợ phím tắt & PDA quét mã vạch | Bổ sung nút thiết bị đầu cuối chuyên dụng `PDA Quét mã` chạy `pda-scanner.pwa` (Mobile Web Browser) cùng `Máy in phiếu & Tem mã vạch` (`IPP / RAW Port 9100`). | Hỗ trợ quét mã vạch thời gian thực tại kệ và in tem/phiếu trực tiếp. |

---

## 2. Phân tích Đánh đổi Mẫu Kiến trúc (Architectural Pattern Trade-offs)

Theo **IT3120 (`20222-KienTrucHeThong.pdf`, Slides 17–27)**, nhóm đánh giá hai trục quyết định kiến trúc triển khai cốt lõi:

### 2.1 So sánh Mô hình Phân tầng Vật lý: 2-Dãy vs 3-Dãy vs 4-Dãy (Slides 21–23)

| Tiêu chí đánh giá | Kiến trúc 2-Dãy (2-Tier) | Kiến trúc 3-Dãy (3-Tier) *(Đang chọn + DMZ Edge)* | Kiến trúc 4-Dãy (4-Tier) |
|:--|:--|:--|:--|
| **Phân bố phần mềm** | Client giữ cả Trình diễn + Logic nghiệp vụ; Server chỉ giữ CSDL. | Client giữ Trình diễn (`SPA/PWA`); App Server giữ Logic + DAM (`warehouse-app.jar`); DB Server giữ PostgreSQL 16; Nginx DMZ làm Reverse Proxy biên. | Tách riêng Web Presentation Server (NodeJS/SSR) khỏi Application Business Server (Tomcat/JVM) và DB Server. |
| **Bảo mật & Kiểm soát ACID** | Kém: Máy trạm kết nối trực tiếp cổng 5432 DB, dễ lộ chuỗi kết nối và khó kiểm soát giao dịch đồng thời. | **Cao**: CSDL cô lập hoàn toàn phía sau App Server; `AppConfig` kiểm soát ACID & Row-level Lock tập trung. | Cao, nhưng tăng thêm điểm chuyển tiếp mạng nội bộ giữa Web Tier và App Tier. |
| **Chi phí hạ tầng & Vận hành** | Thấp nhất, nhưng khó bảo trì khi cập nhật quy tắc nghiệp vụ trên nhiều PC/PDA. | **Tối ưu cho tổ chức nội bộ**: Nginx đóng gói gọn ở lớp biên DMZ phục vụ tĩnh SPA + TLS Termination; không cần thêm cụm NodeJS SSR riêng. | Cao hơn về RAM/CPU, cấu hình phức tạp không cần thiết đối với ứng dụng SPA nội bộ. |
| **Khả năng mở rộng (Scaling)** | Rất hạn chế. | **Dễ mở rộng ngang**: Thêm Node App Server sau Nginx Load Balancer nhờ JWT Stateless. | Cao nhất (phù hợp hệ thống thương mại triệu người dùng công cộng). |
| **Kết luận lựa chọn** | Loại bỏ. | **CHỌN**: Kiến trúc **3-Tier chuẩn UML kết hợp lớp biên Firewall/DMZ (Nginx)**. | Dư thừa chi phí vận hành cho quy mô tổ chức nội bộ. |

> **Phân biệt cấp độ phân tầng (5 tầng Kiến trúc Gói vs 4 tầng Thực thi Runtime vs 3-Tier Vật lý)**:
> - **5 tầng kiến trúc phần mềm (`HCI`, `PD`, `DM`, `PA`, `Foundation`)** (xem [10-package-diagram.md](./10-package-diagram.md)): Ánh xạ trực tiếp lên các nút triển khai vật lý gồm `HCI` (`warehouse-spa.zip`, `pda-scanner.pwa` trên Client và `REST Controllers` trong `warehouse-app.jar`), `PD` (`Business Services` + thực thể miền trong `warehouse-app.jar`), `PA` (`Security & Audit` / `BaoMatJWT` và `ThongBaoEmail` kết nối `SMTP Relay`), `DM` (`DAM / DAO` trong `warehouse-app.jar` kết nối `PostgreSQL 16` / [database/schema.sql](../../database/schema.sql)), và `Foundation` (ngoại lệ & tiện ích dùng chung trong `warehouse-app.jar`).
> - **4 tầng thực thi runtime (`Boundary/UI` $\rightarrow$ `Controller` $\rightarrow$ `Service` $\rightarrow$ `DAM/DB`)**: Chỉ dùng cho chuỗi lifeline giao tiếp theo thời gian trong biểu đồ tuần tự thiết kế (`20-real-use-cases.md`).
> - **3-Tier vật lý + DMZ Edge**: Chỉ cách phân bổ các gói phần mềm trên các nút phần cứng thực tế (Client Tier $\leftrightarrow$ DMZ Nginx $\leftrightarrow$ App Server $\leftrightarrow$ DB Server).

### 2.2 So sánh Mô hình Hạ tầng: Mạng Nội bộ LAN/VPN (On-Premise) vs Cloud SaaS Công cộng (Slides 11–14)

| Tiêu chí | Triển khai Nội bộ LAN / VPN (On-Premise) *(Được chọn)* | Triển khai Cloud SaaS Công cộng |
|:--|:--|:--|
| **Bí mật dữ liệu nội bộ** | **Tuyệt đối**: Hồ sơ nhân sự (`nhan_vien`), cơ cấu phòng ban, tồn kho tài sản thiết bị nằm hoàn toàn trong hạ tầng máy chủ tổ chức. | Dữ liệu lưu trên hạ tầng bên thứ ba, phụ thuộc cam kết bảo mật nhà cung cấp. |
| **Độ trễ tại kho (PDA & Máy in)** | **Cực thấp (`< 50ms`)**: Thiết bị PDA Wi-Fi và máy in tem Port `9100` giao tiếp trong mạng LAN nội bộ, vẫn vận hành khi đứt cáp Internet ngoài. | Phụ thuộc băng thông Internet ra ngoài; mất Internet sẽ ngưng trệ xuất/nhập kho và in phiếu. |
| **Chi phí dài hạn (TCO)** | Tận dụng máy chủ Linux sẵn có + stack mã nguồn mở (OpenJDK 17, Nginx, PostgreSQL 16), chi phí bản quyền `0 đồng`. | Phát sinh chi phí thuê bao máy chủ, lưu lượng và bản quyền theo tháng/người dùng. |
| **Truy cập từ xa giữa các cơ sở** | Đáp ứng an toàn qua **VPN Nội bộ** kết nối vào cổng `Firewall / DMZ (Port 443)`. | Truy cập trực tiếp qua Internet công cộng (cần tăng cường chống DDoS/WAF). |

---

## 3. Phân bổ Kích thước Phần cứng & Chính sách Sao lưu RPO/RTO (`NFR09`)

### 3.1 Quy hoạch Cấu hình Phần cứng (Hardware Sizing cho $\ge 50$ Concurrent Users)

| Nút Phần cứng (`«device»`) | Hệ điều hành / Nền tảng | Cấu hình đề xuất tối thiểu | Thành phần triển khai chính |
|:--|:--|:--|:--|
| **Máy trạm người dùng (PC / Laptop)** | Windows 10/11 / macOS / Ubuntu | CPU Core i3+, RAM 8 GB, Chrome/Edge/Firefox mới nhất | `Trình duyệt Web` $\rightarrow$ `warehouse-spa.zip` |
| **Thiết bị cầm tay PDA Quét mã** | Android Enterprise 11+ | Đầu đọc Barcode 1D/2D tích hợp, Wi-Fi Dual-band, RAM 4 GB | `Mobile Web Browser` $\rightarrow$ `pda-scanner.pwa` |
| **Máy in phiếu & Tem mã vạch** | Printer Firmware (LAN/USB) | Hỗ trợ chuẩn IPP / ESC-POS / ZPL qua mạng nội bộ | `Print Spooler Driver` (In phiếu xuất/nhập & tem mã vạch) |
| **Tường lửa & VPN Nội bộ (DMZ)** | Linux Hardened / Appliance | 2 vCPU, 4 GB RAM, Dual NIC (DMZ & Internal VLAN) | `Web Server & Reverse Proxy (Nginx)` $\rightarrow$ `nginx.conf` |
| **Máy chủ Ứng dụng (App Server)** | Ubuntu Server 22.04 LTS / RHEL | 4 vCPU, 8–16 GB RAM, SSD NVMe 100 GB | `JVM OpenJDK 17 / Spring Boot` $\rightarrow$ `warehouse-app.jar` + `AppConfig` |
| **Máy chủ Cơ sở Dữ liệu (DB Server)** | Ubuntu Server 22.04 LTS / RHEL | 4–8 vCPU, 16 GB RAM, SSD NVMe RAID-10 250 GB | `PostgreSQL 16 RDBMS` $\rightarrow$ `warehouse_db` (23 bảng 3NF + 02 Views + 10 Indexes) |
| **Hệ thống Lưu trữ Sao lưu (Backup NAS)** | NAS Storage Appliance (RAID-5/6) | Dung lượng 2 TB+, tách phân vùng mạng & cấp quyền chỉ ghi qua SFTP | `backup-YYYYMMDD.sql.gz` (Cron `02:00 AM`) |
| **Máy chủ Thư điện tử (SMTP Server)** | Mail Relay / Tổ chức SMTP | Dịch vụ SMTP nội bộ hoặc Relay chuẩn STARTTLS | `SMTP Relay Service` $\rightarrow$ `mail-notification-relay` |

### 3.2 Chỉ tiêu Khôi phục Sau Thảm họa (RPO / RTO & Chiến lược Backup `NFR09`)

| Hạng mục | Chính sách Triển khai Chuẩn (Single-Node) | Chính sách Triển khai Mở rộng HA (Scaling Mode) |
|:--|:--|:--|
| **Lịch sao lưu tự động (`NFR09`)** | Cron Job lúc **02:00 AM** hàng ngày thực thi `pg_dump -Fc -Z 9 warehouse_db` tạo `backup-YYYYMMDD.sql.gz`, truyền mã hóa qua `SSH / SFTP` sang `Backup NAS`. | Kết hợp **WAL Streaming Replication** liên tục từ `PostgreSQL 16 Primary` sang `Hot Standby Replica` + Snapshot hàng ngày `02:00 AM` về `Backup NAS`. |
| **RPO (Recovery Point Objective)** | $\le 24\text{ giờ}$ *(hoặc $\le 15\text{ phút}$ nếu bật WAL archiving định kỳ sang NAS)*. | **$\approx 0$ đến $< 5\text{ giây}$** (Synchronous/Asynchronous WAL Replication). |
| **RTO (Recovery Time Objective)** | **$\le 30\text{ phút}$** (khôi phục dump nén bằng `pg_restore` lên DB dự phòng). | **$< 60\text{ giây}$** (tự động nâng cấp Standby Replica thành Primary mới). |
| **Chính sách lưu giữ (Retention)** | Lưu 7 bản ngày gần nhất + 4 bản tuần + 12 bản cuối tháng; kiểm thử phục hồi định kỳ mỗi quý. | Tương tự + giám sát độ trễ replication (`pg_stat_replication`) qua cảnh báo hệ thống. |

---

## 4. Bảng Tổng hợp Thành phần Triển khai (`Nodes`, `Artifacts`, `Deployment Specs`)

| Nút Phần cứng (`«device»`) | Môi trường Thực thi (`«execution environment»`) | Thành phẩm (`«artifact»` / `«database»`) | Đặc tả Triển khai (`«deployment spec»`) |
|:--|:--|:--|:--|
| `Máy trạm người dùng (PC / Laptop)` | `Trình duyệt Web` | `warehouse-spa.zip` (SPA Portal) | HTTPS TLS 1.3, Gzip cache, JWT Bearer Header |
| `Thiết bị cầm tay PDA Quét mã` | `Mobile Web Browser` | `pda-scanner.pwa` (Mobile Barcode PWA) | Responsive viewport, Hardware/Camera Barcode API |
| `Máy in phiếu & Tem mã vạch` | *(Embedded Spooler)* | `Print Spooler Driver` | Khổ A4/A5 (Phiếu kho) & Tem mã vạch 50x30mm |
| `Tường lửa & VPN Nội bộ (Firewall / DMZ)` | `Web Server & Reverse Proxy (Nginx)` | `nginx.conf` | `NginxConfigSpec`: `{tls = 1.3, port = 443, gzip = on}` |
| `Máy chủ Ứng dụng (Application Server - Linux)` | `JVM OpenJDK 17 / Spring Boot` | `warehouse-app.jar` *(chứa `REST Controllers`, `Business Services`, `DAM / DAO`, `Security & Audit`)* | `AppConfig`: `{execution = thread-pool, transaction = ACID, port = 8080, maxConnections = 50, auth = Stateless JWT}` |
| `Máy chủ Cơ sở Dữ liệu (Database Server - Linux)` | `PostgreSQL 16 RDBMS` | `warehouse_db` *(23 bảng 3NF + 02 Views, khởi tạo từ `database/schema.sql`)* | `DBStorageSpec`: `{engine = PostgreSQL 16, isolation = READ_COMMITTED, port = 5432, backupCron = 02:00 AM}` |
| `Hệ thống Lưu trữ Sao lưu (Backup NAS)` | *(Storage Daemon)* | `backup-YYYYMMDD.sql.gz` | Cron Job `0 2 * * *` (02:00 AM), nén gzip + checksum SHA-256 |
| `Máy chủ Thư điện tử (SMTP Mail Server)` | `SMTP Relay Service` | `mail-notification-relay` | STARTTLS authentication, retry queue 3 lần |

---

## 5. Ma trận Cổng Mạng và Bảo mật Tường lửa (Security & Firewall Port Matrix)

| Nguồn (Source) | Đích (Destination) | Giao thức & Cổng (Protocol / Port) | Mã hóa / Xác thực | Quy tắc Tường lửa (Firewall Policy) |
|:--|:--|:--|:--|:--|
| `PC / Laptop` & `PDA Quét mã` | `Firewall / DMZ (Nginx)` | **HTTPS / TCP Port `443`** | **TLS 1.3** + JWT Bearer Token | **ALLOW** từ LAN nội bộ & dải IP VPN tổ chức; chặn HTTP (Port 80 tự động redirect 443). |
| `Máy trạm người dùng (PC)` | `Máy in phiếu & Tem mã vạch` | **IPP / RAW Print Port `9100`** | VLAN Nội bộ Kho/Văn phòng | **ALLOW** nội bộ VLAN văn phòng/kho; cấm truy cập từ ngoài mạng tổ chức. |
| `Nginx Reverse Proxy (DMZ)` | `Application Server (JVM)` | **HTTP Internal Port `8080`** | Private VLAN + X-Forwarded Headers | **ALLOW** duy nhất từ IP Nginx DMZ tới IP App Server; chặn mọi kết nối trực tiếp Port 8080 từ Client. |
| `Application Server (JVM)` | `PostgreSQL 16 (DB Server)` | **JDBC / TCP-IP Port `5432`** | **SSL/TLS + SCRAM-SHA-256** (`pg_hba.conf`) | **ALLOW** duy nhất từ IP App Server (và Standby Replica trong chế độ HA); cấm tuyệt đối mọi máy khác. |
| `Application Server (JVM)` | `SMTP Mail Server` | **SMTP / STARTTLS Port `587`** | **STARTTLS** + SMTP Auth | **ALLOW** chiều ra (Egress) từ App Server tới Mail Server. |
| `Database Server` | `Backup NAS` | **SSH / SFTP Port `22` (`02:00 AM`)** | **SSH Ed25519 Key** (không mật khẩu) | **ALLOW** chiều đẩy backup từ DB Server sang NAS đúng thư mục append-only. |

---

## 6. Bộ Sơ đồ Triển khai Chuẩn UML 2.5

### 6.1 Sơ đồ Triển khai Vật lý Tổng thể (PlantUML)

![Sơ đồ Triển khai Hệ thống (PlantUML)](../diagrams/deployment-diagram.png)

### 6.2 Sơ đồ Triển khai Chuẩn Học thuật Đen-Trắng (Draw.io / SVG / PNG Đồng bộ)

![Sơ đồ Triển khai Hệ thống (Draw.io UML 2.5)](../diagrams/so-do-trien-khai.png)

- Tệp nguồn có thể chỉnh sửa trực tiếp: [so-do-trien-khai.drawio](../diagrams/so-do-trien-khai.drawio)
- Ảnh vector chất lượng cao: [so-do-trien-khai.drawio.svg](../diagrams/so-do-trien-khai.drawio.svg)

### 6.3 Biểu đồ Hiện thực hóa Thành phẩm (`«manifest»`, `«deploy»` & `«deployment spec»` — IT3120 Slides 59–62)

![Biểu đồ Manifest và Deploy Thành phẩm](../diagrams/deployment-manifest.png)

### 6.4 Kiến trúc Triển khai Mở rộng & Sẵn sàng Cao (High-Availability Scaling — IT3120 Slide 27)

Nhờ cơ chế xác thực **Stateless JWT** (không lưu Session cục bộ trên bộ nhớ máy chủ ứng dụng), hệ thống có thể nhân bản theo chiều ngang (`App Server Node 1`, `App Server Node 2`, ...) phía sau `Nginx Load Balancer` cùng cơ chế nhân bản `PostgreSQL 16 Primary` $\rightarrow$ `Hot Standby Replica`:

![Kiến trúc Triển khai Mở rộng & Dự phòng HA](../diagrams/deployment-scaling.png)

---

## 7. Tài nguyên Mã nguồn PlantUML & Lệnh Kết xuất

- Sơ đồ triển khai tổng thể: [deployment-diagram.puml](../plantuml/deployment-diagram.puml)
- Sơ đồ Manifest & Scaling HA: [deployment-manifest-scale.puml](../plantuml/deployment-manifest-scale.puml)
- Render bằng script: [render-diagrams.bat](../scripts/render-diagrams.bat) (cấu hình `%PLANTUML_JAR%`).
