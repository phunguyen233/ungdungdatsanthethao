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
| `POST /auth/dang-nhap`, `/auth/dang-ky`, `/auth/dat-lai-mat-khau` | Tài khoản (không cần token) |
| `GET/PUT /toi`, `PUT /toi/mat-khau` | Tài khoản đang đăng nhập |
| `GET/POST /san`, `GET/PUT/DELETE /san/:id`, `GET /san/dem`, `GET /san/:id/lich?ngay=` | Sân |
| `GET/POST /don`, `GET/PATCH /don/:id`, `GET /don/dem`, `GET /don/trung-lich` | Đơn đặt |
| `GET /thong-ke?tuNgay=&denNgay=` | Thống kê |
| `GET /health` | Kiểm tra máy chủ + CSDL |
