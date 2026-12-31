# Thử bản thu dài trên POCO X6 5G

Thử trên CPU bằng mã LectureAudio.recognizeWith trong APK demo và LocalAssistant.lecture. Bật lọc khoảng lặng. Dùng WAV mono PCM 16 bit, 16 kHz, lặp lại giọng tổng hợp tiếng Việt về mạch điện. Cuối tệp có một giây im lặng rồi đến lời kết riêng nhắc nộp báo cáo vào thứ hai. Các mẫu nằm trong app/src/androidTest/assets/long0.wav và long1.wav.

| Bộ nhận dạng | Thời lượng | Thời gian xử lý | PSS cao nhất quan sát được | Kết quả |
| --- | ---: | ---: | ---: | --- |
| Vosk | 5 phút | 196,011 giây | 397 MiB | 4.967 ký tự, có lời chào cuối, có lỗi nhận dạng |
| Whisper Tiny | 5 phút | 70,712 giây | 544 MiB | 4.093 ký tự, có lời chào cuối, 9 cảnh báo giới hạn token, thêm lời không có trong bản thu |
| Vosk | 30 phút | 1.234,662 giây | 402 MiB | 137 phần, 30.013 ký tự, có mốc nộp thứ hai, chép sai lời chào cuối |

Lần đầu USB ngắt ở mốc 23 phút 30. Lần chạy lại có đủ 60 mốc tiến độ, bản tổng hợp 26.067 ký tự. Phần kết “hẹn gặp lại” bị chép thành “hcm”. Kết quả tổng hợp còn dài dù nguồn lặp lại.

PSS đo mỗi 30 giây âm thanh trong tiến trình thử riêng trên Android. Đây là số mẫu, không phải đỉnh tuyệt đối hay tổng RAM khi mở giao diện. Thời gian bao gồm khởi tạo bộ nhận dạng và gọi hàm tổng hợp. Chưa thử micro trực tiếp, chọn tệp trên giao diện, lưu phục hồi, lớp học có tạp âm hay giọng nhiều người. Có lời kết không chứng minh đã nhận đủ từng câu.

## Thử lại

Gói kiểm thử riêng không cài được trong lần đo nên dùng trình chạy trực tiếp với mã APK. LongLectureTest.kt là bài kiểm thử tương ứng để chạy lại khi cài được gói AndroidTest. Chọn lớp com.smartnote.app.ui.LongLectureTest, truyền mode là VOSK hoặc WHISPER và minutes từ 1 đến 60. Nhật ký LongLecture ghi tiến độ và phần kết của dữ liệu tổng hợp. Bài kiểm thử mặc định dùng VOSK 5 phút, lấy mẫu bộ nhớ mỗi 15 giây.
