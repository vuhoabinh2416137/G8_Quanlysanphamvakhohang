# Frontend Blueprint — G8 Internal WMS

> **Trạng thái:** Đã có nguyên mẫu tương tác offline tại [../prototype/index.html](../prototype/index.html); sẵn sàng tách module Web SPA khi kết nối Backend API.  
> **Tài liệu tham chiếu:** [../docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md)

---

## 1. Công nghệ & Kiến trúc Giao diện

- **Ngăn xếp mục tiêu:** Web SPA thuần **HTML5 / CSS3 / JavaScript ES6+** kết hợp **Chart.js** cho biểu đồ tổng quan và báo cáo Xuất-Nhập-Tồn.
- **Nguyên tắc vận hành:** Chạy gọn nhẹ, không phụ thuộc bundler nặng; lọc menu Sidebar động theo 4 vai trò RBAC (`ROLE_ADMIN`, `ROLE_WAREHOUSE_MGR`, `ROLE_DEPT_STAFF`, `ROLE_WAREHOUSE_STAFF`).

---

## 2. Design System Tokens

| Thành phần | Giá trị chuẩn |
|:--|:--|
| **Primary / Brand** | `#1a73e8` |
| **Header / Deep Navy** | `#1E2761` |
| **Success (Hoạt động / Khớp / Đã duyệt)** | `#137333` |
| **Warning (Chờ duyệt / Cảnh báo hạn mức)** | `#F09300` |
| **Danger (Tồn thấp / Từ chối / Khóa kiểm kê)** | `#D93025` |
| **Background Canvas** | `#F8F9FA` |
| **Primary Text** | `#202124` |
| **Typography** | `Roboto` (kèm fallback hệ thống offline) |
| **Bộ biểu tượng chuẩn** | **15 icons chuẩn** thống nhất cho điều hướng, trạng thái, cảnh báo và thao tác chứng từ |

---

## 3. Phạm vi Màn hình (05 Phân hệ / 07 Ca sử dụng) & Đa thiết bị

1. **Quản trị Hệ thống (`UC01`):** Nhân sự, Tài khoản, Ma trận RBAC 4 vai trò, Phòng ban & Hạn mức kỳ, Nhật ký kiểm toán (`LOG-`).
2. **Danh mục & Kho (`UC02`):** Cây danh mục vật tư (`VatTu` / `ma_vt`), Kho & Vị trí kệ 4 tầng (`day_ke-ke-tang-o_ke`), Ngưỡng tồn Min/Max.
3. **Yêu cầu & Phê duyệt Cấp phát (`UC03`, `UC04`):** Lập phiếu `YC-`, kiểm tra hạn mức phòng ban, hàng đợi duyệt toàn phần / duyệt một phần / từ chối kèm lý do.
4. **Vận hành Nhập & Xuất kho (`UC05`, `UC06`):** Nhập phân bổ/hoàn nhập/điều chuyển (`PNK-`), Xuất cấp phát/chuyển kho/thanh lý (`PXK-`) và ký nhận biên bản bàn giao hai bên (`BBBG-`).
5. **Kiểm kê & Báo cáo (`UC07`):** Phiên kiểm kê (`PKK-`, khóa xuất kho khi `dang_khoa_kiem_ke = TRUE`), phiếu cân bằng (`PCB-`), Báo cáo Xuất-Nhập-Tồn (`v_bao_cao_xnt`) và cảnh báo tồn thấp (`v_canh_bao_ton_kho`).

### Tương thích Độ phân giải
- **Desktop Workspace (`>= 1280x720`):** Sidebar + Topbar + Bảng đối soát dữ liệu mật độ cao.
- **Thiết bị PDA Kho (`>= 360x640`):** Chế độ quét **Barcode/QR** tra cứu nhanh `ma_vt`, vị trí kệ 4 tầng và ghi nhận số lượng thực đếm khi nhập/xuất/kiểm kê.

---

## 4. Tham chiếu Nguyên mẫu

Mở trực tiếp [../prototype/index.html](../prototype/index.html) trên trình duyệt để trải nghiệm luồng tương tác offline của cả 07 Ca sử dụng trước khi nối API thật từ `backend/`.
