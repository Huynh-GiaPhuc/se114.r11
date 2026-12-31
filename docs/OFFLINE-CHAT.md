# Chat trong SafeNote

Mở trình soạn thảo → Công cụ học tập → Chat với AI trên máy. Bấm tải khi có mạng. Giữ màn hình mở và dành ít nhất 1,5 GB trống. Lần chạy đầu tạo bộ nhớ đệm cho CPU nên có thể lâu hơn các lần sau.

1. Tắt mạng sau khi tải xong. Nhập “Soạn ba câu hỏi về định luật Ôm”. Kiểm tra câu trả lời trước khi chèn.
2. Mở ghi chú có đoạn văn bản. Bật dùng ghi chú trước khi bắt đầu trò chuyện. Đặt yêu cầu tóm tắt và hỏi tiếp “Rút gọn thành hai dòng”.
3. Bấm Chèn vào cuối ghi chú, xem lại rồi lưu. Không có thao tác tự thay thế ghi chú.
4. Đóng chat và mở lại để kiểm tra lịch sử đã được xóa khỏi giao diện. Muốn xóa mô hình, mở một cuộc trò chuyện mới rồi bấm Xóa mô hình.

Chat không tự đọc ảnh hoặc âm thanh. Chuyển chúng thành văn bản trước bằng OCR hoặc Tổng hợp bài giảng. Chat dùng tối đa 1.500 ký tự đầu của nội dung nếu bật, tối đa 600 ký tự cho yêu cầu và một lượt gần nhất rút gọn. Đổi tùy chọn ngữ cảnh sẽ đặt lại cuộc trò chuyện. Đóng cửa sổ không đảm bảo dừng ngay tác vụ suy luận đang chạy. Xử lý ngoại tuyến có thể chậm, sai số liệu hoặc sai ngôn ngữ. Không dùng kết quả chưa kiểm tra để nộp bài.

## Thành phần

- OfflineChat.kt quản lý phiên trong bộ nhớ và thao tác chèn. ChatModel.kt chỉ tải tệp cố định qua HTTPS, kiểm tra kích thước và SHA-256 trước khi chuyển vào noBackupFilesDir. Tải dở cần tải lại. Thư mục cache/qwen-offline-v1 lưu bộ đệm mô hình.
- localchat dùng com.google.ai.edge.litertlm:litertlm-android:0.8.0 với CPU, 2.048 token. Mỗi lượt tạo phiên mới, dùng mẫu ChatML của Qwen3 ở chế độ trả lời trực tiếp và hiện chữ dần. Bộ chạy được giữ tối đa 90 giây sau lượt cuối để giảm thời gian nạp lại. Nút Dừng trả lời yêu cầu dừng sinh văn bản. Tác vụ tự ngắt sau 120 giây sinh văn bản, không tính thời gian nạp mô hình. Không cần API key. Chức năng tải mô hình kết nối Hugging Face, không gửi nội dung chat. Phần nhập giọng nói hệ thống là chức năng riêng.
- [Qwen3-0.6B cho LiteRT](https://huggingface.co/litert-community/Qwen3-0.6B/tree/8d42ab5f1db14cad987fac57aeb17d070f9e180d) và [LiteRT-LM](https://github.com/google-ai-edge/LiteRT-LM). Mô hình không nằm trong APK.

## Đo trên POCO X6 5G

Thử bộ chạy trực tiếp trên CPU ARM64 với bộ đệm trọng số đã tạo trước. Tính từ lúc gọi LocalEngine.answer, không bao gồm giao diện hoặc tải mô hình. Mỗi hàng là một lượt đo, không phải trung bình.

| Yêu cầu | Chữ đầu tiên | Hoàn tất |
| --- | ---: | ---: |
| Thủ đô Việt Nam là gì? (khởi tạo bộ chạy) | 3,614 s | 5,485 s |
| Lặp lại câu trên với phiên mới | 2,408 s | 4,278 s |
| Tóm tắt một câu về quang hợp | 2,403 s | 5,238 s |

Hai lượt đầu trả lời đúng Hà Nội. Lượt cuối lặp lại câu gốc, chưa đánh giá được chất lượng tóm tắt văn bản dài. Bản cũ chưa trả lời xong trong cửa sổ thử 100 giây. Có một khoảng thời gian chạy chồng với thử nghiệm khác nên không dùng kết quả này để tính tỷ lệ tăng tốc.
