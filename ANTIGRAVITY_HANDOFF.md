# Bàn giao SafeNote cho Antigravity

## Bắt đầu

Mở thư mục D:\Projects\se114.r11 trong Antigravity. Đây là dự án Android native SE114, Kotlin, Jetpack Compose, Hilt, Room và SQLCipher. Ứng dụng tên SafeNote, tên Gradle gốc SmartNote, package com.smartnote.app. Giao tiếp với chủ dự án bằng tiếng Việt. Ưu tiên thao tác thực tế, build và test trước khi báo kết quả. Chưa có yêu cầu push cho lần bàn giao này.

## Việc quan trọng nhất trước khi đồng bộ

- Repo https://github.com/Huynh-GiaPhuc/se114.r11.git. Lúc bàn giao, main cục bộ ở f3145f6d4c007e49b4bf700718d060a540711a4b. Tất cả thay đổi mới trên máy vẫn chưa commit. Có cả file Kotlin chưa được Git theo dõi. Chỉ clone GitHub sẽ thiếu nhiều tính năng.
- Đã fetch. origin/main ở ad43521d829e9ea7c53fdfcda626c6899ed89b2b, đi trước 4 commit. Không pull đè, reset --hard, clean hoặc force push. Tránh git add toàn bộ vì có thay đổi IDE của người dùng.
- Trước khi tích hợp hãy chạy git status -sb, git fetch origin main, git log --oneline HEAD..origin/main và git diff HEAD origin/main -- app. Khi được yêu cầu đồng bộ, tạo nhánh riêng từ bản cục bộ, lưu đầy đủ app, docs và tài liệu này trên nhánh đó rồi merge origin/main vào nhánh tích hợp. Soát từng thay đổi và test trước khi cập nhật main. Không thay nguyên file theo một phía.
- f676201 sửa định dạng trực tiếp. Bản máy đã có StyledBody, tương thích ghi chú cũ và nhiều kiểu chữ cùng lúc. So sánh SafeNote.kt, NoteFormattingTest.kt và NoteFlowTest.kt. Giữ chỉnh sửa con trỏ, gõ tiếng Việt, danh sách tự động và chức năng từ hai bên.
- baf92bb thêm thao tác nhấn giữ. 46818bb sửa README. ad43521 bỏ FLAG_SECURE, trong khi MainActivity.kt trên máy cho chụp màn hình ở demo và chặn ở các bản khác. Xác nhận chủ đích trước khi thay chính sách chụp màn hình. Giữ phần xuất PDF và inject TemplateDao khi gộp MainActivity.
- Hai file .idea/caches/deviceStreaming.xml và .idea/misc.xml đang đổi cục bộ. Không đưa vào gói mã nguồn. Bản gốc trên máy vẫn giữ nguyên.

## Đường dẫn và cách chạy

Máy Windows, PowerShell, Android SDK tại D:\Android\Sdk. Android Studio cần chọn Gradle JDK 17. Wrapper Gradle 8.13, compile SDK 35, min SDK 26. local.properties chứa đường dẫn SDK riêng từng máy. Nếu chuyển máy, cài JDK 17 và SDK rồi để Android Studio tạo lại local.properties. Gói không kèm JDK, SDK hay khóa ký. Dùng cache Gradle mặc định của người dùng.

~~~powershell
Set-Location D:\Projects\se114.r11
$env:JAVA_HOME = "$PWD\.android-tooling\jdk-17.0.21.1+2"
.\gradlew.bat --daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:assembleDemo :app:testDebugUnitTest
$adb = 'D:\Android\Sdk\platform-tools\adb.exe'
& $adb devices
# Chọn đúng serial từ danh sách. Lưu bản nháp trước khi cài đè.
& $adb -s emulator-5554 install -r app/build/outputs/apk/demo/app-demo.apk
& $adb -s emulator-5554 shell am start -W -n com.smartnote.app.demo/com.smartnote.app.MainActivity
~~~

AVD Medium_Phone_API_37.0. Máy có 8 GB RAM, nên dùng một worker và tránh chạy nhiều máy ảo khi build. Không gỡ app để xử lý xung đột chữ ký nếu còn dữ liệu cần giữ. Demo dùng applicationId com.smartnote.app.demo. Debug dùng com.smartnote.app. Các bản APK cũ trong Downloads có thể thiếu tính năng hoặc dùng schema cũ.

## Bản đồ mã nguồn

Các đường dẫn dưới đây tính từ app/src/main/java/com/smartnote/app.

- MainActivity.kt và ui/SafeNote.kt điều phối điều hướng, soạn thảo, chi tiết, chọn ảnh, lưu, chia sẻ và xuất PDF. Giao diện gọi repository và một số DAO trực tiếp. Chưa phải MVVM tách lớp hoàn toàn.
- ui/StyledBody.kt xử lý chữ đậm, nghiêng, gạch chân, gạch ngang, mã và tiếp tục danh sách khi Enter. Bàn phím nhận chữ thuần. Không đưa lại khung xem trước hay dấu định dạng khi gõ.
- ui/TemplateBar.kt, data/local/dao/TemplateDao.kt và data/local/entity/NoteTemplate.kt quản lý mẫu, tạo từ ghi chú, sao chép, sửa, xóa, đổi và bỏ mẫu. Thay nội dung đã sửa phải có xác nhận.
- ui/NoteCamera.kt xử lý CameraX và bộ lọc. ui/LabReport.kt vẽ elip, chữ nhật, mũi tên, nét tự do, nhãn và PDF A4. Dấu gắn vào JPEG sau khi áp dụng. PDF không có mật khẩu. Ảnh được lưu qua NoteDao.saveWithPhotos, tối đa 5 ảnh.
- data/local/database/SmartNoteDatabase.kt có migration 2→3 thêm ảnh và 3→4 thêm mẫu. di/DatabaseModule.kt cấu hình SQLCipher, migration và seed. Không hạ phiên bản DB. Kiểm tra fallbackToDestructiveMigration trước khi phát hành. NoteBackup.kt hỗ trợ ảnh và mẫu, kể cả phục hồi bản cũ thiếu bảng mẫu.
- ui/AssistantTools.kt dùng ML Kit text-recognition 16.0.1 đóng gói trong APK. ui/LocalAssistant.kt dùng TextRank, Naive Bayes và quy tắc chuẩn hóa. Đọc docs/AI-OFFLINE.md. Đây là AI trích xuất, không có LLM, máy chủ, khóa API hoặc dịch vụ sinh nội dung. Không gửi dữ liệu ghi chú ra ngoài. Tối đa 30.000 ký tự mỗi lượt trợ lý, đọc một ảnh mỗi lần.

## Kết quả đã kiểm tra và giới hạn

- Build mới nhất thành công với assembleDemo và testDebugUnitTest. 12/12 unit test đạt, gồm 4 LocalAssistantTest, 6 NoteFormattingTest và 2 PhotoFilterSettingsTest. APK đã cài và chạy trên API 37. Không suy ra bản Release hoặc toàn bộ UI test đạt.
- Kiểm tra thủ công cuối cùng khi bật chế độ máy bay và tắt Wi-Fi. Chọn ảnh OCR-Lab.png, nhấn Đọc chữ từ ảnh, chèn chữ, thử tóm tắt rồi hủy, tạo báo cáo, thay toàn bộ nội dung, lưu Demo-OCR-AI, mở lại và xuất PDF. Đã xem PDF có đủ ảnh và số đo 4.8 V. Hai lỗi nhận dấu tiếng Việt là “Chuần” thay “Chuẩn” và “Kêt” thay “Kết”. PDF mẫu giữ nguyên kết quả này để đối chiếu. Mạng đã khôi phục.
- Các lượt trước đã thử trực tiếp CameraX, chú thích, lưu ảnh và PDF, chữ đậm và định dạng kết hợp, Enter tự đánh số, quản lý mẫu và chuyển mẫu. 3 kiểm thử thiết bị của NoteRepositoryTest đạt ở bản trước, chưa chạy lại trên bản AI. Chưa xác minh trên điện thoại thật, chưa chạy lại toàn bộ lint, R8, AAB, backup/restore có mẫu và test thiết bị trên bản mới nhất.
- Việc nên làm tiếp khi được yêu cầu: kiểm tra gộp Git, chạy lại bộ test và release, kiểm tra OCR thêm với ảnh thực tế, sửa tài liệu UAT cũ còn mô tả Markdown và xem trước. Chú ý giới hạn của bộ phân loại nhỏ, kiểm thử lưu và mở lại mẫu, quyền camera, khóa app, xoay màn hình, tệp sao lưu và PDF nhiều ảnh.
- Lệnh kiểm tra mở rộng: .\gradlew.bat --max-workers=1 :app:lintDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:bundleRelease. Chỉ chạy :app:connectedDebugAndroidTest trên máy ảo thử nghiệm không chứa dữ liệu cần giữ.

## Dự phòng

D:\Downloads\SafeNote-Antigravity chứa bản mã nguồn chụp tại lúc bàn giao, bản vá, APK, ảnh thử, PDF, log và XML kiểm thử. Nếu mở chính workspace hiện tại thì không cần áp dụng patch. Trên máy khác có thể giải nén source.zip để mở thẳng dự án hoặc clone repo sạch, tạo nhánh từ đúng f3145f6 rồi chạy git apply --check local.patch và git apply local.patch. Không áp dụng thêm patch lên source.zip. remote-main.patch chỉ để so sánh thay đổi của nhóm từ cùng mốc, đã loại .idea. Không có cơ sở dữ liệu cá nhân trong gói.
