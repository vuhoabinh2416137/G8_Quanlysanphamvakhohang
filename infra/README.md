# Infrastructure & Deployment Blueprint — G8 Internal WMS

> **Trạng thái:** Đặc tả hạ tầng triển khai chuẩn từ Báo cáo §II.1.1; sẵn sàng đóng gói `docker-compose.yml` trong giai đoạn lập trình.  
> **Tài liệu tham chiếu:** [../docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md) · [../database/README.md](../database/README.md)

---

## 1. Topo Triển khai Mục tiêu (Báo cáo §II.1.1)

```text
[Client Desktop >=1280x720 / PDA >=360x640]
                    │ HTTPS (TLS 1.3, :443)
                    ▼
        [Nginx Reverse Proxy (:443)]
                    │ HTTP (:8080)
                    ▼
    [App Server: Spring Boot 3 / Java 17 (:8080)]
         │                           │ SMTP TLS (:587)
         │ TCP (:5432)               ▼
         ▼                  [SMTP Mail Gateway]
[PostgreSQL 16 (:5432)]
         │ Daily pg_dump (02:00 AM)
         ▼
 [Backup Storage (*.dump / *.sql.gz)]
```

---

## 2. Thành phần & Cấu hình Cổng Dịch vụ

| Thành phần | Công nghệ / Cấu hình | Cổng / Lịch trình | Ghi chú |
|:--|:--|:--|:--|
| **Reverse Proxy & Static Web** | Nginx (TLS 1.3) | `:443` (HTTPS) | Phục vụ Web SPA và chuyển tiếp API `/api/**` sang App Server |
| **Application Server** | Spring Boot 3 / Java 17 | `:8080` (Internal) | Xử lý REST API, JWT/RBAC, 41 Business Rules, Observer alerts |
| **Database Server** | PostgreSQL 16 | `:5432` (Internal) | Lưu trữ 23 bảng 3NF, 02 views, 10 indexes |
| **Sao lưu tự động** | `pg_dump` | **02:00 AM hằng ngày** | Xuất file `.dump` / `.sql.gz` (được loại trừ khỏi Git qua `.gitignore`) |
| **Thông báo Email** | SMTP Gateway (STARTTLS/TLS) | `:587` | Gửi thông báo duyệt yêu cầu (`UC04`) và cảnh báo tồn kho thấp |

---

## 3. Kế hoạch Giai đoạn Lập trình

1. Bổ sung `infra/docker-compose.yml` gồm 3 dịch vụ chính: `postgres` (PostgreSQL 16, mount `../database/schema.sql` và `../database/seed-data.sql`), `backend` (Spring Boot `:8080`), và `nginx` (`:443`).
2. Cấu hình biến môi trường mẫu (`.env.example`, không commit `.env` chứa bí mật JWT/DB/SMTP).
3. Thiết lập script cron/scheduler chạy `pg_dump` lúc `02:00 AM` mỗi ngày kèm kiểm thử khôi phục.
