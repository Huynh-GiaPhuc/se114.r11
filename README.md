# SafeNote

> Ứng dụng ghi chú Android cục bộ, xây dựng bằng Kotlin và Jetpack Compose, hỗ trợ Markdown cơ bản, OCR, trợ lý AI ngoại tuyến, nhận dạng giọng nói, danh mục, thùng rác, đính kèm ảnh, khóa ứng dụng và sao lưu dữ liệu mã hóa.

## Mục lục

- [Giới thiệu](#giới-thiệu)
- [Tính năng](#tính-năng)
- [Công nghệ sử dụng](#công-nghệ-sử-dụng)
- [Kiến trúc](#kiến-trúc)
- [Yêu cầu môi trường](#yêu-cầu-môi-trường)
- [Cài đặt và chạy dự án](#cài-đặt-và-chạy-dự-án)
- [Build và kiểm thử](#build-và-kiểm-thử)
- [Dữ liệu và bảo mật](#dữ-liệu-và-bảo-mật)
- [Cấu trúc thư mục](#cấu-trúc-thư-mục)
- [CI/CD](#cicd)
- [Các giới hạn hiện tại](#các-giới-hạn-hiện-tại)
- [Kế hoạch phát triển](#kế-hoạch-phát-triển)
- [Đóng góp](#đóng-góp)
- [Tài liệu liên quan](#tài-liệu-liên-quan)
- [License](#license)

## Giới thiệu

**SafeNote** là một ứng dụng ghi chú cá nhân dành cho Android. Dự án tập trung vào lưu trữ dữ liệu cục bộ, thao tác ghi chú đơn giản và một số khả năng bảo vệ dữ liệu cơ bản. SafeNote không phải ứng dụng SaaS và hiện không có máy chủ đồng bộ; dữ liệu được lưu trên thiết bị người dùng.

Ứng dụng được phát triển trong phạm vi môn học SE114 với các mục tiêu:

- Tạo, chỉnh sửa, tìm kiếm và phân loại ghi chú;
- Hỗ trợ định dạng Markdown cơ bản trong trình soạn thảo;
- Lưu trữ an toàn với Room, SQLCipher và Android Keystore;
- Cung cấp thùng rác, ghim ghi chú, danh mục và đính kèm hình ảnh;
- Cung cấp OCR, tóm tắt, chat AI và nhận dạng giọng nói chạy ngoại tuyến trên thiết bị;
- Hỗ trợ tổng hợp bài giảng từ ảnh/ghi âm và đặt báo thức theo nội dung ghi chú;
- Xây dựng luồng sao lưu và khôi phục dữ liệu mã hóa;
- Kiểm thử trên cấu hình điện thoại, máy tính bảng và quy trình CI của GitHub Actions.

## Tính năng

### Ghi chú

- Tạo, sửa, xóa và khôi phục ghi chú;
- Ghim ghi chú quan trọng lên đầu danh sách;
- Đổi màu ghi chú;
- Chọn chế độ danh sách hoặc lưới;
- Xem trước thay đổi chưa lưu khi đóng trình soạn thảo;
- Chia sẻ tiêu đề và nội dung bằng trình chia sẻ của Android.

### Trình soạn thảo

- Tiêu đề và nội dung Markdown cơ bản;
- Nút định dạng đậm, nghiêng và mã;
- Chế độ xem Markdown và bản xem trước;
- Thêm danh mục trực tiếp trong giao diện ghi chú;
- Chụp ảnh đính kèm bằng CameraX hoặc chọn ảnh từ thư viện;
- Xuất ghi chú có ảnh thành PDF chia sẻ.

### OCR và AI ngoại tuyến

- Đọc chữ từ ảnh đính kèm bằng Google ML Kit Text Recognition;
- Tóm tắt ý chính bằng TextRank, chuẩn hóa dấu câu/khoảng trắng và tạo báo cáo thực hành bằng Naive Bayes;
- Tổng hợp bài giảng từ văn bản OCR và ghi âm; nhận dạng giọng nói bằng Vosk hoặc Whisper Tiny INT8;
- Chat với mô hình Qwen3 0.6B tải tùy chọn và chạy hoàn toàn trên thiết bị bằng LiteRT-LM;
- Cho phép xem, chỉnh và chèn kết quả trước khi thay hoặc thêm vào ghi chú;
- OCR, mô hình ngoại tuyến và dữ liệu chat không cần API key; không gửi ảnh, ghi chú hay ghi âm đến dịch vụ AI bên ngoài.

### Bài giảng và báo thức

- Nhận dạng giọng nói trực tiếp hoặc từ tệp âm thanh;
- Chọn Vosk hoặc Whisper Tiny làm bộ nhận dạng;
- Hợp nhất chữ OCR và lời giảng thành dàn ý bài giảng;
- Đọc ngày và giờ trong tiêu đề/nội dung để tạo báo thức;
- Tắt hoặc báo lại báo thức từ thông báo của Android.

### Tổ chức và tìm kiếm

- Tìm kiếm theo tiêu đề và nội dung;
- Lọc theo danh mục;
- Sắp xếp và hiển thị ghi chú ghim nổi bật;
- Tạo, đổi tên và xóa danh mục;
- Chuyển ghi chú vào thùng rác và khôi phục;
- Xóa vĩnh viễn ghi chú sau xác nhận.

### Bảo mật và sao lưu

- Khóa ứng dụng bằng PIN;
- Xác thực sinh trắc học trên thiết bị hỗ trợ;
- Cơ sở dữ liệu SQLCipher được mã hóa;
- Khóa mã hóa được bảo vệ bởi Android Keystore;
- Sao lưu dữ liệu ra tệp `.safenote` bằng AES-256-GCM;
- Khôi phục dữ liệu bằng mật khẩu với kiểm tra tính toàn vẹn;
- Giao diện sáng và tối.

## Công nghệ sử dụng

| Thành phần | Công nghệ |
| --- | --- |
| Ngôn ngữ | Kotlin |
| Nền tảng | Android Native |
| SDK | compileSdk/targetSdk 35, minSdk 26 |
| UI | Jetpack Compose, Material 3 |
| Kiến trúc | MVVM, repository pattern |
| Quản lý trạng thái | StateFlow, Coroutines |
| Điều hướng | Navigation Compose |
| Dependency Injection | Hilt |
| Cơ sở dữ liệu | Room + SQLCipher + SQLite |
| Bảo mật | Android Security Crypto, Biometric, Android Keystore |
| Camera | CameraX |
| OCR | Google ML Kit Text Recognition |
| Trợ lý ngoại tuyến | TextRank, Naive Bayes, LiteRT-LM và Qwen3 0.6B |
| Nhận dạng giọng nói | Vosk hoặc sherpa-onnx Whisper Tiny INT8 |
| Unit test | JUnit |
| UI test | AndroidX Test, Espresso, Compose UI Test |
| CI | GitHub Actions |

Các thành phần OCR/AI được xử lý trên thiết bị. Mô hình Vosk và Whisper được đặt trong tài nguyên APK; mô hình chat Qwen3 0.6B khoảng 614 MB được tải riêng khi người dùng chọn tính năng chat và lưu trong thư mục không sao lưu của ứng dụng.

Phiên bản phụ thuộc chính được quản lý tập trung trong `gradle/libs.versions.toml`.

## Kiến trúc

Dự án tách các thành phần theo các tầng:

```text
UI (Compose Screens / ViewModels)
        ↓
Domain (Models / Repository Interfaces)
        ↓
Data (Room Entities / DAOs / Repository Implementations)
        ↓
SQLCipher Database / Android Storage
```

Luồng chính:

1. Composable và màn hình hiển thị trạng thái lấy từ ViewModel hoặc StateFlow.
2. Repository che giấu chi tiết truy cập dữ liệu.
3. DAO Room thực hiện truy vấn ghi chú, danh mục và đính kèm.
4. Hilt cung cấp database, repository và security manager.
5. Hệ thống lưu trữ Android quản lý ảnh, tệp sao lưu và SharedPreferences.
6. OCR và tác vụ AI chạy cục bộ trong `ui/`; mô hình chat được LiteRT-LM nạp theo yêu cầu của người dùng.

## Yêu cầu môi trường

- Android Studio phiên bản hỗ trợ Gradle Kotlin DSL;
- JDK 17;
- Android SDK 35;
- Thiết bị Android hoặc máy ảo chạy Android 8.0 trở lên (API 26+);
- Tùy chọn: thiết bị hỗ trợ sinh trắc học để kiểm thử xác thực khuôn mặt/vân tay;
- Tùy chọn: khoảng 1,5 GB dung lượng trống và kết nối mạng ban đầu để tải mô hình chat Qwen3.

Dự án được cấu hình để Gradle sử dụng JDK 17. Có thể tham khảo:

- `gradle/gradle-daemon-jvm.properties`;
- `docs/SAFENOTE-UAT.md`.

## Cài đặt và chạy dự án

### 1. Clone repository

```powershell
git clone <repository-url>
cd se114.r11
```

### 2. Mở bằng Android Studio

1. Chọn **File → Open** và mở thư mục gốc dự án.
2. Chọn JDK 17 nếu Android Studio yêu cầu;
3. Chờ **Gradle Sync** hoàn tất;
4. Chọn module `app` và chạy trên máy ảo hoặc thiết bị thật.

### 3. Chạy bằng command line trên Windows

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```

Chỉ build demo cho thiết bị ARM64:

```powershell
.\gradlew.bat :app:assembleDemo -PsafeNoteArm64=true
```

Hoặc tạo bản demo:

```powershell
.\gradlew.bat :app:assembleDemo
```

APK demo được đặt tại:

```text
app/build/outputs/apk/demo/
```

## Build và kiểm thử

### Chạy unit test và build

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease :app:bundleRelease
```

### Chạy instrumentation test

Máy ảo hoặc thiết bị Android phải được kết nối:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Các bộ test hiện có gồm:

- Unit test định dạng Markdown;
- Unit test trợ lý, tóm tắt, chat prompt và luồng bài giảng;
- Test nhận dạng giọng nói và hiệu năng bài giảng;
- Instrumentation test luồng tạo/sửa/tìm kiếm/xóa ghi chú;
- Instrumentation test repository và dữ liệu Room.

APK/AAB release phải được ký bằng khóa phát hành trước khi phân phối. Khóa debug không nên sử dụng cho bản release công khai.

## Dữ liệu và bảo mật

### Cơ sở dữ liệu

Database Room hiện sử dụng schema phiên bản 3 với các bảng chính:

| Bảng | Vai trò |
| --- | --- |
| `notes` | Tiêu đề, nội dung Markdown, màu, ghim, khóa, thùng rác và thời gian |
| `categories` | Tên và biểu tượng/màu danh mục |
| `note_category_cross_ref` | Quan hệ nhiều-nhiều giữa ghi chú và danh mục |
| `note_attachments` | Thông tin tệp đính kèm |
| `note_photos` | Thông tin ảnh JPEG liên kết với ghi chú |

Dữ liệu ghi chú được lưu trong Room và mã hóa bằng SQLCipher. Quyền truy cập camera, ảnh và bộ nhớ tuân theo cơ chế permission runtime của Android.

### Sao lưu

Người dùng có thể tạo tệp sao lưu từ **Cài đặt → Sao lưu dữ liệu**. Tệp `.safenote` sử dụng:

- AES-256-GCM để mã hóa;
- PBKDF2-HMAC-SHA256 để dẫn xuất khóa từ mật khẩu;
- Giao dịch Room để thay thế dữ liệu khi khôi phục;
- Kiểm tra mật khẩu và tính toàn vẹn trước khi thay dữ liệu.

Giới hạn dữ liệu sao lưu hiện tại là 16 MiB. Các dữ liệu ngoài phạm vi backup gồm:

- Tùy chọn giao diện;
- Tệp đính kèm cũ nằm ngoài bảng ảnh hiện tại;
- Mật khẩu/PIN và thông tin xác thực ứng dụng;
- Trạng thái đăng nhập bên ngoài ứng dụng;
- Lịch báo thức và mô hình AI tải riêng;
- Dữ liệu phục hồi bài giảng và tệp ghi âm tạm.

## Cấu trúc thư mục

```text
app/src/main/java/com/smartnote/app/
├── data/
│   ├── local/          # Entity, DAO và database
│   └── repository/     # Repository implementation
├── di/                 # Hilt modules
├── domain/
│   ├── model/          # Domain model
│   └── repository/     # Repository interface
├── security/           # PIN, biometric và crypto
├── ui/                 # Compose, OCR, AI, speech và CameraX
│   └── AssistantTools.kt, OfflineChat.kt, LectureTool.kt
└── utils/              # Tiện ích dùng chung

localchat/src/main/     # Runtime LiteRT-LM cho chat ngoại tuyến
```

## CI/CD

Workflow `SafeNote Android` chạy khi có `push` hoặc `pull_request`:

- Chạy unit test;
- Chạy lint;
- Build debug, release và Android App Bundle;
- Chạy instrumentation test trên máy ảo API 34;
- Kiểm thử ở cấu hình điện thoại 1080×2400 và máy tính bảng 1600×2560;
- Tải APK/AAB, báo cáo test và log lên GitHub Actions Artifacts.

## Các giới hạn hiện tại

Các tính năng sau có thể xuất hiện trong tài liệu khái niệm hoặc chưa có trong phiên bản hiện tại:

- Chưa có đồng bộ cloud giữa nhiều thiết bị;
- Chưa có tài khoản đăng nhập hoặc backend;
- Chưa có liên kết hai chiều hoặc knowledge graph;
- OCR có thể sai ký hiệu, chữ viết tay, dấu tiếng Việt hoặc số trong điều kiện thiếu sáng;
- AI trích xuất/phân loại không thay thế mô hình sinh văn bản hoặc kiểm chứng kết quả thực nghiệm;
- Chat Qwen3 cần tải mô hình khoảng 614 MB và có thể chậm hoặc sai với thiết bị cấu hình thấp;
- Nhận dạng giọng nói có thể sai tên riêng, số, công thức và thuật ngữ chuyên ngành;
- Chưa có widget màn hình chính hoặc cửa sổ ghi chú nổi;
- Xuất Markdown thành tệp chưa được hỗ trợ;
- Báo thức không được lưu trong bản sao lưu và cần đặt lại sau khi khôi phục;
- Sao lưu và khôi phục vẫn là luồng cục bộ một người dùng.

## Kế hoạch phát triển

- [x] Hỗ trợ OCR và trích xuất văn bản từ ảnh;
- [x] Hỗ trợ tóm tắt, chuẩn hóa văn bản và tạo báo cáo thực hành ngoại tuyến;
- [x] Hỗ trợ tổng hợp bài giảng từ ảnh và giọng nói;
- [x] Hỗ trợ chat AI ngoại tuyến bằng Qwen3 0.6B;
- [x] Thêm lời nhắc theo thời gian;
- [x] Hỗ trợ xuất PDF có ảnh;
- [ ] Thêm đồng bộ cloud có xác thực nếu cần;
- [ ] Mở rộng bộ test giao diện và test luồng PIN/sinh trắc học;
- [ ] Thêm widget tạo ghi chú nhanh;
- [ ] Hỗ trợ xuất Markdown thành tệp;
- [ ] Chuẩn hóa quy trình ký và phát hành release.

## Đóng góp

Mọi đóng góp được hoan nghênh:

1. Tạo branch mới cho thay đổi;
2. Viết code theo cấu trúc Kotlin/Compose hiện có;
3. Chạy unit test, lint và instrumentation test liên quan;
4. Mô tả rõ vấn đề, thay đổi và cách kiểm thử trong Pull Request;
5. Chấp nhận không lưu khóa ký, dữ liệu người dùng hoặc thông tin bảo mật trong repository.

Khi phát hiện lỗi, vui lòng tạo Issue kèm phiên bản Android, cấu hình thiết bị, log và bước tái hiện.

## Tài liệu liên quan

- [`docs/SAFENOTE-UAT.md`](docs/SAFENOTE-UAT.md): kịch bản nghiệm thu, kết quả kiểm thử và hướng dẫn demo;
- [`docs/AI-OFFLINE.md`](docs/AI-OFFLINE.md): hướng dẫn OCR, trợ lý và chat AI ngoại tuyến;
- [`docs/OFFLINE-CHAT.md`](docs/OFFLINE-CHAT.md): quy trình tải và sử dụng chat Qwen3 ngoại tuyến;
- [`docs/LECTURE-ALARMS.md`](docs/LECTURE-ALARMS.md): OCR bài giảng, nhận dạng giọng nói và báo thức;
- [`docs/LONG-LECTURE-TEST.md`](docs/LONG-LECTURE-TEST.md): kịch bản và kết quả benchmark nhận dạng bài giảng dài;
- [`app/build.gradle.kts`](app/build.gradle.kts): cấu hình Android và dependency;
- [`gradle/libs.versions.toml`](gradle/libs.versions.toml): danh sách thư viện và phiên bản;
- [`.github/workflows/android.yml`](.github/workflows/android.yml): quy trình CI/CD.

## License

Repository hiện chưa cấu hình tệp license. Quyền sử dụng, sao chép hoặc phân phối mã nguồn cần được các chủ dự án xác nhận trước khi phát hành công khai.
