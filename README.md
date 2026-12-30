# Booking Sport – Ứng dụng Đặt Sân Thể Thao

Bài tập lớn môn **Phát triển ứng dụng cho các thiết bị di động** (nhóm lớp INT1449-20261-03), Học viện Công nghệ Bưu chính Viễn thông – **Nhóm 4**.

Một ứng dụng Android cho ba vai trò:
- **Khách hàng:** tìm sân gần nhất, đặt sân, cọc bằng QR.
- **Chủ sân:** cơ sở, sân, lịch, đơn, thống kê, ví.
- **Quản trị hệ thống:** duyệt chủ sân, rút tiền, hoàn tiền, đối soát.

Android (Java, Material 3) ──HTTPS──> API Node.js/Express (Render) ──> PostgreSQL (Supabase); thanh toán qua SePay, gửi OTP qua Gmail (Google Apps Script) hoặc Brevo.

| Thành viên | MSSV | Phụ trách |
|---|---|---|
| Nguyễn Quang Hoàng | B24DCCC127 | Phân hệ 1 – Tài khoản, cơ sở, sân và lịch |
| Nguyễn Chí Tâm | B24DCCC241 | Phân hệ 2 – Đặt sân và quản lý đơn đặt |
| Nguyễn Hoàng Phú (trưởng nhóm) | B24DCCC224 | Phân hệ 3 – Thanh toán, dòng tiền và quản trị hệ thống; tích hợp |

Giảng viên hướng dẫn: Trần Quang Đại.

## Tài liệu

| Tài liệu | Nội dung |
|---|---|
| [PHAN_CONG.md](PHAN_CONG.md) | Ai làm gì (use case, màn hình, file, API), file chung, quy tắc nghiệp vụ, quy trình Git |
| [server/README.md](server/README.md) | Máy chủ API: biến môi trường, danh sách API, cọc/thanh toán SePay, ví |
| [tai-lieu/](tai-lieu/) | Bài nộp: phân tích thiết kế chức năng, thiết kế giao diện, báo cáo, slide, Figma |

## Chạy ứng dụng

1. Mở thư mục dự án bằng Android Studio (**File → Open**), đợi Gradle sync.
2. Bấm **Run ▶** trên máy ảo hoặc điện thoại Android.
3. App kết nối sẵn máy chủ https://datsanthethao-api.onrender.com (`Constants.API_URL`).

Máy chủ dùng gói miễn phí nên sẽ "ngủ" sau 15 phút không dùng. Trước khi demo, mở https://datsanthethao-api.onrender.com/health một lần để máy chủ thức dậy.

Tự đăng ký tài khoản khách hàng hoặc chủ sân ngay trong app. Tài khoản chủ sân phải được quản trị duyệt thì khách mới thấy sân.
