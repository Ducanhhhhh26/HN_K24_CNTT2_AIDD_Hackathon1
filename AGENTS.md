# Quy ước
- Java 17, Spring Boot 3, MySQL 8, React. Đặt tên tiếng Anh. Controller đọc HTTP, service kiểm tra nghiệp vụ, repository truy vấn dữ liệu.
- Dùng ngày cấu hình và giá lưu trong đơn. Không ghi cố định mã món, ngày hay hạn mức trong mã chạy.
- Trả JSON có trường error cho lỗi. Cập nhật đơn và nhật ký cùng transaction.
- Giữ nguyên init.sql, sample-agent.diff. Kiểm tra git diff --stat và git status trước commit. Không đưa .env, build, dist, node_modules, .gradle vào Git.
- Chạy kiểm tra trong PLAN.md sau từng bước. Ghi đầu vào và đầu ra thật vào submission.md, đánh dấu phần chưa chạy.
