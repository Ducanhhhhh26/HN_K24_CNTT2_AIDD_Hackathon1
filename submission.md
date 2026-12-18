# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 05
- **Họ và tên:** Nguyễn Đức Anh
- **Lớp:** HN_K24_CNTT2
- **Link repository GitHub:** https://github.com/Ducanhhhhh26/HN_K24_CNTT2_AIDD_Hackathon1
- **Hệ điều hành:** Windows
- **Backend:** Microsoft OpenJDK 17.0.18, Spring Boot 3.3.5, MySQL 8.0.44
- **Frontend:** Node.js v24.24.0, npm 11.21.3

---

## 1. Tài liệu
- [Quy ước](AGENTS.md), [đặc tả](SPEC.md), [kế hoạch](PLAN.md). Quyết định tại SPEC.md mục 4.3 Chốt bếp.
- Windows ngày 18/12/2026. GET /api/health trên 8080 trả ok=true, today=2026-12-16. GET /api/orders và MySQL cùng có 23 đơn. Chỉ đọc trên hệ thống chính.
- Dùng hai database riêng cb_exam05_181226a (tái hiện lỗi) và cb_exam05_181226b (kiểm tra sau sửa), bỏ DROP DATABASE và đổi tên trong bản SQL nạp vào MySQL. Giữ nguyên tệp gốc. Gradle bootRun trên 18085, Vite preview trên 15175. Trước khi chạy có 22 đơn, 6 món. Đặt CATERINGBOX_TEST_PORT=18085 rồi chạy node tests/check.mjs theo README, 42 yêu cầu, exit code 0. Mục 2–4 tách kết quả Windows khỏi nhật ký cũ.
- **Lần trước trên Linux** dùng Corretto 17.0.21.1 và Node.js 24.24.0. Hỗ trợ triển khai bằng Codex. Kiểm chứng tự động trên MySQL 8.0.46 qua TCP với database riêng nạp từ init.sql. Biên dịch Java bằng javac -parameters và chạy trực tiếp Spring Boot 3.3.5. Lần đó chưa kiểm tra Gradle Wrapper trên Windows.
- Trên Linux đã chạy bản 40 ca của `node tests/check.mjs` từ gốc trước các thao tác khác. Dưới đây là 40 kết quả HTTP rút gọn, đường dẫn tương đối với /api/orders, gồm payload, mã HTTP và các trường đối chiếu. GET dùng "" để chỉ không có body.

## 2. Tạo, lọc và xác nhận

### Windows

Món 4, 2026-12-19, công ty Test. POST /api/orders với quantity 6 hoặc 10 → 409 còn 5 suất, 4 → 400, 5 → 201. Trước sửa, món 1 ngày 29/12, Decimal, 5.9 bị tạo thành 5 (201). Sau sửa cùng đầu vào → 400 Invalid JSON payload. Tên dài 101 ký tự → 400. GET ?date=2026-12-18 → [5,6,7,8], thêm PENDING → [5,7], tháng 13 → 400. POST /2/confirm → 200 rồi 409, /9999/confirm → 404. Sau khi thêm dữ liệu biên, /26/confirm (15/12) → 409.

### Linux · lần chạy trước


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

### Windows

POST /5/quantity với newQuantity 46 → 409, GET vẫn 40, tăng lên 45 → 200. #10 lên 31 rồi 40 được 200, lên 41 → 409. #7 thêm 31 → 400. Món 2 ngày 18/12 có #8 CANCELLED, tạo #24 công ty Cancel 20 suất rồi tăng lên 50 → 200. SELECT từ quantity_changes trả các dòng sau (trích cột, ngày 2026-12-16).

    order_id old_quantity new_quantity added_quantity fee
    5        40           45           5              225000
    10       20           31           11             599500
    10       31           40           9              495000
    24       20           50           30             1400000
    7        20           30           10             480000
    28       10           25           15             652500

Sáu món gốc vẫn có daily_limit lần lượt 60, 50, 40, 30, 40, 30. Chrome tải lại #28 vẫn hiển thị 10 → 25 (+15) · 652.500 VND.

### Linux · lần chạy trước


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

### Windows

POST /3/quantity với 26 → 409, GET vẫn 25. POST /1/deliver với -1 phút → 400, {} → 200 (phí 68000, VAT 113000, tổng 1531000). #2 trễ 29 → 50000, 84000, 1134000. #20 trễ 30 → 0, 88000, 1188000. Sau khi nạp biên, #25 tạm tính 3200000 → 150000, 268000, 3618000. Thêm #29 với baseAmount 400000 và addedAmount 206250, giao trễ 30 phút → 200, VAT 48500 làm tròn 49000, tổng 655250.

GET /api/orders/report?date=2026-12-15 và Chrome trước khi thêm món biên đều cho 4 đơn, 100/250, 40%, 5.338.000 VND. Thiếu ngày hoặc 2026-02-30 → 400. Hệ thống chính qua 5173 ngày 2026-12-16 cho 3 đơn, 70/250, 28%, 3.853.000 VND.

Chrome DevTools ban đầu thấy favicon 404 và POST 403 do proxy thử nghiệm đổi origin. Đã thêm icon nội tuyến, đặt tên trường nhập và giữ Host khi preview riêng. Lần cuối giao #30 → 200, tạo Final QA món 1 ngày 29/12 với 10 suất → 201, xác nhận #31 → 200, tăng lên 25 → 200. Tải lại xem lịch sử #31. Console không có thông báo. Lọc 18/12 và PENDING sau khi tạo #24 cho [5,7,24]. Món biên làm báo cáo 15/12 thành 100/450, 22%, doanh thu giữ nguyên.

### Linux · lần chạy trước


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

### Windows

- Backend chạy gradlew.bat build test → BUILD SUCCESSFUL in 6s, 5 actionable tasks: 5 up-to-date. Task :test NO-SOURCE, chưa có test Java. Kiểm thử nghiệp vụ dùng HTTP và MySQL.
- Frontend chạy npm.cmd run build → vite v5.4.21, 32 modules transformed, built in 316ms. index.html 0.46 kB, CSS 1.76 kB, JS 150.17 kB.
- Phạm vi từ commit đầu gồm tài liệu, quy tắc Git, mã 4.1–4.3, kiểm tra đầu vào, biểu mẫu và kiểm thử. init.sql và sample-agent.diff không đổi. Ảnh chụp trước commit phiếu nộp, chỉ còn submission.md đang sửa.

~~~text
$ git log --oneline
614774e fix: name React form controls and avoid missing favicon requests
8298dea fix: reject fractional quantities and isolate HTTP regression tests
92c666d chore: ignore IDE configuration files
1f30e89 docs: attach git scope and clean status snapshot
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
 .gitignore                                         |   8 +
 AGENTS.md                                          |   6 +
 PLAN.md                                            |   6 +
 README.md                                          |  45 ++++++
 SPEC.md                                            |  11 ++
 .../java/com/cateringbox/config/CorsConfig.java    |   2 +-
 .../controller/MealOrderController.java            |  41 ++++-
 .../java/com/cateringbox/model/QuantityChange.java |  18 +++
 .../com/cateringbox/service/MealOrderService.java  | 119 +++++++++++++-
 .../src/main/resources/application.properties      |   1 +
 cateringbox-order/frontend/index.html              |   1 +
 cateringbox-order/frontend/src/App.jsx             | 108 +++++++++++--
 cateringbox-order/frontend/src/api/ordersApi.js    |  12 +-
 cateringbox-order/frontend/src/styles.css          |  14 ++
 submission.md                                      | 174 +++++++++++++++------
 tests/boundaries.sql                               |   8 +
 tests/check.mjs                                    |  57 +++++++
 17 files changed, 568 insertions(+), 63 deletions(-)
$ git status --short
 M submission.md
~~~

### Linux · lần chạy trước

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
