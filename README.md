# CateringBox • Đề 05
Giải nén cả thư mục, giữ .git. Mở CMD tại thư mục có submission.md. Dùng JDK 17, MySQL 8, Node 18+ và Git. Lần đầu Gradle cần Internet.

## Cài đặt
Trong CMD chạy từng dòng

    cd cateringbox-order
    if not exist .env copy .env.example .env
    notepad .env

Điền DB_PASSWORD và kiểm tra DB_USERNAME. Giữ CATERINGBOX_TODAY=2026-12-16.

**Chỉ khởi tạo trên MySQL dùng cho bài thi.** init.sql xoá toàn bộ cateringbox_db. Dừng Backend trước khi nạp. Bỏ qua bước này nếu đã có dữ liệu cần giữ.

    mysql -u root -p < database\init.sql
    cd backend
    gradlew.bat bootRun

Kiểm tra http://localhost:8080/api/health. Hibernate tạo quantity_changes khi khởi động. Đơn mẫu chỉ có tổng số lần và phí, không tự dựng lịch sử cho lần thay đổi trước khi có bảng.

Mở CMD thứ hai tại thư mục chứa submission.md

    cd cateringbox-order\frontend
    npm ci
    npm run dev

Truy cập http://localhost:5173. Bấm Chi tiết & lịch sử để xem tiền sau khi giao. Dùng npm run build để kiểm tra bản sản xuất.

## Kiểm tra lại trên database riêng

Chọn tên database mới chưa tồn tại. Tạo một bản SQL tạm ngoài repo từ database/init.sql, bỏ dòng DROP DATABASE và đổi tên database ở CREATE DATABASE và USE thành cateringbox_test05. Nạp bản tạm bằng MySQL. Giữ nguyên ngày cấu hình. Trong CMD tại cateringbox-order\backend chạy

    gradlew.bat build test
    gradlew.bat bootRun --args="--server.port=18085 --spring.datasource.url=jdbc:mysql://127.0.0.1:3306/cateringbox_test05?allowPublicKeyRetrieval=true"

Xác minh URL trỏ đúng database riêng và GET http://127.0.0.1:18085/api/orders có 22 đơn mẫu. Mở CMD thứ hai tại thư mục gốc

    set CATERINGBOX_TEST_PORT=18085
    node tests\check.mjs

42 yêu cầu HTTP có thay đổi dữ liệu. Chỉ chạy một lần trên mỗi bản mẫu mới. Script từ chối cổng 8080. Nếu thử thêm trần phí và đơn quá hạn, dùng bản sao tests/boundaries.sql đã đổi USE sang đúng database riêng. Món bổ sung nâng công suất lên 450.

## Bàn giao

Xem [phiếu nộp bài](submission.md) và [repository](https://github.com/Ducanhhhhh26/HN_K24_CNTT2_AIDD_Hackathon1). Không đưa .env lên GitHub.
