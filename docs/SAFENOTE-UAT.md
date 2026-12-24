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
| Sao lưu và khôi phục | Tạo ghi chú đã ghim và ghi chú trong thùng rác, gán danh mục rồi sao lưu. Sửa dữ liệu, nhập sai mật khẩu và kiểm tra dữ liệu hiện tại. Khôi phục với mật khẩu đúng và đối chiếu ghi chú, màu, danh mục, trạng thái ghim và thùng rác. Thử cả tệp bị cắt và tệp sai định dạng. |
| Chạy nền | Bật PIN, mở ghi chú và chuyển sang ứng dụng khác. Màn hình ứng dụng gần đây không hiện nội dung. Khi quay lại SafeNote, ứng dụng yêu cầu mở khóa. |

## Kết quả kiểm thử đã ghi nhận trước khi thêm sao lưu

- Kiểm thử định dạng Markdown đạt 1/1.
- Luồng tạo, ghim, tìm kiếm, chuyển vào thùng rác và khôi phục đạt trên cả cấu hình điện thoại (1080 × 2400, 420 dpi) và máy tính bảng (1600 × 2560, 240 dpi) của máy ảo Android API 37.
- Nghiệm thu với người dùng thật và xác thực sinh trắc học trên thiết bị thật vẫn cần thực hiện.

## Đóng gói

Chạy `.\gradlew.bat :app:assembleDemo` để tạo APK **SafeNote Demo** cho điện thoại. Bản demo dùng vùng dữ liệu riêng và cho phép chiếu màn hình bằng scrcpy. Trong ghi chú, chọn **Chụp ảnh đính kèm → Chụp ảnh → Bộ lọc → Chèn ảnh → Lưu**. Thử mở lại ghi chú, gỡ ảnh, sao lưu và khôi phục ảnh.

Để dùng hai app trong cùng buổi demo, chụp và lọc ảnh trong **CameraX Demo**, bấm **Lưu ảnh**, rồi mở ghi chú trong SafeNote và chọn **Chọn ảnh đính kèm** để lấy ảnh từ thư viện.

Mở thư mục gốc dự án trong Android Studio rồi chạy **File → Sync Project with Gradle Files**. Gradle dùng JDK 17 theo cấu hình trong `gradle/gradle-daemon-jvm.properties`. Nếu Android Studio vẫn báo **Incompatible Gradle JVM version**, chọn **Change Gradle JDK configuration → JDK 17**. Nếu danh sách chưa có JDK 17, chọn **Download JDK…** và tải phiên bản 17.

Chạy `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:bundleRelease` từ thư mục gốc với JDK 17 và Android SDK 35.

Có thể chạy kiểm thử giao diện với lệnh `.\gradlew.bat :app:connectedDebugAndroidTest` khi máy ảo hoặc thiết bị đã kết nối.

APK debug dùng để kiểm thử. APK và AAB release cần được ký bằng khóa phát hành của nhóm trước khi phân phối.

Workflow **SafeNote Android** trên GitHub chạy unit test, lint, tạo APK/AAB và chạy instrumentation trên máy ảo Android API 34 với hai cấu hình màn hình. Tệp build và báo cáo test có trong phần Artifacts của lượt chạy.

## Cơ sở dữ liệu và sao lưu

| Bảng | Trường chính và quan hệ |
| --- | --- |
| `notes` | `id`, tiêu đề, nội dung Markdown, màu, trạng thái ghim/khóa/thùng rác và các mốc thời gian. |
| `categories` | `id`, tên, mã màu và tên biểu tượng. |
| `note_category_cross_ref` | Khóa chính ghép `noteId` và `categoryId`, tạo quan hệ nhiều-nhiều. Xóa ghi chú hoặc danh mục sẽ xóa các liên kết tương ứng. |
| `note_attachments` | `id`, `noteId`, đường dẫn, loại và thời điểm tạo. Xóa ghi chú sẽ xóa bản ghi đính kèm. |

SafeNote là ứng dụng cục bộ một người dùng. Room quản lý schema phiên bản 3 và SQLCipher mã hóa cơ sở dữ liệu. Bảng `note_photos` lưu ảnh JPEG theo khóa ngoại đến ghi chú và tự xóa khi ghi chú bị xóa vĩnh viễn. Android Keystore bảo vệ khóa dùng cho kho tùy chọn mã hóa chứa thông tin khóa ứng dụng và mật khẩu cơ sở dữ liệu.

Trong **Cài đặt → Sao lưu dữ liệu**, người dùng chọn tệp bằng trình quản lý tài liệu Android. SafeNote tạo tệp `.safenote` với AES-256-GCM và khóa dẫn xuất từ mật khẩu qua PBKDF2-HMAC-SHA256. Tệp lưu các bảng ở trên và ảnh chụp trong ghi chú. Dữ liệu tệp đính kèm cũ trên bộ nhớ, tùy chọn giao diện và thông tin xác thực ứng dụng nằm ngoài bản sao lưu. Phần dữ liệu giới hạn 16 MiB.

Khôi phục kiểm tra mật khẩu và tính toàn vẹn trước khi mở giao dịch thay thế dữ liệu. Nếu giao dịch thất bại, Room hủy toàn bộ thay đổi.
