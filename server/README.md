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

Tài khoản mẫu (chủ sân): `0123456789` (hoặc `admin@datsan.vn`) / `123456`.

## Booking Sport: 3 vai trò
| Vai trò (`tai_khoan.vai_tro`) | App mở ra | Được gọi |
|---|---|---|
| `khach_hang` – Khách hàng | Trang chủ tìm sân · Đơn của tôi · Tài khoản | `/kh/...`, `/danh-muc` (xem) |
| `quan_ly` (và `nhan_vien`) – Chủ sân | Tổng quan · Sân · Đơn đặt · Tài khoản (Cơ sở của tôi, Ví) | `/san`, `/don`, `/lich-co-dinh`, `/lich-tong`, `/khach`, `/thong-ke`, `/co-so`, `/nhan-tien`, `/vi` |
| `quan_tri` – Super Admin | Tổng quan · Chủ sân (duyệt) · Tài chính · Người dùng (khoá) · Cá nhân (Danh mục sân chung) | `/qt/...`, `POST/PUT/DELETE /danh-muc` |

- Quyền kiểm tra ở **máy chủ** (`chiCho(...)` trong `src/app.js`): gọi sai vai trò trả 403 `khong_co_quyen`. Tài khoản bị khoá (`bi_khoa`) trả 403 `tai_khoan_bi_khoa` ở mọi đường dẫn, kể cả đăng nhập.
- Super Admin duyệt **tài khoản chủ sân** một lần (`tai_khoan.trang_thai_chu`: `cho_duyet` → `da_duyet` / `tu_choi` có lý do). Chủ sân đăng ký mới, hoặc khách tự chuyển sang làm chủ sân trong tài khoản đang dùng (`POST /kh/tro-thanh-chu-san`).
- Mỗi chủ sân tự thêm bao nhiêu **cơ sở** (`co_so`) cũng được, ở nhiều nơi, không cần duyệt từng cơ sở; mỗi sân thuộc 1 cơ sở. Cơ sở có vị trí (`vi_do`, `kinh_do`). Super Admin chỉ khoá / mở khoá từng cơ sở (`bi_khoa`, có lý do).
- Khách thấy sân của **mọi chủ sân**: sân đang hoạt động, cơ sở không bị khoá / tạm ngừng, chủ đã được duyệt và không bị khoá. Gửi vị trí khách (`?viDo=&kinhDo=`) thì sân / cơ sở gần nhất lên đầu, kèm `khoangCach` (km).
- Đơn khách đặt qua app có `khach_id`, bắt đầu ở `cho_xac_nhan`; chủ sân xác nhận hoặc **từ chối** (`tu_choi`, kèm `lyDo`). Đơn `da_huy` / `tu_choi` không giữ chỗ và không tính doanh thu.
- Danh mục sân (`danh_muc_san`) dùng chung cho mọi cơ sở, chỉ Super Admin sửa.

Tạo / đặt lại tài khoản Super Admin (chạy trên máy có `DATABASE_URL`):
```bash
node scripts/tao-quan-tri.js <email> <sdt> <mat-khau> ["Họ tên"]
```

## Bảo mật
- Mật khẩu băm bằng bcrypt trên máy chủ.
- Đăng nhập xong máy chủ cấp token (JWT, 30 ngày). App gửi token ở header `Authorization: Bearer ...`; máy chủ tự biết tài khoản nào đang gọi, nên không xem/sửa được sân và đơn của tài khoản khác.
- Bảng nằm trong schema `datsan`, không lộ qua REST API công khai của Supabase. Server kết nối bằng role riêng `datsan_api` chỉ có quyền trên schema này.

## Biến môi trường (đặt trên Render, không commit)
- `DATABASE_URL`: chuỗi kết nối Supabase qua pooler, user `datsan_api.<project-ref>`
- `JWT_SECRET`: chuỗi bí mật để ký token
- Gửi mã OTP quên mật khẩu, chọn một trong hai cách (Render gói miễn phí chặn SMTP nên gửi qua HTTP). Chưa đặt cách nào thì app báo "máy chủ chưa bật gửi email":
  - `APPS_SCRIPT_URL`, `APPS_SCRIPT_KEY`: gửi bằng Gmail qua Google Apps Script, xem mục dưới. Có cả hai cách thì ưu tiên cách này.
  - `BREVO_API_KEY`, `MAIL_FROM`: gửi qua [Brevo](https://www.brevo.com). `MAIL_FROM` là email người gửi đã xác minh trong Brevo.
- `OTP_LOG=1`: chỉ dùng khi chạy thử trên máy – không gửi email, in mã OTP ra log
- `PUBLIC_URL` (tuỳ chọn): địa chỉ công khai của máy chủ, dùng để hiện URL webhook SePay cho chủ sân. Không đặt thì lấy từ request.

## Bật gửi OTP bằng Gmail (Google Apps Script)
1. Vào https://script.google.com, tạo dự án mới, dán nội dung `google-apps-script/GuiOtp.gs` rồi lưu.
2. Chọn hàm `taoKhoa`, bấm **Chạy** và cấp quyền gửi thư. Khoá hiện trong Nhật ký thực thi. Chạy lại hàm này sẽ đổi khoá, khoá cũ hết tác dụng.
3. **Triển khai > Tùy chọn triển khai mới > Ứng dụng web**: thực thi với tư cách "Tôi", người có quyền truy cập "Bất kỳ ai". Chép địa chỉ kết thúc bằng `/exec`.
4. Trên Render đặt `APPS_SCRIPT_URL` là địa chỉ đó, `APPS_SCRIPT_KEY` là khoá ở bước 2.

Ai có khoá đều gửi được thư từ Gmail này, nên chỉ đặt khoá trên Render, không commit. Sửa script thì phải triển khai phiên bản mới mới có hiệu lực.

## Chạy thử trên máy
```bash
cd server
npm install
DATABASE_URL='postgresql://...' JWT_SECRET='...' npm start   # http://localhost:3000
```
Muốn app gọi server trên máy thì đổi `Constants.API_URL` thành `http://127.0.0.1:3000`, chạy `adb reverse tcp:3000 tcp:3000` và cho phép HTTP thường (`android:usesCleartextTraffic="true"`). Nhớ đổi lại trước khi commit. Lưu ý server chạy trên máy vẫn dùng CSDL Supabase thật.

## Các đường dẫn chính
| | |
|---|---|
| `POST /auth/dang-nhap`, `/auth/dang-ky` | Tài khoản (không cần token). Đăng ký mặc định là khách hàng; `loaiTaiKhoan: "chu_san"` kèm `tenCoSo`, `diaChiCoSo` thì tạo chủ sân + 1 cơ sở chờ duyệt |
| `POST /auth/quen-mat-khau` → `POST /auth/dat-lai-mat-khau` | Quên mật khẩu: gửi mã 6 số về email (hết hạn 10 phút, sai 5 lần huỷ mã) rồi đặt mật khẩu mới |
| `GET/PUT /toi`, `PUT /toi/mat-khau` | Tài khoản đang đăng nhập |
| `GET/POST /san`, `GET/PUT/DELETE /san/:id`, `GET /san/dem`, `GET /san/:id/lich?ngay=` | Sân |
| `GET/POST /don`, `GET/PUT/PATCH /don/:id`, `GET /don/dem`, `GET /don/trung-lich` | Đơn đặt: chủ sân tạo thì mặc định "đã xác nhận" (`giuCho: true` = chờ xác nhận); `PUT` sửa sân/ngày/giờ/khách; `PATCH` đổi trạng thái và/hoặc ghi `daThu` (tiền đã thu) |
| `POST /lich-co-dinh` (`xemTruoc: true` để xem trước), `GET/DELETE /lich-co-dinh/:id` | Lịch cố định hằng tuần: tạo 1 đơn mỗi buổi, bỏ qua buổi trùng; DELETE huỷ các buổi từ hôm nay |
| `GET /lich-tong?ngay=` | Bảng lịch tổng: mọi sân kèm đơn trong ngày |
| `GET /khach?tuKhoa=` / `?sdt=` | Khách quen gom theo SĐT: số lần đặt, tổng chi, còn nợ |
| `GET /thong-ke?tuNgay=&denNgay=` | Thống kê: doanh thu = đơn đã xác nhận + hoàn thành, kèm đã thu / còn phải thu |
| `GET /danh-muc` (mọi vai trò), `POST/PUT/DELETE /danh-muc[/:id]` (Super Admin) | Danh mục sân chung |
| `GET/POST /co-so`, `PUT/PATCH /co-so/:id` | Chủ sân: cơ sở của mình (thêm không cần duyệt, kèm `viDo`, `kinhDo` tuỳ chọn); `PATCH {tamNgung}` |
| `GET /kh/san?tuKhoa=&danhMucId=&coSoId=&giaTu=&giaDen=&viDo=&kinhDo=`, `GET /kh/san/:id`, `GET /kh/san/:id/lich?ngay=`, `GET /kh/co-so?viDo=&kinhDo=` | Khách: tìm sân của mọi chủ sân, có vị trí thì gần nhất lên đầu; lịch chỉ trả khung giờ đã giữ, không lộ thông tin khách khác |
| `POST /kh/tro-thanh-chu-san {tenCoSo?, diaChiCoSo?}` | Khách xin làm chủ sân (chờ Super Admin duyệt tài khoản) |
| `POST /kh/don`, `GET /kh/don`, `GET /kh/don/:id`, `POST /kh/don/:id/huy` | Khách: đặt sân (chờ xác nhận), đơn của tôi, huỷ trước giờ chơi |
| `POST /kh/don/:id/thanh-toan {loai: coc\|con_lai\|toan_bo}` | Khách: tạo lần chuyển khoản (mã `BSP<id>`), dùng lại lần đang chờ nếu trùng |
| `GET/PUT /nhan-tien` | Chủ sân: tài khoản ngân hàng nhận tiền rút từ ví (bỏ trống cả 3 = xoá) |
| `GET /vi`, `POST /vi/rut {soTien}`, `POST /vi/rut/:id/huy` | Chủ sân: ví (khả dụng, chờ tới giờ chơi, đang chờ rút, đã rút, tiền vào từng đơn, yêu cầu rút); rút tiền (tối thiểu 10.000đ, 1 yêu cầu chờ mỗi lúc, giữ tiền ngay); huỷ yêu cầu chưa xử lý |
| `POST /sepay/webhook` (header `Authorization: Apikey <khoá hệ thống>`) | SePay báo tiền vào tài khoản hệ thống: đọc mã `BSP…`, chống trùng theo `id` giao dịch, không khớp thì đưa vào đối soát, trả `{"success": true}` |
| `GET/PUT /qt/thanh-toan`, `POST /qt/thanh-toan/khoa-sepay` | Super Admin: tài khoản nhận tiền của hệ thống (bỏ trống cả 3 = khách trả tại sân), tạo khoá API webhook SePay (chỉ trả khoá gốc 1 lần, lưu SHA-256) |
| `GET /qt/rut-tien?trangThai=da_xu_ly`, `PATCH /qt/rut-tien/:id {hanhDong: hoan_thanh, maGiaoDich \| tu_choi, lyDo}` | Super Admin: yêu cầu rút; xác nhận đã chuyển khoản (kèm mã giao dịch) hoặc từ chối (nhả tiền) |
| `GET /qt/hoan-tien?daHoan=`, `PATCH /qt/hoan-tien/:donId {maGiaoDich}` | Super Admin: đơn cần hoàn cho khách (phần đã chuyển qua app); xác nhận đã hoàn |
| `GET /qt/doi-soat?daXuLy=`, `PATCH /qt/doi-soat/:sepayId {maThanhToan \| ghiChu}` | Super Admin: giao dịch SePay không khớp (không có mã / sai tài khoản); gán vào mã `BSP…` hoặc đánh dấu đã xử lý |
| `GET /qt/tai-chinh/dem` | Super Admin: số yêu cầu rút chờ, đơn cần hoàn, giao dịch cần đối soát |
| `GET /qt/tong-quan`, `GET/PATCH /qt/chu-san[/:id]`, `GET/PATCH /qt/co-so[/:id]`, `GET/PATCH /qt/tai-khoan[/:id]` | Super Admin: số liệu toàn hệ thống, duyệt / từ chối tài khoản chủ sân (kèm các cơ sở), khoá / mở khoá cơ sở, khoá / mở khoá tài khoản |
| `GET /health` | Kiểm tra máy chủ + CSDL |

Giá thuê: mỗi sân có giờ mở/đóng cửa riêng và có thể có **giá giờ vàng** (khung giờ trong tuần + cả ngày T7/CN). Máy chủ tính tiền theo từng phút rơi vào giờ thường / giờ vàng (`tinhTien` trong `src/app.js`; app tính y hệt ở `San.tinhTien` để hiện trước).

CSDL: chạy lần lượt `sql/01_schema.sql`, `02_du_lieu_mau.sql`, `03_chuc_nang_chu_san.sql`, `04_danh_muc_san.sql`, `05_booking_sport.sql`, `06_duyet_chu_san.sql` (06: duyệt theo tài khoản chủ sân + vị trí cơ sở; đưa cơ sở chờ duyệt / bị từ chối cũ về hoạt động), `07_thanh_toan.sql` (07: cọc / thanh toán SePay), `08_vi_chu_san.sql` (08: thu hộ vào tài khoản hệ thống, ví chủ sân, rút tiền, đối soát), `09_sua_hoan_tien.sql` (09: ghi số tiền đã hoàn; chạy **trước** khi đưa bản máy chủ mới lên).

## Cọc và thanh toán (SePay, nền tảng thu hộ)
- Khách chuyển khoản vào **một tài khoản của Booking Sport** (Super Admin khai trong app: Tài chính → Tài khoản nhận tiền & SePay). App tạo QR VietQR (ảnh của SePay `vietqr.app/img`) kèm số tiền + nội dung `BSP<mã>`.
- Mỗi cơ sở tự đặt **% cọc** (`phanTramCoc`, mặc định 30, 0 = trả tại sân, 100 = trả đủ). Tiền cọc = tổng × %, làm tròn lên nghìn. Hệ thống chưa khai tài khoản nhận tiền thì không thu cọc.
- Khách đặt sân → đơn "chờ xác nhận" + 1 lần chuyển khoản (cọc hoặc toàn bộ) **giữ chỗ 15 phút**. Quá hạn chưa có tiền: đơn tự huỷ, giờ được mở lại (quét mỗi phút + trước khi xem lịch / đặt).
- SePay báo tiền về đủ cọc → đơn tự chuyển "đã xác nhận". Chuyển thiếu thì cộng dồn; chuyển thừa / chuyển khi đơn đã đóng thì ghi vào tiền cần hoàn. Giao dịch không có mã / sai tài khoản → **Đối soát** (Admin gán vào mã `BSP…` hoặc đánh dấu đã xử lý).
- **Ví chủ sân** (không lưu số dư, tính từ đơn nên không thể cộng trùng): tiền 1 đơn = tiền khách chuyển qua app − phần hoàn. Chưa qua giờ chơi: "chờ tới giờ chơi"; qua giờ chơi: vào số dư **khả dụng**. Đơn đã qua giờ chơi có tiền thì chủ sân không huỷ được nữa. Không thu phí nền tảng.
- **Rút tiền**: chủ sân khai tài khoản nhận → tạo yêu cầu (tiền bị giữ ngay, 1 yêu cầu chờ mỗi lúc) → Admin chuyển khoản tay bằng app ngân hàng, nội dung `RUT<mã>` → nhập mã giao dịch, xác nhận. Từ chối / chủ sân huỷ thì tiền trở lại khả dụng.
- **Hoàn tiền**: khách huỷ trước giờ chơi **từ 24 giờ** được hoàn toàn bộ; sát giờ hơn mất phần cọc. Chủ sân huỷ / từ chối đơn khách đặt: hoàn toàn bộ. Tiền nằm ở tài khoản hệ thống nên **Admin** chuyển trả khách (Tài chính → Cần hoàn) rồi nhập mã giao dịch.
- Cài trên SePay (my.sepay.vn), dùng tài khoản ngân hàng của hệ thống: liên kết tài khoản → Cấu trúc mã thanh toán: tiền tố `BSP` → Webhooks: sự kiện "Có tiền vào", URL `https://<máy chủ>/sepay/webhook`, xác thực "API Key" dán khoá Super Admin tạo trong app (Tài chính → Tài khoản nhận tiền & SePay).
