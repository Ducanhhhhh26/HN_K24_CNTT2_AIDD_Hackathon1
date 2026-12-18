# Đơn suất ăn
Phạm vi gồm tạo, lọc, xác nhận, tăng, giao và báo cáo trên React và MySQL. Không thêm huỷ đơn, đăng nhập, sửa thực đơn hay thanh toán.
## 4.1
GET /api/orders lấy giao của status và date (YYYY-MM-DD), id tăng dần. POST cùng đường dẫn yêu cầu công ty, món, ngày sau TODAY và ít nhất 5 suất. Trừ tổng quantity cùng món và ngày của PENDING, CONFIRMED, DELIVERED khỏi dailyLimit. CANCELLED không giữ. Cho phép vừa đủ (201), vượt trả 409. POST /api/orders/{id}/confirm chỉ chuyển PENDING sang CONFIRMED khi ngày giao từ hôm nay.
## 4.2
POST /api/orders/{id}/quantity nhận newQuantity nguyên, tăng 1–30 và không vượt phần còn lại, tối đa 2 lần cho PENDING hoặc CONFIRMED trước ngày giao. Mỗi lần 10 suất đầu tính đủ unitPrice, phần dư 90%, làm tròn tới đồng. Giữ baseAmount, cộng addedAmount và tăng modifyCount. Trả order, fee và history. GET /api/orders/{id} đọc lại lịch sử cũ, mới, phần tăng, phí và ngày. Lỗi không ghi dữ liệu.
## 4.3 Chốt bếp
Có cho tăng đơn giao ngày mai? Không, vì bếp đã phân bổ nguyên liệu sau giờ chốt. Đơn #3 tăng 25 lên 26 phải trả 409 và giữ nguyên. Chỉ áp dụng khi tăng, vẫn tạo và xác nhận được.
## Giao và báo cáo
POST /api/orders/{id}/deliver chỉ cho CONFIRMED đúng TODAY. lateMinutes nguyên không âm, bỏ qua mặc định 0. Tạm tính bằng baseAmount cộng addedAmount. Phí 5% làm tròn lên nghìn, trần 150000, từ phút 30 miễn. VAT 8% trên tạm tính cộng phí, làm tròn nghìn gần nhất, nửa lên. Lưu các khoản, tổng, phút trễ, ngày và DELIVERED. GET /api/orders/report?date=YYYY-MM-DD trả số đơn DELIVERED theo ngày giao, số suất, doanh thu theo tổng cuối và % suất trên tổng công suất mọi món, làm tròn nguyên nửa lên.
Dữ liệu sai hoặc thiếu ngày báo cáo trả 400, không có đơn 404, vi phạm trạng thái, hạn mức hoặc thời điểm 409.
