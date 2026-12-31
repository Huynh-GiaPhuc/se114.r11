# SafeNote • Bài giảng và báo thức

## Bài giảng

Trong ghi chú mới, chụp bảng bằng CameraX hoặc chọn ảnh có sẵn ở cuối màn hình. Nhấn **Tổng hợp bài giảng • Ảnh + Ghi âm**. Ứng dụng dùng ML Kit hiện có để đọc lần lượt các ảnh. Đối chiếu với ảnh gốc và sửa các số, ký hiệu, dấu tiếng Việt.

Sau khi có sự đồng ý của người nói, chọn **Ghi âm** và **Dừng ghi** hoặc **Chọn tệp âm thanh**. Dùng nhiều lần để nối các đoạn. Nên ghi từng phần ngắn, giữ màn hình mở. Khi app chuyển nền, bản ghi trực tiếp sẽ dừng. Bản thu tạm được xóa sau xử lý, tệp nhập ngoài không bị xóa. Không có ghi âm nền, không lưu tệp gốc vào bản sao lưu. Nếu bật Lưu phục hồi mã hóa, bản thu trực tiếp được ghi từng phần 15 giây (khoảng 115 MB/giờ) trong noBackupFilesDir/lecture-recovery. Lời chép được lưu theo phần cho cả tệp nhập và thu trực tiếp. Xóa riêng trong Bản phục hồi, độc lập với xóa ghi chú. Khi bị ngắt có thể mất phần chưa ghi xong. Đóng cửa sổ, khóa app hoặc xoay máy khi đang xử lý có thể làm gián đoạn tác vụ.

Kiểm tra và sửa lời chép, bấm **Tổng hợp**, duyệt kết quả, bấm **Chèn ghi chú** và **Lưu**. Có thể xuất PDF với ảnh. Văn bản sau khi nhận dạng là dữ liệu nhạy cảm như ghi chú thông thường. Không gửi ảnh, ghi âm hoặc văn bản đến dịch vụ AI. Nút nhập giọng nói hệ thống có từ trước là luồng riêng, tùy thuộc dịch vụ nhận dạng của thiết bị.

### Kỹ thuật

- LectureAudio.kt dùng MediaExtractor và MediaCodec để giải mã tuần tự, trộn kênh, chuyển PCM 16 bit về 16 kHz. Bộ đệm cấp cho Vosk mỗi 250 ms. Giới hạn lịch sử nhận dạng bằng cách chốt kết quả mỗi 30 giây âm thanh đã lọc. Mutex giới hạn một lần chạy. Mô hình được giải nén một lần trong noBackupFilesDir. Bộ nhớ văn bản tăng theo độ dài bài giảng.
- LectureTool.kt quản lý micro, chọn tệp, tiến trình, chỉnh sửa và duyệt kết quả. LocalAssistant.lecture dùng TextRank cũ để rút ý chính, lập chỉ mục từ và cặp từ cho từng dòng OCR, ghép các câu có từ chung. Câu không khớp được giữ trong phần bổ sung. Đây là tổng hợp trích xuất, không suy luận bằng LLM. Hình vẽ, chữ viết tay, tiếng ồn và thuật ngữ chuyên ngành có thể gây lỗi.
- Mô hình [vosk-model-small-vn-0.4](https://alphacephei.com/vosk/models/vosk-model-small-vn-0.4.zip) giữ nguyên, SHA-256 efe5c8494212110471a79befc48c79da679e5b1fc52a4ffb500222ff86d622e5. [Danh mục và giấy phép](https://alphacephei.com/vosk/models), [Vosk Android](https://github.com/alphacep/vosk-android-demo), [MediaCodec](https://developer.android.com/reference/android/media/MediaCodec). Dùng thư viện AAR từ Maven Central, không cần cài NDK. Mô hình và Vosk theo Apache 2.0, xem assets/Apache-2.0.txt. JNA theo Apache 2.0 hoặc LGPL 2.1+.

## Báo thức

Nhập ngày và giờ cùng dòng trong tiêu đề hoặc nội dung rồi lưu. Ví dụ “16/12 7h thi”, “mai 7h30 sáng học”, “hôm nay 19:30 họp”. Kiểm tra năm được đề xuất nếu ngày không ghi năm đã qua. Chọn **Đặt báo thức**, cho phép thông báo và báo thức chính xác khi Android yêu cầu. Nếu bỏ qua, ghi chú vẫn được lưu.

Một báo thức cho mỗi ghi chú, lấy lịch hợp lệ đầu tiên. Mở chi tiết để hủy. Thay đổi thời gian hoặc xóa lịch trong ghi chú rồi lưu sẽ hủy lịch cũ. Bỏ vào thùng rác cũng hủy lịch. Báo thức lưu riêng theo ID và thời điểm, không lưu tiêu đề trong thông báo. Không chuyển báo thức qua bản sao lưu. Khi khôi phục dữ liệu, cần đặt lại.

- [AlarmManager.setAlarmClock](https://developer.android.com/develop/background-work/services/alarms) đặt lịch theo giờ địa phương tại thời điểm lưu. Không chạy vòng lặp kiểm tra giờ. AlarmRestore đăng ký lại khi khởi động xong, cập nhật APK hoặc cấp lại quyền.
- RingService phát âm báo theo âm lượng báo thức, rung và đưa ra **Tắt** hoặc **Báo lại 5 phút** trên thông báo. Tự dừng sau 2 phút. Tôn trọng âm lượng và cài đặt hệ thống. Không bảo đảm phát tiếng khi máy tắt, ứng dụng bị buộc dừng, quyền bị thu hồi, âm lượng bằng 0 hoặc hệ thống hạn chế. Không mở màn hình toàn màn hình.

## Đo và kiểm thử bản demo

- Build chung bằng `./gradlew :app:assembleDemo :app:testDebugUnitTest`. Nếu chỉ cài trên điện thoại ARM64, dùng `./gradlew :app:assembleDemo -PsafeNoteArm64=true`. Cả hai ghi ra cùng đường dẫn app/build/outputs/apk/demo/app-demo.apk. Giữ bản đa kiến trúc khi test x86_64.
- API 37, x86_64, phiên máy ảo tạm, tắt mạng, 18/18 kiểm thử JVM đạt. Mẫu kiểm thử là ảnh chữ in và tệp WAV tiếng Việt tổng hợp dài 6,97 giây, mono 16 kHz. Đã thử chọn ảnh và tệp, đọc OCR, chép lời, tổng hợp và lưu lại ghi chú. Đã thử cấp quyền micro, ghi M4A, dừng và xử lý đầu vào im lặng. Không xác minh được micro thật của điện thoại.
- Thời gian nhận dạng tệp trên máy ảo khoảng 80 giây, gồm khởi tạo và đọc mô hình. PSS của app trong một lần lấy mẫu là khoảng 248 MiB, không phải giá trị đỉnh. Cấu hình thử với max-active 900, beam 8 và lattice-beam 3 không cải thiện rõ (khoảng 87 giây khi kiểm tra giao diện định kỳ), nên giữ cấu hình gốc. Đây là số liệu máy ảo bị hạn chế tài nguyên, chưa đo trên thiết bị ARM thật hoặc bài giảng dài.
- OCR sai dấu ở “Chuẩn” và “Kết”. Tệp giọng tổng hợp có “năm vôn” bị nhận thành “vùng”. Không tự sửa số đo từ thông tin suy đoán. Phải đối chiếu trước khi lưu và nộp.
- Đã lưu “30/12 21h53 thi”, chấp nhận quyền thông báo và báo thức, đưa app về nền và tắt màn hình. Hệ thống ghi nhận player mới 21:53:00.430, USAGE_ALARM ở trạng thái started. Chọn báo lại 5 phút, lịch mới 21:58:35.154, player mới 21:58:35.433. Nhấn Tắt kết thúc dịch vụ và giải phóng player. Máy ảo chạy không xuất tiếng ra loa. Chưa thử khởi động lại máy, OEM tiết kiệm pin, âm lượng và rung vật lý, nhiều lịch trùng giờ, hoặc release/R8.
## Nhận dạng trên điện thoại

Vosk là mặc định. [Whisper Tiny INT8](https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-tiny.tar.bz2) dùng [sherpa-onnx 2.0.4](https://github.com/k2-fsa/sherpa-onnx/releases/tag/v2.0.4) với tối đa ba luồng CPU, chốt đoạn khi đủ 25 giây hoặc gặp khoảng lặng dài. Mô hình nằm trong APK. Xem giấy phép trong assets/whisper/LICENSE.txt (OpenAI), assets/ONNX-LICENSE.txt (Microsoft) và assets/Apache-2.0.txt (sherpa-onnx).

Lọc dựa trên năng lượng từng khung 20 ms và giảm tiếng ù tần số thấp. Tắt lọc nếu giọng ở xa bị mất chữ. Cả hai chế độ đều có thể chép sai, nhất là tên riêng, số và công thức.

Đo với biến Gradle -PbenchmarkDemo=true và SpeechPerformanceTest trên bản demo. Mỗi chế độ chạy một lượt giọng tổng hợp và một lượt cùng nội dung thêm 12 giây yên lặng. Mục baseline dùng APK cũ. Thời gian tính cả khởi tạo, kết quả khác rỗng chưa chứng minh độ chính xác.

