# Trợ lý ngoại tuyến của SafeNote

## Demo trên điện thoại

1. Tạo ghi chú, chụp trang tài liệu hoặc chọn ảnh đã có. Dùng ảnh đủ sáng, chữ in ngay ngắn.
2. Trở lên đầu ghi chú, nhấn **Đọc chữ từ ảnh**. Nếu có nhiều ảnh, chọn một ảnh. Đọc lại dấu tiếng Việt, đơn vị và số thập phân trước khi chèn.
3. Chọn **Trợ lý AI → Tóm tắt ý chính** để xem các câu quan trọng. Nhấn **Hủy** để giữ nguyên ghi chú khi demo.
4. Chọn **Tạo báo cáo thực hành**. Kiểm tra các mục, chỉnh nội dung và điền các phần còn thiếu. Chọn **Thay toàn bộ nội dung** nếu chỉ muốn giữ báo cáo. Thao tác này thay cả định dạng cũ. Có thể chọn **Thêm vào cuối** để giữ bản gốc.
5. Lưu, mở lại ghi chú, chọn **Xuất PDF có ảnh**. PDF là bản chia sẻ không có mật khẩu.

## Cách hoạt động

- `ui/AssistantTools.kt` dùng ML Kit Text Recognition với mô hình chữ Latin đóng gói trong APK. Mỗi lần xử lý một ảnh, không nhận dạng đối tượng trong ảnh. Ảnh gốc vẫn là tệp đính kèm.
- `ui/LocalAssistant.kt` dùng TextRank để chọn câu dựa trên độ tương đồng từ và cặp từ, giữ nguyên thứ tự gốc. Văn bản dài được chia nhóm trước khi xếp hạng. Chuẩn hóa dấu câu và khoảng trắng dùng quy tắc riêng.
- Báo cáo ưu tiên các mục đã ghi trong mẫu thực hành. Với văn bản tự do, bộ phân loại Naive Bayes học từ lượng nhỏ ví dụ tiếng Việt trong mã nguồn. Các câu thiếu bằng chứng được đưa vào mục cần phân loại. Người dùng cần kiểm tra lại vì mô hình có thể gán sai mục. Phần thiếu được đánh dấu để bổ sung.
- `ui/SafeNote.kt` chỉ đưa kết quả vào bản nháp sau khi người dùng chọn chèn hoặc thay. Lưu và xuất PDF dùng luồng có sẵn của ghi chú.

Các tính năng này không gọi dịch vụ AI bên ngoài và không cần khóa API. Đây là xử lý trích xuất và phân loại, chưa có mô hình ngôn ngữ sinh văn bản, hội thoại hoặc kiểm chứng kết quả thí nghiệm. Trợ lý nhận tối đa 30.000 ký tự mỗi lần.
