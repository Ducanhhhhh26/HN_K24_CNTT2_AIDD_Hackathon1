# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 05
- **Họ và tên:**
- **Lớp:**
- **Link repository GitHub:**
- **Hệ điều hành:** Linux (môi trường kiểm chứng tự động, cần xác nhận lại trên máy cá nhân)
- **Phiên bản Java, Node.js:** Corretto 17.0.21.1, Node.js 24.24.0

---

## 1. Tài liệu
- [Quy ước](AGENTS.md), [đặc tả](SPEC.md), [kế hoạch](PLAN.md). Quyết định tại SPEC.md mục 4.3 Chốt bếp.
- Hỗ trợ triển khai bằng Codex. Kiểm chứng tự động trên MySQL 8.0.46 qua TCP với database riêng nạp từ init.sql. Biên dịch Java bằng javac -parameters và chạy trực tiếp Spring Boot 3.3.5. Chưa xác minh Gradle Wrapper trên Windows.
- Chạy `node tests/check.mjs` từ gốc trước các thao tác khác. Dưới đây là 40 kết quả HTTP rút gọn, đường dẫn tương đối với /api/orders, gồm payload, mã HTTP và các trường đối chiếu. GET dùng "" để chỉ không có body.

## 2. Tạo, lọc và xác nhận

```text
POST / {"companyName":"Test","menuItemId":4,"deliveryDate":"2026-12-19","quantity":10} 409 "Chỉ còn 5 suất cho món này trong ngày giao"
POST / {"companyName":"Test","menuItemId":4,"deliveryDate":"2026-12-19","quantity":4} 400 "quantity must be a whole number >= 5"
POST / {"companyName":"Test","menuItemId":4,"deliveryDate":"2026-12-19","quantity":5} 201 {"quantity":5}
GET ?date=2026-12-18 "" 200 [5,6,7,8]
GET ?date=2026-12-18&status=PENDING "" 200 [5,7]
GET ?date=2026-13-01 "" 400 "date is not a valid calendar date"
POST /2/confirm {} 200 {"status":"CONFIRMED"}
POST /2/confirm {} 409 "Đơn không ở trạng thái chờ xác nhận"
POST /9999/confirm {} 404 "Không tìm thấy đơn"
```

## 3. Tăng suất và lịch sử

```text
POST /5/quantity {"newQuantity":46} 409 "Chỉ còn 5 suất cho món này trong ngày giao"
GET /5 "" 200 {"quantity":40,"modifyCount":0,"history":[]}
POST /5/quantity {"newQuantity":45} 200 {"quantity":45,"fee":225000,"history":[{"id":1,"orderId":5,"oldQuantity":40,"newQuantity":45,"addedQuantity":5,"fee":225000,"createdAt":"2026-12-16"}]}
POST /10/quantity {"newQuantity":31} 200 {"quantity":31,"fee":599500,"history":[{"id":2,"orderId":10,"oldQuantity":20,"newQuantity":31,"addedQuantity":11,"fee":599500,"createdAt":"2026-12-16"}]}
POST /10/quantity {"newQuantity":40} 200 {"quantity":40,"fee":495000,"history":[{"id":2,"orderId":10,"oldQuantity":20,"newQuantity":31,"addedQuantity":11,"fee":599500,"createdAt":"2026-12-16"},{"id":3,"orderId":10,"oldQuantity":31,"newQuantity":40,"addedQuantity":9,"fee":495000,"createdAt":"2026-12-16"}]}
POST /10/quantity {"newQuantity":41} 409 "Đã tăng đủ hai lần"
GET /10 "" 200 {"quantity":40,"modifyCount":2,"addedAmount":1094500,"history":[{"id":2,"orderId":10,"oldQuantity":20,"newQuantity":31,"addedQuantity":11,"fee":599500,"createdAt":"2026-12-16"},{"id":3,"orderId":10,"oldQuantity":31,"newQuantity":40,"addedQuantity":9,"fee":495000,"createdAt":"2026-12-16"}]}
POST /7/quantity {} 400 "newQuantity phải là số nguyên"
POST /7/quantity {"newQuantity":20} 400 "Mỗi lần chỉ thêm từ 1 đến 30 suất"
POST /7/quantity {"newQuantity":19} 400 "Mỗi lần chỉ thêm từ 1 đến 30 suất"
POST /7/quantity {"newQuantity":21.5} 400 "newQuantity phải là số nguyên"
POST /7/quantity {"newQuantity":51} 400 "Mỗi lần chỉ thêm từ 1 đến 30 suất"
POST /1/quantity {"newQuantity":31} 409 "Đã chốt bếp cho ngày giao này"
POST /8/quantity {"newQuantity":13} 409 "Không thể tăng đơn đã giao hoặc huỷ"
POST /11/quantity {"newQuantity":26} 409 "Không thể tăng đơn đã giao hoặc huỷ"
POST /9999/quantity {"newQuantity":20} 404 "Không tìm thấy đơn"
```

## 4. Giao đơn và báo cáo

```text
POST /3/quantity {"newQuantity":26} 409 "Đã chốt bếp cho ngày giao này"
GET /report?date=2026-12-15 "" 200 {"orderCount":4,"quantity":100,"capacity":250,"fillRate":40,"revenue":5338000}
GET /report "" 400 "date must be a valid YYYY-MM-DD date"
GET /report?date=2026-02-30 "" 400 "date is not a valid calendar date"
POST /1/deliver {"lateMinutes":-1} 400 "Số phút trễ không được âm"
POST /1/deliver {"lateMinutes":1.2} 400 "lateMinutes phải là số nguyên"
POST /1/deliver {"lateMinutes":"abc"} 400 "lateMinutes phải là số nguyên"
POST /4/deliver {"lateMinutes":0} 409 "Chỉ giao đơn đã xác nhận"
POST /6/deliver {"lateMinutes":0} 409 "Chỉ được giao đúng ngày"
POST /9999/deliver {"lateMinutes":0} 404 "Không tìm thấy đơn"
POST /1/deliver {} 200 {"lateMinutes":0,"serviceFee":68000,"vatAmount":113000,"totalAmount":1531000,"status":"DELIVERED"}
POST /2/deliver {"lateMinutes":29} 200 {"serviceFee":50000,"vatAmount":84000,"totalAmount":1134000}
POST /20/deliver {"lateMinutes":30} 200 {"serviceFee":0,"vatAmount":88000,"totalAmount":1188000}
POST /1/quantity {"newQuantity":31} 409 "Không thể tăng đơn đã giao hoặc huỷ"
POST /1/confirm {} 409 "Đơn không ở trạng thái chờ xác nhận"
```

### Kiểm tra bổ sung
Sau khi chạy tests/boundaries.sql trên cùng database kiểm thử, gọi giao đơn Cap Test và xác nhận Past Test.

```text
POST /api/orders/24/deliver {} 200 {"order":{"id":24,"menuItem":{"id":7,"name":"Boundary","unitPrice":40000,"dailyLimit":200},"companyName":"Cap Test","deliveryDate":"2026-12-16","quantity":80,"unitPrice":40000,"baseAmount":3200000,"status":"DELIVERED","modifyCount":0,"addedAmount":0,"lateMinutes":0,"serviceFee":150000,"vatAmount":268000,"totalAmount":3618000,"deliveredDate":"2026-12-16"}}
POST /api/orders/25/confirm {} 409 {"error":"Đã qua ngày giao"}
```

### Trình duyệt
Playwright chạy Chromium tại 127.0.0.1:5173. Giao UI Delivery, tạo Browser Test món 1 ngày 28/12/2026 với 10 suất, xác nhận, tăng lên 25 và tải lại xem lịch sử. Lọc 18/12 với PENDING, xem báo cáo 15/12. Không ghi nhận lỗi Console trong lần chạy lại sau khi sửa CORS. Món bổ sung tăng công suất từ 250 lên 450 nên 100 suất chiếm 22% thay vì 40%.

```text
orders 26
UI Delivery OK
Đóng
Đơn #27 · Browser Test

Com ga xoi mo · 25 suất · 2026-12-28

Tiền suất 450.000 VND · Tăng 1/2 lần (+652.500 VND)

Lịch sử tăng suất

2026-12-16 · 10 → 25 (+15) · 652.500 VND
filter ['5', '7']
Đơn đã giao
4
Suất đã giao
100 / 450
Lấp đầy
22%
Doanh thu
5.338.000 VND
```

## 5. Phản biện sample-agent.diff

| STT | Đoạn mã lỗi | Hậu quả dự kiến theo dữ liệu mẫu | Cách sửa |
|---|---|---|---|
| 1 | listOrders đặt `if (status != null)` trong nhánh else của `if (date != null)` | Lọc 18/12/2026 và PENDING trả cả #5, #6, #7, #8, đúng ra chỉ #5, #7. | Áp dụng hai điều kiện độc lập, lấy giao kết quả. |
| 2 | `menuItem.setDailyLimit(menuItem.getDailyLimit() - usedBoxes)` | Khi tăng #5 từ 40 lên 45, 55 suất đã giữ làm giá trị 60 bị gán thành 5. Hibernate có thể ghi xuống DB khi transaction kết thúc, làm sai công suất của mọi ngày. | Tính cục bộ `Math.max(0, menuItem.getDailyLimit() - usedBoxes)`, không gọi setter. |
| 3 | changeQuantity chỉ dùng `order.getDeliveryDate().isBefore(today)` | #1 giao 16/12 đúng hôm nay vẫn tăng từ 30 lên 31 được dù phải trả 409. | Chặn `!deliveryDate.isAfter(today)`, thêm chặn ngày mai theo SPEC.md. |

## 6. Git và build

Kết quả npm run build trong cateringbox-order/frontend

```text
> cateringbox-frontend@1.0.0 build
> vite build

vite v5.4.21 building for production...
transforming...
✓ 32 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.42 kB │ gzip:  0.29 kB
dist/assets/index-D8punh-Q.css    1.76 kB │ gzip:  0.80 kB
dist/assets/index-BAurj4cE.js   150.04 kB │ gzip: 48.57 kB
✓ built in 927ms
```

Ảnh chụp trạng thái trước commit đính kèm nhật ký Git. Thay đổi giới hạn trong tài liệu, kiểm thử và mã phục vụ các mục 4.1–4.3. Không thay đổi init.sql hoặc sample-agent.diff.

```text
$ git log --oneline
f63d25d docs: record MySQL, HTTP, browser and build evidence plus diff review
bd7af37 docs: explain Windows setup and reproducible verification
8484dc5 test: cover API boundaries and allow both local Vite origins
2ea270a feat: connect React filters, order actions, history and daily metrics
40d6748 feat: settle deliveries and aggregate daily revenue and utilization
65a7a71 feat: charge tiered increases and persist order history atomically
c7bce2a fix: serialize capacity checks, combine filters and confirm pending orders
7c294aa docs: specify kitchen cutoff, boundaries and verification plan
6ace434 chore: preserve original starter kit
$ git diff --stat 6ace434 HEAD
 AGENTS.md                                          |   6 +
 PLAN.md                                            |   6 +
 README.md                                          |  47 +++++++
 SPEC.md                                            |  11 ++
 .../java/com/cateringbox/config/CorsConfig.java    |   2 +-
 .../controller/MealOrderController.java            |  41 +++++-
 .../java/com/cateringbox/model/QuantityChange.java |  18 +++
 .../com/cateringbox/service/MealOrderService.java  | 114 ++++++++++++++++-
 cateringbox-order/frontend/src/App.jsx             | 102 +++++++++++++--
 cateringbox-order/frontend/src/api/ordersApi.js    |  12 +-
 cateringbox-order/frontend/src/styles.css          |  14 ++
 submission.md                                      | 142 ++++++++++++++-------
 tests/boundaries.sql                               |   8 ++
 tests/check.mjs                                    |  55 ++++++++
 14 files changed, 518 insertions(+), 60 deletions(-)
$ git status
On branch main
nothing to commit, working tree clean
```
