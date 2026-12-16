# API Đặt Sân Thể Thao

App Android không còn dùng SQLite trong máy: mọi dữ liệu (tài khoản, sân, đơn đặt) nằm ở **CSDL online**, nên nhiều điện thoại (và sau này app cho khách) dùng chung một dữ liệu.

```
App Android ──HTTPS──> API (Render, thư mục server/) ──> PostgreSQL (Supabase, schema "datsan")
```

| Thành phần | Ở đâu |
|---|---|
| API | https://datsanthethao-api.onrender.com (Render, gói free, Singapore) |
| CSDL | Supabase project `datsanthethao` (Singapore), bảng trong schema `datsan` |
| Cấu trúc bảng + dữ liệu mẫu | `sql/01_schema.sql`, `sql/02_du_lieu_mau.sql` |
| URL trong app | `Constants.API_URL` |

**Lưu ý gói free của Render:** không ai dùng 15 phút thì máy chủ "ngủ"; lần mở app đầu tiên sau đó có thể mất khoảng 50 giây. Trước khi demo, mở https://datsanthethao-api.onrender.com/health một lần cho máy chủ thức dậy.

Tài khoản mẫu: `0123456789` (hoặc `admin@datsan.vn`) / `123456`.

## Bảo mật
- Mật khẩu băm bằng bcrypt trên máy chủ.
- Đăng nhập xong máy chủ cấp token (JWT, 30 ngày). App gửi token ở header `Authorization: Bearer ...`; máy chủ tự biết tài khoản nào đang gọi, nên không xem/sửa được sân và đơn của tài khoản khác.
- Bảng nằm trong schema `datsan`, không lộ qua REST API công khai của Supabase. Server kết nối bằng role riêng `datsan_api` chỉ có quyền trên schema này.

## Biến môi trường (đặt trên Render, không commit)
- `DATABASE_URL`: chuỗi kết nối Supabase qua pooler, user `datsan_api.<project-ref>`
- `JWT_SECRET`: chuỗi bí mật để ký token
- `BREVO_API_KEY`, `MAIL_FROM`: gửi mã OTP quên mật khẩu qua [Brevo](https://www.brevo.com) (gói miễn phí 300 email/ngày; Render gói miễn phí chặn SMTP nên gửi qua API HTTP). `MAIL_FROM` là email người gửi đã xác minh trong Brevo. Chưa đặt thì chức năng quên mật khẩu báo "máy chủ chưa bật gửi email".
- `OTP_LOG=1`: chỉ dùng khi chạy thử trên máy – không gửi email, in mã OTP ra log

## Chạy thử trên máy
```bash
cd server
npm install
DATABASE_URL='postgresql://...' JWT_SECRET='...' npm start   # http://localhost:3000
```
Muốn app gọi server trên máy thì đổi `Constants.API_URL` thành `http://10.0.2.2:3000` (máy ảo) và cho phép HTTP thường (cleartext).

## Các đường dẫn chính
| | |
|---|---|
| `POST /auth/dang-nhap`, `/auth/dang-ky` | Tài khoản (không cần token) |
| `POST /auth/quen-mat-khau` → `POST /auth/dat-lai-mat-khau` | Quên mật khẩu: gửi mã 6 số về email (hết hạn 10 phút, sai 5 lần huỷ mã) rồi đặt mật khẩu mới |
| `GET/PUT /toi`, `PUT /toi/mat-khau` | Tài khoản đang đăng nhập |
| `GET/POST /san`, `GET/PUT/DELETE /san/:id`, `GET /san/dem`, `GET /san/:id/lich?ngay=` | Sân |
| `GET/POST /don`, `GET/PUT/PATCH /don/:id`, `GET /don/dem`, `GET /don/trung-lich` | Đơn đặt: chủ sân tạo thì mặc định "đã xác nhận" (`giuCho: true` = chờ xác nhận); `PUT` sửa sân/ngày/giờ/khách; `PATCH` đổi trạng thái và/hoặc ghi `daThu` (tiền đã thu) |
| `POST /lich-co-dinh` (`xemTruoc: true` để xem trước), `GET/DELETE /lich-co-dinh/:id` | Lịch cố định hằng tuần: tạo 1 đơn mỗi buổi, bỏ qua buổi trùng; DELETE huỷ các buổi từ hôm nay |
| `GET /lich-tong?ngay=` | Bảng lịch tổng: mọi sân kèm đơn trong ngày |
| `GET /khach?tuKhoa=` / `?sdt=` | Khách quen gom theo SĐT: số lần đặt, tổng chi, còn nợ |
| `GET /thong-ke?tuNgay=&denNgay=` | Thống kê: doanh thu = đơn đã xác nhận + hoàn thành, kèm đã thu / còn phải thu |

Giá thuê: mỗi sân có giờ mở/đóng cửa riêng và có thể có **giá giờ vàng** (khung giờ trong tuần + cả ngày T7/CN). Máy chủ tính tiền theo từng phút rơi vào giờ thường / giờ vàng (`tinhTien` trong `src/app.js`; app tính y hệt ở `San.tinhTien` để hiện trước).

CSDL: chạy lần lượt `sql/01_schema.sql`, `02_du_lieu_mau.sql`, `03_chuc_nang_chu_san.sql`.
| `GET /health` | Kiểm tra máy chủ + CSDL |
