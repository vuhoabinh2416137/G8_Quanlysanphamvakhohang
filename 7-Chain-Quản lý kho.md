

- Nhập kho & Kiểm tra (Receiving & Inbound Inspection)
● Ràng buộc: Bắt buộc đối chiếu đơn đặt hàng (PO).
● Nghiệp vụ: Tiếp nhận xe tải/kiện hàng, quét mã vạch (Barcode/RFID), đối chiếu số lượng và chất
lượng theo Purchase Order (PO).
● Thực thể dữ liệu (Entities): PurchaseOrder, InboundReceipt, GoodsReceiptItem, Supplier.
● Trạng thái: DRAFT -> INSPECTED -> RECEIVED.
- Định vị & Lưu kho (Put-away & Bin Allocation)
● Ràng buộc / Mục tiêu: Quyết định hiệu năng di chuyển của nhân công.
● Nghiệp vụ: Hệ thống tự động gợi ý vị trí lưu trữ (Aisle - Rack - Shelf - Bin) tối ưu dựa trên kích
thước, trọng tải hoặc nguyên tắc phân loại ABC (hàng bán chạy đặt gần cửa xuất).
● Thực thể dữ liệu (Entities): WarehouseLocation, StorageBin, StockLedger.
● Logic xử lý: Cập nhật ánh xạ Product_ID <-> Location_ID, cập nhật tọa độ lưu trữ thực tế.
- Quản lý tồn kho & Kiểm kê (Inventory Control & Cycle Counting)
● Ràng buộc / Mục tiêu: Cân bằng dữ liệu thực tế và sổ sách.
● Nghiệp vụ: Theo dõi số lượng tồn khả dụng (Available), hàng đang giữ cho đơn hàng (Reserved)
và hàng hỏng/chờ thanh lý. Hỗ trợ kiểm kê luân phiên (Cycle Count) theo định kỳ.
● Thực thể dữ liệu (Entities): InventorySnapshot, InventoryAudit, DiscrepancyLog.
● Logic tính toán: Available Stock = On-hand Stock - Allocated Stock.
- Lấy hàng (Order Picking)
● Ràng buộc / Mục tiêu: Chiếm hơn 50% chi phí vận hành kho.
● Nghiệp vụ: Tiếp nhận Sale Order, hệ thống tạo Pick List và tối ưu hóa tuyến đường di chuyển
trong kho (theo đơn lẻ hoặc gộp cụm Batch/Wave Picking). Áp dụng nguyên tắc xuất hàng: FIFO
(nhập trước xuất trước) hoặc FEFO (hết hạn trước xuất trước).
● Thực thể dữ liệu (Entities): PickWave, PickTask, PickTaskDetail.
● Trạng thái: PENDING_PICK -> PICKING -> PICKED.
- Đóng gói & Dán nhãn (Packing & Labeling)
● Ràng buộc / Mục tiêu: Kiểm soát chéo sai sót trước khi rời kho.
● Nghiệp vụ: Gom hàng tại bàn đóng gói (Pack Station), quét lại mã sản phẩm để kiểm tra chéo
(Double-check) với đơn hàng, in nhãn vận chuyển (Shipping Label), đóng thùng và niêm phong.
● Thực thể dữ liệu (Entities): Package, BoxDetail, ShippingLabel.
● Logic xử lý: Trừ trực tiếp Allocated Stock chuyển sang trạng thái chờ giao.
- Xuất kho & Bàn giao (Shipping & Dispatch)
● Ràng buộc / Mục tiêu: Thời điểm ghi nhận xuất kho chính thức.
● Nghiệp vụ: Phân loại theo tuyến giao/đơn vị vận chuyển (3PL), in biên bản bàn giao, quét mã
niêm phong xe tải và chuyển giao trách nhiệm vận chuyển.
● Thực thể dữ liệu (Entities): OutboundDelivery, CarrierDispatch, BillOfLading.
● Logic xử lý: Trừ chính thức On-hand Stock khỏi bảng tổng tồn, kích hoạt webhook thông báo
sang hệ thống quản lý đơn hàng (OMS).
- Xử lý hàng hoàn & Báo cáo (Reverse Logistics & Analytics)
● Ràng buộc / Mục tiêu: Khép kín chu kỳ luân chuyển và ra quyết định.
● Nghiệp vụ: Tiếp nhận đơn hàng bị hoàn trả từ khách, kiểm định chất lượng xem có thể tái nhập
kho, đưa vào khu thanh lý hay tiêu hủy. Lập báo cáo Nhập - Xuất - Tồn (Inventory Turnover),
cảnh báo tồn dưới ngưỡng.

● Thực thể dữ liệu (Entities): ReturnMerchandiseAuth (RMA), ReturnInspection,
InventoryTurnoverReport.
● Logic xử lý: Nếu đạt chuẩn, tạo luồng nhập ngược lại Bước 2 (Put-away).






## KẾ HOẠCH PHÂN CÔNG NHIỆM VỤ DỰ
## ÁN (07 THÀNH VIÊN — 07 CA SỬ DỤNG
## CỐT LÕI)


## PHÂN CÔNG NHIỆM VỤ CHI TIẾT TỪNG THÀNH VIÊN

- Thành viên 1: Vũ Hòa Bình

● Ca sử dụng phụ trách chính (Owner): UC01: Quản trị Người dùng & Phân
quyền RBAC
● Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
- Phân tích & Đặc tả chi tiết Nghiệp vụ UC01 (Quản trị Người dùng & Phân quyền
## RBAC):
■ Quản lý hồ sơ nhân sự: Khai báo, chỉnh sửa, tra cứu thông tin nhân viên (Mã NV,
Họ tên, Email, SĐT, CCCD, Phòng ban trực thuộc, Trạng thái hoạt động).
■ Cấp phát & Khóa tài khoản: Cấp mới tài khoản đăng nhập gắn với nhân sự,
khóa/mở khóa tài khoản khi thay đổi nhân sự, cơ chế đặt lại mật khẩu an toàn.
■ Phân quyền theo vai trò (RBAC - Role-Based Access Control): Cấu hình ma trận 4
vai trò chính (ROLE_ADMIN, ROLE_WAREHOUSE_MGR, ROLE_DEPT_STAFF,
ROLE_WAREHOUSE_STAFF); gán vai trò cho tài khoản; kiểm soát phân quyền truy
cập chức năng và dữ liệu.
■ Quản lý danh mục Phòng ban/Đơn vị: Khai báo cơ cấu tổ chức phòng ban nội bộ
làm căn cứ phân quyền và kiểm soát hạn mức cấp phát.
■ An toàn thông tin & Nhật ký kiểm toán (Audit Log): Băm mật khẩu (BCrypt
hashing), ghi nhận lịch sử thao tác đăng nhập và thay đổi quyền hạn trong hệ
thống.
- Hoàn thiện trọn gói 06 Artifacts kỹ thuật cho UC01: Hoàn thiện trọn gói 6 artifacts bao
gồm Use Case Specifications, Activity Diagram, System Sequence Diagram (SSD), Design
Sequence Diagram (4 tầng), UI Prototype, và Test Cases cho ca sử dụng UC01.


- Kiểm soát Chất lượng Kiến trúc (Model Balancing Checklist): Chủ trì rà soát tính
nhất quán tuyệt đối giữa các góc nhìn: Chức năng  Hành vi  Cấu trúc  Lưu trữ
Giao diện.
- Quản lý Cấu hình & Tích hợp: Quản lý kho mã nguồn Git, thiết lập quy trình làm việc
(Git workflow), kiểm duyệt Pull Requests và tổng hợp bộ tài liệu đồ án nộp giảng viên.

- Thành viên 2: Lý Công Hiếu

● Ca sử dụng phụ trách chính (Owner): UC03: Lập & Theo dõi Yêu cầu Cấp phát
Vật tư
● Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
- Xây dựng Biểu đồ Ca sử dụng Tổng thể: Khảo sát yêu cầu, xây dựng Biểu đồ Ca sử
dụng toàn hệ thống (02-use-case-diagram.md) và mã nguồn biểu đồ Use Case bao gồm 07
UC cốt lõi và các quan hệ include, extend.
- Chuẩn hóa Quy trình Nhu cầu Đơn vị: Khảo sát biểu mẫu, định mức sử dụng vật tư
định kỳ của các phòng ban trong cơ quan/tổ chức.
- Phân tích & Đặc tả chi tiết Nghiệp vụ UC03 (Lập & Theo dõi Yêu cầu Cấp phát Vật
tư):
■ Khởi tạo phiếu yêu cầu: Tự động sinh mã phiếu chuẩn (YC-YYYYMMDD-XXX), xác
định thông tin phòng ban yêu cầu và cán bộ đại diện.
■ Chọn vật tư & Khai báo nhu cầu: Tra cứu danh mục vật tư khả dụng, nhập số
lượng cần cấp, mục đích sử dụng (trang bị mới, sửa chữa, định kỳ), thời hạn mong
muốn nhận.
■ Kiểm soát định mức kỳ của đơn vị: Hệ thống tự động kiểm tra số lượng yêu cầu so
với hạn mức/định mức tháng/quý của phòng ban; hiển thị cảnh báo nếu vượt hạn
mức.
■ Gửi yêu cầu & Kích hoạt luồng duyệt: Chuyển trạng thái phiếu sang CHO_DUYET,
gửi thông báo qua Dashboard và Email cho Quản lý kho.
■ Theo dõi tiến độ & Lịch sử đề xuất: Cho phép phòng ban theo dõi trạng thái phiếu
theo thời gian thực (Chờ duyệt, Đã duyệt, Đang xuất kho, Đã hoàn thành, Từ chối),
cho phép hủy yêu cầu khi chưa duyệt.
- Hoàn thiện trọn gói 06 Artifacts kỹ thuật cho UC03: Hoàn thiện trọn gói 6 artifacts bao
gồm Use Case Specifications, Activity Diagram, System Sequence Diagram (SSD), Design
Sequence Diagram (4 tầng), UI Prototype, và Test Cases cho ca sử dụng UC03.
- Rà soát Liên thông Nghiệp vụ Phân hệ Cấp phát: Phối hợp cùng Thành viên 3 và
Thành viên 6 đảm bảo tính liền mạch của luồng thông tin: Lập yêu cầu (UC03)  Thẩm
định phê duyệt (UC04)  Xuất kho bàn giao (UC06).



- Thành viên 3: Phạm Duy Hiếu

● Ca sử dụng phụ trách chính (Owner): UC04: Thẩm định & Phê duyệt Yêu cầu
Cấp phát
● Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
- Chuẩn hóa Sơ đồ Hoạt động Tổng thể: Chủ trì rà soát và chuẩn hóa toàn bộ Sơ đồ
Hoạt động nghiệp vụ trong tài liệu Sơ đồ hoạt động (04-activity-diagrams.md) đảm bảo
khớp 100% với luồng sự kiện Use Case.
- Thiết kế Cơ chế Tích hợp Thông báo: Thiết kế quy trình gửi email thông báo tự động
(qua SMTP Gateway) khi có kết quả phê duyệt hoặc yêu cầu bị từ chối.
- Phân tích & Đặc tả chi tiết Nghiệp vụ UC04 (Thẩm định & Phê duyệt Yêu cầu Cấp
phát):
■ Tiếp nhận hàng đợi thẩm định: Hiển thị danh sách các phiếu yêu cầu ở trạng thái
CHO_DUYET, sắp xếp theo thời gian gửi và mức độ ưu tiên.
■ Thẩm định tính hợp lý & Đối soát tồn kho: Tra cứu tồn kho khả dụng thực tế của
từng mục vật tư yêu cầu; đối chiếu định mức và lịch sử sử dụng của phòng ban.
■ Quyết định phê duyệt đa phương án:
● Duyệt toàn phần: Phê duyệt 100% số lượng vật tư theo đề xuất của phòng
ban.
● Duyệt một phần: Điều chỉnh giảm số lượng duyệt cấp phát dựa trên tồn kho
thực tế và mức độ ưu tiên.
● Từ chối yêu cầu: Từ chối cấp phát và bắt buộc nhập lý do cụ thể (hết hàng
tồn kho, không đúng định mức, nhu cầu chưa hợp lý).
■ Phát lệnh xuất kho cấp phát: Cập nhật trạng thái phiếu sang DA_DUYET, tự động
tạo lệnh xuất kho chuyển tiếp sang Dashboard của Thủ kho.
■ Thông báo tự động: Kích hoạt gửi email thông báo kết quả thẩm định kèm lý do/số
lượng duyệt về đại diện phòng ban.
- Hoàn thiện trọn gói 06 Artifacts kỹ thuật cho UC04: Hoàn thiện trọn gói 6 artifacts bao
gồm Use Case Specifications, Activity Diagram, System Sequence Diagram (SSD), Design
Sequence Diagram (4 tầng), UI Prototype, và Test Cases cho ca sử dụng UC04.
- Kiểm soát Tính toàn vẹn Trạng thái Nghiệp vụ: Rà soát tính logic giữa trạng thái
CHO_DUYET  DA_DUYET / TU_CHOI đảm bảo không xảy ra xung đột dữ liệu.

- Thành viên 4: Nguyễn Trung Ngạn

● Ca sử dụng phụ trách chính (Owner): UC02: Quản lý Danh mục & Hồ sơ Vật
tư, Thiết bị


● Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
- Thiết kế Kiến trúc Cơ sở Dữ liệu Tổng thể:
■ Thiết kế mô hình CSDL quan hệ 18 bảng chuẩn hóa 3NF
## (13-database-design.md).
■ Viết kịch bản DDL chuẩn ANSI SQL (schema.sql) và bộ dữ liệu mẫu thực nghiệm
## (seed-data.sql).
■ Xây dựng Biểu đồ Lớp Lĩnh vực (05-domain-class-diagram.md) và Biểu đồ Đối
tượng (06-object-diagrams.md).
■ Thiết kế các lớp truy xuất dữ liệu theo mẫu Data Access Module
## (14-dam-classes.md).
- Phân tích & Đặc tả chi tiết Nghiệp vụ UC02 (Quản lý Danh mục & Hồ sơ Vật tư,
Thiết bị):
■ Cây danh mục phân cấp: Thiết lập nhóm và loại vật tư theo cấu trúc phân cấp hình
cây (nhóm cha - nhóm con, ngăn chặn vòng lặp danh mục).
■ Quản lý hồ sơ thông số kỹ thuật: Khai báo mã vật tư duy nhất, tên, quy cách kỹ
thuật, xuất xứ, đơn vị tính chuẩn (Cái, Bộ, Mét, Thùng...), trạng thái lưu hành.
■ Cấu hình định mức tồn an toàn: Thiết lập ngưỡng tồn tối thiểu (Min) và tồn tối đa
(Max) cho từng loại vật tư tại từng kho làm căn cứ cảnh báo tự động.
■ Quy chuẩn định vị & Mã hóa: Quy định vị trí lưu trữ mặc định (Dãy - Kệ - Tầng - Ô)
và cấu hình mã hóa barcode/QR code tra cứu nhanh.
■ Bộ lọc tìm kiếm đa tiêu chí: Xây dựng bộ chỉ mục (Index) tìm kiếm nhanh theo mã,
tên, danh mục, trạng thái tồn và quy cách kỹ thuật.
- Hoàn thiện trọn gói 06 Artifacts kỹ thuật cho UC02: Hoàn thiện trọn gói 6 artifacts bao
gồm Use Case Specifications, Activity Diagram, System Sequence Diagram (SSD), Design
Sequence Diagram (4 tầng), UI Prototype, và Test Cases cho ca sử dụng UC02.
- Tối ưu hóa Truy vấn & Toàn vẹn Dữ liệu: Thiết lập khóa ngoại (Foreign Keys), ràng
buộc kiểm tra (Check Constraints), chỉ mục (Indexes) và tối ưu hóa hiệu năng truy vấn cho
toàn bộ 7 ca sử dụng của nhóm.

- Thành viên 5: Hoàng Trọng Đức Anh

● Ca sử dụng phụ trách chính (Owner): UC05: Quản lý Nhập kho & Điều chuyển
Vật tư (
● Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
- Thiết kế Kiến trúc Phần mềm Tổng thể:
■ Xây dựng Biểu đồ Lớp Thiết kế toàn diện (Design Class Diagram - DCD) trong tài
liệu (12-design-class-diagram.md).


■ Thiết kế Sơ đồ Gói kiến trúc 4 tầng (10-package-diagram.md) và Sơ đồ Triển khai
vật lý (11-deployment-diagram.md).
■ Thiết kế Sơ đồ Máy Trạng thái (State Machine Diagrams) cho vòng đời của các
thực thể cốt lõi (09-state-machine.md).
■ Chuẩn hóa cấu trúc Design Sequence Diagrams toàn hệ thống
## (08-sequence-diagrams.md).
- Phân tích & Đặc tả chi tiết Nghiệp vụ UC05 (Quản lý Nhập kho & Điều chuyển Vật
tư):
■ Tiếp nhận nhiều nguồn nhập kho: Xử lý 3 nguồn nhập chính: Nhập phân bổ từ cấp
trên/nhà cung cấp, Nhập hoàn trả/thu hồi từ phòng ban, Nhập điều chuyển giữa
các kho nội bộ.
■ Kiểm đếm thực tế & Lập biên bản: Ghi nhận số lượng thực tế nhận bàn giao, kiểm
tra quy cách chất lượng, lập biên bản ghi nhận sai lệch (nếu có).
■ Định vị lưu trữ vào kho: Chỉ định chính xác vị trí lưu cất hiện vật theo cấu trúc Dãy
Kệ - Tầng - Ô để quản lý vị trí trực quan.
■ Quy trình điều chuyển kho nội bộ: Thiết lập lệnh điều chuyển từ Kho nguồn sang
Kho đích, đối soát khớp lệnh giữa 2 thủ kho xuất và nhập.
■ Tăng tồn kho nguyên tử & Cập nhật thẻ kho: Thực thi Transaction ACID cập nhật
tức thời tồn kho (TonKho += soLuongThucNhan), tự động ghi log thẻ kho (Stock
Card) và cập nhật giá trị tồn.
- Hoàn thiện trọn gói 06 Artifacts kỹ thuật cho UC05: Hoàn thiện trọn gói 6 artifacts bao
gồm Use Case Specifications, Activity Diagram, System Sequence Diagram (SSD), Design
Sequence Diagram (4 tầng), UI Prototype, và Test Cases cho ca sử dụng UC05.
- Kiểm soát Tính toàn vẹn Giao dịch (Transaction Integrity): Đảm bảo cơ chế Rollback
khi có lỗi xảy ra trong quá trình ghi đồng thời nhiều bảng (phieunhapkho, mucnhapkho,
tonkho, thekho).

- Thành viên 6: Đỗ Duy Đức

● Ca sử dụng phụ trách chính (Owner): UC06: Quản lý Xuất kho & Bàn giao Cấp
phát (Độ phức tạp: Complex)
● Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
- Thiết kế Hệ thống Giao diện Người dùng (Design System & UI):
■ Xây dựng tài liệu Thiết kế Giao diện (15-ui-design.md) theo phong cách
Dashboard quản trị hiện đại.
■ Chuẩn hóa bộ hướng dẫn thiết kế (Design Guidelines, Typography, Color Palette,
UI Components) cho cả 7 Ca sử dụng của nhóm.


■ Xây dựng bản mẫu tương tác (Interactive Web / Figma Prototype) phục vụ buổi
báo cáo và bảo vệ đồ án.
- Phân tích & Đặc tả chi tiết Nghiệp vụ UC06 (Quản lý Xuất kho & Bàn giao Cấp
phát):
■ Tiếp nhận lệnh xuất cấp phát: Tự động kế thừa thông tin từ phiếu yêu cầu đã ở
trạng thái DA_DUYET (hoặc lệnh xuất điều chuyển kho).
■ Kiểm soát điều kiện xuất kho (Chống xuất âm & Khóa kiểm kê): Hệ thống tự động
kiểm tra số lượng xuất không vượt quá tồn kho khả dụng (soLuongXuat <=
TonKho), ngăn chặn xuất đối với các mặt hàng đang bị khóa tạm thời do kiểm kê.
■ Soạn hàng & In phiếu xuất: Chỉ dẫn vị trí kệ kho cần lấy hàng, in Phiếu xuất kho
theo mẫu quy chuẩn kế toán nội bộ.
■ Bàn giao hiện vật & Ký nhận 2 bên: Thủ kho giao hiện vật cho cán bộ phòng ban
nhận, ký xác nhận biên bản bàn giao hai bên.
■ Giảm tồn kho & Cảnh báo tồn an toàn: Giảm trừ tồn kho nguyên tử (TonKho -=
soLuongXuat), chuyển trạng thái phiếu yêu cầu sang HOAN_THANH, tự động kích
hoạt cảnh báo đỏ trên Dashboard và gửi email cảnh báo nếu tồn kho giảm xuống
dưới ngưỡng tối thiểu (TonKho <= NguongToiThieu).
- Hoàn thiện trọn gói 06 Artifacts kỹ thuật cho UC06: Hoàn thiện trọn gói 6 artifacts bao
gồm Use Case Specifications, Activity Diagram, System Sequence Diagram (SSD), Design
Sequence Diagram (4 tầng), UI Prototype, và Test Cases cho ca sử dụng UC06.
- Kiểm tra Tính khả dụng Giao diện (Usability Testing): Rà soát tính thân thiện, độ tiện
dụng trên form nhập liệu và khả năng tương thích hiển thị trên nhiều độ phân giải màn
hình.

- Thành viên 7: Hồ Hà An Nam

● Ca sử dụng phụ trách chính (Owner): UC07: Kiểm kê Kho hàng & Báo cáo
Thống kê (Độ phức tạp: Complex)
● Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
- Xây dựng Mô hình Chức năng Nâng cao:
■ Xây dựng tài liệu Mô hình chức năng (17-functional-model.md) gồm: Biểu đồ BFD
3 cấp phân rã chức năng, Ma trận CRUD 7x18 liên kết Use Cases và Thực thể
CSDL, Danh mục 41 Quy tắc nghiệp vụ (Business Rules), Ma trận truy vết
Traceability FR-UC.
■ Soạn thảo Kịch bản bảo vệ đồ án chi tiết và bộ câu hỏi phản biện chuyên sâu
## (18-functional-model-presentation.md).
■ Thiết kế toàn bộ Slide thuyết trình báo cáo trước hội đồng và điều phối các phiên
tổng duyệt Dry Run.


- Phân tích & Đặc tả chi tiết Nghiệp vụ UC07 (Kiểm kê Kho hàng & Báo cáo Thống
kê):
■ Khởi tạo đợt kiểm kê & Chốt số dư: Mở đợt kiểm kê định kỳ/đột xuất, thành lập ban
kiểm kê, chụp ảnh chốt tồn sổ sách (Stock Snapshot) và tạm khóa giao dịch
xuất/nhập đối với phạm vi kiểm kê.
■ Ghi nhận kiểm đếm thực tế: Nhân viên kiểm đếm hiện vật thực tế tại từng ô/kệ và
nhập số lượng đếm thực tế vào hệ thống.
■ Tự động đối soát & Tính toán sai lệch: Hệ thống tự động so khớp ChenhLech =
SL_ThucTe - SL_SoSach; phân loại: Khớp, Thừa (thực tế > sổ sách), Thiếu
(thực tế < sổ sách); yêu cầu biên bản giải trình nguyên nhân chênh lệch.
■ Tự động sinh phiếu điều chỉnh cân bằng kho: Khi Quản lý kho duyệt kết quả kiểm
kê, hệ thống tự động sinh phiếu nhập cân đối (nếu thừa) hoặc phiếu xuất cân đối
(nếu thiếu), cập nhật lại tồn kho chính thức theo số thực tế và mở khóa giao dịch.
■ Kết xuất hệ thống Báo cáo Thống kê tổng hợp:
● Báo cáo Kết quả Kiểm kê và Sai lệch kho.
● Báo cáo Cân đối Xuất - Nhập - Tồn (XNT) toàn cơ quan theo kỳ.
● Báo cáo Thống kê Tình hình Cấp phát và Tiêu hao vật tư theo từng Phòng
ban.
● Hỗ trợ xuất dữ liệu ra định dạng Excel và PDF chuẩn mẫu in.
- Hoàn thiện trọn gói 06 Artifacts kỹ thuật cho UC07: Hoàn thiện trọn gói 6 artifacts bao
gồm Use Case Specifications, Activity Diagram, System Sequence Diagram (SSD), Design
Sequence Diagram (4 tầng), UI Prototype, và Test Cases cho ca sử dụng UC07.
- Kiểm toán Cân bằng Mô hình Toàn diện (Traceability Audit): Thực hiện kiểm tra chéo
từng mắt xích: System Request  Use Case  Activity  DCD  Database  UI,
đảm bảo không có bất kỳ mâu thuẫn hay lỗ hổng nào trong đồ án.

## SƠ ĐỒ CA SỬ DỤNG TỔNG QUAN




Đánh giá quy mô dự án

## BẢNG ƯỚC LƯỢNG ĐƠN VỊ CA SỬ DỤNG (USE CASE
## POINTS)
Hệ thống Quản lý Vật tư và Kho hàng Nội bộ Tổ chức – IT3120
- Trọng số tác nhân chưa hiệu chỉnh (UAW)
Loại tác
nhân
Mô tả Hệ số
trọng số
## Số
lượng
Kết quả Ghi chú
Đơn giản Hệ thống ngoại sử dụng
API đầy đủ
1 1 1 SMTP Gateway gửi
email thông báo
duyệt/từ chối và cảnh
báo tồn tối thiểu (tính
hệ số 1 theo báo cáo
đánh giá quy mô cũ).


Trung bình Hệ thống ngoại sử dụng
giao diện dựa trên giao
thức, ví dụ, HTTP, TCT/IP,
hoặc một cơ sở dữ liệu
2 0 0 Không có tác nhân hệ
thống ngoài nào khác.
Phức tạp Con người 3 4 12 4 tác nhân người dùng
qua Web GUI: Admin,
Quản lý kho, Thủ kho,
Đại diện phòng ban.
Tổng trọng số tác nhân chưa hiệu chỉnh (UAW) 13

- Trọng số ca sử dụng chưa hiệu chỉnh (UUCW)
Loại ca sử
dụng
Mô tả Hệ số
trọng số
Số lượng Kết quả Ghi chú
Đơn giản 1-3 giao dịch 5 0 0 Không có UC nào.
Trung bình 4-7 giao dịch 10 2 20 UC01, UC04 (4–7 giao
dịch).
Phức tạp > 7 giao dịch 15 5 75 UC02, UC03, UC05,
UC06, UC07 (> 7 giao
dịch). Chi tiết ở sheet
'Phân loại UC'.
Tổng trọng số ca sử dụng chưa hiệu chỉnh (UUCW) 95

Số đơn vị ca sử dụng chưa hiệu chỉnh: UUCP = UAW + UUCW = 13 + 95 = 108
- Các chỉ số phức tạp kỹ thuật (TCF)
Mã Mô tả Hệ số
trọng số
## Đánh
giá (0-5)
Kết quả trọng số Ghi chú
T1 Hệ phân tán 2 3 6 Kiến trúc web phân tán 3 tầng
(client – server – CSDL).
T2 Chỉ số thời gian phản hồi
hoặc thông lượng
1 4 4 Dashboard theo dõi trạng thái
phiếu gần thời gian thực, cảnh
báo tồn tức thời.
T3 Hiệu quả sử dụng thực tế 1 4 4 Giao diện Dashboard, tìm kiếm
đa tiêu chí, barcode/QR.
T4 Xử lý bên trong phức tạp 1 4 4 Giao dịch ACID nhiều bảng,
kiểm soát định mức, đối soát
kiểm kê, tự sinh phiếu cân đối.
T5 Tái sử dụng mã nguồn 1 3 3 Dùng chung các lớp truy xuất dữ
liệu (DAM) giữa 7 UC.
T6 Dễ cài đặt 0.5 3 1.5 Web nội bộ, cần cài CSDL và
cấu hình SMTP.


T7 Dễ sử dụng 0.5 4 2 Giao diện thân thiện, chỉ dẫn vị
trí kệ, cảnh báo trực quan.
T8 Tính khả chuyển 2 1 2 Chỉ chạy web trong một cơ quan,
không có nhu cầu đa nền tảng.
T9 Dễ bảo trì 1 3 3 Kiến trúc 4 tầng, có đủ 6 artifacts
cho mỗi UC.
T10 Xử lý song song/đồng
thời
1 4 4 Kiểm soát đồng thời: khóa kho
khi kiểm kê, chống xuất âm, cập
nhật tồn nguyên tử.
T11 Bao gồm các yêu cầu
bảo mật đặc biệt
1 5 5 RBAC 4 vai trò, băm BCrypt,
nhật ký kiểm toán.
T12 Sử dụng mã nguồn
từ/cho bên thứ ba
1 1 1 Gần như không dùng mã nguồn
bên thứ ba ngoài thư viện chuẩn
(email, xuất Excel/PDF).
T13 Yêu cầu đào tạo đặc biệt
cho người dùng
1 2 2 Nghiệp vụ kho quen thuộc, chỉ
cần hướng dẫn ngắn.
Trọng số kỹ thuật (TFactor) 41.5

Hệ số phức tạp kỹ thuật: TCF = 0.6 + (0.01 × TFactor) = 0.6 + (0.01 × 41.5) = 1.015
- Các chỉ số môi trường (EF)
Mã Mô tả Trọng số Đánh
giá (0-5)
Kết quả trọng số Ghi chú
E1 Có kinh nghiệm với quy
trình phát triển hệ thống
đang được sử dụng
1.5 4 6 Nhóm thành thạo quy trình
RUP/EUP và mô hình hóa
hướng đối tượng đang áp dụng.
E2 Có kinh nghiệm về lĩnh
vực ứng dụng
0.5 3 1.5 Đã khảo sát biểu mẫu, định mức
của các phòng ban.
E3 Kinh nghiệm về cách
tiếp cận hướng đối tượng
1 4 4 Đội ngũ thành thạo Java OOP.
E4 Kinh nghiệm của người
phân tích
0.5 4 2 Có người chủ trì phân tích, kiểm
soát chất lượng theo checklist
cân bằng mô hình.
E5 Động lực 1 4 4 Đồ án có điểm, phân công trọn
gói 1 người – 1 UC.
E6 Tính ổn định của yêu cầu 2 3 6 Phạm vi cố định 07 UC theo quy
định giảng viên, còn điều chỉnh
nhỏ.
E7 Nhân sự bán thời gian -1 1 -1 Cả 7 thành viên tham gia xuyên
suốt học kỳ.


E8 Kinh nghiệm lập trình -1 1 -1 Công nghệ Java quen thuộc,
không khó.
Trọng số môi trường (EFactor) 21.5

Hệ số môi trường: EF = 1.4 + (−0.03 × EFactor) = 1.4 + (−0.03 × 21.5) = 0.755
- Kết quả ước lượng
Chỉ số Giá trị
## UUCP = UAW + UUCW 108
## TCF 1.015
## EF 0.755
## UCP = UUCP × TCF × EF ≈ 82.76
Số lượng chỉ số môi trường bất lợi 0
PHM (giờ công / UCP) 20
Chi phí theo giờ nhân lực = UCP × PHM ≈ 1,655 giờ công
Quy tắc PHM: đếm số chỉ số môi trường bất lợi (E1–E6 đánh giá < 3 và E7–E8 đánh giá > 3). Nếu ≤ 2 thì PHM =
20; nếu bằng 3 hoặc 4 thì PHM = 28; nếu lớn hơn thì cần cân nhắc lại dự án vì rủi ro quá cao.
- Phân loại 07 ca sử dụng theo số giao dịch
Giao dịch là một bước nghiệp vụ hoàn chỉnh do tác nhân kích hoạt; không tính Đăng nhập/Đăng xuất.
Mã UC Tên ca sử dụng Phụ trách Số giao dịch Loại
UC01 Quản trị Người dùng & Phân
quyền RBAC
Vũ Hòa Bình 7 Trung bình
UC02 Quản lý Danh mục & Hồ sơ Vật
tư, Thiết bị
## Nguyễn Trung
## Ngạn
9 Phức tạp
UC03 Lập & Theo dõi Yêu cầu Cấp
phát Vật tư
Lý Công Hiếu 9 Phức tạp
UC04 Thẩm định & Phê duyệt Yêu cầu
Cấp phát
Phạm Duy Hiếu 7 Trung bình
UC05 Quản lý Nhập kho & Điều
chuyển Vật tư
## Hoàng Trọng Đức
## Anh
10 Phức tạp
UC06 Quản lý Xuất kho & Bàn giao
Cấp phát
Đỗ Duy Đức 10 Phức tạp
UC07 Kiểm kê Kho hàng & Báo cáo
Thống kê
(Thành viên 7) 9 Phức tạp
Tổng số giao dịch 61

Các giao dịch được tính của từng ca sử dụng


UC01: Quản trị Người dùng & Phân quyền RBAC (7 giao dịch – Trung bình)
- Khai báo/sửa/tra cứu hồ sơ nhân sự
- Cấp mới tài khoản
- Khóa/mở khóa tài khoản
- Đặt lại mật khẩu an toàn
- Gán vai trò (ma trận RBAC)
- Quản lý danh mục phòng ban
- Xem nhật ký kiểm toán/đăng nhập
UC02: Quản lý Danh mục & Hồ sơ Vật tư, Thiết bị (9 giao dịch – Phức tạp)
- Tạo nhóm/loại vật tư
- Sửa/di chuyển nhóm (chống vòng lặp)
- Khai báo hồ sơ vật tư mới
- Sửa hồ sơ thông số kỹ thuật
- Đổi trạng thái lưu hành
- Cấu hình tồn an toàn Min/Max theo kho
- Gán vị trí lưu mặc định (Dãy-Kệ-Tầng-Ô)
- Sinh barcode/QR
- Tìm kiếm đa tiêu chí
UC03: Lập & Theo dõi Yêu cầu Cấp phát Vật tư (9 giao dịch – Phức tạp)
- Khởi tạo phiếu (sinh mã YC-YYYYMMDD-XXX)
- Chọn vật tư từ danh mục khả dụng
- Khai báo số lượng, mục đích, thời hạn nhận
- Kiểm tra định mức tháng/quý của phòng ban
- Cảnh báo vượt hạn mức
- Gửi yêu cầu & thông báo Quản lý kho (Dashboard + Email)


- Theo dõi trạng thái phiếu
- Xem lịch sử đề xuất
- Hủy yêu cầu khi chưa duyệt
UC04: Thẩm định & Phê duyệt Yêu cầu Cấp phát (7 giao dịch – Trung bình)
- Xem hàng đợi phiếu CHO_DUYET
- Đối soát tồn kho khả dụng
- Đối chiếu định mức & lịch sử phòng ban
- Duyệt toàn phần
- Duyệt một phần
- Từ chối (bắt buộc lý do)
- Phát lệnh xuất kho & gửi email kết quả
UC05: Quản lý Nhập kho & Điều chuyển Vật tư (10 giao dịch – Phức tạp)
- Nhập phân bổ từ cấp trên/nhà cung cấp
- Nhập hoàn trả/thu hồi từ phòng ban
- Nhập điều chuyển giữa các kho
- Kiểm đếm thực tế
- Lập biên bản sai lệch
- Định vị lưu trữ vào kho
- Lập lệnh điều chuyển kho nguồn → kho đích
- Đối soát lệnh giữa 2 thủ kho
- Tăng tồn nguyên tử (ACID)
- Ghi thẻ kho & cập nhật giá trị tồn
UC06: Quản lý Xuất kho & Bàn giao Cấp phát (10 giao dịch – Phức tạp)
- Tiếp nhận lệnh xuất (phiếu DA_DUYET/điều chuyển)
- Kiểm tra chống xuất âm (SL xuất ≤ tồn)
- Kiểm tra khóa kiểm kê


- Soạn hàng & chỉ dẫn vị trí kệ
- In phiếu xuất kho
- Bàn giao hiện vật
- Ký nhận hai bên
- Giảm tồn nguyên tử
- Chuyển trạng thái phiếu sang HOAN_THANH
- Cảnh báo tồn tối thiểu (Dashboard + email)
UC07: Kiểm kê Kho hàng & Báo cáo Thống kê (9 giao dịch – Phức tạp)
- Mở đợt kiểm kê & lập ban kiểm kê
- Chụp snapshot tồn & khóa giao dịch
- Nhập số lượng kiểm đếm thực tế
- Đối soát & phân loại chênh lệch (Khớp/Thừa/Thiếu)
- Lập biên bản giải trình chênh lệch
- Duyệt & tự sinh phiếu nhập/xuất cân đối
- Báo cáo kết quả kiểm kê & sai lệch
- Báo cáo Xuất–Nhập–Tồn theo kỳ
- Báo cáo cấp phát/tiêu hao theo phòng ban, xuất Excel/PDF
- Cân bằng khối lượng giữa 07 thành viên (theo điểm UUCW)
STT Thành viên Ca sử
dụng
Số giao dịch Phân loại Điểm
## UUCW
Tỷ lệ nỗ lực Giờ công
1 Vũ Hòa Bình UC01 7 Trung bình 10 10.5% 174
2 Lý Công Hiếu UC03 9 Phức tạp 15 15.8% 261
3 Phạm Duy Hiếu UC04 7 Trung bình 10 10.5% 174
4 Nguyễn Trung Ngạn UC02 9 Phức tạp 15 15.8% 261
## 5 Hoàng Trọng Đức
## Anh
UC05 10 Phức tạp 15 15.8% 261
6 Đỗ Duy Đức UC06 10 Phức tạp 15 15.8% 261
7 (Thành viên 7) UC07 9 Phức tạp 15 15.8% 261


## TỔNG 61

## 95 100% 1,655
Điểm UUCW của mỗi thành viên chỉ là 10 hoặc 15 điểm (chênh lệch tối đa 5 điểm). Giờ công phân bổ
theo tỷ lệ UUCW, mỗi thành viên khoảng 11.6–17.4 giờ/tuần trong học


## MÔ HÌNH CHỨC NĂNG




























## SƠ ĐỒ LỚP THEO CA SỬ DỤNG
- Thành viên 1: Vũ Hòa Bình
- Sơ đồ lớp lĩnh vực phụ trách chính (Owner): UC01: Quản trị Người dùng & Phân quyền
## RBAC
- Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
a. Giới thiệu phạm vi nghiệp vụ
Ca sử dụng UC01 quản lý cấu trúc tổ chức phòng ban, hồ sơ nhân sự, tài khoản hệ
thống và ma trận phân quyền dựa trên vai trò (Role-Based Access Control - RBAC). Sơ
đồ lớp mô hình hóa mối quan hệ giữa Nhân viên, Phòng ban, Tài khoản, Vai trò, Quyền
hạn và Nhật ký kiểm toán an toàn.
b. Biểu đồ lớp

c. Giải thích các lớp & Quan hệ cốt lõi
▪ NhanVien 1 -- 0..1 TaiKhoan: Một nhân viên có tối đa một tài khoản đăng nhập (có
nhân sự chưa được cấp tài khoản).
▪ TaiKhoan * -- * VaiTro: Ánh xạ nhiều - nhiều (mô hình RBAC). Một tài khoản có thể
đảm nhận nhiều vai trò (ví dụ: vừa là Quản lý kho, vừa có vai trò Admin).
▪ VaiTro * -- * Quyen: Mỗi vai trò bao gồm tập hợp các quyền chức năng cụ thể
## (XEM_KHO, DUYET_CAP_PHAT, NHAP_KHO...).
▪ NhatKyKiemToan: Ghi vết mọi thao tác cấp/khóa tài khoản, đổi quyền để phục vụ hậu
kiểm bảo mật.
- Thành viên 2: Lý Công Hiếu
- Sơ đồ lớp lĩnh vực phụ trách chính (Owner): UC03: Lập & Theo dõi Yêu cầu Cấp phát Vật
tư
- Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
a. Giới thiệu phạm vi nghiệp vụ
Ca sử dụng UC03 mô hình hóa quy trình Đại diện phòng ban tạo lập phiếu đề nghị cấp
phát vật tư/thiết bị theo nhu cầu công tác, đối chiếu định mức sử dụng kỳ của phòng ban
và theo dõi tiến độ xử lý của phiếu.


b. Biểu đồ lớp

c. Giải thích các lớp & Quan hệ cốt lõi
▪ YeuCauCapPhat 1 *-- 1..* ChiTietYeuCau (Composition - Hợp thành mạnh): Phiếu yêu
cầu bắt buộc phải có ít nhất 1 dòng mặt hàng. Nếu phiếu yêu cầu bị xóa, các dòng chi
tiết sẽ bị xóa theo.
▪ PhongBan 1 -- 0..* YeuCauCapPhat: Phiếu yêu cầu luôn gắn liền với một phòng ban
để kiểm soát hạn mức chi tiêu/cấp phát trong kỳ.
▪ ChiTietYeuCau * -- 1 VatTu: Mỗi dòng chi tiết tham chiếu đến một loại vật tư lưu hành
trong danh mục.
- Thành viên 3: Phạm Duy Hiếu
- Sơ đồ lớp lĩnh vực phụ trách chính (Owner): UC04: Thẩm định & Phê duyệt Yêu cầu Cấp
phát
- Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
a. Giới thiệu phạm vi nghiệp vụ
Ca sử dụng UC04 mô hình hóa tiến trình Quản lý kho tiếp nhận hàng đợi phiếu chờ
duyệt, đối soát tồn kho khả dụng và hạn mức phòng ban, ra quyết định Duyệt toàn bộ,
Duyệt một phần hoặc Từ chối, lưu vết lịch sử duyệt và kích hoạt thông báo tự động.
b. Biểu đồ lớp



c. Giải thích các lớp & Quan hệ cốt lõi
▪ TonKho với phương thức layTonKhaDung(): Phản ánh nghiệp vụ cốt lõi của việc thẩm
định: Tồn khả dụng = Số lượng thực tế − Số lượng đã giữ chỗ.
▪ ChiTietYeuCau.soLuongDuyet: Cho phép Quản lý kho duyệt số lượng nhỏ hơn hoặc
bằng số lượng yêu cầu (soLuongDuyet <= soLuongYeuCau), phục vụ nghiệp vụ Duyệt
một phần.
▪ LichSuPheDuyet: Lưu vết vĩnh viễn ai là người duyệt, thời điểm nào, duyệt bao nhiêu
để làm căn cứ minh bạch trong kiểm toán tài sản.
- Thành viên 4: Nguyễn Trung Ngạn
- Sơ đồ lớp lĩnh vực phụ trách chính (Owner): UC02: Quản lý Danh mục & Hồ sơ Vật tư,
Thiết bị
- Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
a. Giới thiệu phạm vi nghiệp vụ
Ca sử dụng UC02 chịu trách nhiệm mô hình hóa cấu trúc phân loại hình cây của danh
mục vật tư, hồ sơ thông số kỹ thuật, quy cách đóng gói, đơn vị tính và định mức tồn an
toàn tối thiểu/tối đa tại từng kho.
b. Biểu đồ lớp

c. Giải thích các lớp & Quan hệ cốt lõi
▪ DanhMuc 0..1 -- 0..* DanhMuc (Reflexive Association - Tự quy chiếu): Thể hiện cây
danh mục nhiều cấp (ví dụ: Vật tư văn phòng → Giấy in → Giấy A4).
▪ DinhMucTonKho (lớp liên kết giữa VatTu và Kho): Mỗi vật tư tại mỗi kho khác nhau có
thể có ngưỡng an toàn khác nhau (ví dụ: kho trung tâm cần dự trữ tối thiểu 50 ram
giấy, nhưng kho chi nhánh chỉ cần 5 ram).
▪ Kho 1 *-- 1..* ViTriKho: Quản lý kho chi tiết đến từng Dãy - Kệ - Tầng - Ô để phục vụ
công tác định vị khi nhập và lấy hàng.


- Thành viên 5: Hoàng Trọng Đức Anh
- Sơ đồ lớp lĩnh vực phụ trách chính (Owner): UC05: Quản lý Nhập kho & Điều chuyển Vật
tư
- Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
a. Giới thiệu phạm vi nghiệp vụ
Ca sử dụng UC05 mô hình hóa nghiệp vụ tiếp nhận nguồn vật tư phân bổ từ cấp trên,
thu hồi hoàn nhập từ phòng ban và điều chuyển giữa các kho nội bộ; thực hiện kiểm đếm
thực nhận, tăng tồn kho nguyên tử và ghi nhận lịch sử Thẻ kho (Stock Card).
b. Biểu đồ lớp

c. Giải thích các lớp & Quan hệ cốt lõi
▪ PhieuNhapKho 1 *-- 1..* MucNhapKho: Quan hệ hợp thành, ghi nhận từng dòng thực
nhận kèm vị trí kệ cất hàng và tình trạng vật tư.
▪ Kho (Kho nhận) & Kho (Kho nguồn): Khi là nhập điều chuyển kho, phiếu nhập liên kết
cả 2 kho để đối soát khớp số lượng xuất đi và nhập đến.
▪ TheKho (Stock Card): Thực thể kế toán ghi nhận sự kiện tăng tồn kho nguyên tử
(soLuongPhatSinh = +soLuongThucNhan), đảm bảo tính toàn vẹn số liệu và khả năng
truy vết lịch sử giao dịch.
- Thành viên 6: Đỗ Duy Đức
- Sơ đồ lớp lĩnh vực phụ trách chính (Owner): UC06: Quản lý Xuất kho & Bàn giao Cấp phát
- Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
a. Giới thiệu phạm vi nghiệp vụ
Ca sử dụng UC06 mô hình hóa quy trình Thủ kho lập phiếu xuất căn cứ theo phiếu yêu
cầu đã duyệt, kiểm tra chống xuất âm và khóa kiểm kê, in phiếu xuất, bàn giao hiện vật
cho cán bộ phòng ban, ký nhận biên bản, trừ tồn kho và kích hoạt cảnh báo tồn an toàn.
b. Biểu đồ lớp


c. Giải thích các lớp & Quan hệ cốt lõi
▪ YeuCauCapPhat 1 -- 0..1 PhieuXuatKho: Ràng buộc nghiệp vụ bắt buộc: một phiếu
xuất cấp phát chỉ được tạo khi có phiếu yêu cầu đã duyệt (DA_DUYET).
▪ TonKho.dangKhoaKiemKe: Thuộc tính bảo vệ ngăn chặn xuất kho nếu mặt hàng đang
nằm trong đợt kiểm kê chưa chốt sổ.
▪ BienBanBanGiao: Minh chứng pháp lý giao nhận giữa Thủ kho và Đại diện phòng ban.
▪ CanhBaoTonKho: Tự động sinh ra khi việc trừ tồn kho khiến TonKho.soLuong <=
VatTu.nguongTonKho.
- Thành viên 7: Hồ Hà An Nam
- Sơ đồ lớp lĩnh vực phụ trách chính (Owner): UC07: Kiểm kê Kho hàng & Báo cáo Thống
kê
- Hạng mục phụ trách trọn gói & Nhiệm vụ chi tiết:
a. Giới thiệu phạm vi nghiệp vụ
Ca sử dụng UC07 mô hình hóa quy trình tổ chức phiên kiểm kê hiện vật định kỳ/đột xuất,
chốt số dư sổ sách tại thời điểm kiểm kê (Stock Snapshot), ghi nhận số kiểm đếm thực
tế, tính toán chênh lệch thừa/thiếu, tự sinh phiếu cân bằng kho và kết xuất báo cáo thống
kê Xuất - Nhập - Tồn (XNT).
b. Biểu đồ lớp



c. Giải thích các lớp & Quan hệ cốt lõi
▪ PhienKiemKe 1 *-- 1..* MucKiemKe: Lưu lại ảnh chụp chốt tồn sổ sách
(soLuongSoSach) và đối chiếu với số thực tế nhân viên kiểm đếm tại kệ
(soLuongThucTe).
▪ MucKiemKe.chenhLech = soLuongThucTe − soLuongSoSach. Tự động phân loại:
## KHOP, THUA, THIEU.
▪ PhieuCanBangKho: Khi kiểm kê được duyệt, lớp này phát sinh giao dịch nhập cân đối
(nếu thừa) hoặc xuất cân đối (nếu thiếu) để đưa TonKho.soLuong về đúng với thực tế.
▪ BaoCaoXNT: Thực thể tổng hợp báo cáo kỳ theo công thức cân đối kế toán: Tồn cuối
= Tồn đầu + Tổng nhập − Tổng xuất.


## TÍNH CẤP THIẾT CỦA HỆ THỐNG VÀ TIỀM NĂNG ỨNG
## DỤNG
Đề tài: Hệ thống Quản lý Vật tư và Kho hàng Nội bộ (G8 – Warehouse Management System)
Phạm vi: Quản lý trang thiết bị, vật tư và chuỗi vận hành kho nội bộ trong tổ chức.
## 1. TÍNH CẤP THIẾT CỦA HỆ THỐNG
Nhiều tổ chức vẫn quản lý vật tư bằng sổ sách hoặc các bảng tính Excel phân tán, dẫn đến sai
lệch số liệu giữa tồn kho thực tế và sổ sách, quy trình cấp phát chậm, khó kiểm soát định mức
sử dụng và mất nhiều thời gian tìm kiếm hàng hóa do thiếu thông tin vị trí lưu trữ. Bên cạnh đó,
việc thiếu cảnh báo tồn kho an toàn có thể gây thiếu hụt vật tư đột ngột, còn kiểm kê thủ công
thường tốn nhân lực và dễ phát sinh sai sót.
Vì vậy, hệ thống WMS được xây dựng nhằm số hóa toàn bộ quy trình từ đề xuất, thẩm định và
phê duyệt đến nhập kho, điều chuyển, xuất cấp phát, kiểm kê và báo cáo. Hệ thống hỗ trợ kiểm
soát hạn mức theo phòng ban, cảnh báo ngưỡng tồn tối thiểu/tối đa, đồng thời ghi nhận nguyên
tử mọi giao dịch và lưu nhật ký kiểm toán. Qua đó, dữ liệu được quản lý tập trung, minh bạch
và có khả năng truy vết.
## 2. GIÁ TRỊ MANG LẠI SO VỚI PHƯƠNG THỨC TRUYỀN THỐNG
So với cách quản lý bằng giấy tờ và Excel, WMS hướng tới rút ngắn thời gian phê duyệt cấp
phát từ vài ngày xuống còn vài chục phút; nâng độ chính xác tồn kho nhờ cập nhật giao dịch
tức thời; giảm thời gian tìm vị trí vật tư bằng định vị Dãy – Kệ – Tầng – Ô; tự động phát hiện
nguy cơ vượt định mức và rút ngắn thời gian kiểm kê nhờ đối soát dữ liệu. Các con số hiệu quả
cụ thể cần được kiểm chứng trong quá trình thử nghiệm hoặc triển khai thực tế.
## 3. TIỀM NĂNG ỨNG DỤNG VÀ KHẢ NĂNG MỞ RỘNG
Hệ thống có thể áp dụng tại doanh nghiệp sản xuất, tập đoàn thương mại, trường đại học, bệnh
viện và cơ quan hành chính để quản lý vật tư tiêu hao, trang thiết bị, công cụ dụng cụ và tài sản
nội bộ. Kiến trúc phân lớp tạo điều kiện mở rộng theo nhu cầu:
·  Tích hợp Barcode/QR, RFID và IoT: Hỗ trợ nhận diện hàng hóa nhanh chóng, đồng thời
theo dõi nhiệt độ và độ ẩm tại các kho có yêu cầu bảo quản đặc biệt.


·  Kết nối API và ERP: Cho phép tích hợp với hệ thống kế toán hoặc nền tảng quản trị
doanh nghiệp khi cần.
·  AI và phân tích dữ liệu: Phân tích lịch sử tiêu thụ để dự báo nhu cầu, đề xuất ngưỡng tồn
an toàn và tối ưu vị trí sắp xếp vật tư.
·  Ứng dụng di động: Hỗ trợ thủ kho quét mã, kiểm kê và cập nhật thông tin trực tiếp tại vị
trí lưu trữ.
## 4. KẾT LUẬN
Hệ thống Quản lý Vật tư và Kho hàng Nội bộ G8 là giải pháp số hóa quy trình quản trị kho, góp
phần giảm sai sót, hạn chế thất thoát, nâng cao hiệu quả sử dụng nguồn lực và tăng tính minh
bạch trong vận hành. Với phạm vi ứng dụng đa dạng và khả năng tích hợp, mở rộng trong
tương lai, đề tài có tiềm năng triển khai thực tiễn và phát triển thành nền tảng quản lý kho linh
hoạt cho nhiều loại hình tổ chức.





## KỊCH BẢN THỰC HIỆN NGHIỆP VỤ & SƠ ĐỒ ĐỐI
## TƯỢNG THEO CA SỬ DỤNG (7 THÀNH VIÊN)
Đề tài: Hệ thống Quản lý Kho hàng và Vật tư Nội bộ Tổ chức (G8 – Warehouse Management
## System)
- Thành viên 1: Vũ Hòa Bình (UC01: Quản trị Người dùng & Phân
quyền RBAC)
a. Mô tả kịch bản thực hiện nghiệp vụ
- Tên kịch bản: Cấp tài khoản hệ thống và gán vai trò "Thủ kho vận hành" cho nhân sự
mới của Phòng Kho vận.
- Thời điểm ghi nhận trạng thái (Snapshot): 08:30:00 ngày 18/10/2026.
- Bối cảnh: Phòng Kho vận (maPhongBan = "PB_KHOVAN") tiếp nhận nhân sự mới là anh
Hoàng Trọng Đức Anh (maNV = "NV005", chức vụ "Thủ kho chính"). Quản trị viên đăng
nhập từ IP 192.168.1.10 để cấp tài khoản và phân quyền RBAC.
- Trình tự thực hiện:
- Tra cứu hồ sơ nhân viên nvDucAnh thuộc pbKhoVan.
- Khởi tạo đối tượng tài khoản tkDucAnh (tenDangNhap = "ducanh.kho"), băm mật
khẩu (matKhauHash) và kích hoạt trạng thái HOAT_DONG.
- Gán vai trò vtThuKho (ROLE_THU_KHO) cho tkDucAnh; tài khoản tự động kế thừa 2
quyền chức năng thuộc phân hệ KHO_VAN là qNhapKho (PERM_NHAP_KHO) và qXuatKho
## (PERM_XUAT_KHO).
- Hệ thống tự động ghi vết đối tượng logCapQuyen01 : NhatKyKiemToan (hanhDong =
## "GAN_VAI_TRO").
b. Sơ đồ đối tượng (Object Diagram)



c. Giải thích các đối tượng & Liên kết
- pbKhoVan : PhongBan — nvDucAnh : NhanVien : Liên kết thuộc về xác định nhân sự thuộc
Phòng Kho vận.
- nvDucAnh : NhanVien — tkDucAnh : TaiKhoan : Liên kết sở hữu ánh xạ 1-1 giữa nhân
viên và tài khoản đang hoạt động.
- tkDucAnh : TaiKhoan — vtThuKho : VaiTro — qNhapKho, qXuatKho : Quyen : Thể hiện
cơ chế phân quyền RBAC.
- logCapQuyen01 : NhatKyKiemToan : Ghi vết thao tác phân quyền lúc 2026-10-18 08:30:00.
- Thành viên 2: Lý Công Hiếu (UC03: Lập & Theo dõi Yêu cầu Cấp
phát Vật tư)
a. Mô tả kịch bản thực hiện nghiệp vụ
- Tên kịch bản: Đại diện Phòng Kỹ thuật - CNTT lập phiếu yêu cầu cấp phát giấy in và mực
in phục vụ công tác Quý 4.
- Thời điểm ghi nhận trạng thái (Snapshot): 09:15:00 ngày 18/10/2026 (ngay sau khi gửi
yêu cầu thẩm định).
- Bối cảnh: Phòng Kỹ thuật - CNTT (PB_KT) có định mức kỳ 25,000,000 VNĐ, đã dùng
8,500,000 VNĐ. Chuyên viên Lý Công Hiếu (NV012) tạo phiếu đề nghị cấp vật tư in hồ sơ
kỹ thuật Quý 4.
- Trình tự thực hiện:
- Nhân viên khởi tạo phiếu yc2026_015 (maYeuCau = "YC_202610_015"), ngày mong
muốn nhận "2026-10-19".
- Thêm 2 dòng chi tiết: ct01 yêu cầu 10 Ram Giấy Double A A4 (vtGiayA4) và ct02
yêu cầu 3 Hộp mực in HP 85A (vtMucInHP).
- Hệ thống kiểm tra kiemTraHopLe() và kiemTraHanMuc() đạt yêu cầu; nhân viên gửi
phiếu, trạng thái chuyển sang CHO_DUYET.


b. Sơ đồ đối tượng (Object Diagram)

c. Giải thích các đối tượng & Liên kết
- pbKyThuat : PhongBan & nvCongHieu : NhanVien — yc2026_015 : YeuCauCapPhat : Xác
định phòng ban sử dụng hạn mức và cán bộ tạo phiếu.
- yc2026_015 : YeuCauCapPhat ♦— ct01, ct02 : ChiTietYeuCau : Quan hệ hợp thành
chứa 2 dòng chi tiết vật tư.
- ct01, ct02 : ChiTietYeuCau — vtGiayA4, vtMucInHP : VatTu : Tham chiếu đến các mặt
hàng đang lưu hành.
- Thành viên 3: Phạm Duy Hiếu (UC04: Thẩm định & Phê duyệt Yêu
cầu Cấp phát)
a. Mô tả kịch bản thực hiện nghiệp vụ
- Tên kịch bản: Quản lý kho thẩm định tồn kho khả dụng và phê duyệt một phần phiếu yêu
cầu YC_202610_015.
- Thời điểm ghi nhận trạng thái (Snapshot): 10:15:00 ngày 18/10/2026.
- Trình tự thực hiện:
- Quản lý kho Phạm Duy Hiếu (nvDuyHieu) đối soát tồn khả dụng (soLuongThucTe -
soLuongDaGiuCho): Giấy A4 còn khả dụng 65 - 15 = 50 Ram (đủ duyệt 10 Ram);
Mực in HP 85A còn khả dụng 4 - 1 = 3 Hộp (chỉ duyệt 2 Hộp để giữ 1 hộp dự
phòng).
- Cập nhật ct01.soLuongDuyet = 10 và ct02.soLuongDuyet = 2 kèm lý do điều chỉnh.
- Xác nhận quyết định DUYET_MOT_PHAN, chuyển trạng thái phiếu sang DA_DUYET và sinh
bản ghi lsDuyet015 : LichSuPheDuyet.


b. Sơ đồ đối tượng (Object Diagram)

c. Giải thích các đối tượng & Liên kết
- ct01, ct02 : ChiTietYeuCau : Thể hiện rõ kết quả thẩm định từng dòng (duyệt đủ dòng 1,
duyệt cắt giảm dòng 2).
- tkGiayA4, tkMucInHP : TonKho : Phản ánh số lượng thực tế và số lượng đã giữ chỗ tại
thời điểm duyệt.
- lsDuyet015 : LichSuPheDuyet : Lưu vết quyết định DUYET_MOT_PHAN của Quản lý kho
## NV003.
- Thành viên 4: Nguyễn Trung Ngạn (UC02: Quản lý Danh mục & Hồ
sơ Vật tư, Thiết bị)
a. Mô tả kịch bản thực hiện nghiệp vụ
- Tên kịch bản: Khởi tạo phân loại danh mục đa cấp, hồ sơ kỹ thuật, vị trí kệ mặc định và
định mức tồn kho an toàn cho mặt hàng "Giấy in Double A A4 70gsm".
- Trình tự thực hiện:
- Tạo danh mục cấp 2 dmGiayIn (DM_GIAY_IN) trực thuộc danh mục cấp 1 dmVanPhong
## (DM_VPP).
- Tạo hồ sơ vật tư vtGiayA4 (VT_VP_001) với quy cách kỹ thuật, xuất xứ và trạng thái
## DANG_SU_DUNG.
- Định vị ô kệ mặc định vtKeA01 (Dãy A - Kệ 01 - Tầng 2 - Ô số 03) thuộc
khoTrungTam.
- Thiết lập đối tượng dmTonGiayA4 : DinhMucTonKho với ngưỡng tối thiểu 50 Ram và
tối đa 500 Ram tại Kho Trung tâm.


b. Sơ đồ đối tượng (Object Diagram)

c. Giải thích các đối tượng & Liên kết
- dmVanPhong : DanhMuc — dmGiayIn : DanhMuc : Quan hệ tự quy chiếu danh mục cha -
con.
- khoTrungTam : Kho ♦— vtKeA01 : ViTriKho — vtGiayA4 : VatTu : Định vị chi tiết vị trí lưu
trữ mặc định.
- dmTonGiayA4 : DinhMucTonKho : Thiết lập ngưỡng an toàn Min/Max cho vật tư tại kho cụ
thể.
- Thành viên 5: Hoàng Trọng Đức Anh (UC05: Quản lý Nhập kho &
Điều chuyển Vật tư)
a. Mô tả kịch bản thực hiện nghiệp vụ
- Tên kịch bản: Thủ kho Chi nhánh Cầu Giấy tiếp nhận lô hàng điều chuyển nội bộ 30 Ram
giấy A4 từ Kho Trung tâm Hà Nội.
- Thời điểm ghi nhận trạng thái (Snapshot): 14:05:00 ngày 18/10/2026.
- Trình tự thực hiện:
- Thủ kho lập phiếu nhập pn2026_042 (lyDoNhap = CHUYEN_KHO_DEN) từ kho nguồn
khoTrungTam về kho tiếp nhận khoChiNhanh.
- Kiểm đếm thực tế mucNhap01: soLuongGiao = 30, soLuongThucNhan = 30, lưu tại "Kệ
## B02 - Tầng 1 - Ô 01".
- Xác nhận nhập: tồn kho tkChiNhanhA4 tăng nguyên tử từ 12 lên 42 Ram, đồng thời
sinh bản ghi Thẻ kho theKho108 (soLuongPhatSinh = +30, tonSauGiaoDich = 42).


b. Sơ đồ đối tượng (Object Diagram)

c. Giải thích các đối tượng & Liên kết
- khoChiNhanh : Kho & khoTrungTam : Kho — pn2026_042 : PhieuNhapKho : Liên kết đồng
thời kho nhận và kho nguồn khi điều chuyển.
- tkChiNhanhA4 : TonKho & theKho108 : TheKho : Ghi nhận biến động tăng tồn kho nguyên
tử và lưu vết lịch sử giao dịch.
- Thành viên 6: Đỗ Duy Đức (UC06: Quản lý Xuất kho & Bàn giao Cấp
phát)
a. Mô tả kịch bản thực hiện nghiệp vụ
- Tên kịch bản: Xuất kho bàn giao 2 hộp mực in HP 85A theo phiếu yêu cầu
YC_202610_015, ký biên bản bàn giao và kích hoạt cảnh báo tồn thấp.
- Thời điểm ghi nhận trạng thái (Snapshot): 15:40:00 ngày 18/10/2026.
- Trình tự thực hiện:
- Lập phiếu xuất px2026_028 căn cứ từ phiếu yêu cầu yc2026_015, kiểm tra chống xuất
âm và khóa kiểm kê (dangKhoaKiemKe = false).
- Lấy 2 hộp mực tại "Dãy C - Kệ 02 - Ô 01" (mx02 : MucXuatKho) và lập biên bản
bàn giao 2 bên bb2026_028.
- Trừ tồn kho tkMucInHP từ 4 xuống 2 hộp. Do soLuong (2) <= nguongTonKho (3), hệ
thống tự động sinh cảnh báo cbTon09 : CanhBaoTonKho và đóng phiếu yêu cầu
## (HOAN_THANH).


b. Sơ đồ đối tượng (Object Diagram)

c. Giải thích các đối tượng & Liên kết
- px2026_028 : PhieuXuatKho — bb2026_028 : BienBanBanGiao : Minh chứng pháp lý ký
nhận bàn giao giữa Thủ kho và Đại diện phòng ban.
- tkMucInHP : TonKho ..> cbTon09 : CanhBaoTonKho : Tự động kích hoạt cảnh báo khi tồn
kho sau xuất chạm ngưỡng tối thiểu.
- Thành viên 7: Hồ Hà An Nam (UC07: Kiểm kê Kho hàng & Báo cáo
Thống kê)
a. Mô tả kịch bản thực hiện nghiệp vụ
- Tên kịch bản: Kiểm kê định kỳ cuối tháng 10/2026 tại Kho Trung tâm, xử lý chênh lệch
thiếu 2 Ram giấy A4 bằng phiếu cân bằng kho và kết xuất báo cáo Xuất - Nhập - Tồn.
- Thời điểm ghi nhận trạng thái (Snapshot): 17:00:00 ngày 30/10/2026.
- Trình tự thực hiện:
- Hội đồng kiểm kê banKK10 khởi tạo phiên pkkThang10 tại khoTrungTam, chốt số dư sổ
sách mặt hàng Giấy A4 là 55 Ram.
- Kiểm đếm thực tế tại mkkGiayA4 đạt 53 Ram (2 Ram bị ẩm mốc), hệ thống tính
chenhLech = -2 (loaiChenhLech = THIEU).
- Khi phê duyệt phiên kiểm kê (DA_PHE_DUYET), hệ thống tự động sinh phiếu cân bằng
pcbThang10 : PhieuCanBangKho điều chỉnh tkGiayA4.soLuong về 53, đồng thời lập
báo cáo bcThang10 : BaoCaoXNT.


b. Sơ đồ đối tượng (Object Diagram)

c. Giải thích các đối tượng & Liên kết
- pkkThang10 : PhienKiemKe ♦— mkkGiayA4 : MucKiemKe : Đối chiếu số dư sổ sách (55) và
thực tế (53) để xác định độ lệch (-2).
- pcbThang10 : PhieuCanBangKho ..> tkGiayA4 : TonKho : Tự động cân bằng số lượng tồn
kho thực tế theo kết quả kiểm kê đã duyệt.
- bcThang10 : BaoCaoXNT : Thực thể tổng hợp báo cáo Xuất - Nhập - Tồn định kỳ tháng
10/2026 của kho.




- Thành viên 1: Vũ Hòa Bình (UC01: Quản
trị Người dùng & Phân quyền RBAC)


a. Kịch bản chính của ca sử dụng
- Kịch bản: Cấp tài khoản hệ thống và gán vai trò "Thủ kho vận hành" cho nhân sự mới của
Phòng Kho vận (Hoàng Trọng Đức Anh - NV005).
- Tác nhân: Quản trị viên (Admin).
- Quản trị viên tra cứu hồ sơ nhân viên NV005 thuộc Phòng Kho vận.
- Quản trị viên cấp mới tài khoản "ducanh.kho" cho nhân viên; hệ thống băm mật khẩu và kích
hoạt trạng thái HOAT_DONG.
- Quản trị viên gán vai trò ROLE_THU_KHO; tài khoản kế thừa các quyền
## PERM_NHAP_KHO, PERM_XUAT_KHO.
- Hệ thống ghi vết thao tác gán vai trò vào nhật ký kiểm toán.


b. Sơ đồ tuần tự mức hệ thống (SSD)

Hình 1.1. SSD - UC01
STT Thông điệp Tham số vào Thông điệp trả về
1 Tra cứu nhân viên mã NV 2: Hồ sơ nhân viên
3 Cấp mới tài khoản mã NV, tên đăng nhập, mật
khẩu
4: Tài khoản [HOAT_DONG]
5 Gán vai trò tên đăng nhập, mã vai trò 6: Đã gán vai trò & quyền





c. Sơ đồ tuần tự mức nghiệp vụ

Hình 1.2. Sơ đồ tuần tự mức nghiệp vụ - UC01


d. Sơ đồ giao tiếp mức nghiệp vụ



Hình 1.3. Sơ đồ giao tiếp mức nghiệp vụ - UC01


- Thành viên 2: Lý Công Hiếu (UC03: Lập
& Theo dõi Yêu cầu Cấp phát Vật tư)
a. Kịch bản chính của ca sử dụng
- Kịch bản: Đại diện Phòng Kỹ thuật - CNTT lập phiếu yêu cầu cấp phát giấy in và mực in phục
vụ công tác Quý 4.
- Tác nhân: Đại diện phòng ban (Lý Công Hiếu - NV012).
- Đại diện phòng ban khởi tạo phiếu yêu cầu YC_202610_015 với ngày mong muốn nhận
## 19/10/2026.
- Lặp cho từng mặt hàng: chọn vật tư từ danh mục khả dụng và thêm dòng chi tiết (10 Ram
giấy A4, 3 hộp mực in HP 85A).
- Hệ thống kiểm tra hạn mức kỳ của phòng ban (đã dùng 8,5 / 25 triệu VNĐ) - đạt yêu cầu.
- Đại diện phòng ban gửi yêu cầu; phiếu chuyển sang trạng thái CHO_DUYET.


b. Sơ đồ tuần tự mức hệ thống (SSD)



Hình 2.1. SSD - UC03
STT Thông điệp Tham số vào Thông điệp trả về
1 Khởi tạo phiếu ngày mong muốn nhận 2: Phiếu mới
## [YC-YYYYMMDD-XXX]
3 Thêm vật tư mã VT, số lượng, mục đích 4: Dòng chi tiết đã thêm
5 Gửi yêu cầu

6: Phiếu CHO_DUYET



c. Sơ đồ tuần tự mức nghiệp vụ



Hình 2.2. Sơ đồ tuần tự mức nghiệp vụ - UC03


d. Sơ đồ giao tiếp mức nghiệp vụ



Hình 2.3. Sơ đồ giao tiếp mức nghiệp vụ - UC03


- Thành viên 3: Phạm Duy Hiếu (UC04:
Thẩm định & Phê duyệt Yêu cầu Cấp phát)
a. Kịch bản chính của ca sử dụng
- Kịch bản: Quản lý kho thẩm định tồn kho khả dụng và phê duyệt một phần phiếu yêu cầu
## YC_202610_015.
- Tác nhân: Quản lý kho (Phạm Duy Hiếu).
- Quản lý kho xem hàng đợi và chọn phiếu CHO_DUYET YC_202610_015.
- Lặp cho từng dòng chi tiết: đối soát tồn khả dụng (thực tế - giữ chỗ) rồi cập nhật số lượng
duyệt (giấy A4 duyệt 10 Ram; mực in HP 85A duyệt 2 hộp kèm lý do).
- Quản lý kho xác nhận quyết định DUYET_MOT_PHAN; phiếu chuyển sang DA_DUYET.
- Hệ thống ghi lịch sử phê duyệt và gửi email kết quả cho phòng ban.


b. Sơ đồ tuần tự mức hệ thống (SSD)



Hình 3.1. SSD - UC04
STT Thông điệp Tham số vào Thông điệp trả về
1 Xem hàng đợi phiếu
chờ duyệt

2: Danh sách phiếu
## CHO_DUYET
3 Chọn phiếu mã YC 4: Chi tiết phiếu & tồn khả
dụng
5 Duyệt một phần mã YC, số lượng duyệt, lý do 6: Phiếu DA_DUYET, đã gửi
email



c. Sơ đồ tuần tự mức nghiệp vụ



Hình 3.2. Sơ đồ tuần tự mức nghiệp vụ - UC04


d. Sơ đồ giao tiếp mức nghiệp vụ



Hình 3.3. Sơ đồ giao tiếp mức nghiệp vụ - UC04


- Thành viên 4: Nguyễn Trung Ngạn
(UC02: Quản lý Danh mục & Hồ sơ Vật tư,
Thiết bị)
a. Kịch bản chính của ca sử dụng
- Kịch bản: Khởi tạo phân loại danh mục đa cấp, hồ sơ kỹ thuật, vị trí kệ mặc định và định mức
tồn kho an toàn cho mặt hàng "Giấy in Double A A4 70gsm".
- Tác nhân: Quản lý kho (Warehouse Manager).
- Quản lý kho tạo danh mục cấp 2 "Giấy in văn phòng" (DM_GIAY_IN) trực thuộc danh mục
cấp 1 "Vật tư văn phòng" (DM_VPP); hệ thống kiểm tra không có vòng lặp.
- Quản lý kho khai báo hồ sơ vật tư VT_VP_001 (đơn vị Ram, quy cách 210x297mm, xuất xứ
Thái Lan); trạng thái DANG_SU_DUNG.
- Quản lý kho định vị ô kệ mặc định Dãy A - Kệ 01 - Tầng 2 - Ô 03 của Kho Trung tâm và gán
cho vật tư.
- Quản lý kho thiết lập định mức tồn kho an toàn tại Kho Trung tâm: Min 50 Ram, Max 500
## Ram.




b. Sơ đồ tuần tự mức hệ thống (SSD)

Hình 4.1. SSD - UC02
STT Thông điệp Tham số vào Thông điệp trả về
1 Tạo danh mục con mã, tên, mô tả, danh mục cha 2: Danh mục mới
3 Khai báo vật tư mã, tên, đơn vị, quy cách,
xuất xứ, danh mục
4: Hồ sơ vật tư
## [DANG_SU_DUNG]
5 Gán vị trí mặc định vật tư, kho, dãy, kệ, tầng, ô 6: Đã gán vị trí
7 Thiết lập định mức vật tư, kho, Min, Max 8: Định mức đã thiết lập



c. Sơ đồ tuần tự mức nghiệp vụ



Hình 4.2. Sơ đồ tuần tự mức nghiệp vụ - UC02


d. Sơ đồ giao tiếp mức nghiệp vụ



Hình 4.3. Sơ đồ giao tiếp mức nghiệp vụ - UC02


- Thành viên 5: Hoàng Trọng Đức Anh
(UC05: Quản lý Nhập kho & Điều chuyển
Vật tư)
a. Kịch bản chính của ca sử dụng
- Kịch bản: Thủ kho Chi nhánh Cầu Giấy tiếp nhận lô hàng điều chuyển nội bộ 30 Ram giấy A4
từ Kho Trung tâm Hà Nội.
- Tác nhân: Thủ kho Chi nhánh Cầu Giấy.
- Thủ kho lập phiếu nhập pn2026_042 (lý do CHUYEN_KHO_DEN) từ Kho Trung tâm về Kho
Chi nhánh.
- Thủ kho kiểm đếm thực tế: số lượng giao 30, thực nhận 30, lưu tại Kệ B02 - Tầng 1 - Ô 01.
- Thủ kho xác nhận nhập; hệ thống tăng tồn kho nguyên tử từ 12 lên 42 Ram.
- Hệ thống ghi thẻ kho (+30, tồn sau giao dịch = 42).


b. Sơ đồ tuần tự mức hệ thống (SSD)



Hình 5.1. SSD - UC05
STT Thông điệp Tham số vào Thông điệp trả về
1 Lập phiếu nhập điều
chuyển
kho nguồn, kho nhận 2: Phiếu nhập mới
3 Kiểm đếm vật tư, SL giao, SL thực nhận, vị
trí kệ
4: Đã ghi nhận mục nhập
5 Xác nhận nhập kho

6: Tồn kho đã tăng, đã ghi
thẻ kho



c. Sơ đồ tuần tự mức nghiệp vụ



Hình 5.2. Sơ đồ tuần tự mức nghiệp vụ - UC05


d. Sơ đồ giao tiếp mức nghiệp vụ

Hình 5.3. Sơ đồ giao tiếp mức nghiệp vụ - UC05




- Thành viên 6: Đỗ Duy Đức (UC06: Quản
lý Xuất kho & Bàn giao Cấp phát)
a. Kịch bản chính của ca sử dụng
- Kịch bản: Xuất kho bàn giao 2 hộp mực in HP 85A theo phiếu yêu cầu YC_202610_015, ký
biên bản bàn giao và kích hoạt cảnh báo tồn thấp.
- Tác nhân: Thủ kho.
- Thủ kho lập phiếu xuất px2026_028 căn cứ phiếu yêu cầu đã duyệt YC_202610_015.
- Hệ thống kiểm tra chống xuất âm và khóa kiểm kê (đủ tồn, không bị khóa).
- Thủ kho lấy 2 hộp mực tại Dãy C - Kệ 02 - Ô 01, lập biên bản bàn giao và hai bên ký nhận.
- Hệ thống trừ tồn từ 4 xuống 2 hộp; do tồn <= ngưỡng (3) nên sinh cảnh báo tồn thấp và đóng
phiếu (HOAN_THANH).


b. Sơ đồ tuần tự mức hệ thống (SSD)

Hình 6.1. SSD - UC06
STT Thông điệp Tham số vào Thông điệp trả về
1 Lập phiếu xuất mã phiếu yêu cầu 2: Phiếu xuất (đã kiểm tra tồn
& khóa kiểm kê)
3 Lập biên bản bàn giao người nhận 4: Biên bản bàn giao


5 Xác nhận xuất kho chữ ký hai bên 6: Đã xuất kho, phiếu
HOAN_THANH, cảnh báo tồn
thấp



c. Sơ đồ tuần tự mức nghiệp vụ

Hình 6.2. Sơ đồ tuần tự mức nghiệp vụ - UC06


d. Sơ đồ giao tiếp mức nghiệp vụ



Hình 6.3. Sơ đồ giao tiếp mức nghiệp vụ - UC06



- Mục 1: Giới thiệu về lĩnh vực ứng dụng
- Bối cảnh thực tế quản lý vật tư & kho hàng nội bộ tổ chức (cơ quan, trường đại học, bệnh
viện, tập đoàn)i.
- Các điểm nghẽn truyền thống (Excel/sổ sách phân tán: sai lệch tồn kho 12-20%, duyệt cấp
phát 3-5 ngày, không có định vị Dãy-Kệ-Tầng-Ô, thiếu
cảnh báo ngưỡng Min/Max).
- Mục tiêu hệ thống G8 Internal WMS & Hiệu quả định lượng (rút ngắn 85% thời gian duyệt,
độ chính xác tồn kho 99.5%, tìm kiếm <10s, ngăn ngừa
100% vượt hạn mức).
- Mục 2: Trình bày ca sử dụng tổng quan
- Quy chuẩn đề tài: Không tính Đăng nhập/Đăng xuất, gồm 07 Ca sử dụng nghiệp vụ cốt lõi,
phân công cân bằng 1-1 cho 07 thành viên (UAW=13,
## UUCW=95, 82.76 UCP).
- 05 Tác nhân (Admin, Quản lý kho, Đại diện Phòng ban, Thủ kho/NV Kho, SMTP
## Gateway).
- Biểu đồ Ca sử dụng tổng quan (use-case-diagram.png) & Mối quan hệ <<include>> (UC06
include UC04), <<extend>> (UC04 extend UC03), và chu
trình tương tác khép kín 4 giai đoạn giữa 7 UC.
- Mục 3: Một luồng hoạt động xử lí một công việc cụ thể
- Lựa chọn công việc xương sống, tiêu biểu và giàu tính nghiệp vụ nhất của hệ thống kho
nội bộ: Quy trình Yêu cầu, Thẩm định & Xuất kho Cấp
phát Vật tư cho Phòng ban (UC03 → UC04 → UC06).
- Trình bày cả 2 góc nhìn trực quan:
- Slide 3A: Luồng hoạt động Lập & Thẩm định Phê duyệt Yêu cầu Cấp phát (UC03 +
UC04) có 4 làn bơi (Swimlanes: Đại diện Phòng ban, Hệ thống,
Quản lý kho, Nhân viên kho) kèm ảnh activity-yeu-cau-cap-phat.png.
- Slide 3B: Luồng hoạt động Xuất kho & Bàn giao Cấp phát (UC06) với kiểm soát chống
xuất âm, khóa kiểm kê, phân luồng song song
(Fork/Join: trừ tồn kho nguyên tử + cập nhật trạng thái HOAN_THANH + ghi Thẻ kho +
phát cảnh báo đỏ khi TonKho <= NguongMin) kèm ảnh
activity-xuat-kho.png.
- Mục 4: Mô hình lĩnh vực cho công việc ở mục 3
- Phương pháp trích xuất danh từ (Textual Analysis) và áp dụng các Analysis Patterns:
Party - Place - Transaction, Order Pattern (Header -
Line Item Composition 1 *-- 1..*), Association Class (TonKho).
- Tạo mới 1 sơ đồ PlantUML & Render ảnh PNG sắc nét (domain-cap-phat-xuat-kho.png)
chuyên biệt cho công việc ở Mục 3 (gồm các lớp: PhongBan,
NhanVien, YeuCauCapPhat, ChiTietYeuCau, VatTu, Kho, TonKho, PhieuXuatKho,
MucXuatKho, BienBanBanGiao, TheKho, CanhBaoTonKho) VÀ trình bày đối
chiếu với Mô hình Lĩnh vực Toàn cục (domain-class-diagram.png) cùng 6 quy tắc nghiệp vụ
bất biến (Domain Invariants BR-01 .. BR-06).
- Mục 5: 1 Máy trạng thái (State Machine Diagram)
- Chọn đối tượng hạt nhân xuyên suốt công việc ở Mục 3: Phiếu Yêu cầu Cấp phát Vật tư
(YeuCauCapPhat) (kèm liên hệ với Máy trạng thái


PhieuXuatKho).
- Trình bày quy trình 7 bước xây dựng máy trạng thái chuẩn IT3120, cấu trúc 7 trạng thái
(MOI_TAO, trạng thái tổng hợp TIEN_TRINH_XU_LY gồm
CHO_DUYET, DA_DUYET, TU_CHOI, DANG_CAP_PHAT, và 2 trạng thái kết thúc
HOAN_THANH, DA_HUY), cú pháp chuẩn Trigger [Guard] / Action kèm ảnh sơ
đồ state-yeu-cau-cap-phat.png.
- Mục 6: Các sơ đồ tương tác cho công việc ở mục 3
- Theo đúng chuẩn giáo trình IT3120 (Ch05 - Mô hình hóa Hành vi), bộ sơ đồ tương tác cho
công việc ở mục 3 gồm đầy đủ 3 cấp độ ánh xạ 1-1:
- 6.1. Sơ đồ Tuần tự Mức Hệ thống (System Sequence Diagram - SSD): Nhìn hệ thống
như hộp đen (:Hệ thống), xác định các System Events (ssd-
yeu-cau-cap-phat.png, ssd-tham-dinh-duyet.png, ssd-xuat-kho.png).
- 6.2. Sơ đồ Tuần tự Mức Nghiệp vụ & Thiết kế (Business & Design Sequence
Diagrams): Mở hộp đen hệ thống thành sự cộng tác giữa các đối
tượng lĩnh vực (business-seq-uc03-hieulc.png, business-seq-uc04-hieupd.png,
business-seq-uc06-ducdd.png) và tiến hóa sang kiến trúc 4 tầng
áp dụng GRASP (sequence-xuat-kho.png).
- 6.3. Sơ đồ Giao tiếp Mức Nghiệp vụ (Business Communication Diagrams): Kiến trúc liên
kết không gian và biểu thức thứ tự chuẩn UML (1, 2,
2.1, *[loop], [guard]) (comm-uc03-hieulc.png, comm-uc04-hieupd.png,
comm-uc06-ducdd.png) + Kiểm chứng Cân bằng Mô hình (Model Balancing
## Checklist).



## SƠ ĐỒ TRIỂN KHAI HỆ THỐNG (DEPLOYMENT DIAGRAM)

### a. Sơ đồ triển khai hệ thống

![Hình 1. Sơ đồ triển khai hệ thống Quản lý vật tư và kho hàng nội bộ](./so-do-trien-khai.drawio.svg)

*Hình 1. Sơ đồ triển khai hệ thống Quản lý vật tư và kho hàng nội bộ*

### b. Giải thích các nút và kết nối trong sơ đồ

- **Máy trạm người dùng (PC / Laptop) (`«device»`)**: Chạy môi trường `Trình duyệt Web` thực thi chế tác `Giao diện Web (SPA)`, phục vụ Quản trị viên, Quản lý kho, Đại diện phòng ban và Thủ kho thao tác nghiệp vụ.
- **Thiết bị cầm tay (PDA Quét mã) (`«device»`)**: Chạy môi trường `Trình duyệt di động` thực thi chế tác `Giao diện quét mã vạch`, phục vụ Thủ kho và Nhân viên kiểm kê quét mã Barcode/QR trực tiếp tại các vị trí kệ kho.
- **Máy chủ ứng dụng (Application Server) (`«device»`)**:
  - `Web Server (Nginx)` (`«execution environment»`): Tiếp nhận yêu cầu qua giao thức `HTTPS (Port 443)`, giải mã SSL và điều hướng lưu lượng nội bộ qua `HTTP (Port 8080)`.
  - `Application Container (JVM OpenJDK 17 / Spring Boot)` (`«execution environment»`): Thực thi chế tác `warehouse-app.jar` đóng gói 4 khối thành phần cốt lõi (REST Controllers, Business Services, Data Access DAM/DAO, Security & Mail).
- **Máy chủ cơ sở dữ liệu (DB Server) (`«device»`)**: Chạy `Hệ quản trị CSDL (PostgreSQL / MySQL)` lưu trữ cơ sở dữ liệu quan hệ `warehouse_db` (18 bảng), giao tiếp với Máy chủ ứng dụng qua giao thức `JDBC / TCP-IP (Port 5432)`.
- **Máy chủ thư điện tử (SMTP Server) (`«device»`)**: Cung cấp `Dịch vụ gửi Email thông báo` kết nối với Máy chủ ứng dụng qua giao thức `SMTP (Port 587)` để gửi thông báo kết quả duyệt cấp phát và cảnh báo tồn kho thấp.
