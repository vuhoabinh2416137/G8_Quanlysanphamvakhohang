# 08 - Sơ đồ Tuần tự Mức Thiết kế (Design Sequence Diagrams)

## Mục đích, Kiến trúc 5 Tầng và Nguyên tắc Thiết kế (GRASP)

Theo giáo trình **IT3120 - Ch04 Mô hình hóa Hành vi & Ch05 Thiết kế Lớp**:
Khác với SSD chỉ nhìn hệ thống ở mức hộp đen, **Sơ đồ tuần tự mức thiết kế (Design Sequence Diagram)** mở hộp đen của hệ thống và phân bổ trách nhiệm cụ thể cho từng thành phần phần mềm.

### Liên kết Kiến trúc Gói 5 Tầng và 4 Tầng Thực thi Runtime
Hệ thống tuân thủ **kiến trúc phân tầng 5 tầng chuẩn OOSAD (`HCI` – `PD` – `DM` – `PA` – `Foundation`)** đã đặc tả trong [10-package-diagram.md](./10-package-diagram.md). Khi biểu diễn theo thời gian thực thi trên **Sơ đồ Tuần tự**, các đường sống (lifelines) theo dõi **4 tầng thực thi lúc chạy (4 runtime execution tiers)** xuyên qua 5 tầng gói phần mềm:
1. **Tầng Giao diện & Điều khiển (`HCI`: `View` $\rightarrow$ `Controller`)**: Nhận sự kiện giao diện, kiểm tra DTO đầu vào và điều hướng xuống tầng dịch vụ (`AuthController`, `VatTuController`, `YeuCauCapPhatController`, `NhapKhoController`, `XuatKhoController`, `KiemKeController`).
2. **Tầng Miền Nghiệp vụ (`PD`: `Service` & `Entity`)**: Điều phối quy trình nghiệp vụ, ranh giới giao dịch ACID và các bất biến miền trên thực thể (`VatTu`, `TonKho`, `PhieuNhapKho`, `PhieuXuatKho`, `YeuCauCapPhat`, `PhienKiemKe`, `TheKho`).
3. **Tầng Quản lý Dữ liệu (`DM`: `DAM / DAO`)**: Đóng gói truy vấn SQL/JDBC kết nối PostgreSQL 16 (23 bảng 3NF + 02 SQL Views + 10 Indexes), hoàn toàn tách biệt khỏi Controller và Entity.
4. **Tầng Hạ tầng Vật lý (`PA`: `Database PostgreSQL 16`, `EmailService SMTP 587`, `Security`)**: Thực thi lưu trữ bền vững, gửi thông báo SMTP TLS và kiểm tra JWT/RBAC *(cùng các lớp ngoại lệ/tiện ích dùng chung ở tầng **`Foundation`** như `BusinessException`, `InsufficientStockException`, `InventoryLockedException`)*.

Các nguyên lý **GRASP** được áp dụng chặt chẽ:
1. **Controller**: Lớp điều khiển (`NhapKhoController`, `XuatKhoController`, `KiemKeController`, `YeuCauCapPhatController`, `VatTuController`, `AuthController`) nhận các sự kiện hệ thống từ tầng giao diện, ủy quyền cho tầng Dịch vụ (`PD`).
2. **Creator**: Đối tượng container tạo các đối tượng con (`PhieuNhapKho` tạo `MucNhap`, `PhieuXuatKho` tạo `MucXuat`, `YeuCauCapPhat` tạo `ChiTietYeuCau`).
3. **Information Expert**: Đối tượng nào nắm giữ dữ liệu cần thiết thì chịu trách nhiệm kiểm tra và tính toán (`MucKiemKe` tính `chenhLech`, `TonKho` tính toán `layTonKhaDung()` và cộng/trừ số lượng tồn).
4. **Low Coupling & High Cohesion**: Tách biệt rõ ràng giữa logic nghiệp vụ (`Service`), thực thể dữ liệu (`Entity`) và tầng truy xuất (`DAM / DAO`). Hoàn toàn độc lập với các giao dịch tài chính mua bán thương mại.

---

## 1. Sơ đồ Tuần tự Thiết kế: Quản lý Nhập kho & Điều chuyển Vật tư (UC05)

Quy trình thể hiện việc nhân viên kho tiếp nhận vật tư bàn giao, điều chuyển hoặc hoàn nhập từ phòng ban, cập nhật số lượng tồn kho theo nguyên lý nguyên tử (ACID transaction):

![Sequence Nhập kho](../diagrams/sequence-nhap-kho.png)

---

## 2. Sơ đồ Tuần tự Thiết kế: Quản lý Xuất kho & Bàn giao Cấp phát (UC06)

Quy trình thể hiện việc thủ kho thực hiện xuất cấp phát vật tư cho phòng ban căn cứ theo phiếu yêu cầu đã duyệt hoặc chuyển kho nội bộ, đồng thời kích hoạt cơ chế cảnh báo tồn kho thấp (Observer Pattern):

![Sequence Xuất kho](../diagrams/sequence-xuat-kho.png)

---

## 3. Sơ đồ Tuần tự Thiết kế: Kiểm kê Kho hàng & Báo cáo Thống kê (UC07)

Quy trình thể hiện Quản lý kho xem xét số liệu thực tế kiểm đếm, nhập lý do giải trình sai lệch và gọi `pheDuyetVaCanBangKho(...)`; hệ thống tự động sinh các phiếu nhập/xuất cân đối kho, điều chỉnh tồn qua `TonKhoService.congTonKho(...)` / `TonKhoService.truTonKho(...)`, ghi bút toán `TheKhoDAO.appendLedger(...)` và chốt trạng thái phiên kiểm kê sang `DA_PHE_DUYET`:

![Sequence Kiểm kê](../diagrams/sequence-kiem-ke.png)

---

## 4. Bộ Sơ đồ Tuần tự Thiết kế Bổ sung cho UC01–UC04 (Hoàn thiện 7/7 Ca sử dụng)

Nhằm bao phủ trọn vẹn **07/07 Ca sử dụng cốt lõi (`UC01`–`UC07`)** ở mức thiết kế chi tiết theo chuẩn Slide 39 (`20222-KienTrucHeThong.pdf`), các sơ đồ tuần tự thực tế cho `UC01`–`UC04` được đặc tả trong [real-sequence-diagrams.puml](../plantuml/real-sequence-diagrams.puml) và chi tiết hóa REST/SQL tại [20-real-use-cases.md](./20-real-use-cases.md):

### 4.1 UC01: Quản trị Người dùng & Phân quyền RBAC *(Vũ Hòa Bình — TV1)*
![Real Sequence UC01](../diagrams/real-seq-uc01-rbac.png)

### 4.2 UC02: Quản lý Danh mục & Hồ sơ Vật tư, Thiết bị *(Nguyễn Trung Ngân — TV4)*
![Real Sequence UC02](../diagrams/real-seq-uc02-vattu.png)

### 4.3 UC03: Lập & Theo dõi Yêu cầu Cấp phát Vật tư *(Lý Công Hiếu — TV2)*
![Real Sequence UC03](../diagrams/real-seq-uc03-yeucau.png)

### 4.4 UC04: Thẩm định & Phê duyệt Yêu cầu Cấp phát *(Phạm Duy Hiếu — TV3)*
![Real Sequence UC04](../diagrams/real-seq-uc04-duyet.png)

---

## File nguồn PlantUML
- Sơ đồ PlantUML `UC05`–`UC07`: [sequence-diagrams.puml](../plantuml/sequence-diagrams.puml)
- Sơ đồ PlantUML `UC01`–`UC04`: [real-sequence-diagrams.puml](../plantuml/real-sequence-diagrams.puml)
