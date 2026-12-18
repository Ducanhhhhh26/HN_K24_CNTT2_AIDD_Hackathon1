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

## Kiểm tra lại
Chạy từ thư mục gốc trên dữ liệu mẫu mới nạp, khi Backend đang chạy

    node tests\check.mjs

40 yêu cầu HTTP có thay đổi dữ liệu. Chỉ chạy một lần cho mỗi lần nạp mẫu. Sau đó có thể nạp thêm bằng lệnh dưới để thử trần phí và đơn quá hạn. Bước này tăng tổng công suất lên 450.

    mysql -u root -p < tests\boundaries.sql

## Bàn giao
Điền thông tin cá nhân trong submission.md. Tạo repo GitHub trống theo tên lớp kèm _AIDD_Hackathon01. Giữ nguyên lịch sử Git, không khởi tạo lại. Chạy từ thư mục gốc sau khi thay URL.

    git remote add origin URL_REPO
    git add submission.md
    git commit -m "docs: complete student and repository details"
    git push -u origin main
    git status

Nộp link repository. Không đưa .env lên GitHub.
