# SafeNote

SafeNote là sổ ghi chú cá nhân trên Android. Người dùng có thể soạn và định dạng nội dung, gắn danh mục, đổi màu, ghim, tìm kiếm và khôi phục ghi chú. Ứng dụng có giao diện sáng và tối, khóa PIN và hỗ trợ sinh trắc học khi thiết bị tương thích.

Trình soạn thảo hỗ trợ cú pháp Markdown cơ bản cho chữ đậm, chữ nghiêng và mã, kèm bản xem trước. Chia sẻ sử dụng trình chọn ứng dụng của Android và gửi nội dung văn bản.

## Kịch bản nghiệm thu

Chạy trên điện thoại và máy tính bảng, ở chế độ sáng và tối. Kiểm tra cả khi xoay màn hình và khi bàn phím mở.

| Luồng | Kết quả mong đợi |
| --- | --- |
| Mở ứng dụng | Icon và màn hình khởi động hiển thị trước danh sách hoặc màn hình khóa. |
| Tạo và sửa ghi chú | Tiêu đề, nội dung, màu, danh mục và trạng thái ghim được lưu. Thoát bản sửa chưa lưu yêu cầu xác nhận. |
| Định dạng | Chọn đoạn văn bản, áp dụng đậm, nghiêng hoặc mã và đối chiếu bản xem trước. |
| Danh sách và lưới | Ghi chú ghim đứng đầu. Lưới thêm cột khi đủ chiều rộng. |
| Tìm kiếm và lọc | Kết quả khớp truy vấn và danh mục đang chọn. |
| Danh mục | Thêm, đổi tên, gắn vào ghi chú và xóa. Ghi chú vẫn còn sau khi xóa danh mục. |
| Thùng rác | Ghi chú đã bỏ vào thùng rác biến mất khỏi trang chủ. Khôi phục đưa ghi chú trở lại. Xóa vĩnh viễn yêu cầu xác nhận. |
| Chia sẻ | Trình chọn Android nhận đúng tiêu đề và nội dung văn bản. |
| PIN và sinh trắc học | PIN sai bị từ chối. Đổi PIN cần PIN hiện tại. Sau khi bật khóa, mở lại ứng dụng yêu cầu xác thực. Kiểm tra sinh trắc học trên thiết bị đã đăng ký. |
| Cài đặt | Chế độ giao diện được duy trì sau khi khởi động lại. |

## Kết quả kiểm thử tự động

- Kiểm thử định dạng Markdown đạt 1/1.
- Luồng tạo, ghim, tìm kiếm, chuyển vào thùng rác và khôi phục đạt trên cả cấu hình điện thoại (1080 × 2400, 420 dpi) và máy tính bảng (1600 × 2560, 240 dpi) của máy ảo Android API 37.
- Nghiệm thu với người dùng thật và xác thực sinh trắc học trên thiết bị thật vẫn cần thực hiện.

## Đóng gói

Chạy `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:bundleRelease` từ thư mục gốc với JDK 17 và Android SDK 35.

Có thể chạy kiểm thử giao diện với lệnh `.\gradlew.bat :app:connectedDebugAndroidTest` khi máy ảo hoặc thiết bị đã kết nối.

APK debug dùng để kiểm thử. APK và AAB release cần được ký bằng khóa phát hành của nhóm trước khi phân phối.
